import { Component, ElementRef, OnDestroy, OnInit, ViewChild, computed, effect, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Subscription } from 'rxjs';
import { AuthService } from '../../core/auth.service';
import { ChatService } from '../../core/chat.service';
import { ChatMessage, GroupSummary, PresenceEvent, ReadEvent, TypingEvent, User } from '../../core/model';
import { Avatar } from '../../shared/avatar';
import { BottomNav } from '../../shared/bottom-nav';

/** One row in the chat list: a person or a group */
export interface ListItem {
  kind: 'user' | 'group';
  key: string;
  name: string;
  avatarUrl: string | null;
  online: boolean;
  last: ChatMessage | null;
  unread: number;
  username?: string;
  groupId?: number;
}

@Component({
  selector: 'app-chat',
  imports: [FormsModule, DatePipe, Avatar, BottomNav],
  templateUrl: './chat.html',
  styleUrl: './chat.css',
})
export class Chat implements OnInit, OnDestroy {
  private auth = inject(AuthService);
  protected chat = inject(ChatService);
  private router = inject(Router);
  private subs = new Subscription();

  @ViewChild('messageList') messageList?: ElementRef<HTMLDivElement>;

  me = this.auth.username ?? '';
  users = signal<User[]>([]);
  groupsList = signal<GroupSummary[]>([]);
  selected = signal<string | null>(null);       // username of the open one-to-one chat
  activeGroupId = signal<number | null>(null);  // id of the open group
  messages = signal<ChatMessage[]>([]);
  unread = signal<Record<string, number>>({});
  query = signal('');
  draft = '';

  /** Who is typing to me right now: { bob: true } */
  typing = signal<Record<string, boolean>>({});
  private typingTimers = new Map<string, ReturnType<typeof setTimeout>>();

  // My own typing state (what I last told the other person)
  private amTypingTo: string | null = null;
  private lastTypingSent = 0;
  private stopTypingTimer?: ReturnType<typeof setTimeout>;

  selectedTyping = computed(() => this.typing()[this.selected() ?? ''] ?? false);
  selectedOnline = computed(() => this.users().find((u) => u.username === this.selected())?.online ?? false);
  selectedUser = computed(() => this.users().find((u) => u.username === this.selected()) ?? null);
  activeGroup = computed(() => this.groupsList().find((g) => g.id === this.activeGroupId()) ?? null);
  isOpen = computed(() => this.selected() !== null || this.activeGroupId() !== null);

  totalUnread = computed(() => {
    const people = Object.values(this.unread()).reduce((sum, n) => sum + n, 0);
    const groups = this.groupsList().reduce((sum, g) => sum + g.unreadCount, 0);
    return people + groups;
  });

  nameByUsername = computed(() => new Map(this.users().map((u) => [u.username, this.nameOf(u)])));

  /** People and groups together, filtered by search, most recent activity first */
  chatItems = computed<ListItem[]>(() => {
    const q = this.query().trim().toLowerCase();

    const people = this.users().map((u): ListItem => ({
      kind: 'user',
      key: `u:${u.username}`,
      name: this.nameOf(u),
      avatarUrl: u.avatarUrl,
      online: u.online,
      last: u.lastMessage,
      unread: this.unread()[u.username] ?? 0,
      username: u.username,
    }));

    const groups = this.groupsList().map((g): ListItem => ({
      kind: 'group',
      key: `g:${g.id}`,
      name: g.name,
      avatarUrl: g.avatarUrl,
      online: false,
      last: g.lastMessage,
      unread: g.unreadCount,
      groupId: g.id,
    }));

    return [...people, ...groups]
      .filter((i) => !q || i.name.toLowerCase().includes(q) || (i.username ?? '').toLowerCase().includes(q))
      .sort((a, b) => (b.last?.sentAt ?? '').localeCompare(a.last?.sentAt ?? '') || a.name.localeCompare(b.name));
  });

  constructor() {
    // Every time the WebSocket (re)connects, reload the lists so online dots and unread counts are current
    effect(() => {
      if (this.chat.connected()) {
        this.loadUsers();
        this.loadGroups();
      }
    });

    // Show the unread count in the browser tab, e.g. "(2) Chat"
    effect(() => {
      const total = this.totalUnread();
      document.title = total > 0 ? `(${total}) Chat` : 'Chat';
    });
  }

  ngOnInit(): void {
    this.chat.connect();
    this.loadUsers();
    this.loadGroups();
    this.subs.add(this.chat.messages$.subscribe((m) => this.onMessage(m)));
    this.subs.add(this.chat.presence$.subscribe((p) => this.onPresence(p)));
    this.subs.add(this.chat.typing$.subscribe((t) => this.onTyping(t)));
    this.subs.add(this.chat.read$.subscribe((r) => this.onRead(r)));
    document.addEventListener('visibilitychange', this.onVisibilityChange);
  }

  ngOnDestroy(): void {
    document.removeEventListener('visibilitychange', this.onVisibilityChange);
    this.stopTyping();
    this.typingTimers.forEach((t) => clearTimeout(t));
    this.subs.unsubscribe();
    document.title = 'Chat';
  }

  nameOf(u: User): string {
    return u.displayName?.trim() || u.username;
  }

  nameFor(username: string): string {
    return this.nameByUsername().get(username) ?? username;
  }

  loadUsers(): void {
    this.chat.getUsers().subscribe((list) => {
      this.users.set(list);
      // Unread counts come from the database, so they survive a refresh
      const counts: Record<string, number> = {};
      for (const u of list) counts[u.username] = u.unreadCount;
      this.unread.set(counts);
      // The open chat counts as read while I'm looking at it
      const open = this.selected();
      if (open && counts[open] && this.isVisible()) this.markRead(open);
    });
  }

  loadGroups(): void {
    this.chat.getGroups().subscribe((list) => this.groupsList.set(list));
  }

  openItem(item: ListItem): void {
    if (item.kind === 'user') this.selectUser(item.username!);
    else this.selectGroup(item.groupId!);
  }

  isActive(item: ListItem): boolean {
    return item.kind === 'user' ? item.username === this.selected() : item.groupId === this.activeGroupId();
  }

  isTyping(item: ListItem): boolean {
    return item.kind === 'user' && !!item.username && !!this.typing()[item.username];
  }

  selectUser(username: string): void {
    this.stopTyping(); // tell the previous person I stopped
    this.draft = '';
    this.activeGroupId.set(null);
    this.selected.set(username);
    this.messages.set([]);
    this.chat.getHistory(username).subscribe((history) => {
      this.messages.set(history);
      this.scrollToBottom();
      if (this.isVisible()) this.markRead(username);
    });
  }

  selectGroup(groupId: number): void {
    this.stopTyping();
    this.draft = '';
    this.selected.set(null);
    this.activeGroupId.set(groupId);
    this.messages.set([]);
    this.chat.getGroupHistory(groupId).subscribe((history) => {
      if (this.activeGroupId() !== groupId) return; // I've opened something else meanwhile
      this.messages.set(history);
      this.scrollToBottom();
      if (this.isVisible()) this.markGroupRead(groupId);
    });
  }

  goBack(): void {
    this.selected.set(null);
    this.activeGroupId.set(null);
    this.messages.set([]);
  }

  newGroup(): void {
    this.router.navigate(['/new-group']);
  }

  send(): void {
    const text = this.draft.trim();
    if (!text) return;

    const groupId = this.activeGroupId();
    if (groupId !== null) {
      this.chat.sendGroup(groupId, text);
      this.draft = '';
      return;
    }

    const to = this.selected();
    if (!to) return;
    this.stopTyping();
    this.chat.send(to, text);
    this.draft = '';
  }

  logout(): void {
    this.stopTyping();
    this.chat.disconnect();
    this.auth.logout();
    this.router.navigate(['/login']);
  }

  onSearch(event: Event): void {
    this.query.set((event.target as HTMLInputElement).value);
  }

  /** Called on every keystroke in the message box */
  onDraftChange(value: string): void {
    const to = this.selected();
    if (!to) return; // group chats don't send typing signals
    if (!value.trim()) {
      this.stopTyping();
      return;
    }

    // Send "typing" when I start, and again every 3 s while I keep typing
    const now = Date.now();
    if (this.amTypingTo !== to || now - this.lastTypingSent > 3000) {
      this.chat.sendTyping(to, true);
      this.amTypingTo = to;
      this.lastTypingSent = now;
    }

    // 2 s without a keystroke -> "stopped typing"
    clearTimeout(this.stopTypingTimer);
    this.stopTypingTimer = setTimeout(() => this.stopTyping(), 2000);
  }

  private stopTyping(): void {
    clearTimeout(this.stopTypingTimer);
    if (this.amTypingTo) {
      this.chat.sendTyping(this.amTypingTo, false);
      this.amTypingTo = null;
    }
  }

  private onTyping(e: TypingEvent): void {
    clearTimeout(this.typingTimers.get(e.from));
    this.typingTimers.delete(e.from);
    this.typing.update((t) => ({ ...t, [e.from]: e.typing }));

    // Safety net: if no new signal arrives within 5 s, hide "typing…"
    if (e.typing) {
      this.typingTimers.set(
        e.from,
        setTimeout(() => this.onTyping({ from: e.from, typing: false }), 5000)
      );
    }
  }

  private onMessage(m: ChatMessage): void {
    if (m.groupId !== null) {
      this.onGroupMessage(m);
      return;
    }

    const other = (m.sender === this.me ? m.recipient : m.sender) ?? '';

    // Their message arrived, so they're no longer typing
    if (m.sender !== this.me) this.onTyping({ from: m.sender, typing: false });

    // Someone new wrote to me -> refresh the user list
    if (!this.users().some((u) => u.username === other)) {
      this.loadUsers();
    } else {
      // Update the preview line; the list re-sorts so this chat moves to the top
      this.users.update((list) =>
        list.map((u) => (u.username === other ? { ...u, lastMessage: m } : u))
      );
    }

    if (other === this.selected()) {
      this.messages.update((list) => [...list, m]);
      this.scrollToBottom();
    }

    if (m.sender !== this.me) {
      if (other === this.selected() && this.isVisible()) {
        this.markRead(other); // I'm looking at this chat right now
      } else {
        this.unread.update((u) => ({ ...u, [other]: (u[other] ?? 0) + 1 }));
      }
    }
  }

  private onGroupMessage(m: ChatMessage): void {
    const groupId = m.groupId as number;
    const known = this.groupsList().some((g) => g.id === groupId);
    if (!known) this.loadGroups(); // I was just added to a new group

    const open = this.activeGroupId() === groupId;
    if (known) {
      const countsAsUnread = m.sender !== this.me && !(open && this.isVisible());
      this.groupsList.update((list) =>
        list.map((g) =>
          g.id === groupId
            ? { ...g, lastMessage: m, unreadCount: countsAsUnread ? g.unreadCount + 1 : g.unreadCount }
            : g
        )
      );
    }

    if (open) {
      this.messages.update((list) => [...list, m]);
      this.scrollToBottom();
      if (this.isVisible() && m.sender !== this.me) this.markGroupRead(groupId);
    }
  }

  /** Mark everything from `username` as read: on the server and locally */
  private markRead(username: string): void {
    this.chat.markRead(username);
    this.unread.update((u) => ({ ...u, [username]: 0 }));
  }

  private markGroupRead(groupId: number): void {
    this.chat.markGroupRead(groupId).subscribe();
    this.groupsList.update((list) => list.map((g) => (g.id === groupId ? { ...g, unreadCount: 0 } : g)));
  }

  /** Bob read my messages -> turn my ✓ into ✓✓ */
  private onRead(e: ReadEvent): void {
    const seen = (m: ChatMessage) =>
      m.sender === this.me && m.recipient === e.reader && !m.readAt ? { ...m, readAt: e.readAt } : m;
    this.messages.update((list) => list.map(seen));
    this.users.update((list) =>
      list.map((u) =>
        u.username === e.reader && u.lastMessage ? { ...u, lastMessage: seen(u.lastMessage) } : u
      )
    );
  }

  private isVisible(): boolean {
    return document.visibilityState === 'visible';
  }

  /** Coming back to the tab -> the open chat is now read */
  private onVisibilityChange = (): void => {
    if (!this.isVisible()) return;
    const open = this.selected();
    if (open && this.unread()[open]) this.markRead(open);
    const group = this.activeGroupId();
    if (group !== null && this.groupsList().find((g) => g.id === group)?.unreadCount) {
      this.markGroupRead(group);
    }
  };

  private onPresence(p: PresenceEvent): void {
    if (p.username === this.me) return;
    if (!p.online) this.onTyping({ from: p.username, typing: false });
    if (!this.users().some((u) => u.username === p.username)) {
      this.loadUsers(); // a brand-new user just signed up
      return;
    }
    this.users.update((list) =>
      list.map((u) => (u.username === p.username ? { ...u, online: p.online } : u))
    );
  }

  onDayLabel(): void {} // placeholder kept so the class keeps a stable shape

  /** True when message i is the first one of its day (show a date separator) */
  newDayBefore(i: number): boolean {
    if (i === 0) return true;
    const list = this.messages();
    return new Date(list[i].sentAt).toDateString() !== new Date(list[i - 1].sentAt).toDateString();
  }

  /** True when message i continues a run from the same person, on the same day */
  continuesPrevious(i: number): boolean {
    if (i === 0 || this.newDayBefore(i)) return false;
    const list = this.messages();
    if (list[i].systemMessage || list[i - 1].systemMessage) return false;
    return list[i].sender === list[i - 1].sender;
  }

  dayLabel(iso: string): string {
    const d = new Date(iso);
    const today = new Date();
    const yesterday = new Date(today);
    yesterday.setDate(today.getDate() - 1);
    if (d.toDateString() === today.toDateString()) return 'Today';
    if (d.toDateString() === yesterday.toDateString()) return 'Yesterday';
    return d.toLocaleDateString([], { weekday: 'long', day: 'numeric', month: 'long' });
  }

  private scrollToBottom(): void {
    setTimeout(() => {
      const el = this.messageList?.nativeElement;
      if (el) el.scrollTop = el.scrollHeight;
    });
  }
}
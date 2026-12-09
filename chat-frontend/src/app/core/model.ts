export interface AuthResponse {
  token: string;
  username: string;
}

export interface User {
  id: number;
  username: string;
  online: boolean;
  lastMessage: ChatMessage | null;
  unreadCount: number;
  displayName: string | null;
  statusText: string | null;
  avatarUrl: string | null;
}

export interface ChatMessage {
  id: number;
  sender: string;
  recipient: string | null; // null for group messages
  groupId: number | null;   // null for one-to-one messages
  systemMessage: boolean;   // "Raju added Bob" style notices
  content: string;
  sentAt: string;
  readAt: string | null;
}

export interface GroupSummary {
  id: number;
  name: string;
  avatarUrl: string | null;
  memberCount: number;
  myRole: 'ADMIN' | 'MEMBER';
  lastMessage: ChatMessage | null;
  unreadCount: number;
}

export interface GroupMember {
  username: string;
  displayName: string | null;
  avatarUrl: string | null;
  role: 'ADMIN' | 'MEMBER';
}

export interface GroupDetail {
  id: number;
  name: string;
  avatarUrl: string | null;
  createdBy: string;
  myRole: 'ADMIN' | 'MEMBER';
  members: GroupMember[];
}

export interface PresenceEvent {
  username: string;
  online: boolean;
}

export interface TypingEvent {
  from: string;
  typing: boolean;
}

export interface ReadEvent {
  reader: string;
  readAt: string;
}
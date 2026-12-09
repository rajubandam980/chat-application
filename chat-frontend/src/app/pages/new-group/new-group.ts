import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { Avatar } from '../../shared/avatar';
import { BottomNav } from '../../shared/bottom-nav';
import { ChatService } from '../../core/chat.service';
import { User } from '../../core/model';


@Component({
  selector: 'app-new-group',
  imports: [FormsModule, RouterLink, Avatar, BottomNav],
  templateUrl: './new-group.html',
  styleUrl: './new-group.css',
})
export class NewGroupPage implements OnInit {
  private chat = inject(ChatService);
  private router = inject(Router);

  users = signal<User[]>([]);
  selectedNames = signal<string[]>([]);
  name = '';
  saving = signal(false);
  error = signal('');

  ngOnInit(): void {
    this.chat.getUsers().subscribe((list) => this.users.set(list));
  }

  toggle(username: string): void {
    this.selectedNames.update((list) =>
      list.includes(username) ? list.filter((u) => u !== username) : [...list, username]
    );
  }

  isSelected(username: string): boolean {
    return this.selectedNames().includes(username);
  }

  create(): void {
    this.error.set('');
    this.saving.set(true);
    this.chat.createGroup(this.name.trim(), this.selectedNames()).subscribe({
      next: () => this.router.navigate(['/chat']),
      error: (err: HttpErrorResponse) => {
        this.saving.set(false);
        this.error.set(err.error?.error ?? 'Could not create the group.');
      },
    });
  }
}
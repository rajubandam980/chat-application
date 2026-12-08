import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { Profile, ProfileService } from '../../core/profile.service';
import { Avatar } from '../../shared/avatar';
import { BottomNav } from '../../shared/bottom-nav';

const MAX_BYTES = 5 * 1024 * 1024;

@Component({
  selector: 'app-profile',
  imports: [FormsModule, RouterLink, Avatar, BottomNav],
  templateUrl: './profile.html',
  styleUrl: './profile.css',
})
export class ProfilePage implements OnInit {
  private api = inject(ProfileService);

  profile = signal<Profile | null>(null);
  displayName = '';
  statusText = '';
  saving = signal(false);
  uploading = signal(false);
  message = signal('');
  error = signal('');

  ngOnInit(): void {
    this.api.get().subscribe({
      next: (p) => {
        this.profile.set(p);
        this.displayName = p.displayName ?? '';
        this.statusText = p.statusText ?? '';
      },
      error: (err: HttpErrorResponse) => this.error.set(this.messageFrom(err, 'Could not load your profile.')),
    });
  }

  save(): void {
    this.message.set('');
    this.error.set('');
    this.saving.set(true);
    this.api.update(this.displayName.trim(), this.statusText.trim()).subscribe({
      next: (p) => {
        this.saving.set(false);
        this.profile.set(p);
        this.message.set('Profile saved.');
      },
      error: (err: HttpErrorResponse) => {
        this.saving.set(false);
        this.error.set(this.messageFrom(err, 'Could not save your profile.'));
      },
    });
  }

  onFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = ''; // lets the same file be picked again later
    if (!file) return;

    this.message.set('');
    this.error.set('');

    if (!file.type.startsWith('image/')) {
      this.error.set('Please choose an image file.');
      return;
    }
    if (file.size > MAX_BYTES) {
      this.error.set('Image must be 5 MB or less.');
      return;
    }

    this.uploading.set(true);
    this.api.uploadAvatar(file).subscribe({
      next: (p) => {
        this.uploading.set(false);
        this.profile.set(p);
        this.message.set('Photo updated.');
      },
      error: (err: HttpErrorResponse) => {
        this.uploading.set(false);
        this.error.set(this.messageFrom(err, 'Could not upload the photo.'));
      },
    });
  }

  private messageFrom(err: HttpErrorResponse, fallback: string): string {
    if (err.status === 0) return 'Cannot reach the server. Is the backend running?';
    return err.error?.error ?? fallback;
  }
}
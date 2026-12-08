import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Profile, ProfileService } from '../../core/profile.service';
import { Avatar } from '../../shared/avatar';
import { BottomNav } from '../../shared/bottom-nav';

@Component({
  selector: 'app-status',
  imports: [RouterLink, Avatar, BottomNav],
  templateUrl: './status.html',
  styleUrl: './status.css',
})
export class StatusPage implements OnInit {
  private api = inject(ProfileService);
  profile = signal<Profile | null>(null);

  ngOnInit(): void {
    this.api.get().subscribe((p) => this.profile.set(p));
  }
}
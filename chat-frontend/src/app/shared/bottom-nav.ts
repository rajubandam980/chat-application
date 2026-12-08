import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-bottom-nav',
  imports: [RouterLink],
  template: `
    <nav class="tabs" aria-label="Main">
      <a routerLink="/chat" [class.active]="active() === 'chats'">
        <span class="icon">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-4.6A8 8 0 1 1 21 12z" />
          </svg>
          @if (unread() > 0) {
            <span class="badge">{{ unread() > 99 ? '99+' : unread() }}</span>
          }
        </span>
        <span class="label">Chats</span>
      </a>

      <a routerLink="/calls" [class.active]="active() === 'calls'">
        <span class="icon">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M22 16.9v3a2 2 0 0 1-2.2 2 19.8 19.8 0 0 1-8.6-3.1 19.5 19.5 0 0 1-6-6A19.8 19.8 0 0 1 2.1 4.2 2 2 0 0 1 4.1 2h3a2 2 0 0 1 2 1.7c.1.9.4 1.8.7 2.7a2 2 0 0 1-.5 2.1L8 9.9a16 16 0 0 0 6 6l1.3-1.3a2 2 0 0 1 2.1-.4c.9.3 1.8.6 2.7.7a2 2 0 0 1 1.7 2z" />
          </svg>
        </span>
        <span class="label">Calls</span>
      </a>

      <a routerLink="/profile" [class.active]="active() === 'profile'">
        <span class="icon">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="8" r="4" />
            <path d="M4 21c0-4 3.6-7 8-7s8 3 8 7" />
          </svg>
        </span>
        <span class="label">Profile</span>
      </a>
            <a routerLink="/status" [class.active]="active() === 'status'">
        <span class="icon">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="12" r="9" stroke-dasharray="4 3" />
            <circle cx="12" cy="12" r="4" />
          </svg>
        </span>
        <span class="label">Status</span>
      </a>
    </nav>
  `,
  styles: `
    .tabs {
      display: flex;
      justify-content: space-around;
      background: #fff;
      border-top: 1px solid #e9edef;
      padding: 6px 0 calc(6px + env(safe-area-inset-bottom));
      flex-shrink: 0;
    }
    a {
      flex: 1;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 2px;
      text-decoration: none;
      color: #667781;
      font-size: 12px;
      padding: 4px 0;
    }
    .icon {
      position: relative;
      width: 56px;
      height: 30px;
      display: grid;
      place-items: center;
      border-radius: 999px;
      transition: background 0.2s;
    }
    svg {
      width: 24px;
      height: 24px;
      fill: none;
      stroke: currentColor;
      stroke-width: 2;
      stroke-linecap: round;
      stroke-linejoin: round;
    }
    a.active { color: #111b21; font-weight: 600; }
    a.active .icon { background: #d9fdd3; }
    .badge {
      position: absolute;
      top: -4px;
      right: 2px;
      min-width: 18px;
      height: 18px;
      padding: 0 5px;
      box-sizing: border-box;
      border-radius: 9px;
      background: #25d366;
      color: #fff;
      font-size: 11px;
      font-weight: 600;
      display: grid;
      place-items: center;
    }
  `,
})
export class BottomNav {
  active = input<string>('');
  unread = input<number>(0);
}
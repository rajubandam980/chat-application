import { Component, OnDestroy, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../core/auth.service';

type Step = 'login' | 'register' | 'verify';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class Login implements OnDestroy {
  private auth = inject(AuthService);
  private router = inject(Router);
  private timer?: ReturnType<typeof setInterval>;

  step = signal<Step>('login');
  username = '';
  email = '';
  password = '';
  code = '';
  error = signal('');
  info = signal('');
  loading = signal(false);
  cooldown = signal(0);

  ngOnDestroy(): void {
    clearInterval(this.timer);
  }

  switchTo(step: Step): void {
    this.step.set(step);
    this.error.set('');
    this.info.set('');
  }

  submit(): void {
    this.error.set('');
    this.info.set('');
    this.loading.set(true);
    if (this.step() === 'login') this.doLogin();
    else if (this.step() === 'register') this.doRegister();
    else this.doVerify();
  }

  resend(): void {
    this.error.set('');
    this.auth.resend(this.username).subscribe({
      next: () => {
        this.info.set('A new code was sent to your email.');
        this.startCooldown();
      },
      error: (err: HttpErrorResponse) => this.error.set(this.messageFrom(err, 'Could not send a new code.')),
    });
  }

  private doLogin(): void {
    this.auth.login(this.username, this.password).subscribe({
      next: () => this.router.navigate(['/chat']),
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        if (err.status === 403) {
          // Account exists but isn't verified yet: go straight to the code step
          this.step.set('verify');
          this.info.set('Your email is not verified yet. Enter the code we sent you.');
        } else {
          this.error.set(this.messageFrom(err, 'Wrong username or password.'));
        }
      },
    });
  }

  private doRegister(): void {
    this.auth.register(this.username, this.email, this.password).subscribe({
      next: () => {
        this.loading.set(false);
        this.step.set('verify');
        this.info.set(`We sent a 6-digit code to ${this.email}. Check your spam folder too.`);
        this.startCooldown();
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.error.set(this.messageFrom(err, 'Could not create the account.'));
      },
    });
  }

  private doVerify(): void {
    this.auth.verify(this.username, this.code).subscribe({
      next: () => this.router.navigate(['/chat']),
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.error.set(this.messageFrom(err, 'Could not verify the code.'));
      },
    });
  }

  private startCooldown(): void {
    this.cooldown.set(60);
    clearInterval(this.timer);
    this.timer = setInterval(() => {
      this.cooldown.update((s) => s - 1);
      if (this.cooldown() <= 0) clearInterval(this.timer);
    }, 1000);
  }

  private messageFrom(err: HttpErrorResponse, fallback: string): string {
    if (err.status === 0) return 'Cannot reach the server. Is the backend running?';
    return err.error?.error ?? fallback;
  }
}
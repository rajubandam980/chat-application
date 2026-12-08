import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { API_URL } from './config';
import { AuthResponse } from './model';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);

  /** Creates the account and emails a code. Does NOT log in yet. */
  register(username: string, email: string, password: string): Observable<{ status: string }> {
    return this.http.post<{ status: string }>(`${API_URL}/auth/register`, { username, email, password });
  }

  /** Checks the 6-digit code, then logs in */
  verify(username: string, code: string): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${API_URL}/auth/verify`, { username, code })
      .pipe(tap((res) => this.saveSession(res)));
  }

  /** Sends a new code (at most once a minute) */
  resend(username: string): Observable<{ status: string }> {
    return this.http.post<{ status: string }>(`${API_URL}/auth/resend`, { username });
  }

  login(username: string, password: string): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${API_URL}/auth/login`, { username, password })
      .pipe(tap((res) => this.saveSession(res)));
  }

  logout(): void {
    localStorage.removeItem('token');
    localStorage.removeItem('username');
  }

  get token(): string | null {
    return localStorage.getItem('token');
  }

  get username(): string | null {
    return localStorage.getItem('username');
  }

  isLoggedIn(): boolean {
    return !!this.token;
  }

  private saveSession(res: AuthResponse): void {
    localStorage.setItem('token', res.token);
    localStorage.setItem('username', res.username);
  }
}
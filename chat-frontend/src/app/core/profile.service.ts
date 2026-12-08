import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_URL } from './config';

export interface Profile {
  username: string;
  displayName: string | null;
  statusText: string | null;
  avatarUrl: string | null;
}

@Injectable({ providedIn: 'root' })
export class ProfileService {
  private http = inject(HttpClient);

  get(): Observable<Profile> {
    return this.http.get<Profile>(`${API_URL}/profile`);
  }

  update(displayName: string, statusText: string): Observable<Profile> {
    return this.http.put<Profile>(`${API_URL}/profile`, { displayName, statusText });
  }

  uploadAvatar(file: File): Observable<Profile> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<Profile>(`${API_URL}/profile/avatar`, form);
  }
}
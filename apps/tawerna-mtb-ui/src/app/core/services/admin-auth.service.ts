import { HttpClient, HttpHeaders } from '@angular/common/http';
import { computed, inject, Injectable, signal } from '@angular/core';
import { map, Observable, tap } from 'rxjs';

interface AdminCheckResponse {
  authenticated: boolean;
}

@Injectable({
  providedIn: 'root',
})
export class AdminAuthService {
  private readonly http = inject(HttpClient);
  private readonly adminCheckUrl = 'http://localhost:8080/api/v1/auth/admin-check';
  private readonly authorization = signal<string | null>(null);

  public readonly isAuthenticated = computed(() => this.authorization() !== null);
  public readonly username = signal<string | null>(null);

  public login(username: string, password: string): Observable<void> {
    const authorization = `Basic ${encodeBase64(`${username}:${password}`)}`;
    const headers = new HttpHeaders({ Authorization: authorization });

    return this.http
      .get<AdminCheckResponse>(this.adminCheckUrl, { headers, withCredentials: true })
      .pipe(
        tap(() => {
          this.authorization.set(authorization);
          this.username.set(username);
        }),
        map(() => undefined),
      );
  }

  public getAuthorizationHeader(): string | null {
    return this.authorization();
  }

  public logout(): void {
    this.authorization.set(null);
    this.username.set(null);
  }
}

function encodeBase64(value: string): string {
  const bytes = new TextEncoder().encode(value);
  let binary = '';
  for (const byte of bytes) {
    binary += String.fromCharCode(byte);
  }
  return btoa(binary);
}

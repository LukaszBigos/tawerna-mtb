import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';

interface CsrfTokenResponse {
  token: string;
}

@Injectable({
  providedIn: 'root',
})
export class CsrfTokenService {
  private readonly http = inject(HttpClient);
  private readonly csrfUrl = 'http://localhost:8080/api/v1/csrf';

  public getToken(): Observable<string> {
    return this.http
      .get<CsrfTokenResponse>(this.csrfUrl, { withCredentials: true })
      .pipe(map(({ token }) => token));
  }
}

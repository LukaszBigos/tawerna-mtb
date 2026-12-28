import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AdminAuthService } from './admin-auth.service';

describe('AdminAuthService', () => {
  let service: AdminAuthService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(AdminAuthService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTestingController.verify());

  it('stores credentials in memory only after the API verifies them', () => {
    let loginCompleted = false;
    service.login('admin', 'test-password').subscribe(() => (loginCompleted = true));

    const request = httpTestingController.expectOne(
      'http://localhost:8080/api/v1/auth/admin-check',
    );
    expect(request.request.method).toBe('GET');
    expect(request.request.withCredentials).toBe(true);
    expect(request.request.headers.get('Authorization')).toBe(
      `Basic ${btoa('admin:test-password')}`,
    );
    expect(service.isAuthenticated()).toBe(false);
    request.flush({ authenticated: true });

    expect(loginCompleted).toBe(true);
    expect(service.isAuthenticated()).toBe(true);
    expect(service.username()).toBe('admin');
    expect(service.getAuthorizationHeader()).toBe(`Basic ${btoa('admin:test-password')}`);
  });

  it('does not store credentials when the API rejects them', () => {
    let loginFailed = false;
    service.login('admin', 'wrong-password').subscribe({
      error: () => (loginFailed = true),
    });

    httpTestingController
      .expectOne('http://localhost:8080/api/v1/auth/admin-check')
      .flush('Unauthorized', { status: 401, statusText: 'Unauthorized' });

    expect(loginFailed).toBe(true);
    expect(service.isAuthenticated()).toBe(false);
    expect(service.username()).toBeNull();
    expect(service.getAuthorizationHeader()).toBeNull();
  });

  it('clears credentials on logout', () => {
    service.login('admin', 'test-password').subscribe();
    httpTestingController
      .expectOne('http://localhost:8080/api/v1/auth/admin-check')
      .flush({ authenticated: true });

    service.logout();

    expect(service.isAuthenticated()).toBe(false);
    expect(service.username()).toBeNull();
    expect(service.getAuthorizationHeader()).toBeNull();
  });
});

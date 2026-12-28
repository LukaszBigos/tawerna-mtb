import { Pipe, PipeTransform } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { TranslatePipe } from '@ngx-translate/core';
import { of, throwError } from 'rxjs';
import { AdminAuthService } from '../../core/services/admin-auth.service';
import { AdminLoginDialogComponent } from './admin-login-dialog.component';

@Pipe({ name: 'translate', standalone: true })
class TranslatePipeStub implements PipeTransform {
  transform(value: string): string {
    return value;
  }
}

describe('AdminLoginDialogComponent', () => {
  let fixture: ComponentFixture<AdminLoginDialogComponent>;
  let component: AdminLoginDialogComponent;
  let adminAuthService: { login: ReturnType<typeof vi.fn> };

  beforeEach(async () => {
    adminAuthService = { login: vi.fn() };

    await TestBed.configureTestingModule({
      imports: [AdminLoginDialogComponent],
      providers: [{ provide: AdminAuthService, useValue: adminAuthService }],
    })
      .overrideComponent(AdminLoginDialogComponent, {
        remove: { imports: [TranslatePipe] },
        add: { imports: [TranslatePipeStub] },
      })
      .compileComponents();

    fixture = TestBed.createComponent(AdminLoginDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('shows an error and stays open when the API rejects the credentials', async () => {
    adminAuthService.login.mockReturnValue(throwError(() => ({ status: 401 })));
    enterCredentials('admin', 'wrong-password');
    submitForm();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(adminAuthService.login).toHaveBeenCalledWith('admin', 'wrong-password');
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain(
      'auth.invalidCredentials',
    );
    expect(fixture.nativeElement.querySelector('[role="dialog"]')).not.toBeNull();
  });

  it('emits success and clears the password after the API accepts credentials', async () => {
    adminAuthService.login.mockReturnValue(of(undefined));
    const loginSucceeded = vi.fn();
    component.loginSucceeded.subscribe(loginSucceeded);
    enterCredentials('admin', 'correct-password');
    submitForm();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(adminAuthService.login).toHaveBeenCalledWith('admin', 'correct-password');
    expect(loginSucceeded).toHaveBeenCalledOnce();
    expect(input('password').value).toBe('');
    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeNull();
  });

  it('shows a connection error for failures other than invalid credentials', async () => {
    adminAuthService.login.mockReturnValue(throwError(() => ({ status: 503 })));
    enterCredentials('admin', 'password');
    submitForm();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain(
      'auth.loginFailed',
    );
  });

  function input(name: string): HTMLInputElement {
    return fixture.nativeElement.querySelector(`[name="${name}"]`) as HTMLInputElement;
  }

  function enterCredentials(username: string, password: string): void {
    const usernameInput = input('username');
    usernameInput.value = username;
    usernameInput.dispatchEvent(new Event('input'));

    const passwordInput = input('password');
    passwordInput.value = password;
    passwordInput.dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  function submitForm(): void {
    const form = fixture.nativeElement.querySelector('form') as HTMLFormElement;
    form.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }
});

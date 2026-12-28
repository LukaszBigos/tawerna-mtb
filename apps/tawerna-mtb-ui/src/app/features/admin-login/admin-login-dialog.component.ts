import { Component, inject, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { AdminAuthService } from '../../core/services/admin-auth.service';

@Component({
  selector: 'app-admin-login-dialog',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  template: `
    <div
      class="fixed inset-0 z-1100 grid place-items-center bg-black/70 p-4 backdrop-blur-sm"
      (click)="onBackdropClick($event)"
    >
      <section
        role="dialog"
        aria-modal="true"
        aria-labelledby="admin-login-title"
        class="w-full max-w-md rounded-xl border border-emerald-900/70 bg-[#10251b] p-6 text-zinc-100 shadow-2xl shadow-black/50"
        (click)="$event.stopPropagation()"
      >
        <div class="mb-5 flex items-start justify-between gap-4">
          <div>
            <p class="text-xs font-semibold uppercase tracking-[0.16em] text-emerald-400">
              {{ 'brand.name' | translate }}
            </p>
            <h2 id="admin-login-title" class="mt-1 font-serif text-2xl font-medium">
              {{ 'auth.title' | translate }}
            </h2>
          </div>
          <button
            type="button"
            class="grid h-9 w-9 place-items-center rounded-md text-xl text-zinc-400 hover:bg-white/10 hover:text-white"
            [attr.aria-label]="'auth.close' | translate"
            (click)="closeRequested.emit()"
          >
            ×
          </button>
        </div>

        <p class="mb-5 text-sm text-zinc-400">{{ 'auth.description' | translate }}</p>
        <form class="space-y-4" (ngSubmit)="submit()">
          <label class="block text-sm">
            <span class="mb-1.5 block text-zinc-300">{{ 'auth.username' | translate }}</span>
            <input
              [(ngModel)]="username"
              name="username"
              required
              autocomplete="username"
              class="w-full rounded-md border border-zinc-700 bg-zinc-950/70 px-3 py-2.5 outline-none focus:border-emerald-500"
            />
          </label>
          <label class="block text-sm">
            <span class="mb-1.5 block text-zinc-300">{{ 'auth.password' | translate }}</span>
            <input
              [(ngModel)]="password"
              name="password"
              type="password"
              required
              autocomplete="current-password"
              class="w-full rounded-md border border-zinc-700 bg-zinc-950/70 px-3 py-2.5 outline-none focus:border-emerald-500"
            />
          </label>

          @if (error()) {
            <p role="alert" class="text-sm text-red-300">{{ error() | translate }}</p>
          }

          <div class="flex justify-end gap-3 pt-1">
            <button
              type="button"
              class="rounded-md px-4 py-2 text-sm text-zinc-300 hover:bg-white/10"
              (click)="closeRequested.emit()"
            >
              {{ 'auth.cancel' | translate }}
            </button>
            <button
              type="submit"
              [disabled]="isSubmitting()"
              class="rounded-md bg-emerald-700 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-600 disabled:cursor-wait disabled:opacity-60"
            >
              {{ (isSubmitting() ? 'auth.checking' : 'auth.login') | translate }}
            </button>
          </div>
        </form>
      </section>
    </div>
  `,
})
export class AdminLoginDialogComponent {
  private readonly adminAuthService = inject(AdminAuthService);
  public readonly closeRequested = output<void>();
  public readonly loginSucceeded = output<void>();

  protected username = '';
  protected password = '';
  protected readonly error = signal<string | null>(null);
  protected readonly isSubmitting = signal(false);

  protected submit(): void {
    if (this.isSubmitting()) return;

    this.error.set(null);
    this.isSubmitting.set(true);
    this.adminAuthService.login(this.username.trim(), this.password).subscribe({
      next: () => {
        this.password = '';
        this.loginSucceeded.emit();
      },
      error: (error: unknown) => {
        this.isSubmitting.set(false);
        this.error.set(isUnauthorized(error) ? 'auth.invalidCredentials' : 'auth.loginFailed');
      },
      complete: () => this.isSubmitting.set(false),
    });
  }

  protected onBackdropClick(event: MouseEvent): void {
    if (event.target === event.currentTarget) this.closeRequested.emit();
  }
}

function isUnauthorized(error: unknown): boolean {
  return typeof error === 'object' && error !== null && 'status' in error && error.status === 401;
}

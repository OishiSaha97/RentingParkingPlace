import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatProgressSpinnerModule,
    MatSnackBarModule
  ],
  template: `
    <div class="ps-auth-container">
      <mat-card class="ps-auth-card">
        <mat-card-header>
          <mat-card-title>Sign in to ParkingSlot</mat-card-title>
          <mat-card-subtitle>Find, book, or manage parking spaces</mat-card-subtitle>
        </mat-card-header>

        <mat-card-content>
          <form [formGroup]="form" (ngSubmit)="onSubmit()" class="ps-form">
            <mat-form-field appearance="outline">
              <mat-label>Email</mat-label>
              <input matInput type="email" formControlName="email" autocomplete="email">
              @if (form.controls.email.hasError('required') && form.controls.email.touched) {
                <mat-error>Email is required</mat-error>
              }
              @if (form.controls.email.hasError('email') && form.controls.email.touched) {
                <mat-error>Enter a valid email address</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Password</mat-label>
              <input matInput type="password" formControlName="password" autocomplete="current-password">
              @if (form.controls.password.hasError('required') && form.controls.password.touched) {
                <mat-error>Password is required</mat-error>
              }
            </mat-form-field>

            <button mat-raised-button color="primary" type="submit" [disabled]="loading()" class="ps-submit-btn">
              @if (loading()) {
                <mat-spinner diameter="20"></mat-spinner>
              } @else {
                Login
              }
            </button>
          </form>
        </mat-card-content>

        <mat-card-actions class="ps-auth-footer">
          <span>Don't have an account? <a routerLink="/register">Register</a></span>
        </mat-card-actions>

        <div class="ps-demo-box">
          <div class="ps-demo-title">Demo Accounts (1-click fill)</div>
          <div class="ps-demo-btns">
            <button mat-stroked-button type="button" (click)="fillDemo('driver1@parking.test', 'Driver@123')">Driver</button>
            <button mat-stroked-button type="button" (click)="fillDemo('owner1@parking.test', 'Owner@123')">Owner</button>
            <button mat-stroked-button type="button" (click)="fillDemo('admin@parking.test', 'Admin@123')">Admin</button>
          </div>
          <small class="ps-demo-hint">New owner lots start as PENDING and appear on the map after Admin approval.</small>
        </div>
      </mat-card>
    </div>
  `,
  styles: [`
    .ps-auth-container {
      display: flex;
      justify-content: center;
      align-items: center;
      min-height: calc(100vh - 80px);
      padding: 16px;
    }
    .ps-auth-card {
      max-width: 420px;
      width: 100%;
      padding: 24px;
    }
    .ps-form {
      display: flex;
      flex-direction: column;
      gap: 12px;
      margin-top: 16px;
    }
    .ps-submit-btn {
      height: 44px;
      font-weight: 600;
    }
    .ps-auth-footer {
      justify-content: center;
      padding-top: 8px;
      font-size: 14px;
      a { color: var(--ps-primary); text-decoration: none; font-weight: 500; }
    }
    .ps-demo-box {
      margin-top: 16px;
      padding: 12px;
      border-radius: 8px;
      background: #f8fafc;
      border: 1px solid var(--ps-border);
      text-align: center;
    }
    .ps-demo-title { font-size: 12px; font-weight: 600; color: var(--ps-muted); margin-bottom: 8px; }
    .ps-demo-btns { display: flex; justify-content: center; gap: 8px; flex-wrap: wrap; margin-bottom: 8px; }
    .ps-demo-hint { display: block; font-size: 11px; color: var(--ps-muted); }
  `]
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly snackBar = inject(MatSnackBar);

  readonly loading = signal(false);

  readonly form = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]]
  });

  fillDemo(email: string, password: string): void {
    this.form.setValue({ email, password });
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.auth.login(this.form.getRawValue()).subscribe({
      next: (res) => {
        this.loading.set(false);
        const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
        const target = returnUrl || this.auth.getDefaultRouteForRole(res.user.role);
        this.router.navigateByUrl(target);
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        const msg = err.status === 401
          ? 'Invalid email or password, or account is disabled.'
          : 'Unable to sign in right now. Please try again.';
        this.snackBar.open(msg, 'Close', { duration: 4000, panelClass: ['ps-snackbar-error'] });
      }
    });
  }
}

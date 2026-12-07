import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../core/services/auth.service';
import { ApiError } from '../../core/models/auth.models';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatIconModule,
    MatProgressSpinnerModule,
    MatSnackBarModule
  ],
  template: `
    <div class="ps-auth-shell">
      <aside class="ps-auth-brand">
        <a routerLink="/" class="ps-auth-logo">
          <span class="ps-logo">P</span>
          <span>ParkingSlot</span>
        </a>
        <h1>Join ParkingSlot</h1>
        <p>Create a free account and start parking, or start earning from your spaces.</p>
        <ul class="ps-auth-points">
          <li><mat-icon>check_circle</mat-icon> Drivers book spots in a few taps</li>
          <li><mat-icon>check_circle</mat-icon> Owners manage lots, slots &amp; check-ins</li>
          <li><mat-icon>check_circle</mat-icon> Secure accounts with role-based access</li>
        </ul>
      </aside>

      <div class="ps-auth-main">
        <mat-card class="ps-auth-card">
          <mat-card-header>
            <mat-card-title>Create your account</mat-card-title>
            <mat-card-subtitle>Join as a Driver or Parking Lot Owner</mat-card-subtitle>
          </mat-card-header>

          <mat-card-content>
            <form [formGroup]="form" (ngSubmit)="onSubmit()" class="ps-form">
              <mat-form-field appearance="outline">
                <mat-label>Full name</mat-label>
                <input matInput formControlName="fullName" autocomplete="name">
                @if (form.controls.fullName.hasError('required') && form.controls.fullName.touched) {
                  <mat-error>Full name is required</mat-error>
                }
              </mat-form-field>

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
                <mat-label>Phone (optional)</mat-label>
                <input matInput formControlName="phone" autocomplete="tel">
              </mat-form-field>

              <mat-form-field appearance="outline">
                <mat-label>Password</mat-label>
                <input matInput type="password" formControlName="password" autocomplete="new-password">
                <mat-hint>Min 8 chars, 1 uppercase, 1 lowercase, 1 digit</mat-hint>
                @if (form.controls.password.hasError('required') && form.controls.password.touched) {
                  <mat-error>Password is required</mat-error>
                }
                @if (form.controls.password.hasError('pattern') && form.controls.password.touched) {
                  <mat-error>Must be 8+ chars with upper, lower, and digit</mat-error>
                }
              </mat-form-field>

              <mat-form-field appearance="outline">
                <mat-label>Account type</mat-label>
                <mat-select formControlName="role">
                  <mat-option value="DRIVER">Driver (find & book parking)</mat-option>
                  <mat-option value="OWNER">Owner (manage parking lots)</mat-option>
                </mat-select>
              </mat-form-field>

              <button mat-raised-button color="primary" type="submit" [disabled]="loading()" class="ps-submit-btn">
                @if (loading()) {
                  <mat-spinner diameter="20"></mat-spinner>
                } @else {
                  Create Account
                }
              </button>
            </form>
          </mat-card-content>

          <mat-card-actions class="ps-auth-footer">
            <span>Already have an account? <a routerLink="/login">Login</a></span>
          </mat-card-actions>
        </mat-card>
      </div>
    </div>
  `,
  styles: []
})
export class RegisterComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  readonly loading = signal(false);

  readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email]],
    phone: [''],
    password: ['', [Validators.required, Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/)]],
    role: ['DRIVER' as 'DRIVER' | 'OWNER', [Validators.required]]
  });

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    const val = this.form.getRawValue();
    this.auth.register({
      fullName: val.fullName,
      email: val.email,
      phone: val.phone || undefined,
      password: val.password,
      role: val.role
    }).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.snackBar.open('Account created successfully!', 'Close', {
          duration: 3000,
          panelClass: ['ps-snackbar-success']
        });
        this.router.navigateByUrl(this.auth.getDefaultRouteForRole(res.user.role));
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        const apiErr = err.error as ApiError | undefined;
        let msg = 'Registration failed. Please check your details.';
        if (err.status === 409) {
          msg = 'An account with this email already exists.';
        } else if (apiErr?.fieldErrors?.length) {
          msg = apiErr.fieldErrors.map((f) => `${f.field}: ${f.message}`).join(', ');
        }
        this.snackBar.open(msg, 'Close', { duration: 5000, panelClass: ['ps-snackbar-error'] });
      }
    });
  }
}

import { Component, inject, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../core/services/auth.service';
import { SecurityQuestionPrompt } from '../../core/models/auth.models';

@Component({
  selector: 'app-forgot-password',
  standalone: true,
  imports: [
    FormsModule,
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
          <mat-card-title>Reset Password</mat-card-title>
          <mat-card-subtitle>
            @if (step() === 1) { Step 1: Enter your account email }
            @if (step() === 2) { Step 2: Answer your security questions }
            @if (step() === 3) { Step 3: Choose a new password (token valid 15 min) }
          </mat-card-subtitle>
        </mat-card-header>

        <mat-card-content class="ps-content">
          @if (errorMsg()) {
            <div class="ps-error-banner">{{ errorMsg() }}</div>
          }

          @if (step() === 1) {
            <form [formGroup]="emailForm" (ngSubmit)="fetchQuestions()" class="ps-form">
              <mat-form-field appearance="outline">
                <mat-label>Email</mat-label>
                <input matInput type="email" formControlName="email" autocomplete="email">
                @if (emailForm.controls.email.invalid && emailForm.controls.email.touched) {
                  <mat-error>Enter a valid email address</mat-error>
                }
              </mat-form-field>

              <button mat-raised-button color="primary" type="submit" [disabled]="loading()" class="ps-btn">
                @if (loading()) { <mat-spinner diameter="20"></mat-spinner> } @else { Continue }
              </button>
            </form>
          }

          @if (step() === 2) {
            <form (ngSubmit)="verifyAnswers()" class="ps-form">
              @for (q of questions(); track q.id) {
                <mat-form-field appearance="outline">
                  <mat-label>{{ q.questionText }}</mat-label>
                  <input matInput [(ngModel)]="answersById[q.id]" [name]="'q_' + q.id" required>
                </mat-form-field>
              }

              <button mat-raised-button color="primary" type="submit" [disabled]="loading()" class="ps-btn">
                @if (loading()) { <mat-spinner diameter="20"></mat-spinner> } @else { Verify Answers }
              </button>
            </form>
          }

          @if (step() === 3) {
            <form [formGroup]="passwordForm" (ngSubmit)="submitNewPassword()" class="ps-form">
              <mat-form-field appearance="outline">
                <mat-label>New Password</mat-label>
                <input matInput type="password" formControlName="newPassword" autocomplete="new-password">
                <mat-hint>Min 8 chars, 1 uppercase, 1 lowercase, 1 digit</mat-hint>
                @if (passwordForm.controls.newPassword.invalid && passwordForm.controls.newPassword.touched) {
                  <mat-error>Must be 8+ chars with upper, lower, and digit</mat-error>
                }
              </mat-form-field>

              <button mat-raised-button color="primary" type="submit" [disabled]="loading()" class="ps-btn">
                @if (loading()) { <mat-spinner diameter="20"></mat-spinner> } @else { Reset Password }
              </button>
            </form>
          }
        </mat-card-content>

        <mat-card-actions class="ps-auth-footer">
          <a routerLink="/login">Back to Login</a>
        </mat-card-actions>
      </mat-card>
    </div>
  `,
  styles: [`
    .ps-auth-container {
      display: flex; justify-content: center; align-items: center;
      min-height: calc(100vh - 80px); padding: 16px;
    }
    .ps-auth-card { max-width: 480px; width: 100%; padding: 24px; }
    .ps-content { margin-top: 16px; }
    .ps-form { display: flex; flex-direction: column; gap: 12px; }
    .ps-btn { height: 44px; font-weight: 600; }
    .ps-error-banner {
      padding: 10px 12px; border-radius: 8px; margin-bottom: 12px;
      background: #fef2f2; border: 1px solid #fecaca; color: #991b1b; font-size: 13px;
    }
    .ps-auth-footer {
      justify-content: center; padding-top: 8px; font-size: 14px;
      a { color: var(--ps-primary); text-decoration: none; font-weight: 500; }
    }
  `]
})
export class ForgotPasswordComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  readonly step = signal<1 | 2 | 3>(1);
  readonly loading = signal(false);
  readonly errorMsg = signal<string | null>(null);
  readonly questions = signal<SecurityQuestionPrompt[]>([]);
  readonly resetToken = signal<string>('');
  answersById: Record<number, string> = {};

  readonly emailForm = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]]
  });

  readonly passwordForm = this.fb.nonNullable.group({
    newPassword: ['', [Validators.required, Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/)]]
  });

  fetchQuestions(): void {
    if (this.emailForm.invalid) {
      this.emailForm.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    this.errorMsg.set(null);
    this.auth.getResetQuestions(this.emailForm.controls.email.value.trim()).subscribe({
      next: (prompts) => {
        this.loading.set(false);
        this.questions.set(prompts);
        this.answersById = {};
        this.step.set(2);
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.errorMsg.set(err.error?.message || 'Could not load security questions.');
      }
    });
  }

  verifyAnswers(): void {
    const items = this.questions().map((q) => ({
      questionId: q.id,
      answer: (this.answersById[q.id] || '').trim()
    }));
    if (items.some((i) => !i.answer)) {
      this.errorMsg.set('Please answer all security questions.');
      return;
    }
    this.loading.set(true);
    this.errorMsg.set(null);
    this.auth.verifySecurityAnswers(this.emailForm.controls.email.value.trim(), items).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.resetToken.set(res.resetToken);
        this.step.set(3);
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.errorMsg.set(err.error?.message || 'Incorrect security answers.');
      }
    });
  }

  submitNewPassword(): void {
    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }
    this.loading.set(true);
    this.errorMsg.set(null);
    this.auth.resetPassword(this.resetToken(), this.passwordForm.controls.newPassword.value).subscribe({
      next: () => {
        this.loading.set(false);
        this.snackBar.open('Password updated! Please log in.', 'Close', {
          duration: 3500,
          panelClass: ['ps-snackbar-success']
        });
        this.router.navigate(['/login']);
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.errorMsg.set(err.error?.message || 'Could not reset password.');
      }
    });
  }
}

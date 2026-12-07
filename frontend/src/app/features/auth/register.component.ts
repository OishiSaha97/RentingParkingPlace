import { Component, OnInit, inject, signal } from '@angular/core';
import { FormArray, FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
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
import { ApiError, SecurityQuestionInput } from '../../core/models/auth.models';

const CUSTOM_OPTION = '__CUSTOM__';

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

              <div class="ps-sec-section">
                <div class="ps-sec-header">
                  <div>
                    <strong>Security Questions (3 to 5)</strong>
                    <p class="ps-sec-hint">Used to recover your password if you forget it.</p>
                  </div>
                  @if (questionsArray.length < 5) {
                    <button mat-stroked-button type="button" (click)="addQuestion()">
                      <mat-icon>add</mat-icon>
                      Add
                    </button>
                  }
                </div>

                <div formArrayName="securityQuestions" class="ps-sec-list">
                  @for (group of questionsArray.controls; track $index; let idx = $index) {
                    <div [formGroupName]="idx" class="ps-sec-item">
                      <div class="ps-sec-item-top">
                        <span>Question {{ idx + 1 }}</span>
                        @if (questionsArray.length > 3) {
                          <button mat-icon-button color="warn" type="button" (click)="removeQuestion(idx)" aria-label="Remove question">
                            <mat-icon>delete</mat-icon>
                          </button>
                        }
                      </div>

                      <mat-form-field appearance="outline" subscriptSizing="dynamic">
                        <mat-label>Select a question</mat-label>
                        <mat-select formControlName="selectedQuestion">
                          @for (pq of presetQuestions(); track pq) {
                            <mat-option [value]="pq">{{ pq }}</mat-option>
                          }
                          <mat-option [value]="customOption">Custom question...</mat-option>
                        </mat-select>
                      </mat-form-field>

                      @if (group.get('selectedQuestion')?.value === customOption) {
                        <mat-form-field appearance="outline" subscriptSizing="dynamic">
                          <mat-label>Your custom question</mat-label>
                          <input matInput formControlName="customQuestion" maxlength="255">
                        </mat-form-field>
                      }

                      <mat-form-field appearance="outline" subscriptSizing="dynamic">
                        <mat-label>Answer</mat-label>
                        <input matInput formControlName="answer" maxlength="200">
                      </mat-form-field>
                    </div>
                  }
                </div>
              </div>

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
  styles: [`
    .ps-sec-section {
      border: 1px solid var(--ps-border);
      border-radius: 10px;
      padding: 14px;
      background: #f8fafc;
    }
    .ps-sec-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
      margin-bottom: 10px;
    }
    .ps-sec-hint { margin: 2px 0 0; font-size: 12px; color: var(--ps-muted); }
    .ps-sec-list { display: flex; flex-direction: column; gap: 12px; }
    .ps-sec-item {
      display: flex;
      flex-direction: column;
      gap: 8px;
      padding: 10px;
      background: #ffffff;
      border-radius: 8px;
      border: 1px solid var(--ps-border);
    }
    .ps-sec-item-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 12px;
      font-weight: 600;
      color: var(--ps-muted);
    }
  `]
})
export class RegisterComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  readonly customOption = CUSTOM_OPTION;
  readonly loading = signal(false);
  readonly presetQuestions = signal<string[]>([]);

  readonly form = this.fb.nonNullable.group({
    fullName: ['', [Validators.required, Validators.maxLength(120)]],
    email: ['', [Validators.required, Validators.email]],
    phone: [''],
    password: ['', [Validators.required, Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,}$/)]],
    role: ['DRIVER' as 'DRIVER' | 'OWNER', [Validators.required]],
    securityQuestions: this.fb.array([
      this.createQuestionGroup(),
      this.createQuestionGroup(),
      this.createQuestionGroup()
    ])
  });

  get questionsArray(): FormArray {
    return this.form.controls.securityQuestions;
  }

  ngOnInit(): void {
    this.auth.getPresetSecurityQuestions().subscribe({
      next: (list) => {
        this.presetQuestions.set(list);
        this.questionsArray.controls.forEach((ctrl, idx) => {
          if (list[idx]) {
            ctrl.patchValue({ selectedQuestion: list[idx] });
          }
        });
      }
    });
  }

  private createQuestionGroup() {
    return this.fb.nonNullable.group({
      selectedQuestion: ['', Validators.required],
      customQuestion: [''],
      answer: ['', [Validators.required, Validators.maxLength(200)]]
    });
  }

  addQuestion(): void {
    if (this.questionsArray.length >= 5) return;
    const g = this.createQuestionGroup();
    const list = this.presetQuestions();
    const nextIdx = this.questionsArray.length;
    if (list[nextIdx]) {
      g.patchValue({ selectedQuestion: list[nextIdx] });
    }
    this.questionsArray.push(g);
  }

  removeQuestion(index: number): void {
    if (this.questionsArray.length <= 3) return;
    this.questionsArray.removeAt(index);
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const securityQuestions: SecurityQuestionInput[] = [];
    const seen = new Set<string>();
    for (const ctrl of this.questionsArray.controls) {
      const sel = ctrl.get('selectedQuestion')?.value as string;
      const custom = (ctrl.get('customQuestion')?.value as string) || '';
      const answer = (ctrl.get('answer')?.value as string) || '';
      const questionText = (sel === CUSTOM_OPTION ? custom : sel).trim();

      if (!questionText) {
        this.snackBar.open('Please enter text for every custom security question.', 'Close', {
          duration: 4000,
          panelClass: ['ps-snackbar-error']
        });
        return;
      }
      const key = questionText.toLowerCase();
      if (seen.has(key)) {
        this.snackBar.open('Please choose 3 to 5 different security questions.', 'Close', {
          duration: 4000,
          panelClass: ['ps-snackbar-error']
        });
        return;
      }
      seen.add(key);
      securityQuestions.push({ questionText, answer: answer.trim() });
    }

    this.loading.set(true);
    const val = this.form.getRawValue();
    this.auth.register({
      fullName: val.fullName,
      email: val.email,
      phone: val.phone || undefined,
      password: val.password,
      role: val.role,
      securityQuestions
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
        let msg = apiErr?.message || 'Registration failed. Please check your details.';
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

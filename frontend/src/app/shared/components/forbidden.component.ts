import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-forbidden',
  standalone: true,
  imports: [RouterLink, MatButtonModule, MatCardModule, MatIconModule],
  template: `
    <div class="ps-error-wrapper">
      <mat-card class="ps-error-card">
        <mat-icon class="ps-error-icon warn">block</mat-icon>
        <h1>403 - Access Denied</h1>
        <p>You do not have permission to view this page.</p>
        <a mat-raised-button color="primary" routerLink="/">Go to Home</a>
      </mat-card>
    </div>
  `,
  styles: [`
    .ps-error-wrapper {
      display: flex;
      justify-content: center;
      align-items: center;
      min-height: 70vh;
      padding: 16px;
    }
    .ps-error-card {
      text-align: center;
      padding: 40px 32px;
      max-width: 420px;
      width: 100%;
    }
    .ps-error-icon {
      font-size: 56px;
      width: 56px;
      height: 56px;
      color: var(--ps-danger);
    }
    h1 { margin: 16px 0 8px; font-size: 24px; }
    p { color: var(--ps-muted); margin-bottom: 24px; }
  `]
})
export class ForbiddenComponent {}

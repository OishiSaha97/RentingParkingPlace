import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatIconModule } from '@angular/material/icon';

@Component({
  selector: 'app-not-found',
  standalone: true,
  imports: [RouterLink, MatButtonModule, MatCardModule, MatIconModule],
  template: `
    <div class="ps-error-wrapper">
      <mat-card class="ps-error-card">
        <mat-icon class="ps-error-icon">search_off</mat-icon>
        <h1>404 - Page Not Found</h1>
        <p>The page you are looking for does not exist.</p>
        <a mat-raised-button color="primary" routerLink="/">Back to Map</a>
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
      color: var(--ps-primary);
    }
    h1 { margin: 16px 0 8px; font-size: 24px; }
    p { color: var(--ps-muted); margin-bottom: 24px; }
  `]
})
export class NotFoundComponent {}

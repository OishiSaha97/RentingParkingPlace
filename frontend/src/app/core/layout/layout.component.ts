import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatDividerModule } from '@angular/material/divider';
import { MatTooltipModule } from '@angular/material/tooltip';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { AuthService } from '../services/auth.service';
import { LoadingService } from '../services/loading.service';
import { ThemeService } from '../services/theme.service';

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatDividerModule,
    MatTooltipModule,
    MatProgressBarModule
  ],
  template: `
    @if (loading.isLoading()) {
      <mat-progress-bar mode="indeterminate" class="ps-global-loader"></mat-progress-bar>
    }
    <mat-toolbar class="ps-toolbar">
      <div class="ps-toolbar-inner">
        <a routerLink="/" class="ps-brand" aria-label="ParkingSlot Home">
          <span class="ps-logo">P</span>
          <span class="ps-brand-name">ParkingSlot</span>
        </a>

        <nav class="ps-nav desktop-only" aria-label="Main navigation">
          <a mat-button routerLink="/" routerLinkActive="active-link" [routerLinkActiveOptions]="{ exact: true }">
            Find Parking
          </a>

          @if (auth.hasRole('DRIVER')) {
            <a mat-button routerLink="/bookings" routerLinkActive="active-link">My Bookings</a>
          }

          @if (auth.hasRole('OWNER')) {
            <a mat-button routerLink="/owner" routerLinkActive="active-link" [routerLinkActiveOptions]="{ exact: true }">
              Dashboard
            </a>
            <a mat-button routerLink="/owner/lots" routerLinkActive="active-link">My Lots</a>
            <a mat-button routerLink="/owner/bookings" routerLinkActive="active-link">Bookings</a>
            <a mat-button routerLink="/owner/check-in" routerLinkActive="active-link">Check-in</a>
          }

          @if (auth.hasRole('ADMIN')) {
            <a mat-button routerLink="/admin/lots" routerLinkActive="active-link">Approval Queue</a>
            <a mat-button routerLink="/admin/users" routerLinkActive="active-link">Users</a>
          }
        </nav>

        <div class="ps-actions">
          <button
            mat-icon-button
            (click)="theme.toggle()"
            [attr.aria-label]="theme.theme() === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'"
            [matTooltip]="theme.theme() === 'dark' ? 'Light mode' : 'Dark mode'"
          >
            <mat-icon>{{ theme.theme() === 'dark' ? 'light_mode' : 'dark_mode' }}</mat-icon>
          </button>

          @if (auth.isLoggedIn()) {
            <button mat-button [matMenuTriggerFor]="userMenu" aria-label="User menu" class="ps-user-btn">
              <span class="ps-avatar">{{ initials() }}</span>
              <span class="desktop-only ps-user-name">{{ auth.currentUser()?.fullName }}</span>
              <mat-icon class="ps-caret">arrow_drop_down</mat-icon>
            </button>
            <mat-menu #userMenu="matMenu">
              <div class="ps-menu-header">
                <strong>{{ auth.currentUser()?.fullName }}</strong>
                <small>{{ auth.currentUser()?.role }}</small>
              </div>
              <mat-divider></mat-divider>
              <div class="mobile-only">
                <a mat-menu-item routerLink="/">Find Parking</a>
                @if (auth.hasRole('DRIVER')) {
                  <a mat-menu-item routerLink="/bookings">My Bookings</a>
                }
                @if (auth.hasRole('OWNER')) {
                  <a mat-menu-item routerLink="/owner">Dashboard</a>
                  <a mat-menu-item routerLink="/owner/lots">My Lots</a>
                  <a mat-menu-item routerLink="/owner/bookings">Bookings</a>
                  <a mat-menu-item routerLink="/owner/check-in">Check-in</a>
                }
                @if (auth.hasRole('ADMIN')) {
                  <a mat-menu-item routerLink="/admin/lots">Approval Queue</a>
                  <a mat-menu-item routerLink="/admin/users">Users</a>
                }
                <mat-divider></mat-divider>
              </div>
              <button mat-menu-item (click)="auth.logout()">
                <mat-icon>logout</mat-icon>
                <span>Logout</span>
              </button>
            </mat-menu>
          } @else {
            <a mat-button routerLink="/login">Login</a>
            <a mat-raised-button color="primary" routerLink="/register">Get started</a>
          }
        </div>
      </div>
    </mat-toolbar>

    <main class="ps-main">
      <router-outlet></router-outlet>
    </main>
  `,
  styles: [`
    .ps-toolbar {
      background: var(--ps-surface);
      color: var(--ps-text);
      border-bottom: 1px solid var(--ps-border);
      position: sticky;
      top: 0;
      z-index: 1000;
      padding: 0 16px;
      height: 64px;
    }
    .ps-toolbar-inner {
      display: flex;
      align-items: center;
      justify-content: space-between;
      width: 100%;
      max-width: 1280px;
      margin: 0 auto;
      gap: 16px;
    }
    .ps-brand {
      display: flex;
      align-items: center;
      gap: 10px;
      text-decoration: none;
      color: var(--ps-text);
      font-weight: 800;
      font-size: 18px;
      letter-spacing: -0.02em;
    }
    .ps-logo {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 34px;
      height: 34px;
      border-radius: 10px;
      background: var(--ps-gradient);
      color: #ffffff;
      font-weight: 800;
      font-size: 18px;
      box-shadow: 0 4px 12px rgba(37, 99, 235, 0.3);
    }
    .ps-nav {
      display: flex;
      align-items: center;
      gap: 2px;
      flex: 1;
    }
    .ps-nav a {
      border-radius: 999px;
      color: var(--ps-muted);
      font-weight: 500;
    }
    .ps-nav a:hover {
      color: var(--ps-text);
    }
    .active-link {
      color: var(--ps-primary) !important;
      background: var(--ps-primary-soft);
    }
    .ps-actions {
      display: flex;
      align-items: center;
      gap: 6px;
    }
    .ps-user-btn {
      color: var(--ps-text);
    }
    .ps-avatar {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 30px;
      height: 30px;
      border-radius: 50%;
      background: var(--ps-gradient);
      color: #ffffff;
      font-size: 12px;
      font-weight: 700;
      letter-spacing: 0;
    }
    .ps-user-name {
      max-width: 160px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .ps-caret {
      color: var(--ps-muted);
      margin-left: 2px;
    }
    .ps-menu-header {
      padding: 8px 16px;
      display: flex;
      flex-direction: column;
      small { color: var(--ps-muted); }
    }
    .ps-global-loader {
      position: fixed;
      top: 0;
      left: 0;
      right: 0;
      z-index: 2000;
      height: 3px;
    }
    .ps-main {
      min-height: calc(100vh - 64px);
    }
    .mobile-only { display: none; }
    @media (max-width: 768px) {
      .desktop-only { display: none; }
      .mobile-only { display: block; }
    }
  `]
})
export class LayoutComponent {
  readonly auth = inject(AuthService);
  readonly theme = inject(ThemeService);
  readonly loading = inject(LoadingService);

  initials(): string {
    const name = this.auth.currentUser()?.fullName?.trim();
    if (!name) return '?';
    const parts = name.split(/\s+/);
    const first = parts[0]?.[0] ?? '';
    const last = parts.length > 1 ? parts[parts.length - 1][0] : '';
    return (first + last).toUpperCase() || '?';
  }
}

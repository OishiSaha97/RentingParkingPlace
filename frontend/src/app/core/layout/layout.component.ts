import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { MatDividerModule } from '@angular/material/divider';
import { AuthService } from '../services/auth.service';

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
    MatDividerModule
  ],
  template: `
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
          @if (auth.isLoggedIn()) {
            <button mat-button [matMenuTriggerFor]="userMenu" aria-label="User menu">
              <mat-icon>account_circle</mat-icon>
              <span class="desktop-only">{{ auth.currentUser()?.fullName }}</span>
              <mat-icon>arrow_drop_down</mat-icon>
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
            <a mat-raised-button color="primary" routerLink="/register">Register</a>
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
      background: #ffffff;
      color: var(--ps-text);
      border-bottom: 1px solid var(--ps-border);
      position: sticky;
      top: 0;
      z-index: 1000;
      padding: 0 16px;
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
      font-weight: 700;
      font-size: 18px;
    }
    .ps-logo {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 34px;
      height: 34px;
      border-radius: 8px;
      background: var(--ps-primary);
      color: #ffffff;
      font-weight: 700;
      font-size: 18px;
    }
    .ps-nav {
      display: flex;
      align-items: center;
      gap: 4px;
      flex: 1;
    }
    .active-link {
      color: var(--ps-primary) !important;
      background: #eff6ff;
    }
    .ps-actions {
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .ps-menu-header {
      padding: 8px 16px;
      display: flex;
      flex-direction: column;
      small { color: var(--ps-muted); }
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
}

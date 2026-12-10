import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { BookingResponse } from '../../core/models/booking.models';
import { OwnerBookingService, OwnerDashboardResponse } from './owner-booking.service';

@Component({
  selector: 'app-owner-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink, MatCardModule, MatButtonModule, MatIconModule],
  template: `
    <div class="ps-container">
      <div class="ps-dash-hero">
        <div>
          <span class="ps-dash-eyebrow">Owner Workspace</span>
          <h1>Owner Dashboard</h1>
          <p class="ps-muted">Real-time overview of your parking lots, occupancy, and upcoming arrivals</p>
        </div>
        <div class="ps-quick-links">
          <a mat-stroked-button color="primary" routerLink="/owner/lots">
            <mat-icon>local_parking</mat-icon>
            My Lots
          </a>
          <a mat-stroked-button color="primary" routerLink="/owner/bookings">
            <mat-icon>event_note</mat-icon>
            All Bookings
          </a>
          <a mat-raised-button color="primary" routerLink="/owner/check-in">
            <mat-icon>qr_code_scanner</mat-icon>
            Check-in Driver
          </a>
        </div>
      </div>

      @if (loading()) {
        <div class="ps-stats-grid">
          @for (i of [1, 2, 3, 4]; track i) {
            <div class="ps-skeleton" style="height: 120px;"></div>
          }
        </div>
      } @else if (error()) {
        <mat-card class="ps-state-card">
          <p>{{ error() }}</p>
          <button mat-stroked-button color="primary" (click)="load()">Retry</button>
        </mat-card>
      } @else {
        @if (stats(); as s) {
          <div class="ps-stats-grid">
            <mat-card class="ps-stat-card accent-blue">
              <div class="ps-stat-top">
                <span class="ps-stat-label">Bookings Today</span>
                <span class="ps-stat-icon blue"><mat-icon>today</mat-icon></span>
              </div>
              <strong class="ps-stat-val">{{ s.bookingsToday }}</strong>
              <span class="ps-stat-sub">{{ s.upcoming }} upcoming</span>
            </mat-card>
            <mat-card class="ps-stat-card accent-green">
              <div class="ps-stat-top">
                <span class="ps-stat-label">Active Now</span>
                <span class="ps-stat-icon green"><mat-icon>directions_car</mat-icon></span>
              </div>
              <strong class="ps-stat-val success">{{ s.activeNow }}</strong>
              <span class="ps-stat-sub">Checked-in vehicles</span>
            </mat-card>
            <mat-card class="ps-stat-card accent-cyan">
              <div class="ps-stat-top">
                <span class="ps-stat-label">Total Revenue</span>
                <span class="ps-stat-icon cyan"><mat-icon>payments</mat-icon></span>
              </div>
              <strong class="ps-stat-val primary">{{ s.revenue | number:'1.2-2' }} EUR</strong>
              <span class="ps-stat-sub">Checked-in &amp; completed</span>
            </mat-card>
            <mat-card class="ps-stat-card accent-amber">
              <div class="ps-stat-top">
                <span class="ps-stat-label">7-Day Occupancy</span>
                <span class="ps-stat-icon amber"><mat-icon>insights</mat-icon></span>
              </div>
              <strong class="ps-stat-val">{{ s.occupancyLast7DaysPercent | number:'1.1-1' }}%</strong>
              <span class="ps-stat-sub">Across active slots</span>
            </mat-card>
          </div>
        }

        <mat-card class="ps-upcoming-card">
          <div class="ps-card-header">
            <h2>Upcoming Bookings</h2>
            <a mat-button color="primary" routerLink="/owner/bookings">View all</a>
          </div>

          @if (upcoming().length === 0) {
            <p class="ps-muted">No upcoming confirmed bookings.</p>
          } @else {
            <div class="ps-table-wrap">
              <table class="ps-table">
                <thead>
                  <tr>
                    <th>Lot</th>
                    <th>Slot</th>
                    <th>Driver</th>
                    <th>Plate</th>
                    <th>Time</th>
                    <th>Price</th>
                  </tr>
                </thead>
                <tbody>
                  @for (b of upcoming(); track b.id) {
                    <tr>
                      <td>{{ b.lotName }}</td>
                      <td>{{ b.slotNumber }}</td>
                      <td>{{ b.driverName }}</td>
                      <td><code>{{ b.vehiclePlate }}</code></td>
                      <td>{{ b.startTime | date:'short' }} - {{ b.endTime | date:'shortTime' }}</td>
                      <td>{{ b.totalPrice | number:'1.2-2' }} EUR</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          }
        </mat-card>
      }
    </div>
  `,
  styles: [`
    .ps-dash-hero {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 16px;
      padding: 20px 24px;
      margin-bottom: 24px;
      border-radius: var(--ps-radius);
      background: var(--ps-surface);
      border: 1px solid var(--ps-border);
      box-shadow: var(--ps-shadow);
      h1 { margin: 4px 0 0; font-size: 26px; }
    }
    .ps-dash-eyebrow {
      font-size: 11px;
      font-weight: 700;
      text-transform: uppercase;
      letter-spacing: 0.08em;
      color: var(--ps-primary);
    }
    .ps-muted { color: var(--ps-muted); margin: 4px 0 0; }
    .ps-quick-links { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; }
    .ps-stats-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: 16px;
      margin-bottom: 24px;
    }
    .ps-stat-card {
      padding: 20px;
      display: flex;
      flex-direction: column;
      gap: 8px;
      border-top: 3px solid var(--ps-primary);
      &.accent-green { border-top-color: var(--ps-success); }
      &.accent-cyan { border-top-color: var(--ps-accent); }
      &.accent-amber { border-top-color: var(--ps-warning); }
    }
    .ps-stat-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
    }
    .ps-stat-icon {
      width: 36px;
      height: 36px;
      border-radius: 10px;
      display: inline-flex;
      align-items: center;
      justify-content: center;
      mat-icon { font-size: 20px; width: 20px; height: 20px; }
      &.blue { background: var(--ps-info-bg); color: var(--ps-info-text); }
      &.green { background: var(--ps-success-bg); color: var(--ps-success-text); }
      &.cyan { background: var(--ps-primary-soft); color: var(--ps-primary); }
      &.amber { background: var(--ps-warning-bg); color: var(--ps-warning-text); }
    }
    .ps-stat-label { font-size: 13px; color: var(--ps-muted); font-weight: 600; }
    .ps-stat-val { font-size: 28px; font-weight: 700; &.primary { color: var(--ps-primary); } &.success { color: var(--ps-success); } }
    .ps-stat-sub { font-size: 12px; color: var(--ps-muted); }
    .ps-upcoming-card { padding: 20px; }
    .ps-card-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; h2 { margin: 0; font-size: 18px; } }
    .ps-table-wrap { overflow-x: auto; }
    .ps-table {
      width: 100%; border-collapse: collapse; font-size: 14px;
      th, td { text-align: left; padding: 12px; border-bottom: 1px solid var(--ps-border); }
      th { color: var(--ps-muted); font-weight: 600; font-size: 12px; text-transform: uppercase; }
      tbody tr:hover { background: var(--ps-surface-2); }
    }
    .ps-state-card { padding: 32px; text-align: center; }
  `]
})
export class OwnerDashboardComponent implements OnInit {
  private readonly ownerBookingService = inject(OwnerBookingService);

  readonly stats = signal<OwnerDashboardResponse | null>(null);
  readonly upcoming = signal<BookingResponse[]>([]);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.ownerBookingService.getDashboard().subscribe({
      next: (data) => {
        this.loading.set(false);
        this.stats.set(data);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Could not load dashboard stats.');
      }
    });

    this.ownerBookingService.listBookings({ status: 'CONFIRMED', page: 0, size: 5 }).subscribe({
      next: (res) => this.upcoming.set(res.content)
    });
  }
}

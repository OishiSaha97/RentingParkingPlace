import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { BookingResponse, BookingStatus } from '../../core/models/booking.models';
import { BookingService } from './booking.service';

@Component({
  selector: 'app-my-bookings',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    FormsModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatSelectModule,
    MatFormFieldModule,
    MatPaginatorModule
  ],
  template: `
    <div class="ps-container">
      <h1>My Bookings</h1>

      <div class="ps-controls">
        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Status</mat-label>
          <mat-select [(ngModel)]="statusFilter" (selectionChange)="onFilterChange()">
            <mat-option [value]="null">All</mat-option>
            <mat-option value="CONFIRMED">Confirmed</mat-option>
            <mat-option value="CHECKED_IN">Checked In</mat-option>
            <mat-option value="COMPLETED">Completed</mat-option>
            <mat-option value="CANCELLED">Cancelled</mat-option>
            <mat-option value="EXPIRED">Expired</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Sort by</mat-label>
          <mat-select [(ngModel)]="sort" (selectionChange)="onFilterChange()">
            <mat-option value="startTime">Start time</mat-option>
            <mat-option value="createdAt">Created date</mat-option>
          </mat-select>
        </mat-form-field>

        <button mat-stroked-button (click)="toggleDir()" type="button">
          <mat-icon>{{ dir === 'asc' ? 'arrow_upward' : 'arrow_downward' }}</mat-icon>
          {{ dir === 'asc' ? 'Oldest first' : 'Newest first' }}
        </button>
      </div>

      @if (loading()) {
        <div class="ps-skeleton" style="height: 220px;"></div>
      } @else if (error()) {
        <mat-card class="ps-empty-card">
          <p>{{ error() }}</p>
          <button mat-stroked-button (click)="loadBookings()">Retry</button>
        </mat-card>
      } @else if (bookings().length === 0) {
        <mat-card class="ps-empty-card">
          <mat-icon>event_busy</mat-icon>
          <p>No bookings found.</p>
          <a mat-raised-button color="primary" routerLink="/">Find Parking</a>
        </mat-card>
      } @else {
        <div class="ps-list">
          @for (b of bookings(); track b.id) {
            <mat-card class="ps-booking-card">
              <div class="ps-row">
                <div>
                  <h3>{{ b.lotName }}</h3>
                  <p class="ps-muted">{{ b.lotAddress }}, {{ b.lotCity }} &bull; Slot {{ b.slotNumber }} &bull; {{ b.vehiclePlate }}</p>
                  <p class="ps-time">{{ b.startTime | date:'short' }} &rarr; {{ b.endTime | date:'short' }}</p>
                </div>
                <div class="ps-right">
                  <span class="ps-status-chip" [class]="b.status.toLowerCase()">{{ b.status }}</span>
                  <strong class="ps-price">{{ b.totalPrice | number:'1.2-2' }} EUR</strong>
                  <a mat-stroked-button color="primary" [routerLink]="['/bookings', b.id]">View QR & Details</a>
                </div>
              </div>
            </mat-card>
          }
        </div>

        <mat-paginator
          [length]="totalElements()"
          [pageIndex]="page()"
          [pageSize]="size()"
          [pageSizeOptions]="[5, 10, 20]"
          (page)="onPage($event)"
        ></mat-paginator>
      }
    </div>
  `,
  styles: [`
    .ps-controls { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; margin-bottom: 16px; }
    .ps-list { display: flex; flex-direction: column; gap: 12px; margin-bottom: 16px; }
    .ps-booking-card { padding: 16px 20px; }
    .ps-row { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; h3 { margin: 0 0 4px; } }
    .ps-muted { color: var(--ps-muted); margin: 0; font-size: 13px; }
    .ps-time { margin: 6px 0 0; font-size: 13px; font-weight: 500; }
    .ps-right { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
    .ps-price { color: var(--ps-primary); }
    .ps-status-chip {
      font-size: 12px; font-weight: 600; padding: 3px 10px; border-radius: 999px;
      &.confirmed { background: #dbeafe; color: #1e40af; }
      &.checked_in { background: #dcfce7; color: #166534; }
      &.completed { background: #e2e8f0; color: #334155; }
      &.cancelled { background: #fee2e2; color: #991b1b; }
      &.expired { background: #fef3c7; color: #92400e; }
    }
    .ps-empty-card { padding: 40px 16px; text-align: center; display: flex; flex-direction: column; align-items: center; gap: 10px; }
  `]
})
export class MyBookingsComponent implements OnInit {
  private readonly bookingService = inject(BookingService);

  readonly bookings = signal<BookingResponse[]>([]);
  readonly totalElements = signal(0);
  readonly page = signal(0);
  readonly size = signal(10);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  statusFilter: BookingStatus | null = null;
  sort: 'startTime' | 'createdAt' = 'startTime';
  dir: 'asc' | 'desc' = 'desc';

  ngOnInit(): void {
    this.loadBookings();
  }

  loadBookings(): void {
    this.loading.set(true);
    this.error.set(null);
    this.bookingService.getMyBookings({
      status: this.statusFilter,
      sort: this.sort,
      dir: this.dir,
      page: this.page(),
      size: this.size()
    }).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.bookings.set(res.content);
        this.totalElements.set(res.totalElements);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Failed to load bookings.');
      }
    });
  }

  onFilterChange(): void {
    this.page.set(0);
    this.loadBookings();
  }

  toggleDir(): void {
    this.dir = this.dir === 'asc' ? 'desc' : 'asc';
    this.onFilterChange();
  }

  onPage(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
    this.loadBookings();
  }
}

import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { BookingResponse, BookingStatus } from '../../core/models/booking.models';
import { LotResponse } from '../../core/models/lot.models';
import { OwnerBookingService } from './owner-booking.service';
import { OwnerLotService } from './owner-lot.service';

@Component({
  selector: 'app-owner-bookings',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatSelectModule,
    MatInputModule,
    MatButtonModule,
    MatPaginatorModule
  ],
  template: `
    <div class="ps-container">
      <h1>Lot Bookings</h1>

      <div class="ps-filters">
        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Parking Lot</mat-label>
          <mat-select [(ngModel)]="lotId" (selectionChange)="onFilterChange()">
            <mat-option [value]="null">All Lots</mat-option>
            @for (lot of lots(); track lot.id) {
              <mat-option [value]="lot.id">{{ lot.name }}</mat-option>
            }
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Status</mat-label>
          <mat-select [(ngModel)]="status" (selectionChange)="onFilterChange()">
            <mat-option [value]="null">All</mat-option>
            <mat-option value="CONFIRMED">Confirmed</mat-option>
            <mat-option value="CHECKED_IN">Checked In</mat-option>
            <mat-option value="COMPLETED">Completed</mat-option>
            <mat-option value="CANCELLED">Cancelled</mat-option>
            <mat-option value="EXPIRED">Expired</mat-option>
          </mat-select>
        </mat-form-field>

        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Date</mat-label>
          <input matInput type="date" [(ngModel)]="date" (change)="onFilterChange()">
        </mat-form-field>

        <button mat-button (click)="reset()">Reset</button>
      </div>

      @if (loading()) {
        <div class="ps-skeleton" style="height: 240px;"></div>
      } @else if (error()) {
        <mat-card class="ps-state-card">
          <p>{{ error() }}</p>
          <button mat-stroked-button (click)="loadBookings()">Retry</button>
        </mat-card>
      } @else if (bookings().length === 0) {
        <mat-card class="ps-state-card">
          <p>No bookings match the selected filters.</p>
        </mat-card>
      } @else {
        <mat-card class="ps-table-card">
          <div class="ps-table-wrap">
            <table class="ps-table">
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Lot / Slot</th>
                  <th>Driver</th>
                  <th>Plate</th>
                  <th>Time</th>
                  <th>Price</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                @for (b of bookings(); track b.id) {
                  <tr>
                    <td><code>{{ b.bookingCode.slice(0, 8) }}...</code></td>
                    <td>{{ b.lotName }} ({{ b.slotNumber }})</td>
                    <td>{{ b.driverName }}</td>
                    <td>{{ b.vehiclePlate }}</td>
                    <td>{{ b.startTime | date:'short' }} - {{ b.endTime | date:'shortTime' }}</td>
                    <td>{{ b.totalPrice | number:'1.2-2' }} EUR</td>
                    <td><span class="ps-status-chip" [class]="b.status.toLowerCase()">{{ b.status }}</span></td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </mat-card>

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
    .ps-filters { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; margin-bottom: 16px; }
    .ps-table-card { padding: 8px 16px; margin-bottom: 16px; }
    .ps-table-wrap { overflow-x: auto; }
    .ps-table {
      width: 100%; border-collapse: collapse; font-size: 14px;
      th, td { text-align: left; padding: 12px 10px; border-bottom: 1px solid var(--ps-border); }
      th { color: var(--ps-muted); font-size: 12px; text-transform: uppercase; }
    }
    .ps-status-chip {
      font-size: 11px; font-weight: 600; padding: 3px 10px; border-radius: 999px;
      &.confirmed { background: #dbeafe; color: #1e40af; }
      &.checked_in { background: #dcfce7; color: #166534; }
      &.completed { background: #e2e8f0; color: #334155; }
      &.cancelled { background: #fee2e2; color: #991b1b; }
      &.expired { background: #fef3c7; color: #92400e; }
    }
    .ps-state-card { padding: 32px; text-align: center; }
  `]
})
export class OwnerBookingsComponent implements OnInit {
  private readonly ownerBookingService = inject(OwnerBookingService);
  private readonly ownerLotService = inject(OwnerLotService);

  readonly lots = signal<LotResponse[]>([]);
  readonly bookings = signal<BookingResponse[]>([]);
  readonly totalElements = signal(0);
  readonly page = signal(0);
  readonly size = signal(10);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  lotId: number | null = null;
  status: BookingStatus | null = null;
  date = '';

  ngOnInit(): void {
    this.ownerLotService.listLots(null, 0, 50).subscribe((res) => this.lots.set(res.content));
    this.loadBookings();
  }

  loadBookings(): void {
    this.loading.set(true);
    this.error.set(null);
    this.ownerBookingService.listBookings({
      lotId: this.lotId,
      status: this.status,
      date: this.date || null,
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

  reset(): void {
    this.lotId = null;
    this.status = null;
    this.date = '';
    this.onFilterChange();
  }

  onPage(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
    this.loadBookings();
  }
}

import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { HttpErrorResponse } from '@angular/common/http';
import { BookingResponse } from '../../core/models/booking.models';
import { OwnerBookingService } from './owner-booking.service';

@Component({
  selector: 'app-owner-check-in',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule
  ],
  template: `
    <div class="ps-container ps-checkin-wrap">
      <h1>Driver Check-in</h1>
      <p class="ps-muted">Enter or scan the driver's booking code (allowed from 15 minutes before start until end time).</p>

      <mat-card class="ps-checkin-card">
        <form (ngSubmit)="submit()" class="ps-form">
          <mat-form-field appearance="outline">
            <mat-label>Booking Code</mat-label>
            <input matInput [(ngModel)]="bookingCode" name="bookingCode" placeholder="Paste UUID booking code" required>
          </mat-form-field>

          <button mat-raised-button color="primary" type="submit" [disabled]="submitting() || !bookingCode.trim()">
            <mat-icon>check_circle</mat-icon>
            {{ submitting() ? 'Checking in...' : 'Check In' }}
          </button>
        </form>

        @if (errorMsg()) {
          <div class="ps-alert error">
            <mat-icon>error</mat-icon>
            <span>{{ errorMsg() }}</span>
          </div>
        }

        @if (checkedIn(); as b) {
          <div class="ps-alert success">
            <mat-icon>verified</mat-icon>
            <div>
              <strong>Check-in Successful!</strong>
              <p>Driver: {{ b.driverName }} &bull; Plate: <strong>{{ b.vehiclePlate }}</strong></p>
              <p>Lot: {{ b.lotName }} &bull; Slot: <strong>{{ b.slotNumber }}</strong></p>
              <p>{{ b.startTime | date:'short' }} - {{ b.endTime | date:'shortTime' }}</p>
            </div>
          </div>
        }
      </mat-card>
    </div>
  `,
  styles: [`
    .ps-checkin-wrap { max-width: 600px; }
    .ps-muted { color: var(--ps-muted); }
    .ps-checkin-card { padding: 24px; margin-top: 16px; }
    .ps-form { display: flex; flex-direction: column; gap: 12px; }
    .ps-alert {
      display: flex; align-items: flex-start; gap: 12px; padding: 14px 16px; border-radius: 10px; margin-top: 16px;
      &.error { background: #fef2f2; color: #991b1b; border: 1px solid #fecaca; }
      &.success { background: #f0fdf4; color: #166534; border: 1px solid #bbf7d0; }
      p { margin: 4px 0 0; font-size: 14px; }
    }
  `]
})
export class OwnerCheckInComponent {
  private readonly ownerBookingService = inject(OwnerBookingService);

  bookingCode = '';
  readonly submitting = signal(false);
  readonly errorMsg = signal<string | null>(null);
  readonly checkedIn = signal<BookingResponse | null>(null);

  submit(): void {
    const code = this.bookingCode.trim();
    if (!code) return;

    this.submitting.set(true);
    this.errorMsg.set(null);
    this.checkedIn.set(null);

    this.ownerBookingService.checkIn(code).subscribe({
      next: (res) => {
        this.submitting.set(false);
        this.checkedIn.set(res);
        this.bookingCode = '';
      },
      error: (err: HttpErrorResponse) => {
        this.submitting.set(false);
        this.errorMsg.set(err.error?.message || 'Check-in failed.');
      }
    });
  }
}

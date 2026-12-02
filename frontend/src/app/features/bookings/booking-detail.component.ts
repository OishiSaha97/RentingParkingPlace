import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { DomSanitizer, SafeUrl } from '@angular/platform-browser';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { HttpErrorResponse } from '@angular/common/http';
import { BookingResponse } from '../../core/models/booking.models';
import { BookingService } from './booking.service';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';

@Component({
  selector: 'app-booking-detail',
  standalone: true,
  imports: [
    CommonModule,
    RouterLink,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatDialogModule,
    MatSnackBarModule
  ],
  template: `
    <div class="ps-container">
      <a mat-button routerLink="/bookings">
        <mat-icon>arrow_back</mat-icon>
        My Bookings
      </a>

      @if (loading()) {
        <div class="ps-skeleton" style="height: 320px; margin-top: 16px;"></div>
      } @else if (error()) {
        <mat-card class="ps-state-card">
          <mat-icon color="warn">error_outline</mat-icon>
          <h2>{{ error() }}</h2>
          <a mat-raised-button color="primary" routerLink="/bookings">Back to My Bookings</a>
        </mat-card>
      } @else {
        @if (booking(); as b) {
          <mat-card class="ps-confirm-card">
            <div class="ps-confirm-grid">
              <div class="ps-qr-box">
                @if (qrUrl()) {
                  <img [src]="qrUrl()" alt="Booking QR Code" class="ps-qr-img" />
                } @else {
                  <div class="ps-skeleton ps-qr-skeleton"></div>
                }
                <p class="ps-code-label">Booking Code</p>
                <code class="ps-code">{{ b.bookingCode }}</code>
              </div>

              <div class="ps-details">
                <div class="ps-header-row">
                  <h1>{{ b.lotName }}</h1>
                  <span class="ps-status-chip" [class]="b.status.toLowerCase()">{{ b.status }}</span>
                </div>
                <p class="ps-muted">{{ b.lotAddress }}, {{ b.lotCity }}</p>

                <div class="ps-info-grid">
                  <div>
                    <span class="ps-label">Slot</span>
                    <strong>{{ b.slotNumber }}</strong>
                  </div>
                  <div>
                    <span class="ps-label">Vehicle Plate</span>
                    <strong>{{ b.vehiclePlate }}</strong>
                  </div>
                  <div>
                    <span class="ps-label">Start</span>
                    <strong>{{ b.startTime | date:'medium' }}</strong>
                  </div>
                  <div>
                    <span class="ps-label">End</span>
                    <strong>{{ b.endTime | date:'medium' }}</strong>
                  </div>
                  <div>
                    <span class="ps-label">Total Price (pay at lot)</span>
                    <strong class="ps-price">{{ b.totalPrice | number:'1.2-2' }} EUR</strong>
                  </div>
                </div>

                <div class="ps-actions">
                  <a
                    mat-stroked-button
                    color="primary"
                    [href]="'https://www.google.com/maps/dir/?api=1&destination=' + b.lotLatitude + ',' + b.lotLongitude"
                    target="_blank"
                    rel="noopener noreferrer"
                  >
                    <mat-icon>directions</mat-icon>
                    Get directions
                  </a>

                  @if (b.status === 'CONFIRMED') {
                    <button mat-stroked-button color="warn" (click)="confirmCancel(b)" [disabled]="cancelling()">
                      <mat-icon>cancel</mat-icon>
                      Cancel booking
                    </button>
                  }
                </div>
              </div>
            </div>
          </mat-card>
        }
      }
    </div>
  `,
  styles: [`
    .ps-confirm-card { padding: 28px; margin-top: 16px; }
    .ps-confirm-grid {
      display: grid;
      grid-template-columns: 280px 1fr;
      gap: 32px;
      align-items: start;
    }
    .ps-qr-box {
      display: flex;
      flex-direction: column;
      align-items: center;
      text-align: center;
      padding: 16px;
      background: #f8fafc;
      border-radius: 12px;
      border: 1px solid var(--ps-border);
    }
    .ps-qr-img { width: 220px; height: 220px; }
    .ps-qr-skeleton { width: 220px; height: 220px; }
    .ps-code-label { margin: 12px 0 4px; font-size: 12px; color: var(--ps-muted); }
    .ps-code { font-size: 12px; word-break: break-all; background: #e2e8f0; padding: 4px 8px; border-radius: 6px; }
    .ps-header-row { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; h1 { margin: 0; } }
    .ps-muted { color: var(--ps-muted); margin-top: 4px; }
    .ps-info-grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
      gap: 16px;
      margin: 20px 0;
    }
    .ps-label { display: block; font-size: 12px; color: var(--ps-muted); margin-bottom: 2px; }
    .ps-price { color: var(--ps-primary); font-size: 18px; }
    .ps-actions { display: flex; gap: 12px; flex-wrap: wrap; margin-top: 20px; }
    .ps-status-chip {
      font-size: 12px; font-weight: 600; padding: 4px 12px; border-radius: 999px;
      &.confirmed { background: #dbeafe; color: #1e40af; }
      &.checked_in { background: #dcfce7; color: #166534; }
      &.completed { background: #e2e8f0; color: #334155; }
      &.cancelled { background: #fee2e2; color: #991b1b; }
      &.expired { background: #fef3c7; color: #92400e; }
    }
    .ps-state-card { padding: 40px 16px; text-align: center; margin-top: 16px; }
    @media (max-width: 768px) {
      .ps-confirm-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class BookingDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly bookingService = inject(BookingService);
  private readonly sanitizer = inject(DomSanitizer);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  private objectUrl?: string;

  readonly booking = signal<BookingResponse | null>(null);
  readonly qrUrl = signal<SafeUrl | null>(null);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly cancelling = signal(false);

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) {
      this.loading.set(false);
      this.error.set('Booking not found.');
      return;
    }

    this.bookingService.getBooking(id).subscribe({
      next: (data) => {
        this.loading.set(false);
        this.booking.set(data);
        this.loadQr(id);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Booking not found or access denied.');
      }
    });
  }

  ngOnDestroy(): void {
    if (this.objectUrl) {
      URL.revokeObjectURL(this.objectUrl);
    }
  }

  private loadQr(id: number): void {
    this.bookingService.getQrBlob(id).subscribe({
      next: (blob) => {
        this.objectUrl = URL.createObjectURL(blob);
        this.qrUrl.set(this.sanitizer.bypassSecurityTrustUrl(this.objectUrl));
      }
    });
  }

  confirmCancel(booking: BookingResponse): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Cancel Booking',
        message: `Cancel booking at ${booking.lotName} (${booking.slotNumber})?`,
        confirmText: 'Cancel Booking',
        warn: true
      }
    });

    ref.afterClosed().subscribe((confirmed) => {
      if (!confirmed) return;
      this.cancelling.set(true);
      this.bookingService.cancelBooking(booking.id).subscribe({
        next: (updated) => {
          this.cancelling.set(false);
          this.booking.set(updated);
          this.snackBar.open('Booking cancelled', 'Close', { duration: 3000, panelClass: ['ps-snackbar-success'] });
        },
        error: (err: HttpErrorResponse) => {
          this.cancelling.set(false);
          const msg = err.error?.message || 'Cannot cancel this booking.';
          this.snackBar.open(msg, 'Close', { duration: 4000, panelClass: ['ps-snackbar-error'] });
        }
      });
    });
  }
}

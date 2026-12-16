import {
  AfterViewChecked,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  ViewChild,
  inject,
  signal
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { HttpErrorResponse } from '@angular/common/http';
import * as L from 'leaflet';
import { LotDetailResponse } from '../../core/models/lot.models';
import { AvailabilityResponse } from '../../core/models/booking.models';
import { AuthService } from '../../core/services/auth.service';
import { formatTimezoneLabel } from '../../core/utils/timezone.util';
import { LotService } from '../map/lot.service';
import { BookingService } from '../bookings/booking.service';

@Component({
  selector: 'app-lot-detail',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressSpinnerModule,
    MatSnackBarModule
  ],
  template: `
    <div class="ps-container">
      <a mat-button routerLink="/" class="ps-back-link">
        <mat-icon>arrow_back</mat-icon>
        Back to Map
      </a>

      @if (loading()) {
        <div class="ps-skeleton" style="height: 360px;"></div>
      } @else if (error()) {
        <mat-card class="ps-error-card">
          <mat-icon color="warn">error_outline</mat-icon>
          <h2>{{ error() }}</h2>
          <a mat-raised-button color="primary" routerLink="/">Return to Map</a>
        </mat-card>
      } @else {
        @if (lot(); as detail) {
          <div class="ps-detail-grid">
            <div class="ps-detail-main">
              @if (detail.images.length > 0) {
                <div class="ps-gallery">
                  <img [src]="selectedImage() || detail.images[0].url" [alt]="detail.name" class="ps-main-image" />
                  @if (detail.images.length > 1) {
                    <div class="ps-thumbs">
                      @for (img of detail.images; track img.id) {
                        <img
                          [src]="img.url"
                          [alt]="img.originalName"
                          (click)="selectedImage.set(img.url)"
                          class="ps-thumb"
                        />
                      }
                    </div>
                  }
                </div>
              } @else {
                <div class="ps-no-image">
                  <mat-icon>local_parking</mat-icon>
                  <span>No photos uploaded yet</span>
                </div>
              }

              <mat-card class="ps-info-card">
                <h1>{{ detail.name }}</h1>
                <p class="ps-address">
                  <mat-icon>location_on</mat-icon>
                  {{ detail.address }}, {{ detail.city }}
                </p>

                <div class="ps-badges">
                  <span class="ps-badge price">{{ detail.pricePerHour | number:'1.2-2' }} EUR/h</span>
                  <span class="ps-badge">{{ detail.availableSlotsNow }}/{{ detail.totalSlots }} slots free now</span>
                  @if (detail.open24h) {
                    <span class="ps-badge">Open 24/7 &bull; {{ formatTimezoneLabel(detail.timezone) }}</span>
                  } @else {
                    <span class="ps-badge">{{ detail.openingTime?.slice(0, 5) }} - {{ detail.closingTime?.slice(0, 5) }} ({{ formatTimezoneLabel(detail.timezone) }})</span>
                  }
                  @if (detail.covered) { <span class="ps-badge">Covered</span> }
                  @if (detail.evCharging) { <span class="ps-badge ev">EV Charging</span> }
                </div>

                @if (detail.description) {
                  <p class="ps-desc">{{ detail.description }}</p>
                }

                <div #miniMap class="ps-mini-map"></div>
              </mat-card>
            </div>

            @if (!auth.hasRole(['ADMIN', 'OWNER'])) {
            <div class="ps-booking-sidebar">
              <mat-card class="ps-booking-card">
                <mat-card-header>
                  <mat-card-title>Reserve a Slot</mat-card-title>
                  <mat-card-subtitle>
                    {{ detail.pricePerHour | number:'1.2-2' }} EUR / hour &bull;
                    @if (detail.open24h) {
                      Open 24/7
                    } @else {
                      Open {{ detail.openingTime?.slice(0, 5) }} - {{ detail.closingTime?.slice(0, 5) }}
                    }
                    ({{ formatTimezoneLabel(detail.timezone) }})
                  </mat-card-subtitle>
                </mat-card-header>

                <mat-card-content>
                  <form [formGroup]="bookingForm" (ngSubmit)="bookNow()" class="ps-booking-form">
                    <mat-form-field appearance="outline">
                      <mat-label>Date</mat-label>
                      <input matInput type="date" formControlName="date">
                    </mat-form-field>

                    <div class="ps-time-row">
                      <mat-form-field appearance="outline">
                        <mat-label>Start</mat-label>
                        <input matInput type="time" formControlName="startTime">
                      </mat-form-field>
                      <mat-form-field appearance="outline">
                        <mat-label>End</mat-label>
                        <input matInput type="time" formControlName="endTime">
                      </mat-form-field>
                    </div>

                    <mat-form-field appearance="outline">
                      <mat-label>Vehicle Plate</mat-label>
                      <input matInput formControlName="vehiclePlate" placeholder="e.g. B-AB-123">
                      @if (bookingForm.controls.vehiclePlate.invalid && bookingForm.controls.vehiclePlate.touched) {
                        <mat-error>2-20 chars (letters, digits, spaces, hyphens)</mat-error>
                      }
                    </mat-form-field>

                    <div class="ps-price-preview">
                      <span>Estimated total (pay at lot)</span>
                      <strong>{{ estimatedPrice() | number:'1.2-2' }} EUR</strong>
                    </div>

                    @if (availabilityError(); as availErr) {
                      <div class="ps-avail-banner none">
                        {{ availErr }}
                      </div>
                    } @else {
                      @if (availability(); as avail) {
                        <div class="ps-avail-banner" [class.none]="avail.freeSlots === 0">
                          {{ avail.freeSlots }} of {{ avail.totalSlots }} slots available for this window
                        </div>
                      }
                    }

                    <div class="ps-booking-actions">
                      <button mat-stroked-button type="button" (click)="checkAvailability()" [disabled]="checkingAvail()">
                        @if (checkingAvail()) {
                          <mat-spinner diameter="18"></mat-spinner>
                        } @else {
                          Check availability
                        }
                      </button>

                      <button mat-raised-button color="primary" type="submit" [disabled]="submitting()">
                        @if (submitting()) {
                          <mat-spinner diameter="18"></mat-spinner>
                        } @else {
                          Book now
                        }
                      </button>
                    </div>
                  </form>
                </mat-card-content>
              </mat-card>
            </div>
            }
          </div>
        }
      }
    </div>
  `,
  styles: [`
    .ps-back-link { margin-bottom: 16px; }
    .ps-detail-grid {
      display: grid;
      grid-template-columns: 1fr 380px;
      gap: 24px;
      align-items: start;
    }
    .ps-gallery { margin-bottom: 16px; }
    .ps-main-image {
      width: 100%;
      max-height: 360px;
      object-fit: cover;
      border-radius: var(--ps-radius);
    }
    .ps-thumbs {
      display: flex;
      gap: 8px;
      margin-top: 8px;
      overflow-x: auto;
    }
    .ps-thumb {
      width: 72px;
      height: 54px;
      object-fit: cover;
      border-radius: 8px;
      cursor: pointer;
    }
    .ps-no-image {
      height: 220px;
      border-radius: var(--ps-radius);
      background: var(--ps-surface-2);
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      color: var(--ps-muted);
      margin-bottom: 16px;
      mat-icon { font-size: 48px; width: 48px; height: 48px; }
    }
    .ps-info-card { padding: 24px; }
    .ps-address {
      display: flex;
      align-items: center;
      gap: 6px;
      color: var(--ps-muted);
    }
    .ps-badges {
      display: flex;
      flex-wrap: wrap;
      gap: 8px;
      margin: 16px 0;
    }
    .ps-mini-map {
      height: 220px;
      border-radius: 8px;
      margin-top: 16px;
    }
    .ps-booking-card { padding: 16px; }
    .ps-booking-form { display: flex; flex-direction: column; gap: 12px; margin-top: 12px; }
    .ps-time-row { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
    .ps-price-preview {
      display: flex;
      justify-content: space-between;
      align-items: center;
      padding: 12px;
      background: var(--ps-surface-2);
      border-radius: var(--ps-radius-sm);
      border: 1px solid var(--ps-border);
      strong { color: var(--ps-primary); font-size: 18px; }
    }
    .ps-avail-banner {
      padding: 8px 12px;
      border-radius: var(--ps-radius-sm);
      background: var(--ps-success-bg);
      color: var(--ps-success-text);
      font-size: 13px;
      font-weight: 500;
      &.none { background: var(--ps-danger-bg); color: var(--ps-danger-text); }
    }
    .ps-booking-actions {
      display: flex;
      flex-direction: column;
      gap: 8px;
    }
    .ps-error-card { text-align: center; padding: 40px 16px; }
    @media (max-width: 900px) {
      .ps-detail-grid { grid-template-columns: 1fr; }
    }
  `]
})
export class LotDetailComponent implements OnInit, AfterViewChecked, OnDestroy {
  @ViewChild('miniMap') miniMapRef?: ElementRef<HTMLDivElement>;

  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly fb = inject(FormBuilder);
  private readonly lotService = inject(LotService);
  private readonly bookingService = inject(BookingService);
  readonly auth = inject(AuthService);
  private readonly snackBar = inject(MatSnackBar);

  private map?: L.Map;
  private mapInitialized = false;

  readonly lot = signal<LotDetailResponse | null>(null);
  readonly formatTimezoneLabel = formatTimezoneLabel;
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);
  readonly selectedImage = signal<string | null>(null);
  readonly availability = signal<AvailabilityResponse | null>(null);
  readonly availabilityError = signal<string | null>(null);
  readonly checkingAvail = signal(false);
  readonly submitting = signal(false);

  readonly bookingForm = this.fb.nonNullable.group({
    date: [this.defaultTomorrow(), [Validators.required]],
    startTime: ['10:00', [Validators.required]],
    endTime: ['12:00', [Validators.required]],
    vehiclePlate: ['', [Validators.required, Validators.pattern(/^[A-Za-z0-9\- ]{2,20}$/)]]
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id) {
      this.loading.set(false);
      this.error.set('Parking lot not found.');
      return;
    }
    this.lotService.getLotDetail(id).subscribe({
      next: (data) => {
        this.loading.set(false);
        this.lot.set(data);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Parking lot not found or unavailable.');
      }
    });
  }

  ngAfterViewChecked(): void {
    const detail = this.lot();
    if (detail && this.miniMapRef && !this.mapInitialized) {
      this.mapInitialized = true;
      this.map = L.map(this.miniMapRef.nativeElement).setView([detail.latitude, detail.longitude], 15);
      L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '&copy; OpenStreetMap contributors'
      }).addTo(this.map);
      L.circleMarker([detail.latitude, detail.longitude], {
        radius: 10,
        fillColor: '#2563EB',
        color: '#ffffff',
        weight: 2,
        fillOpacity: 1
      }).addTo(this.map);
    }
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }

  estimatedPrice(): number {
    const detail = this.lot();
    if (!detail) return 0;
    const range = this.buildDateRange();
    if (!range) return 0;
    return this.bookingService.calculatePrice(detail.pricePerHour, range.start, range.end);
  }

  checkAvailability(): void {
    const detail = this.lot();
    const range = this.buildDateRange();
    if (!detail || !range) {
      this.snackBar.open('Please select a valid date and time range.', 'Close', { duration: 3000 });
      return;
    }
    this.checkingAvail.set(true);
    this.availability.set(null);
    this.availabilityError.set(null);
    this.lotService.checkAvailability(detail.id, range.start.toISOString(), range.end.toISOString()).subscribe({
      next: (res) => {
        this.checkingAvail.set(false);
        this.availability.set(res);
      },
      error: (err: HttpErrorResponse) => {
        this.checkingAvail.set(false);
        const msg = err.error?.message || 'Could not check availability.';
        this.availabilityError.set(msg);
        this.snackBar.open(msg, 'Close', { duration: 4000, panelClass: ['ps-snackbar-error'] });
      }
    });
  }

  bookNow(): void {
    const detail = this.lot();
    if (!detail) return;

    if (!this.auth.isLoggedIn()) {
      this.router.navigate(['/login'], { queryParams: { returnUrl: `/lots/${detail.id}` } });
      return;
    }

    if (this.bookingForm.invalid) {
      this.bookingForm.markAllAsTouched();
      return;
    }

    const range = this.buildDateRange();
    if (!range || range.end <= range.start) {
      this.snackBar.open('End time must be after start time.', 'Close', { duration: 3500, panelClass: ['ps-snackbar-error'] });
      return;
    }

    this.submitting.set(true);
    this.bookingService.createBooking({
      lotId: detail.id,
      startTime: range.start.toISOString(),
      endTime: range.end.toISOString(),
      vehiclePlate: this.bookingForm.controls.vehiclePlate.value.trim()
    }).subscribe({
      next: (booking) => {
        this.submitting.set(false);
        this.snackBar.open('Booking confirmed!', 'Close', { duration: 3000, panelClass: ['ps-snackbar-success'] });
        this.router.navigate(['/bookings', booking.id]);
      },
      error: (err: HttpErrorResponse) => {
        this.submitting.set(false);
        const msg = err.status === 409
          ? 'No free slot is available for that time window.'
          : (err.error?.message || 'Could not create booking. Please check your inputs.');
        this.snackBar.open(msg, 'Close', { duration: 4500, panelClass: ['ps-snackbar-error'] });
      }
    });
  }

  private buildDateRange(): { start: Date; end: Date } | null {
    const { date, startTime, endTime } = this.bookingForm.getRawValue();
    if (!date || !startTime || !endTime) return null;
    const tz = this.lot()?.timezone || 'Europe/Berlin';
    const start = this.zonedToUtcDate(date, startTime, tz);
    const end = this.zonedToUtcDate(date, endTime, tz);
    if (!start || !end) return null;
    return { start, end };
  }

  private zonedToUtcDate(dateStr: string, timeStr: string, timeZone: string): Date | null {
    const [year, month, day] = dateStr.split('-').map(Number);
    const [hour, minute] = timeStr.split(':').map(Number);
    if ([year, month, day, hour, minute].some((n) => Number.isNaN(n))) return null;

    const targetUtcMs = Date.UTC(year, month - 1, day, hour, minute, 0);
    let candidateMs = targetUtcMs;

    try {
      const fmt = new Intl.DateTimeFormat('en-CA', {
        timeZone,
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
        hourCycle: 'h23'
      });

      for (let i = 0; i < 2; i++) {
        const parts = fmt.formatToParts(new Date(candidateMs));
        const get = (t: string) => Number(parts.find((p) => p.type === t)?.value ?? 0);
        const zonedAsUtcMs = Date.UTC(
          get('year'),
          get('month') - 1,
          get('day'),
          get('hour'),
          get('minute'),
          get('second')
        );
        candidateMs += targetUtcMs - zonedAsUtcMs;
      }
      return new Date(candidateMs);
    } catch {
      const fallback = new Date(`${dateStr}T${timeStr}:00`);
      return Number.isNaN(fallback.getTime()) ? null : fallback;
    }
  }

  private defaultTomorrow(): string {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return d.toISOString().slice(0, 10);
  }
}

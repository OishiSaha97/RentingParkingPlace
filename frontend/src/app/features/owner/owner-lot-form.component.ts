import {
  AfterViewInit,
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  ViewChild,
  inject,
  signal
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { MatSlideToggleModule } from '@angular/material/slide-toggle';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { HttpErrorResponse } from '@angular/common/http';
import * as L from 'leaflet';
import { environment } from '../../../environments/environment';
import { LotImageResponse, SlotResponse, SlotType } from '../../core/models/lot.models';
import {
  formatTimezoneLabel,
  getAvailableTimezones,
  getBrowserTimezone,
  inferTimezoneFromCity
} from '../../core/utils/timezone.util';
import { OwnerLotService } from './owner-lot.service';

@Component({
  selector: 'app-owner-lot-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    FormsModule,
    RouterLink,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatCheckboxModule,
    MatButtonModule,
    MatIconModule,
    MatSelectModule,
    MatSlideToggleModule,
    MatProgressSpinnerModule,
    MatSnackBarModule
  ],
  template: `
    <div class="ps-container">
      <a mat-button routerLink="/owner/lots">
        <mat-icon>arrow_back</mat-icon>
        Back to My Lots
      </a>

      <h1>{{ isEdit() ? 'Edit Parking Lot' : 'Create Parking Lot' }}</h1>

      <div class="ps-form-grid">
        <mat-card class="ps-card">
          <h2>Lot Details</h2>
          <form [formGroup]="form" (ngSubmit)="onSubmit()" class="ps-form">
            <mat-form-field appearance="outline">
              <mat-label>Name</mat-label>
              <input matInput formControlName="name">
              @if (form.controls.name.invalid && form.controls.name.touched) {
                <mat-error>Name is required</mat-error>
              }
            </mat-form-field>

            <mat-form-field appearance="outline">
              <mat-label>Description</mat-label>
              <textarea matInput rows="3" formControlName="description"></textarea>
            </mat-form-field>

            <div class="ps-row">
              <mat-form-field appearance="outline">
                <mat-label>Address</mat-label>
                <input matInput formControlName="address">
              </mat-form-field>
              <mat-form-field appearance="outline">
                <mat-label>City</mat-label>
                <input matInput formControlName="city">
              </mat-form-field>
            </div>

            <div class="ps-row">
              <mat-form-field appearance="outline">
                <mat-label>Latitude</mat-label>
                <input matInput type="number" step="0.000001" formControlName="latitude">
              </mat-form-field>
              <mat-form-field appearance="outline">
                <mat-label>Longitude</mat-label>
                <input matInput type="number" step="0.000001" formControlName="longitude">
              </mat-form-field>
            </div>

            <div class="ps-map-hint">Click on the map to pick coordinates:</div>
            <div #pickerMap class="ps-picker-map"></div>

            <div class="ps-row">
              <mat-form-field appearance="outline">
                <mat-label>Price per hour (EUR)</mat-label>
                <input matInput type="number" step="0.1" formControlName="pricePerHour">
              </mat-form-field>

              @if (!isEdit()) {
                <mat-form-field appearance="outline">
                  <mat-label>Initial slots (1-200)</mat-label>
                  <input matInput type="number" formControlName="totalSlots">
                </mat-form-field>
              }
            </div>

            <div class="ps-checks">
              <mat-checkbox formControlName="open24h">Open 24 hours</mat-checkbox>
              <mat-checkbox formControlName="covered">Covered</mat-checkbox>
              <mat-checkbox formControlName="evCharging">EV Charging</mat-checkbox>
            </div>

            @if (!form.controls.open24h.value) {
              <div class="ps-row">
                <mat-form-field appearance="outline">
                  <mat-label>Opening time (HH:MM)</mat-label>
                  <input matInput type="time" formControlName="openingTime">
                </mat-form-field>
                <mat-form-field appearance="outline">
                  <mat-label>Closing time (HH:MM)</mat-label>
                  <input matInput type="time" formControlName="closingTime">
                </mat-form-field>
              </div>
            }

            <mat-form-field appearance="outline">
              <mat-label>Timezone (by place)</mat-label>
              <mat-select formControlName="timezone" (selectionChange)="timezoneManuallyChosen = true">
                @for (tz of timezones; track tz) {
                  <mat-option [value]="tz">{{ formatTimezoneLabel(tz) }}</mat-option>
                }
              </mat-select>
            </mat-form-field>

            <button mat-raised-button color="primary" type="submit" [disabled]="saving()" class="ps-submit-btn">
              @if (saving()) {
                <mat-spinner diameter="20"></mat-spinner>
              } @else {
                {{ isEdit() ? 'Save Changes' : 'Create Lot' }}
              }
            </button>
          </form>
        </mat-card>

        @if (isEdit() && lotId()) {
          <div class="ps-side-panels">
            <mat-card class="ps-card">
              <h2>Images ({{ images().length }}/5)</h2>
              <div class="ps-upload-row">
                <input type="file" accept=".jpg,.jpeg,.png,.webp" (change)="onFileSelected($event)" />
              </div>
              <div class="ps-image-grid">
                @for (img of images(); track img.id) {
                  <div class="ps-image-item">
                    <img [src]="img.url" [alt]="img.originalName" />
                    <button mat-icon-button color="warn" (click)="deleteImage(img.id)" aria-label="Delete image">
                      <mat-icon>delete</mat-icon>
                    </button>
                  </div>
                }
              </div>
            </mat-card>

            <mat-card class="ps-card">
              <div class="ps-slot-header">
                <h2>Slots ({{ slots().length }})</h2>
                <div class="ps-add-slot">
                  <mat-form-field appearance="outline" subscriptSizing="dynamic">
                    <mat-select [(ngModel)]="newSlotType" [ngModelOptions]="{ standalone: true }">
                      <mat-option value="STANDARD">STANDARD</mat-option>
                      <mat-option value="EV">EV</mat-option>
                      <mat-option value="DISABLED">DISABLED</mat-option>
                    </mat-select>
                  </mat-form-field>
                  <button mat-stroked-button color="primary" type="button" (click)="addSlot()">Add Slot</button>
                </div>
              </div>

              <div class="ps-slot-list">
                @for (slot of slots(); track slot.id) {
                  <div class="ps-slot-row">
                    <strong>{{ slot.slotNumber }}</strong>
                    <mat-form-field appearance="outline" subscriptSizing="dynamic" class="ps-slot-type">
                      <mat-select [value]="slot.type" (selectionChange)="updateSlotType(slot, $event.value)">
                        <mat-option value="STANDARD">STANDARD</mat-option>
                        <mat-option value="EV">EV</mat-option>
                        <mat-option value="DISABLED">DISABLED</mat-option>
                      </mat-select>
                    </mat-form-field>
                    <mat-slide-toggle
                      [checked]="slot.active"
                      (change)="toggleSlotActive(slot, $event.checked)"
                    >
                      Active
                    </mat-slide-toggle>
                  </div>
                }
              </div>
            </mat-card>
          </div>
        }
      </div>
    </div>
  `,
  styles: [`
    .ps-form-grid {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 24px;
      align-items: start;
    }
    .ps-card { padding: 20px; }
    .ps-form {
      display: flex;
      flex-direction: column;
      gap: 12px;
    }
    .ps-row {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 12px;
    }
    .ps-checks {
      display: flex;
      flex-wrap: wrap;
      gap: 16px;
    }
    .ps-map-hint { font-size: 13px; color: var(--ps-muted); }
    .ps-picker-map { height: 220px; border-radius: 8px; }
    .ps-side-panels { display: flex; flex-direction: column; gap: 20px; }
    .ps-upload-row { margin-bottom: 12px; }
    .ps-image-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(110px, 1fr));
      gap: 8px;
    }
    .ps-image-item {
      position: relative;
      img { width: 100%; height: 84px; object-fit: cover; border-radius: 8px; }
      button { position: absolute; top: 2px; right: 2px; background: rgba(255,255,255,0.85); }
    }
    .ps-slot-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 8px;
      margin-bottom: 12px;
    }
    .ps-add-slot { display: flex; gap: 8px; align-items: center; }
    .ps-slot-list { display: flex; flex-direction: column; gap: 8px; max-height: 360px; overflow-y: auto; }
    .ps-slot-row {
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 8px;
      padding: 6px 0;
      border-bottom: 1px solid var(--ps-border);
    }
    .ps-slot-type { width: 130px; }
    @media (max-width: 900px) {
      .ps-form-grid, .ps-row { grid-template-columns: 1fr; }
    }
  `]
})
export class OwnerLotFormComponent implements OnInit, AfterViewInit, OnDestroy {
  @ViewChild('pickerMap') pickerMapRef?: ElementRef<HTMLDivElement>;

  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly ownerLotService = inject(OwnerLotService);
  private readonly snackBar = inject(MatSnackBar);

  private map?: L.Map;
  private marker?: L.CircleMarker;

  readonly isEdit = signal(false);
  readonly lotId = signal<number | null>(null);
  readonly saving = signal(false);
  readonly images = signal<LotImageResponse[]>([]);
  readonly slots = signal<SlotResponse[]>([]);
  readonly timezones = getAvailableTimezones();
  readonly formatTimezoneLabel = formatTimezoneLabel;
  timezoneManuallyChosen = false;
  newSlotType: SlotType = 'STANDARD';

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required, Validators.maxLength(150)]],
    description: [''],
    address: ['', [Validators.required, Validators.maxLength(255)]],
    city: ['', [Validators.required, Validators.maxLength(100)]],
    latitude: [environment.defaultMapCenter.lat, [Validators.required, Validators.min(-90), Validators.max(90)]],
    longitude: [environment.defaultMapCenter.lng, [Validators.required, Validators.min(-180), Validators.max(180)]],
    pricePerHour: [2.5, [Validators.required, Validators.min(0.01)]],
    totalSlots: [10, [Validators.min(1), Validators.max(200)]],
    openingTime: ['08:00'],
    closingTime: ['20:00'],
    open24h: [false],
    covered: [false],
    evCharging: [false],
    timezone: [getBrowserTimezone(), [Validators.required]]
  });

  ngOnInit(): void {
    this.form.controls.city.valueChanges.subscribe((city) => {
      if (!this.isEdit() && !this.timezoneManuallyChosen) {
        const inferred = inferTimezoneFromCity(city, this.timezones);
        if (inferred) {
          this.form.controls.timezone.setValue(inferred);
        }
      }
    });

    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      const id = Number(idParam);
      this.isEdit.set(true);
      this.lotId.set(id);
      this.ownerLotService.getLot(id).subscribe({
        next: (lot) => {
          this.form.patchValue({
            name: lot.name,
            description: lot.description || '',
            address: lot.address,
            city: lot.city,
            latitude: lot.latitude,
            longitude: lot.longitude,
            pricePerHour: lot.pricePerHour,
            openingTime: lot.openingTime ? lot.openingTime.slice(0, 5) : '08:00',
            closingTime: lot.closingTime ? lot.closingTime.slice(0, 5) : '20:00',
            open24h: lot.open24h,
            covered: lot.covered,
            evCharging: lot.evCharging,
            timezone: lot.timezone
          });
          this.images.set(lot.images);
          this.updateMarker(lot.latitude, lot.longitude);
        },
        error: () => {
          this.snackBar.open('Could not load lot', 'Close', { duration: 3000, panelClass: ['ps-snackbar-error'] });
          this.router.navigate(['/owner/lots']);
        }
      });
      this.loadSlots(id);
    }
  }

  ngAfterViewInit(): void {
    if (!this.pickerMapRef) return;
    const lat = this.form.controls.latitude.value;
    const lng = this.form.controls.longitude.value;
    this.map = L.map(this.pickerMapRef.nativeElement).setView([lat, lng], 13);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap'
    }).addTo(this.map);
    this.updateMarker(lat, lng);

    this.map.on('click', (e: L.LeafletMouseEvent) => {
      const clickedLat = Number(e.latlng.lat.toFixed(6));
      const clickedLng = Number(e.latlng.lng.toFixed(6));
      this.form.patchValue({ latitude: clickedLat, longitude: clickedLng });
      this.updateMarker(clickedLat, clickedLng);
    });
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }

  private updateMarker(lat: number, lng: number): void {
    if (!this.map) return;
    if (this.marker) {
      this.marker.setLatLng([lat, lng]);
    } else {
      this.marker = L.circleMarker([lat, lng], {
        radius: 9,
        fillColor: '#2563EB',
        color: '#ffffff',
        weight: 2,
        fillOpacity: 1
      }).addTo(this.map);
    }
    this.map.setView([lat, lng], 13);
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      this.snackBar.open('Please fill in all required fields correctly.', 'Close', {
        duration: 3500,
        panelClass: ['ps-snackbar-error']
      });
      return;
    }

    const v = this.form.getRawValue();
    const openTime = v.open24h ? null : v.openingTime?.trim().slice(0, 5) || null;
    const closeTime = v.open24h ? null : v.closingTime?.trim().slice(0, 5) || null;

    if (!v.open24h) {
      if (!openTime || !closeTime) {
        this.snackBar.open('Opening and closing times are required for non-24h lots.', 'Close', {
          duration: 3500,
          panelClass: ['ps-snackbar-error']
        });
        return;
      }
      if (openTime >= closeTime) {
        this.snackBar.open('Opening time must be earlier than closing time.', 'Close', {
          duration: 3500,
          panelClass: ['ps-snackbar-error']
        });
        return;
      }
    }

    this.saving.set(true);
    const payload = {
      name: v.name.trim(),
      description: v.description?.trim() || undefined,
      address: v.address.trim(),
      city: v.city.trim(),
      latitude: v.latitude,
      longitude: v.longitude,
      pricePerHour: v.pricePerHour,
      totalSlots: this.isEdit() ? undefined : v.totalSlots,
      openingTime: openTime,
      closingTime: closeTime,
      open24h: v.open24h,
      covered: v.covered,
      evCharging: v.evCharging,
      timezone: v.timezone.trim()
    };

    const req$ = this.isEdit() && this.lotId()
      ? this.ownerLotService.updateLot(this.lotId()!, payload)
      : this.ownerLotService.createLot(payload);

    req$.subscribe({
      next: () => {
        this.saving.set(false);
        this.snackBar.open('Parking lot saved', 'Close', { duration: 3000, panelClass: ['ps-snackbar-success'] });
        this.router.navigate(['/owner/lots']);
      },
      error: (err: HttpErrorResponse) => {
        this.saving.set(false);
        const msg = err.error?.message || 'Failed to save parking lot.';
        this.snackBar.open(msg, 'Close', { duration: 4000, panelClass: ['ps-snackbar-error'] });
      }
    });
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    const id = this.lotId();
    if (!file || !id) return;

    this.ownerLotService.uploadImage(id, file).subscribe({
      next: (img) => {
        this.images.update((list) => [...list, img]);
        this.snackBar.open('Image uploaded', 'Close', { duration: 2500, panelClass: ['ps-snackbar-success'] });
      },
      error: (err: HttpErrorResponse) => {
        const msg = err.error?.message || 'Image upload failed.';
        this.snackBar.open(msg, 'Close', { duration: 4000, panelClass: ['ps-snackbar-error'] });
      }
    });
    input.value = '';
  }

  deleteImage(imageId: number): void {
    const id = this.lotId();
    if (!id) return;
    this.ownerLotService.deleteImage(id, imageId).subscribe({
      next: () => {
        this.images.update((list) => list.filter((i) => i.id !== imageId));
        this.snackBar.open('Image deleted', 'Close', { duration: 2500 });
      }
    });
  }

  private loadSlots(lotId: number): void {
    this.ownerLotService.listSlots(lotId).subscribe((s) => this.slots.set(s));
  }

  addSlot(): void {
    const id = this.lotId();
    if (!id) return;
    this.ownerLotService.addSlot(id, this.newSlotType).subscribe({
      next: (slot) => {
        this.slots.update((list) => [...list, slot]);
        this.snackBar.open(`Added ${slot.slotNumber}`, 'Close', { duration: 2500, panelClass: ['ps-snackbar-success'] });
      }
    });
  }

  updateSlotType(slot: SlotResponse, type: SlotType): void {
    this.ownerLotService.updateSlot(slot.id, { type }).subscribe({
      next: (updated) => {
        this.slots.update((list) => list.map((s) => (s.id === updated.id ? updated : s)));
      }
    });
  }

  toggleSlotActive(slot: SlotResponse, active: boolean): void {
    this.ownerLotService.updateSlot(slot.id, { active }).subscribe({
      next: (updated) => {
        this.slots.update((list) => list.map((s) => (s.id === updated.id ? updated : s)));
      },
      error: (err: HttpErrorResponse) => {
        const msg = err.status === 409
          ? 'Cannot deactivate slot with future active bookings.'
          : 'Could not update slot.';
        this.snackBar.open(msg, 'Close', { duration: 4000, panelClass: ['ps-snackbar-error'] });
        if (this.lotId()) this.loadSlots(this.lotId()!);
      }
    });
  }
}

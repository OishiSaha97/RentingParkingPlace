import {
  AfterViewInit,
  Component,
  ElementRef,
  OnDestroy,
  ViewChild,
  inject,
  signal
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatCardModule } from '@angular/material/card';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatChipsModule } from '@angular/material/chips';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import * as L from 'leaflet';
import { environment } from '../../../environments/environment';
import { LotSearchItemResponse } from '../../core/models/lot.models';
import { AuthService } from '../../core/services/auth.service';
import { LotService } from './lot.service';

@Component({
  selector: 'app-map-page',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    RouterLink,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatCheckboxModule,
    MatButtonModule,
    MatIconModule,
    MatCardModule,
    MatPaginatorModule,
    MatChipsModule,
    MatSnackBarModule
  ],
  template: `
    <div class="ps-map-toolbar">
      <div class="ps-search-row">
        <mat-form-field appearance="outline" class="ps-search-input" subscriptSizing="dynamic">
          <mat-icon matPrefix>search</mat-icon>
          <input
            matInput
            placeholder="Search lot name or city..."
            [(ngModel)]="q"
            (keyup.enter)="onFilterChange()"
            aria-label="Search parking lots"
          />
        </mat-form-field>

        <button mat-raised-button color="primary" (click)="onFilterChange()" type="button">
          Search
        </button>

        <button mat-stroked-button color="primary" (click)="useMyLocation()" type="button">
          <mat-icon>my_location</mat-icon>
          <span>Use my location</span>
        </button>

        <button mat-stroked-button (click)="showFilters.set(!showFilters())" type="button">
          <mat-icon>tune</mat-icon>
          <span>Filters</span>
        </button>
      </div>

      @if (showFilters()) {
        <div class="ps-filters-panel">
          <mat-form-field appearance="outline" subscriptSizing="dynamic">
            <mat-label>Radius (km)</mat-label>
            <mat-select [(ngModel)]="radiusKm" (selectionChange)="onFilterChange()">
              <mat-option [value]="1">1 km</mat-option>
              <mat-option [value]="5">5 km</mat-option>
              <mat-option [value]="10">10 km</mat-option>
              <mat-option [value]="25">25 km</mat-option>
              <mat-option [value]="50">50 km</mat-option>
            </mat-select>
          </mat-form-field>

          <mat-form-field appearance="outline" subscriptSizing="dynamic">
            <mat-label>Min EUR/h</mat-label>
            <input matInput type="number" min="0" step="0.5" [(ngModel)]="minPrice" (change)="onFilterChange()">
          </mat-form-field>

          <mat-form-field appearance="outline" subscriptSizing="dynamic">
            <mat-label>Max EUR/h</mat-label>
            <input matInput type="number" min="0" step="0.5" [(ngModel)]="maxPrice" (change)="onFilterChange()">
          </mat-form-field>

          <mat-checkbox [(ngModel)]="coveredOnly" (change)="onFilterChange()">Covered</mat-checkbox>
          <mat-checkbox [(ngModel)]="evOnly" (change)="onFilterChange()">EV Charging</mat-checkbox>
          <mat-checkbox [(ngModel)]="open24hOnly" (change)="onFilterChange()">24h Open</mat-checkbox>

          <button mat-button color="primary" (click)="resetFilters()" type="button">Reset</button>
        </div>
      }
    </div>

    <div class="ps-map-layout">
      <div class="ps-map-pane">
        <div #mapContainer class="ps-leaflet-map" aria-label="Parking lots map"></div>
      </div>

      <div #listPane class="ps-list-pane">
        <div class="ps-list-header">
          <span class="ps-count">{{ totalElements() }} lots found</span>
          <div class="ps-sort-controls">
            <mat-form-field appearance="outline" subscriptSizing="dynamic" class="ps-sort-field">
              <mat-label>Sort</mat-label>
              <mat-select [(ngModel)]="sort" (selectionChange)="onFilterChange()">
                <mat-option value="distance">Distance</mat-option>
                <mat-option value="price">Price</mat-option>
                <mat-option value="name">Name</mat-option>
              </mat-select>
            </mat-form-field>
            <button
              mat-icon-button
              (click)="toggleDir()"
              [attr.aria-label]="'Sort direction ' + dir"
              type="button"
            >
              <mat-icon>{{ dir === 'asc' ? 'arrow_upward' : 'arrow_downward' }}</mat-icon>
            </button>
          </div>
        </div>

        @if (loading()) {
          <div class="ps-skeleton-list">
            @for (i of [1, 2, 3]; track i) {
              <div class="ps-skeleton ps-card-skeleton"></div>
            }
          </div>
        } @else if (error()) {
          <mat-card class="ps-state-card">
            <mat-icon color="warn">error_outline</mat-icon>
            <p>{{ error() }}</p>
            <button mat-stroked-button color="primary" (click)="loadLots()">Retry</button>
          </mat-card>
        } @else if (lots().length === 0) {
          <mat-card class="ps-state-card">
            <mat-icon>local_parking</mat-icon>
            <p>No parking lots match your search criteria.</p>
            <button mat-stroked-button (click)="resetFilters()">Clear filters</button>
          </mat-card>
        } @else {
          <div class="ps-cards">
            @for (lot of lots(); track lot.id) {
              <mat-card
                [id]="'lot-card-' + lot.id"
                class="ps-lot-card"
                [class.selected]="selectedLotId() === lot.id"
                (click)="selectLot(lot)"
              >
                <div class="ps-lot-card-body">
                  @if (lot.mainImageUrl) {
                    <img [src]="lot.mainImageUrl" [alt]="lot.name" class="ps-lot-thumb" />
                  } @else {
                    <div class="ps-lot-thumb ps-thumb-placeholder">
                      <mat-icon>local_parking</mat-icon>
                    </div>
                  }

                  <div class="ps-lot-info">
                    <div class="ps-lot-title-row">
                      <h3>{{ lot.name }}</h3>
                      <span class="ps-price">{{ lot.pricePerHour | number:'1.2-2' }} EUR/h</span>
                    </div>
                    <p class="ps-lot-meta">{{ lot.address }}, {{ lot.city }} &bull; {{ lot.distanceKm | number:'1.1-2' }} km</p>

                    <div class="ps-badges">
                      @if (lot.covered) { <span class="ps-badge">Covered</span> }
                      @if (lot.evCharging) { <span class="ps-badge ev">EV</span> }
                      @if (lot.open24h) { <span class="ps-badge">24h</span> }
                      <span class="ps-availability" [ngClass]="availabilityClass(lot)">
                        {{ lot.availableSlotsNow }}/{{ lot.totalSlots }} free
                      </span>
                    </div>

                    @if (!auth.hasRole('ADMIN')) {
                      <div class="ps-card-actions">
                        <a
                          mat-raised-button
                          color="primary"
                          [routerLink]="['/lots', lot.id]"
                          (click)="$event.stopPropagation()"
                        >
                          {{ auth.hasRole('OWNER') ? 'View Details' : 'View & Book' }}
                        </a>
                      </div>
                    }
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
            aria-label="Parking lots pagination"
          ></mat-paginator>
        }
      </div>
    </div>
  `,
  styles: [`
    .ps-map-toolbar {
      background: var(--ps-surface);
      border-bottom: 1px solid var(--ps-border);
      padding: 12px 16px;
    }
    .ps-search-row {
      display: flex;
      flex-wrap: wrap;
      gap: 10px;
      align-items: center;
      max-width: 1280px;
      margin: 0 auto;
    }
    .ps-search-input {
      flex: 1 1 240px;
    }
    .ps-filters-panel {
      display: flex;
      flex-wrap: wrap;
      gap: 12px;
      align-items: center;
      max-width: 1280px;
      margin: 12px auto 0;
      padding-top: 12px;
      border-top: 1px solid var(--ps-border);
    }
    .ps-map-layout {
      display: grid;
      grid-template-columns: 1fr 480px;
      height: calc(100vh - 130px);
    }
    .ps-map-pane {
      position: relative;
      height: 100%;
    }
    .ps-leaflet-map {
      width: 100%;
      height: 100%;
    }
    .ps-list-pane {
      overflow-y: auto;
      padding: 16px;
      background: var(--ps-bg);
      border-left: 1px solid var(--ps-border);
      display: flex;
      flex-direction: column;
      gap: 12px;
    }
    .ps-list-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
    }
    .ps-count {
      font-weight: 600;
      font-size: 14px;
    }
    .ps-sort-controls {
      display: flex;
      align-items: center;
      gap: 4px;
    }
    .ps-sort-field {
      width: 130px;
    }
    .ps-cards {
      display: flex;
      flex-direction: column;
      gap: 12px;
    }
    .ps-lot-card {
      cursor: pointer;
      padding: 12px;
      transition: border-color 0.2s, box-shadow 0.2s;
    }
    .ps-lot-card.selected {
      border-color: var(--ps-primary);
      box-shadow: var(--ps-ring) !important;
    }
    .ps-lot-card-body {
      display: flex;
      gap: 12px;
    }
    .ps-lot-thumb {
      width: 88px;
      height: 88px;
      border-radius: 8px;
      object-fit: cover;
      flex-shrink: 0;
    }
    .ps-thumb-placeholder {
      background: var(--ps-surface-2);
      display: flex;
      align-items: center;
      justify-content: center;
      color: var(--ps-muted);
    }
    .ps-lot-info {
      flex: 1;
      min-width: 0;
    }
    .ps-lot-title-row {
      display: flex;
      justify-content: space-between;
      align-items: flex-start;
      gap: 8px;
      h3 {
        margin: 0;
        font-size: 15px;
        font-weight: 600;
      }
    }
    .ps-price {
      font-weight: 700;
      color: var(--ps-primary);
      white-space: nowrap;
      font-size: 14px;
    }
    .ps-lot-meta {
      margin: 4px 0 8px;
      font-size: 13px;
      color: var(--ps-muted);
    }
    .ps-badges {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      align-items: center;
      margin-bottom: 10px;
    }
    .ps-card-actions {
      display: flex;
      justify-content: flex-end;
    }
    .ps-skeleton-list {
      display: flex;
      flex-direction: column;
      gap: 12px;
    }
    .ps-card-skeleton {
      height: 112px;
    }
    .ps-state-card {
      padding: 32px 16px;
      text-align: center;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 8px;
    }
    @media (max-width: 900px) {
      .ps-map-layout {
        grid-template-columns: 1fr;
        grid-template-rows: 40vh 1fr;
        height: auto;
      }
      .ps-map-pane {
        height: 40vh;
      }
      .ps-list-pane {
        border-left: none;
        border-top: 1px solid var(--ps-border);
      }
    }
  `]
})
export class MapPageComponent implements AfterViewInit, OnDestroy {
  @ViewChild('mapContainer') mapContainer?: ElementRef<HTMLDivElement>;
  @ViewChild('listPane') listPane?: ElementRef<HTMLDivElement>;

  private readonly lotService = inject(LotService);
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  private readonly snackBar = inject(MatSnackBar);

  private map?: L.Map;
  private markersLayer?: L.LayerGroup;
  private markersById = new Map<number, L.CircleMarker>();

  readonly lots = signal<LotSearchItemResponse[]>([]);
  readonly totalElements = signal(0);
  readonly page = signal(0);
  readonly size = signal(10);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly selectedLotId = signal<number | null>(null);
  readonly showFilters = signal(false);

  lat = environment.defaultMapCenter.lat;
  lng = environment.defaultMapCenter.lng;
  radiusKm = 10;
  q = '';
  minPrice: number | null = null;
  maxPrice: number | null = null;
  coveredOnly = false;
  evOnly = false;
  open24hOnly = false;
  sort: 'distance' | 'price' | 'name' = 'distance';
  dir: 'asc' | 'desc' = 'asc';

  ngAfterViewInit(): void {
    this.initMap();
    this.loadLots();
  }

  ngOnDestroy(): void {
    this.map?.remove();
  }

  private initMap(): void {
    if (!this.mapContainer) return;
    this.map = L.map(this.mapContainer.nativeElement).setView(
      [this.lat, this.lng],
      environment.defaultMapCenter.zoom
    );

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap contributors'
    }).addTo(this.map);

    this.markersLayer = L.layerGroup().addTo(this.map);
  }

  loadLots(): void {
    this.loading.set(true);
    this.error.set(null);

    this.lotService.searchLots({
      lat: this.lat,
      lng: this.lng,
      radiusKm: this.radiusKm,
      q: this.q.trim() || undefined,
      minPrice: this.minPrice,
      maxPrice: this.maxPrice,
      covered: this.coveredOnly ? true : null,
      evCharging: this.evOnly ? true : null,
      open24h: this.open24hOnly ? true : null,
      sort: this.sort,
      dir: this.dir,
      page: this.page(),
      size: this.size()
    }).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.lots.set(res.content);
        this.totalElements.set(res.totalElements);
        this.renderMarkers(res.content);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Could not load parking lots. Please try again.');
      }
    });
  }

  private renderMarkers(items: LotSearchItemResponse[]): void {
    if (!this.markersLayer) return;
    this.markersLayer.clearLayers();
    this.markersById.clear();

    for (const lot of items) {
      const color = this.markerColor(lot);
      const marker = L.circleMarker([lot.latitude, lot.longitude], {
        radius: 10,
        fillColor: color,
        color: '#ffffff',
        weight: 2,
        opacity: 1,
        fillOpacity: 0.9
      });

      const actionHtml = !this.auth.hasRole('ADMIN')
        ? `<br><a href="/lots/${lot.id}" data-lot-id="${lot.id}" style="color:#2563EB;font-weight:600;">${this.auth.hasRole('OWNER') ? 'View Details' : 'View & Book'}</a>`
        : '';

      marker.bindPopup(
        `<strong>${this.escapeHtml(lot.name)}</strong><br>` +
        `${lot.pricePerHour.toFixed(2)} EUR/h &bull; ${lot.availableSlotsNow}/${lot.totalSlots} free` +
        actionHtml
      );
      marker.on('popupopen', (e) => {
        const link = e.popup.getElement()?.querySelector('a[data-lot-id]');
        link?.addEventListener('click', (ev) => {
          ev.preventDefault();
          this.router.navigate(['/lots', lot.id]);
        });
      });
      marker.on('click', () => {
        if (!this.auth.hasRole('ADMIN')) {
          this.router.navigate(['/lots', lot.id]);
          return;
        }
        this.selectedLotId.set(lot.id);
        this.lots.update((list) => [lot, ...list.filter((item) => item.id !== lot.id)]);
        this.listPane?.nativeElement.scrollTo({ top: 0, behavior: 'smooth' });
      });
      marker.addTo(this.markersLayer);
      this.markersById.set(lot.id, marker);
    }
  }

  selectLot(lot: LotSearchItemResponse): void {
    this.selectedLotId.set(lot.id);
    this.map?.setView([lot.latitude, lot.longitude], 15, { animate: true });
    this.markersById.get(lot.id)?.openPopup();
  }

  useMyLocation(): void {
    if (!navigator.geolocation) {
      this.snackBar.open('Geolocation is not supported. Using default city center.', 'Close', { duration: 3500 });
      return;
    }

    navigator.geolocation.getCurrentPosition(
      (pos) => {
        this.lat = pos.coords.latitude;
        this.lng = pos.coords.longitude;
        this.map?.setView([this.lat, this.lng], 14);
        this.page.set(0);
        this.loadLots();
      },
      () => {
        this.lat = environment.defaultMapCenter.lat;
        this.lng = environment.defaultMapCenter.lng;
        this.map?.setView([this.lat, this.lng], environment.defaultMapCenter.zoom);
        this.snackBar.open('Location permission denied. Showing default city center.', 'Close', { duration: 3500 });
        this.loadLots();
      }
    );
  }

  onFilterChange(): void {
    this.page.set(0);
    this.loadLots();
  }

  toggleDir(): void {
    this.dir = this.dir === 'asc' ? 'desc' : 'asc';
    this.onFilterChange();
  }

  resetFilters(): void {
    this.q = '';
    this.radiusKm = 10;
    this.minPrice = null;
    this.maxPrice = null;
    this.coveredOnly = false;
    this.evOnly = false;
    this.open24hOnly = false;
    this.sort = 'distance';
    this.dir = 'asc';
    this.onFilterChange();
  }

  onPage(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
    this.loadLots();
  }

  availabilityClass(lot: LotSearchItemResponse): string {
    if (lot.totalSlots === 0 || lot.availableSlotsNow === 0) return 'none';
    const ratio = lot.availableSlotsNow / lot.totalSlots;
    if (ratio > 0.5) return 'high';
    if (ratio >= 0.1) return 'med';
    return 'low';
  }

  private markerColor(lot: LotSearchItemResponse): string {
    if (lot.totalSlots === 0 || lot.availableSlotsNow === 0) return '#64748B';
    const ratio = lot.availableSlotsNow / lot.totalSlots;
    if (ratio > 0.5) return '#16A34A';
    if (ratio >= 0.1) return '#F59E0B';
    return '#DC2626';
  }

  private escapeHtml(text: string): string {
    return text.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
  }
}

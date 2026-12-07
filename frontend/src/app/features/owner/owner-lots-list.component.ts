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
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { HttpErrorResponse } from '@angular/common/http';
import { LotResponse, LotStatus } from '../../core/models/lot.models';
import { OwnerLotService } from './owner-lot.service';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';

@Component({
  selector: 'app-owner-lots-list',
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
    MatPaginatorModule,
    MatDialogModule,
    MatSnackBarModule
  ],
  template: `
    <div class="ps-container">
      <div class="ps-page-header">
        <div>
          <h1>My Parking Lots</h1>
          <p class="ps-muted">Create and manage your parking locations, images, and slots</p>
        </div>
        <a mat-raised-button color="primary" routerLink="/owner/lots/new">
          <mat-icon>add</mat-icon>
          New Lot
        </a>
      </div>

      <div class="ps-filter-bar">
        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Status</mat-label>
          <mat-select [(ngModel)]="statusFilter" (selectionChange)="onFilterChange()">
            <mat-option [value]="null">All</mat-option>
            <mat-option value="PENDING">Pending</mat-option>
            <mat-option value="APPROVED">Approved</mat-option>
            <mat-option value="REJECTED">Rejected</mat-option>
          </mat-select>
        </mat-form-field>
      </div>

      @if (loading()) {
        <div class="ps-skeleton" style="height: 180px;"></div>
      } @else if (error()) {
        <mat-card class="ps-empty-card">
          <p>{{ error() }}</p>
          <button mat-stroked-button (click)="loadLots()">Retry</button>
        </mat-card>
      } @else if (lots().length === 0) {
        <mat-card class="ps-empty-card">
          <mat-icon>local_parking</mat-icon>
          <p>You have no parking lots matching this filter.</p>
          <a mat-raised-button color="primary" routerLink="/owner/lots/new">Create your first lot</a>
        </mat-card>
      } @else {
        <div class="ps-lot-grid">
          @for (lot of lots(); track lot.id) {
            <mat-card class="ps-owner-lot-card">
              <div class="ps-card-top">
                <h3>{{ lot.name }}</h3>
                <span class="ps-status-chip" [ngClass]="lot.status.toLowerCase()">{{ lot.status }}</span>
              </div>
              <p class="ps-muted">{{ lot.address }}, {{ lot.city }}</p>
              <p class="ps-meta">{{ lot.pricePerHour | number:'1.2-2' }} EUR/h &bull; {{ lot.activeSlots }}/{{ lot.totalSlots }} active slots &bull; {{ lot.images.length }}/5 images</p>

              @if (lot.status === 'PENDING') {
                <div class="ps-pending-box">
                  Pending admin approval — not yet visible on the public map.
                </div>
              }

              @if (lot.hasPendingChanges) {
                <div class="ps-pending-box">
                  Pending edit approval — your previous approved details remain live until approved.
                </div>
              }

              @if (lot.status === 'REJECTED' && lot.rejectReason) {
                <div class="ps-reject-box">
                  <strong>Rejection reason:</strong> {{ lot.rejectReason }}
                </div>
              }

              <div class="ps-card-actions">
                <a mat-stroked-button color="primary" [routerLink]="['/owner/lots', lot.id, 'edit']">
                  <mat-icon>edit</mat-icon>
                  Edit / Slots / Images
                </a>
                <button mat-stroked-button color="warn" (click)="confirmDelete(lot)">
                  <mat-icon>delete</mat-icon>
                  Delete
                </button>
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
    .ps-page-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 12px;
      margin-bottom: 16px;
      h1 { margin: 0; }
    }
    .ps-muted { color: var(--ps-muted); margin: 4px 0; }
    .ps-filter-bar { margin-bottom: 16px; }
    .ps-lot-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(340px, 1fr));
      gap: 16px;
      margin-bottom: 16px;
    }
    .ps-owner-lot-card { padding: 20px; }
    .ps-card-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 8px;
      h3 { margin: 0; font-size: 17px; }
    }
    .ps-meta { font-size: 13px; margin: 8px 0 12px; }
    .ps-pending-box {
      background: var(--ps-warning-bg);
      border: 1px solid var(--ps-warning);
      color: var(--ps-warning-text);
      padding: 8px 12px;
      border-radius: var(--ps-radius-sm);
      font-size: 13px;
      margin-bottom: 12px;
    }
    .ps-reject-box {
      background: var(--ps-danger-bg);
      border: 1px solid var(--ps-danger);
      color: var(--ps-danger-text);
      padding: 8px 12px;
      border-radius: var(--ps-radius-sm);
      font-size: 13px;
      margin-bottom: 12px;
    }
    .ps-card-actions {
      display: flex;
      gap: 8px;
      flex-wrap: wrap;
    }
    .ps-empty-card {
      padding: 40px 16px;
      text-align: center;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 10px;
    }
  `]
})
export class OwnerLotsListComponent implements OnInit {
  private readonly ownerLotService = inject(OwnerLotService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  readonly lots = signal<LotResponse[]>([]);
  readonly totalElements = signal(0);
  readonly page = signal(0);
  readonly size = signal(10);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  statusFilter: LotStatus | null = null;

  ngOnInit(): void {
    this.loadLots();
  }

  loadLots(): void {
    this.loading.set(true);
    this.error.set(null);
    this.ownerLotService.listLots(this.statusFilter, this.page(), this.size()).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.lots.set(res.content);
        this.totalElements.set(res.totalElements);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Failed to load your parking lots.');
      }
    });
  }

  onFilterChange(): void {
    this.page.set(0);
    this.loadLots();
  }

  onPage(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
    this.loadLots();
  }

  confirmDelete(lot: LotResponse): void {
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: 'Delete Parking Lot',
        message: `Are you sure you want to delete "${lot.name}"?`,
        confirmText: 'Delete',
        warn: true
      }
    });

    ref.afterClosed().subscribe((confirmed) => {
      if (!confirmed) return;
      this.ownerLotService.deleteLot(lot.id).subscribe({
        next: () => {
          this.snackBar.open('Parking lot deleted', 'Close', { duration: 3000, panelClass: ['ps-snackbar-success'] });
          this.loadLots();
        },
        error: (err: HttpErrorResponse) => {
          const msg = err.status === 409
            ? 'Cannot delete lot with active or future bookings.'
            : 'Could not delete parking lot.';
          this.snackBar.open(msg, 'Close', { duration: 4000, panelClass: ['ps-snackbar-error'] });
        }
      });
    });
  }
}

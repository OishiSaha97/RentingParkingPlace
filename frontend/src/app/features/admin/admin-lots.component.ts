import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatTabsModule } from '@angular/material/tabs';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { LotResponse, LotStatus } from '../../core/models/lot.models';
import { AdminService } from './admin.service';
import { RejectDialogComponent } from './reject-dialog.component';
import { AdminLotDetailDialogComponent } from './admin-lot-detail-dialog.component';

@Component({
  selector: 'app-admin-lots',
  standalone: true,
  imports: [
    CommonModule,
    MatTabsModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatPaginatorModule,
    MatDialogModule,
    MatSnackBarModule
  ],
  template: `
    <div class="ps-container">
      <h1>Lot Approval Queue</h1>

      <mat-tab-group (selectedIndexChange)="onTabChange($event)">
        <mat-tab label="Pending"></mat-tab>
        <mat-tab label="Approved"></mat-tab>
        <mat-tab label="Rejected"></mat-tab>
      </mat-tab-group>

      <div class="ps-tab-content">
        @if (loading()) {
          <div class="ps-skeleton" style="height: 200px;"></div>
        } @else if (error()) {
          <mat-card class="ps-state-card">
            <p>{{ error() }}</p>
            <button mat-stroked-button (click)="loadLots()">Retry</button>
          </mat-card>
        } @else if (lots().length === 0) {
          <mat-card class="ps-state-card">
            <p>No {{ currentStatus().toLowerCase() }} lots found.</p>
          </mat-card>
        } @else {
          <div class="ps-admin-list">
            @for (lot of lots(); track lot.id) {
              <mat-card class="ps-admin-card">
                <div class="ps-left">
                  @if (lot.images.length > 0) {
                    <img [src]="lot.images[0].url" [alt]="lot.name" class="ps-thumb" />
                  } @else {
                    <div class="ps-thumb ps-thumb-placeholder">
                      <mat-icon>local_parking</mat-icon>
                    </div>
                  }
                  <div class="ps-info">
                    <div class="ps-title-row">
                      <h3>{{ lot.name }}</h3>
                      @if (lot.hasPendingChanges) {
                        <span class="ps-badge update">Pending Edit</span>
                      }
                    </div>
                    <p class="ps-muted">{{ lot.address }}, {{ lot.city }} &bull; Owner: {{ lot.ownerName }}</p>
                    <p class="ps-meta">
                      {{ lot.pricePerHour | number:'1.2-2' }} EUR/h &bull;
                      {{ lot.totalSlots }} slots &bull;
                      {{ lot.open24h ? '24/7' : (lot.openingTime + ' - ' + lot.closingTime) }}
                    </p>
                    @if (lot.rejectReason) {
                      <p class="ps-reason">Reason: {{ lot.rejectReason }}</p>
                    }
                  </div>
                </div>

                <div class="ps-actions">
                  <button mat-stroked-button (click)="viewDetails(lot)">
                    <mat-icon>visibility</mat-icon>
                    Details
                  </button>
                  @if (lot.status !== 'APPROVED' || lot.hasPendingChanges) {
                    <button mat-raised-button color="primary" (click)="approve(lot)">Approve</button>
                  }
                  @if (lot.status !== 'REJECTED' || lot.hasPendingChanges) {
                    <button mat-stroked-button color="warn" (click)="openReject(lot)">Reject</button>
                  }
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
    </div>
  `,
  styles: [`
    .ps-tab-content { margin-top: 16px; }
    .ps-admin-list { display: flex; flex-direction: column; gap: 12px; margin-bottom: 16px; }
    .ps-admin-card {
      padding: 16px 20px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      flex-wrap: wrap;
      gap: 16px;
    }
    .ps-left {
      display: flex;
      align-items: center;
      gap: 16px;
      flex: 1 1 320px;
      min-width: 0;
    }
    .ps-thumb {
      width: 72px; height: 72px; border-radius: 8px; object-fit: cover; flex-shrink: 0;
    }
    .ps-thumb-placeholder {
      background: #e2e8f0; display: flex; align-items: center; justify-content: center; color: var(--ps-muted);
    }
    .ps-info { text-align: left; }
    .ps-title-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; h3 { margin: 0; } }
    .ps-badge.update {
      font-size: 11px; font-weight: 600; padding: 2px 8px; border-radius: 999px;
      background: #fef3c7; color: #92400e;
    }
    .ps-muted { color: var(--ps-muted); margin: 4px 0 0; font-size: 13px; }
    .ps-meta { margin: 4px 0 0; font-size: 13px; }
    .ps-reason { color: var(--ps-danger); margin: 4px 0 0; font-size: 13px; }
    .ps-actions { display: flex; gap: 8px; flex-wrap: wrap; justify-content: flex-end; }
    .ps-state-card { padding: 32px; text-align: center; }
  `]
})
export class AdminLotsComponent implements OnInit {
  private readonly adminService = inject(AdminService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  private readonly statuses: LotStatus[] = ['PENDING', 'APPROVED', 'REJECTED'];

  readonly currentStatus = signal<LotStatus>('PENDING');
  readonly lots = signal<LotResponse[]>([]);
  readonly totalElements = signal(0);
  readonly page = signal(0);
  readonly size = signal(10);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.loadLots();
  }

  onTabChange(index: number): void {
    this.currentStatus.set(this.statuses[index] ?? 'PENDING');
    this.page.set(0);
    this.loadLots();
  }

  loadLots(): void {
    this.loading.set(true);
    this.error.set(null);
    this.adminService.listLots(this.currentStatus(), this.page(), this.size()).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.lots.set(res.content);
        this.totalElements.set(res.totalElements);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Failed to load lots.');
      }
    });
  }

  onPage(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
    this.loadLots();
  }

  viewDetails(lot: LotResponse): void {
    this.dialog.open(AdminLotDetailDialogComponent, {
      data: lot,
      width: '560px'
    });
  }

  approve(lot: LotResponse): void {
    this.adminService.approveLot(lot.id).subscribe({
      next: () => {
        this.snackBar.open(`Approved "${lot.name}"`, 'Close', { duration: 3000, panelClass: ['ps-snackbar-success'] });
        this.loadLots();
      }
    });
  }

  openReject(lot: LotResponse): void {
    const ref = this.dialog.open(RejectDialogComponent, { width: '400px' });
    ref.afterClosed().subscribe((reason: string | null) => {
      if (!reason) return;
      this.adminService.rejectLot(lot.id, reason).subscribe({
        next: () => {
          this.snackBar.open(`Rejected "${lot.name}"`, 'Close', { duration: 3000 });
          this.loadLots();
        }
      });
    });
  }
}

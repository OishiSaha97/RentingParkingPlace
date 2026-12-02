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
                <div>
                  <h3>{{ lot.name }}</h3>
                  <p class="ps-muted">{{ lot.address }}, {{ lot.city }} &bull; Owner: {{ lot.ownerName }}</p>
                  <p class="ps-meta">{{ lot.pricePerHour | number:'1.2-2' }} EUR/h &bull; {{ lot.totalSlots }} slots</p>
                  @if (lot.rejectReason) {
                    <p class="ps-reason">Reason: {{ lot.rejectReason }}</p>
                  }
                </div>
                <div class="ps-actions">
                  @if (lot.status !== 'APPROVED') {
                    <button mat-raised-button color="primary" (click)="approve(lot)">Approve</button>
                  }
                  @if (lot.status !== 'REJECTED') {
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
      gap: 12px;
      h3 { margin: 0 0 4px; }
    }
    .ps-muted { color: var(--ps-muted); margin: 0; font-size: 13px; }
    .ps-meta { margin: 6px 0 0; font-size: 13px; }
    .ps-reason { color: var(--ps-danger); margin: 6px 0 0; font-size: 13px; }
    .ps-actions { display: flex; gap: 8px; }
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

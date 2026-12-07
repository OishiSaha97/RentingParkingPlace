import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { LotResponse } from '../../core/models/lot.models';

@Component({
  selector: 'app-admin-lot-detail-dialog',
  standalone: true,
  imports: [CommonModule, MatDialogModule, MatButtonModule, MatIconModule],
  template: `
    <h2 mat-dialog-title>{{ lot.name }}</h2>
    <mat-dialog-content class="ps-dialog-content">
      <div class="ps-detail-row">
        <strong>Owner:</strong> {{ lot.ownerName }}
      </div>
      <div class="ps-detail-row">
        <strong>Address:</strong> {{ lot.address }}, {{ lot.city }}
      </div>
      <div class="ps-detail-row">
        <strong>Coordinates:</strong> {{ lot.latitude }}, {{ lot.longitude }}
      </div>
      <div class="ps-detail-row">
        <strong>Price:</strong> {{ lot.pricePerHour | number:'1.2-2' }} EUR/h
      </div>
      <div class="ps-detail-row">
        <strong>Hours:</strong>
        @if (lot.open24h) {
          Open 24/7 ({{ lot.timezone }})
        } @else {
          {{ lot.openingTime }} - {{ lot.closingTime }} ({{ lot.timezone }})
        }
      </div>
      <div class="ps-detail-row">
        <strong>Features:</strong>
        {{ lot.covered ? 'Covered' : 'Open air' }} &bull;
        {{ lot.evCharging ? 'EV Charging' : 'No EV' }} &bull;
        {{ lot.activeSlots }}/{{ lot.totalSlots }} active slots
      </div>
      @if (lot.description) {
        <div class="ps-detail-row">
          <strong>Description:</strong> {{ lot.description }}
        </div>
      }

      @if (lot.hasPendingChanges && lot.pendingChanges; as pc) {
        <div class="ps-pending-diff">
          <strong>Proposed Changes (Pending Approval):</strong>
          <div>Name: {{ pc.name }}</div>
          <div>Address: {{ pc.address }}, {{ pc.city }}</div>
          <div>Coordinates: {{ pc.latitude }}, {{ pc.longitude }}</div>
          <div>Price: {{ pc.pricePerHour | number:'1.2-2' }} EUR/h</div>
          <div>Hours: {{ pc.open24h ? '24/7' : (pc.openingTime + ' - ' + pc.closingTime) }} ({{ pc.timezone }})</div>
          <div>Features: {{ pc.covered ? 'Covered' : 'Open air' }} &bull; {{ pc.evCharging ? 'EV Charging' : 'No EV' }}</div>
          @if (pc.description) {
            <div>Description: {{ pc.description }}</div>
          }
        </div>
      }

      @if (lot.images.length > 0) {
        <div class="ps-gallery">
          @for (img of lot.images; track img.id) {
            <img [src]="img.url" [alt]="img.originalName" />
          }
        </div>
      } @else {
        <p class="ps-muted">No images uploaded.</p>
      }
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button (click)="dialogRef.close()">Close</button>
    </mat-dialog-actions>
  `,
  styles: [`
    .ps-dialog-content { display: flex; flex-direction: column; gap: 8px; min-width: 320px; max-width: 560px; }
    .ps-detail-row { font-size: 14px; line-height: 1.5; }
    .ps-pending-diff {
      margin-top: 8px; padding: 12px; border-radius: 8px;
      background: #fffbeb; border: 1px solid #fde68a; font-size: 13px;
      display: flex; flex-direction: column; gap: 4px;
    }
    .ps-gallery {
      display: grid; grid-template-columns: repeat(auto-fill, minmax(110px, 1fr)); gap: 8px; margin-top: 8px;
      img { width: 100%; height: 80px; object-fit: cover; border-radius: 8px; }
    }
    .ps-muted { color: var(--ps-muted); font-size: 13px; }
  `]
})
export class AdminLotDetailDialogComponent {
  readonly dialogRef = inject(MatDialogRef<AdminLotDetailDialogComponent>);
  readonly lot = inject<LotResponse>(MAT_DIALOG_DATA);
}

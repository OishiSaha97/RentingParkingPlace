import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatDialogModule, MatDialogRef } from '@angular/material/dialog';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'app-reject-dialog',
  standalone: true,
  imports: [FormsModule, MatDialogModule, MatFormFieldModule, MatInputModule, MatButtonModule],
  template: `
    <h2 mat-dialog-title>Reject Parking Lot</h2>
    <mat-dialog-content>
      <mat-form-field appearance="outline" style="width: 100%; margin-top: 8px;">
        <mat-label>Rejection reason</mat-label>
        <textarea matInput rows="3" [(ngModel)]="reason" required></textarea>
      </mat-form-field>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button (click)="dialogRef.close(null)">Cancel</button>
      <button mat-raised-button color="warn" [disabled]="!reason.trim()" (click)="dialogRef.close(reason.trim())">
        Reject
      </button>
    </mat-dialog-actions>
  `
})
export class RejectDialogComponent {
  readonly dialogRef = inject(MatDialogRef<RejectDialogComponent>);
  reason = '';
}

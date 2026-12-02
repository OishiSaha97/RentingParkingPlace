import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatButtonModule } from '@angular/material/button';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatDialog, MatDialogModule } from '@angular/material/dialog';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { Role, User } from '../../core/models/auth.models';
import { AdminService } from './admin.service';
import { ConfirmDialogComponent } from '../../shared/components/confirm-dialog.component';

@Component({
  selector: 'app-admin-users',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatButtonModule,
    MatPaginatorModule,
    MatDialogModule,
    MatSnackBarModule
  ],
  template: `
    <div class="ps-container">
      <h1>User Management</h1>

      <div class="ps-filters">
        <mat-form-field appearance="outline" subscriptSizing="dynamic" class="ps-search">
          <mat-label>Search name or email</mat-label>
          <input matInput [(ngModel)]="q" (keyup.enter)="onFilterChange()">
        </mat-form-field>

        <mat-form-field appearance="outline" subscriptSizing="dynamic">
          <mat-label>Role</mat-label>
          <mat-select [(ngModel)]="role" (selectionChange)="onFilterChange()">
            <mat-option [value]="null">All Roles</mat-option>
            <mat-option value="DRIVER">DRIVER</mat-option>
            <mat-option value="OWNER">OWNER</mat-option>
            <mat-option value="ADMIN">ADMIN</mat-option>
          </mat-select>
        </mat-form-field>

        <button mat-raised-button color="primary" (click)="onFilterChange()">Search</button>
      </div>

      @if (loading()) {
        <div class="ps-skeleton" style="height: 220px;"></div>
      } @else if (error()) {
        <mat-card class="ps-state-card">
          <p>{{ error() }}</p>
          <button mat-stroked-button (click)="loadUsers()">Retry</button>
        </mat-card>
      } @else if (users().length === 0) {
        <mat-card class="ps-state-card">
          <p>No users match your search.</p>
        </mat-card>
      } @else {
        <mat-card class="ps-table-card">
          <div class="ps-table-wrap">
            <table class="ps-table">
              <thead>
                <tr>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Role</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                @for (u of users(); track u.id) {
                  <tr>
                    <td>{{ u.fullName }}</td>
                    <td>{{ u.email }}</td>
                    <td>{{ u.role }}</td>
                    <td>
                      <span class="ps-badge" [class.disabled]="!u.enabled">
                        {{ u.enabled ? 'Active' : 'Disabled' }}
                      </span>
                    </td>
                    <td>
                      <button
                        mat-stroked-button
                        [color]="u.enabled ? 'warn' : 'primary'"
                        (click)="toggleUser(u)"
                      >
                        {{ u.enabled ? 'Disable' : 'Enable' }}
                      </button>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </mat-card>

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
    .ps-filters { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; margin-bottom: 16px; }
    .ps-search { flex: 1 1 240px; max-width: 360px; }
    .ps-table-card { padding: 8px 16px; margin-bottom: 16px; }
    .ps-table-wrap { overflow-x: auto; }
    .ps-table {
      width: 100%; border-collapse: collapse; font-size: 14px;
      th, td { text-align: left; padding: 12px 10px; border-bottom: 1px solid var(--ps-border); }
      th { color: var(--ps-muted); font-size: 12px; text-transform: uppercase; }
    }
    .ps-badge {
      font-size: 12px; font-weight: 600; padding: 3px 10px; border-radius: 999px;
      background: #dcfce7; color: #166534;
      &.disabled { background: #fee2e2; color: #991b1b; }
    }
    .ps-state-card { padding: 32px; text-align: center; }
  `]
})
export class AdminUsersComponent implements OnInit {
  private readonly adminService = inject(AdminService);
  private readonly dialog = inject(MatDialog);
  private readonly snackBar = inject(MatSnackBar);

  readonly users = signal<User[]>([]);
  readonly totalElements = signal(0);
  readonly page = signal(0);
  readonly size = signal(10);
  readonly loading = signal(true);
  readonly error = signal<string | null>(null);

  q = '';
  role: Role | null = null;

  ngOnInit(): void {
    this.loadUsers();
  }

  loadUsers(): void {
    this.loading.set(true);
    this.error.set(null);
    this.adminService.listUsers(this.q.trim() || undefined, this.role, this.page(), this.size()).subscribe({
      next: (res) => {
        this.loading.set(false);
        this.users.set(res.content);
        this.totalElements.set(res.totalElements);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Failed to load users.');
      }
    });
  }

  onFilterChange(): void {
    this.page.set(0);
    this.loadUsers();
  }

  onPage(event: PageEvent): void {
    this.page.set(event.pageIndex);
    this.size.set(event.pageSize);
    this.loadUsers();
  }

  toggleUser(user: User): void {
    const nextState = !user.enabled;
    const action = nextState ? 'Enable' : 'Disable';
    const ref = this.dialog.open(ConfirmDialogComponent, {
      data: {
        title: `${action} User`,
        message: `${action} account for ${user.email}?`,
        confirmText: action,
        warn: !nextState
      }
    });

    ref.afterClosed().subscribe((confirmed) => {
      if (!confirmed) return;
      this.adminService.updateUserStatus(user.id, nextState).subscribe({
        next: (updated) => {
          this.users.update((list) => list.map((u) => (u.id === updated.id ? updated : u)));
          this.snackBar.open(`User ${nextState ? 'enabled' : 'disabled'}`, 'Close', {
            duration: 3000,
            panelClass: ['ps-snackbar-success']
          });
        }
      });
    });
  }
}

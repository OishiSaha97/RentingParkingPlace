import { Routes } from '@angular/router';
import { LayoutComponent } from './core/layout/layout.component';
import { authGuard } from './core/guards/auth.guard';
import { roleGuard } from './core/guards/role.guard';

export const routes: Routes = [
  {
    path: '',
    component: LayoutComponent,
    children: [
      {
        path: '',
        loadComponent: () => import('./features/map/map-page.component').then((m) => m.MapPageComponent)
      },
      {
        path: 'lots/:id',
        loadComponent: () => import('./features/lots/lot-detail.component').then((m) => m.LotDetailComponent)
      },
      {
        path: 'bookings',
        canActivate: [authGuard, roleGuard(['DRIVER'])],
        loadComponent: () => import('./features/bookings/my-bookings.component').then((m) => m.MyBookingsComponent)
      },
      {
        path: 'bookings/:id',
        canActivate: [authGuard, roleGuard(['DRIVER'])],
        loadComponent: () => import('./features/bookings/booking-detail.component').then((m) => m.BookingDetailComponent)
      },
      {
        path: 'login',
        loadComponent: () => import('./features/auth/login.component').then((m) => m.LoginComponent)
      },
      {
        path: 'register',
        loadComponent: () => import('./features/auth/register.component').then((m) => m.RegisterComponent)
      },
      {
        path: 'forgot-password',
        loadComponent: () => import('./features/auth/forgot-password.component').then((m) => m.ForgotPasswordComponent)
      },
      {
        path: 'owner',
        canActivate: [authGuard, roleGuard(['OWNER'])],
        loadComponent: () => import('./features/owner/owner-dashboard.component').then((m) => m.OwnerDashboardComponent)
      },
      {
        path: 'owner/lots',
        canActivate: [authGuard, roleGuard(['OWNER'])],
        loadComponent: () => import('./features/owner/owner-lots-list.component').then((m) => m.OwnerLotsListComponent)
      },
      {
        path: 'owner/lots/new',
        canActivate: [authGuard, roleGuard(['OWNER'])],
        loadComponent: () => import('./features/owner/owner-lot-form.component').then((m) => m.OwnerLotFormComponent)
      },
      {
        path: 'owner/lots/:id/edit',
        canActivate: [authGuard, roleGuard(['OWNER'])],
        loadComponent: () => import('./features/owner/owner-lot-form.component').then((m) => m.OwnerLotFormComponent)
      },
      {
        path: 'owner/bookings',
        canActivate: [authGuard, roleGuard(['OWNER'])],
        loadComponent: () => import('./features/owner/owner-bookings.component').then((m) => m.OwnerBookingsComponent)
      },
      {
        path: 'owner/check-in',
        canActivate: [authGuard, roleGuard(['OWNER'])],
        loadComponent: () => import('./features/owner/owner-check-in.component').then((m) => m.OwnerCheckInComponent)
      },
      {
        path: 'admin',
        redirectTo: 'admin/lots',
        pathMatch: 'full'
      },
      {
        path: 'admin/lots',
        canActivate: [authGuard, roleGuard(['ADMIN'])],
        loadComponent: () => import('./features/admin/admin-lots.component').then((m) => m.AdminLotsComponent)
      },
      {
        path: 'admin/users',
        canActivate: [authGuard, roleGuard(['ADMIN'])],
        loadComponent: () => import('./features/admin/admin-users.component').then((m) => m.AdminUsersComponent)
      },
      {
        path: 'forbidden',
        loadComponent: () => import('./shared/components/forbidden.component').then((m) => m.ForbiddenComponent)
      },
      {
        path: 'not-found',
        loadComponent: () => import('./shared/components/not-found.component').then((m) => m.NotFoundComponent)
      },
      {
        path: '**',
        redirectTo: 'not-found'
      }
    ]
  }
];

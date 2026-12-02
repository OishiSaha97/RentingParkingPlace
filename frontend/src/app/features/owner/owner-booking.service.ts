import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page } from '../../core/models/auth.models';
import { BookingResponse, BookingStatus } from '../../core/models/booking.models';

export interface OwnerDashboardResponse {
  bookingsToday: number;
  activeNow: number;
  upcoming: number;
  revenue: number;
  occupancyLast7DaysPercent: number;
}

@Injectable({ providedIn: 'root' })
export class OwnerBookingService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/owner`;

  getDashboard(): Observable<OwnerDashboardResponse> {
    return this.http.get<OwnerDashboardResponse>(`${this.baseUrl}/dashboard`);
  }

  listBookings(options: {
    lotId?: number | null;
    status?: BookingStatus | null;
    date?: string | null;
    page?: number;
    size?: number;
  }): Observable<Page<BookingResponse>> {
    let params = new HttpParams()
      .set('page', options.page ?? 0)
      .set('size', options.size ?? 10);

    if (options.lotId != null) params = params.set('lotId', options.lotId);
    if (options.status) params = params.set('status', options.status);
    if (options.date) params = params.set('date', options.date);

    return this.http.get<Page<BookingResponse>>(`${this.baseUrl}/bookings`, { params });
  }

  checkIn(bookingCode: string): Observable<BookingResponse> {
    return this.http.post<BookingResponse>(`${this.baseUrl}/bookings/check-in`, { bookingCode });
  }
}

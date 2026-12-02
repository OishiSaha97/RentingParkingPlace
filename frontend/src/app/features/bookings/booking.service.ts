import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page } from '../../core/models/auth.models';
import {
  BookingRequest,
  BookingResponse,
  BookingStatus
} from '../../core/models/booking.models';

@Injectable({ providedIn: 'root' })
export class BookingService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/bookings`;

  createBooking(req: BookingRequest): Observable<BookingResponse> {
    return this.http.post<BookingResponse>(this.baseUrl, req);
  }

  getMyBookings(options: {
    status?: BookingStatus | null;
    from?: string;
    to?: string;
    sort?: 'startTime' | 'createdAt';
    dir?: 'asc' | 'desc';
    page?: number;
    size?: number;
  }): Observable<Page<BookingResponse>> {
    let params = new HttpParams()
      .set('page', options.page ?? 0)
      .set('size', options.size ?? 10)
      .set('sort', options.sort ?? 'startTime')
      .set('dir', options.dir ?? 'desc');

    if (options.status) params = params.set('status', options.status);
    if (options.from) params = params.set('from', options.from);
    if (options.to) params = params.set('to', options.to);

    return this.http.get<Page<BookingResponse>>(`${this.baseUrl}/my`, { params });
  }

  getBooking(id: number): Observable<BookingResponse> {
    return this.http.get<BookingResponse>(`${this.baseUrl}/${id}`);
  }

  cancelBooking(id: number): Observable<BookingResponse> {
    return this.http.post<BookingResponse>(`${this.baseUrl}/${id}/cancel`, {});
  }

  getQrBlob(id: number): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/${id}/qr`, { responseType: 'blob' });
  }

  calculatePrice(pricePerHour: number, start: Date, end: Date): number {
    const diffMs = end.getTime() - start.getTime();
    if (diffMs <= 0) return 0;
    const minutes = Math.floor(diffMs / 60000);
    const startedHours = Math.ceil(minutes / 60);
    return Number((pricePerHour * startedHours).toFixed(2));
  }
}

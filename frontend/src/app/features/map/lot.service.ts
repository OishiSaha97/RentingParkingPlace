import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page } from '../../core/models/auth.models';
import { AvailabilityResponse } from '../../core/models/booking.models';
import {
  LotDetailResponse,
  LotSearchItemResponse,
  LotSearchParams
} from '../../core/models/lot.models';

@Injectable({ providedIn: 'root' })
export class LotService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/lots`;

  searchLots(params: LotSearchParams): Observable<Page<LotSearchItemResponse>> {
    let httpParams = new HttpParams()
      .set('lat', params.lat.toString())
      .set('lng', params.lng.toString());

    if (params.radiusKm != null) httpParams = httpParams.set('radiusKm', params.radiusKm.toString());
    if (params.q) httpParams = httpParams.set('q', params.q);
    if (params.minPrice != null && !Number.isNaN(params.minPrice)) httpParams = httpParams.set('minPrice', params.minPrice.toString());
    if (params.maxPrice != null && !Number.isNaN(params.maxPrice)) httpParams = httpParams.set('maxPrice', params.maxPrice.toString());
    if (params.covered != null) httpParams = httpParams.set('covered', params.covered.toString());
    if (params.evCharging != null) httpParams = httpParams.set('evCharging', params.evCharging.toString());
    if (params.open24h != null) httpParams = httpParams.set('open24h', params.open24h.toString());
    if (params.sort) httpParams = httpParams.set('sort', params.sort);
    if (params.dir) httpParams = httpParams.set('dir', params.dir);
    if (params.page != null) httpParams = httpParams.set('page', params.page.toString());
    if (params.size != null) httpParams = httpParams.set('size', params.size.toString());

    return this.http.get<Page<LotSearchItemResponse>>(this.baseUrl, { params: httpParams });
  }

  getLotDetail(id: number): Observable<LotDetailResponse> {
    return this.http.get<LotDetailResponse>(`${this.baseUrl}/${id}`);
  }

  checkAvailability(id: number, start: string, end: string): Observable<AvailabilityResponse> {
    const params = new HttpParams().set('start', start).set('end', end);
    return this.http.get<AvailabilityResponse>(`${this.baseUrl}/${id}/availability`, { params });
  }
}

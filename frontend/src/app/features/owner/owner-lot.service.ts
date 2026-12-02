import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page } from '../../core/models/auth.models';
import {
  LotImageResponse,
  LotRequest,
  LotResponse,
  LotStatus,
  SlotResponse,
  SlotType
} from '../../core/models/lot.models';

@Injectable({ providedIn: 'root' })
export class OwnerLotService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/owner`;

  listLots(status?: LotStatus | null, page = 0, size = 10): Observable<Page<LotResponse>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (status) params = params.set('status', status);
    return this.http.get<Page<LotResponse>>(`${this.baseUrl}/lots`, { params });
  }

  getLot(id: number): Observable<LotResponse> {
    return this.http.get<LotResponse>(`${this.baseUrl}/lots/${id}`);
  }

  createLot(req: LotRequest): Observable<LotResponse> {
    return this.http.post<LotResponse>(`${this.baseUrl}/lots`, req);
  }

  updateLot(id: number, req: LotRequest): Observable<LotResponse> {
    return this.http.put<LotResponse>(`${this.baseUrl}/lots/${id}`, req);
  }

  deleteLot(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/lots/${id}`);
  }

  uploadImage(lotId: number, file: File): Observable<LotImageResponse> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<LotImageResponse>(`${this.baseUrl}/lots/${lotId}/images`, formData);
  }

  deleteImage(lotId: number, imageId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/lots/${lotId}/images/${imageId}`);
  }

  listSlots(lotId: number): Observable<SlotResponse[]> {
    return this.http.get<SlotResponse[]>(`${this.baseUrl}/lots/${lotId}/slots`);
  }

  addSlot(lotId: number, type: SlotType): Observable<SlotResponse> {
    return this.http.post<SlotResponse>(`${this.baseUrl}/lots/${lotId}/slots`, { type });
  }

  updateSlot(slotId: number, payload: { type?: SlotType; active?: boolean }): Observable<SlotResponse> {
    return this.http.patch<SlotResponse>(`${this.baseUrl}/slots/${slotId}`, payload);
  }
}

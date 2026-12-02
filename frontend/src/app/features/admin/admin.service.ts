import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Page, Role, User } from '../../core/models/auth.models';
import { LotResponse, LotStatus } from '../../core/models/lot.models';

@Injectable({ providedIn: 'root' })
export class AdminService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/admin`;

  listLots(status: LotStatus = 'PENDING', page = 0, size = 10): Observable<Page<LotResponse>> {
    const params = new HttpParams().set('status', status).set('page', page).set('size', size);
    return this.http.get<Page<LotResponse>>(`${this.baseUrl}/lots`, { params });
  }

  approveLot(id: number): Observable<LotResponse> {
    return this.http.patch<LotResponse>(`${this.baseUrl}/lots/${id}/approve`, {});
  }

  rejectLot(id: number, reason: string): Observable<LotResponse> {
    return this.http.patch<LotResponse>(`${this.baseUrl}/lots/${id}/reject`, { reason });
  }

  listUsers(q?: string, role?: Role | null, page = 0, size = 10): Observable<Page<User>> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (q) params = params.set('q', q);
    if (role) params = params.set('role', role);
    return this.http.get<Page<User>>(`${this.baseUrl}/users`, { params });
  }

  updateUserStatus(id: number, enabled: boolean): Observable<User> {
    return this.http.patch<User>(`${this.baseUrl}/users/${id}/status`, { enabled });
  }
}

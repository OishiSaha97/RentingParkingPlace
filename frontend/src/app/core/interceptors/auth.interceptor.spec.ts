import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';
import { authInterceptor, resetRefreshState } from './auth.interceptor';
import { TokenStorageService } from '../services/token-storage.service';
import { AuthResponse } from '../models/auth.models';

describe('authInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  let storage: TokenStorageService;
  let router: Router;

  const mockUser = {
    id: 1,
    fullName: 'Driver One',
    email: 'driver1@parking.test',
    role: 'DRIVER' as const,
    enabled: true,
    createdAt: '2026-12-01T10:00:00Z'
  };

  beforeEach(() => {
    localStorage.clear();
    resetRefreshState();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
        provideRouter([])
      ]
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
    storage = TestBed.inject(TokenStorageService);
    router = TestBed.inject(Router);
    spyOn(router, 'navigate');
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
    resetRefreshState();
  });

  it('should attach Bearer token to API requests', () => {
    storage.saveSession('token-abc', 'ref-abc', mockUser);
    http.get('/api/v1/bookings/my').subscribe();

    const req = httpMock.expectOne('/api/v1/bookings/my');
    expect(req.request.headers.get('Authorization')).toBe('Bearer token-abc');
    req.flush([]);
  });

  it('should refresh token once and retry parallel 401 requests', () => {
    storage.saveSession('expired-token', 'old-refresh', mockUser);

    let res1: unknown;
    let res2: unknown;
    http.get('/api/v1/bookings/1').subscribe((r) => (res1 = r));
    http.get('/api/v1/bookings/2').subscribe((r) => (res2 = r));

    const first1 = httpMock.expectOne('/api/v1/bookings/1');
    const first2 = httpMock.expectOne('/api/v1/bookings/2');
    first1.flush({}, { status: 401, statusText: 'Unauthorized' });
    first2.flush({}, { status: 401, statusText: 'Unauthorized' });

    const refreshReq = httpMock.expectOne('/api/v1/auth/refresh');
    const refreshed: AuthResponse = {
      accessToken: 'new-token',
      refreshToken: 'new-refresh',
      user: mockUser
    };
    refreshReq.flush(refreshed);

    const retry1 = httpMock.expectOne('/api/v1/bookings/1');
    const retry2 = httpMock.expectOne('/api/v1/bookings/2');
    expect(retry1.request.headers.get('Authorization')).toBe('Bearer new-token');
    expect(retry2.request.headers.get('Authorization')).toBe('Bearer new-token');
    retry1.flush({ id: 1 });
    retry2.flush({ id: 2 });

    expect(res1).toEqual({ id: 1 });
    expect(res2).toEqual({ id: 2 });
  });
});

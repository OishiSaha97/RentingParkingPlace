import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { TokenStorageService } from './token-storage.service';
import { AuthResponse } from '../models/auth.models';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let storage: TokenStorageService;
  let router: Router;

  const mockAuthResponse: AuthResponse = {
    accessToken: 'acc-123',
    refreshToken: 'ref-123',
    user: {
      id: 1,
      fullName: 'Driver One',
      email: 'driver1@parking.test',
      role: 'DRIVER',
      enabled: true,
      createdAt: '2026-12-01T10:00:00Z'
    }
  };

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([])
      ]
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
    storage = TestBed.inject(TokenStorageService);
    router = TestBed.inject(Router);
    spyOn(router, 'navigate');
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
  });

  it('should store tokens and user on login', () => {
    service.login({ email: 'driver1@parking.test', password: 'Driver@123' }).subscribe((res) => {
      expect(res.accessToken).toBe('acc-123');
    });

    const req = httpMock.expectOne('/api/v1/auth/login');
    expect(req.request.method).toBe('POST');
    req.flush(mockAuthResponse);

    expect(storage.getAccessToken()).toBe('acc-123');
    expect(service.isLoggedIn()).toBeTrue();
    expect(service.hasRole('DRIVER')).toBeTrue();
  });

  it('should clear session and navigate to /login on logout', () => {
    storage.saveSession('acc-123', 'ref-123', mockAuthResponse.user);
    service.logout();

    const req = httpMock.expectOne('/api/v1/auth/logout');
    req.flush(null);

    expect(storage.getAccessToken()).toBeNull();
    expect(service.isLoggedIn()).toBeFalse();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });
});

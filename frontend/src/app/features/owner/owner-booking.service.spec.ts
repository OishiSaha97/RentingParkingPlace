import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { OwnerBookingService } from './owner-booking.service';

describe('OwnerBookingService', () => {
  let service: OwnerBookingService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(OwnerBookingService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should fetch owner dashboard stats', () => {
    service.getDashboard().subscribe((res) => {
      expect(res.activeNow).toBe(2);
    });
    const req = httpMock.expectOne('/api/v1/owner/dashboard');
    expect(req.request.method).toBe('GET');
    req.flush({ bookingsToday: 5, activeNow: 2, upcoming: 3, revenue: 50, occupancyLast7DaysPercent: 12.5 });
  });

  it('should post check-in code', () => {
    service.checkIn('CODE-1').subscribe();
    const req = httpMock.expectOne('/api/v1/owner/bookings/check-in');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ bookingCode: 'CODE-1' });
    req.flush({ id: 1, status: 'CHECKED_IN' });
  });
});

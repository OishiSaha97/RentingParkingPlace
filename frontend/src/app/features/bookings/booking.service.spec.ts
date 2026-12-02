import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { BookingService } from './booking.service';

describe('BookingService', () => {
  let service: BookingService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(BookingService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should calculate price with ceil of started hours', () => {
    const start = new Date('2026-12-02T10:00:00Z');
    expect(service.calculatePrice(2.0, start, new Date('2026-12-02T12:00:00Z'))).toBe(4.0);
    expect(service.calculatePrice(2.0, start, new Date('2026-12-02T12:15:00Z'))).toBe(6.0);
    expect(service.calculatePrice(2.0, start, new Date('2026-12-02T09:00:00Z'))).toBe(0);
  });

  it('should fetch QR code as a blob', () => {
    const blob = new Blob(['png-data'], { type: 'image/png' });
    service.getQrBlob(7).subscribe((res) => {
      expect(res.type).toBe('image/png');
    });

    const req = httpMock.expectOne('/api/v1/bookings/7/qr');
    expect(req.request.responseType).toBe('blob');
    req.flush(blob);
  });
});

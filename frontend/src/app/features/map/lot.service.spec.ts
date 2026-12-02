import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { LotService } from './lot.service';

describe('LotService', () => {
  let service: LotService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(LotService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should send search params to /api/v1/lots', () => {
    service.searchLots({
      lat: 52.52,
      lng: 13.405,
      radiusKm: 10,
      covered: true,
      evCharging: true,
      sort: 'price',
      dir: 'asc',
      page: 0,
      size: 5
    }).subscribe();

    const req = httpMock.expectOne((r) => r.url === '/api/v1/lots');
    expect(req.request.params.get('radiusKm')).toBe('10');
    expect(req.request.params.get('covered')).toBe('true');
    expect(req.request.params.get('evCharging')).toBe('true');
    expect(req.request.params.get('sort')).toBe('price');
    req.flush({ content: [], page: 0, size: 5, totalElements: 0, totalPages: 0 });
  });

  it('should fetch lot details by id', () => {
    service.getLotDetail(42).subscribe();
    const req = httpMock.expectOne('/api/v1/lots/42');
    expect(req.request.method).toBe('GET');
    req.flush({ id: 42, name: 'Test Lot' });
  });
});

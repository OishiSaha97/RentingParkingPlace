import { TestBed } from '@angular/core/testing';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideHttpClient } from '@angular/common/http';
import { AdminService } from './admin.service';

describe('AdminService', () => {
  let service: AdminService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()]
    });
    service = TestBed.inject(AdminService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('should list users with search and role filter', () => {
    service.listUsers('driver', 'DRIVER', 0, 10).subscribe();
    const req = httpMock.expectOne((r) => r.url === '/api/v1/admin/users');
    expect(req.request.params.get('q')).toBe('driver');
    expect(req.request.params.get('role')).toBe('DRIVER');
    req.flush({ content: [], page: 0, size: 10, totalElements: 0, totalPages: 0 });
  });

  it('should patch user status', () => {
    service.updateUserStatus(5, false).subscribe();
    const req = httpMock.expectOne('/api/v1/admin/users/5/status');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ enabled: false });
    req.flush({ id: 5, enabled: false });
  });
});

import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { authGuard } from './auth.guard';
import { roleGuard } from './role.guard';
import { TokenStorageService } from '../services/token-storage.service';

describe('Auth and Role Guards', () => {
  let storage: TokenStorageService;
  let router: Router;
  const dummyRoute = {} as ActivatedRouteSnapshot;
  const dummyState = { url: '/owner' } as RouterStateSnapshot;

  beforeEach(() => {
    localStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideRouter([])]
    });
    storage = TestBed.inject(TokenStorageService);
    router = TestBed.inject(Router);
  });

  afterEach(() => localStorage.clear());

  it('authGuard should redirect to /login when logged out', () => {
    const result = TestBed.runInInjectionContext(() => authGuard(dummyRoute, dummyState));
    expect(result instanceof UrlTree).toBeTrue();
    expect(router.serializeUrl(result as UrlTree)).toContain('/login');
  });

  it('roleGuard should allow matching role and redirect wrong role to /forbidden', () => {
    storage.saveSession('tok', 'ref', {
      id: 1,
      fullName: 'Driver',
      email: 'd@parking.test',
      role: 'DRIVER',
      enabled: true,
      createdAt: '2026-12-01T10:00:00Z'
    });

    const allowed = TestBed.runInInjectionContext(() => roleGuard(['DRIVER'])(dummyRoute, dummyState));
    expect(allowed).toBeTrue();

    const denied = TestBed.runInInjectionContext(() => roleGuard(['OWNER'])(dummyRoute, dummyState));
    expect(denied instanceof UrlTree).toBeTrue();
    expect(router.serializeUrl(denied as UrlTree)).toBe('/forbidden');
  });
});

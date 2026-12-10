import { Injectable, computed, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { Observable, catchError, of, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import {
  AuthResponse,
  LoginRequest,
  RegisterRequest,
  ResetTokenResponse,
  Role,
  SecurityAnswerItem,
  SecurityQuestionPrompt,
  User
} from '../models/auth.models';
import { TokenStorageService } from './token-storage.service';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly storage = inject(TokenStorageService);
  private readonly router = inject(Router);
  private readonly baseUrl = `${environment.apiUrl}/auth`;

  private readonly _currentUser = signal<User | null>(this.storage.getUser());
  readonly currentUser = this._currentUser.asReadonly();
  readonly isLoggedIn = computed(() => this._currentUser() !== null && this.storage.getAccessToken() !== null);

  register(payload: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/register`, payload).pipe(
      tap((res) => this.setSession(res))
    );
  }

  login(payload: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/login`, payload).pipe(
      tap((res) => this.setSession(res))
    );
  }

  refresh(): Observable<AuthResponse> {
    const refreshToken = this.storage.getRefreshToken();
    return this.http.post<AuthResponse>(`${this.baseUrl}/refresh`, { refreshToken }).pipe(
      tap((res) => this.setSession(res))
    );
  }

  logout(redirect = true): void {
    const refreshToken = this.storage.getRefreshToken();
    const accessToken = this.storage.getAccessToken();
    this.clearSession();
    if (redirect) {
      this.router.navigate(['/login']);
    }

    if (refreshToken) {
      const headers = accessToken ? { Authorization: `Bearer ${accessToken}` } : undefined;
      this.http
        .post<void>(`${this.baseUrl}/logout`, { refreshToken }, { headers })
        .pipe(catchError(() => of(void 0)))
        .subscribe();
    }
  }

  clearSession(): void {
    this.storage.clear();
    this._currentUser.set(null);
  }

  me(): Observable<User> {
    return this.http.get<User>(`${this.baseUrl}/me`).pipe(
      tap((user) => {
        const access = this.storage.getAccessToken();
        const refresh = this.storage.getRefreshToken();
        if (access && refresh) {
          this.storage.saveSession(access, refresh, user);
        }
        this._currentUser.set(user);
      })
    );
  }

  hasRole(roles: Role | Role[]): boolean {
    const user = this._currentUser();
    if (!user) return false;
    const allowed = Array.isArray(roles) ? roles : [roles];
    return allowed.includes(user.role);
  }

  getDefaultRouteForRole(role?: Role): string {
    switch (role) {
      case 'OWNER':
        return '/owner';
      case 'ADMIN':
      default:
        return '/';
    }
  }

  getPresetSecurityQuestions(): Observable<string[]> {
    return this.http.get<string[]>(`${this.baseUrl}/security-questions`);
  }

  getResetQuestions(email: string): Observable<SecurityQuestionPrompt[]> {
    return this.http.post<SecurityQuestionPrompt[]>(`${this.baseUrl}/forgot-password/questions`, { email });
  }

  verifySecurityAnswers(email: string, answers: SecurityAnswerItem[]): Observable<ResetTokenResponse> {
    return this.http.post<ResetTokenResponse>(`${this.baseUrl}/forgot-password/verify`, { email, answers });
  }

  resetPassword(resetToken: string, newPassword: string): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/forgot-password/reset`, { resetToken, newPassword });
  }

  private setSession(res: AuthResponse): void {
    this.storage.saveSession(res.accessToken, res.refreshToken, res.user);
    this._currentUser.set(res.user);
  }
}

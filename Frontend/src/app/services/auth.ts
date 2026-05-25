import { Injectable, inject, signal, computed } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap, catchError, of, map, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  LoginRequest, RegisterRequest, AuthResponse,
  ForgotPasswordRequest, VerifyOtpRequest,
  ResetPasswordWithOtpRequest, ResendOtpRequest
} from '../models/auth.models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiBaseUrl}/auth`;

  // Reactive state — components can subscribe to these
  currentUser = signal<AuthResponse | null>(null);
  isLoggedIn = computed(() => this.currentUser() !== null);
  isAdmin   = computed(() => this.currentUser()?.roles?.includes('ADMIN')   ?? false);
  isSupport = computed(() => this.currentUser()?.roles?.includes('SUPPORT') ?? false);

  // ────────── Login ──────────
  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/login`, request).pipe(
      tap(response => {       //tap -> peek data
        this.currentUser.set(response);
        console.log('Login successful:', response);
      })
    );
  }

  // ────────── Register ──────────
  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http.post<AuthResponse>(`${this.baseUrl}/register`, request).pipe(
      tap(response => {
        // Backend auto-logs-in on register (issues tokens)
        this.currentUser.set(response);
        console.log('Registration successful:', response);
      })
    );
  }

  // ────────── Logout ──────────
  logout(): Observable<AuthResponse> {
  return this.http.post<AuthResponse>(`${this.baseUrl}/logout`, {}).pipe(
    tap(() => this.currentUser.set(null)),
    catchError(err => {
      // Even if backend fails, clear local state
      this.currentUser.set(null);
      return throwError(() => err);
    })
  );
}

  // ────────── Me (check session on app load) ──────────
  fetchCurrentUser(): Observable<AuthResponse | null> {
    return this.http.get<AuthResponse>(`${this.baseUrl}/me`).pipe(
      tap(response => this.currentUser.set(response)),
      catchError(() => {
        this.currentUser.set(null);
        return of(null);
      })
    );
  }

  // ────────── Password Reset Flow ──────────
  forgotPassword(request: ForgotPasswordRequest): Observable<any> {
    return this.http.post(`${this.baseUrl}/forgot-password`, request);
  }

  verifyOtp(request: VerifyOtpRequest): Observable<any> {
    return this.http.post(`${this.baseUrl}/verify-otp`, request);
  }

  resetPassword(request: ResetPasswordWithOtpRequest): Observable<any> {
    return this.http.post(`${this.baseUrl}/reset-password`, request);
  }

  resendOtp(request: ResendOtpRequest): Observable<any> {
    return this.http.post(`${this.baseUrl}/resend-otp`, request);
  }
}
import { HttpInterceptorFn, HttpErrorResponse, HttpClient } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';
import { environment } from '../../environments/environment';

export const authRefreshInterceptor: HttpInterceptorFn = (req, next) => {
  const http = inject(HttpClient);
  const router = inject(Router);

  // Skip refresh for ALL auth endpoints — they handle their own auth state
  if (req.url.includes('/auth/login') ||
      req.url.includes('/auth/register') ||
      req.url.includes('/auth/logout') ||              // ← ADD
      req.url.includes('/auth/refresh') ||
      req.url.includes('/auth/me') ||
      req.url.includes('/auth/forgot-password') ||
      req.url.includes('/auth/verify-otp') ||
      req.url.includes('/auth/reset-password') ||
      req.url.includes('/auth/resend-otp')) {
    return next(req);
  }

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401) {
        return http.post(`${environment.apiBaseUrl}/auth/refresh`, {}, {
          withCredentials: true
        }).pipe(
          switchMap(() => next(req)),
          catchError(refreshError => {
            router.navigate(['/login']);
            return throwError(() => refreshError);
          })
        );
      }
      return throwError(() => error);
    })
  );
};
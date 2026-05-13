import { Injectable, inject, computed } from '@angular/core';
import { Observable, switchMap, throwError, of, map, catchError } from 'rxjs';
import { AuthService } from './auth';
import { AuthResponse } from '../models/auth.models';

@Injectable({ providedIn: 'root' })
export class SupportAuthService {
  private authService = inject(AuthService);

  // Expose the same current user — support portal reads firstName/lastName from here
  currentAgent = this.authService.currentUser;
  isLoggedIn   = computed(() => this.authService.isSupport());

  login(username: string, password: string): Observable<AuthResponse> {
    return this.authService.login({ username, password }).pipe(
      switchMap(res => {
        if (!res.roles?.includes('SUPPORT')) {
          // Logged in but not a support agent — log them back out
          this.authService.logout().subscribe();
          return throwError(() => ({
            error: { message: 'Access denied. This login is for support staff only.' }
          }));
        }
        return of(res);
      })
    );
  }

  fetchCurrentAgent(): Observable<AuthResponse | null> {
    return this.authService.fetchCurrentUser().pipe(
      switchMap(user => {
        if (user && !user.roles?.includes('SUPPORT')) {
          return of(null);
        }
        return of(user);
      }),
      catchError(() => of(null))
    );
  }

  logout(): Observable<void> {
    return this.authService.logout().pipe(
      map(() => void 0),
      catchError(() => of(void 0))
    );
  }
}

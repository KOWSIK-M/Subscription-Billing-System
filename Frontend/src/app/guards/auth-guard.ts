import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth';
import { map, catchError, of } from 'rxjs';

export const authGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  // Support agents must never access the subscriber/admin dashboard
  if (authService.isSupport()) {
    router.navigate(['/support-portal']);
    return false;
  }

  // If we already know the user is logged in, allow
  if (authService.isLoggedIn()) {
    return true;
  }

  // Otherwise, check with the backend (cookies might exist from a previous session)
  return authService.fetchCurrentUser().pipe(
    map(user => {
      if (!user) {
        router.navigate(['/login']);
        return false;
      }
      // Re-check after loading: support agents get redirected
      if (user.roles?.includes('SUPPORT')) {
        router.navigate(['/support-portal']);
        return false;
      }
      return true;
    }),
    catchError(() => {
      router.navigate(['/login']);
      return of(false);
    })
  );
};
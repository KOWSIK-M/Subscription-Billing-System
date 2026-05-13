import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth';
import { map, catchError, of } from 'rxjs';

export const guestGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  // Support agents are logged in but belong on a different portal
  if (authService.isSupport()) {
    router.navigate(['/support-portal']);
    return false;
  }

  // Already authenticated in this session → go to dashboard
  if (authService.isLoggedIn()) {
    router.navigate(['/dashboard']);
    return false;
  }

  // Otherwise, check with backend — cookies from a previous session might still be valid
  return authService.fetchCurrentUser().pipe(
    map(user => {
      if (user) {
        const target = user.roles?.includes('SUPPORT') ? '/support-portal' : '/dashboard';
        router.navigate([target]);
        return false;  // block access to login/register/home
      }
      return true;  // not logged in → allow guest page
    }),
    catchError(() => of(true))  // backend unreachable → still allow guest page
  );
};
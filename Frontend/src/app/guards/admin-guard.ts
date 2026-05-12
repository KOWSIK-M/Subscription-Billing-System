import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from '../services/auth';
import { map, catchError, of } from 'rxjs';

export const adminGuard: CanActivateFn = () => {
  const authService = inject(AuthService);
  const router = inject(Router);

  if (authService.isLoggedIn()) {
    if (authService.isAdmin()) return true;
    router.navigate(['/dashboard/overview']);
    return false;
  }

  return authService.fetchCurrentUser().pipe(
    map(user => {
      if (!user) { router.navigate(['/login']); return false; }
      if (authService.isAdmin()) return true;
      router.navigate(['/dashboard/overview']);
      return false;
    }),
    catchError(() => { router.navigate(['/login']); return of(false); })
  );
};

import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { SupportAuthService } from '../services/support-auth';
import { map, catchError, of } from 'rxjs';

export const supportGuard: CanActivateFn = () => {
  const supportAuth = inject(SupportAuthService);
  const router      = inject(Router);

  if (supportAuth.isLoggedIn()) return true;

  return supportAuth.fetchCurrentAgent().pipe(
    map(agent => {
      if (agent) return true;
      router.navigate(['/support-login']);
      return false;
    }),
    catchError(() => {
      router.navigate(['/support-login']);
      return of(false);
    })
  );
};

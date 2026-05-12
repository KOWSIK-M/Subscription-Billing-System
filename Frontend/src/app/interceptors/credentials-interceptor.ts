import { HttpInterceptorFn } from '@angular/common/http';

export const credentialsInterceptor: HttpInterceptorFn = (req, next) => {
  // Clone the request and add withCredentials so the browser sends cookies
  const cloned = req.clone({ withCredentials: true });
  return next(cloned);
};
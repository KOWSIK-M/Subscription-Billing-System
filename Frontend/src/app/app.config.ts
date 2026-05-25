import { ApplicationConfig, provideBrowserGlobalErrorListeners, provideZonelessChangeDetection } from '@angular/core';
import { provideRouter } from '@angular/router';
import { provideHttpClient, withFetch, withInterceptors } from '@angular/common/http';

import { routes } from './app.routes';
import { credentialsInterceptor } from './interceptors/credentials-interceptor';
import { authRefreshInterceptor } from './interceptors/auth-refresh-interceptor';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideZonelessChangeDetection(),   // ← zoneless 
    provideRouter(routes),    // sets up Routing
    provideHttpClient(        // sets up HTTP Client
      withFetch(),
      withInterceptors([
        credentialsInterceptor,
        authRefreshInterceptor
      ])
    )
  ]
};
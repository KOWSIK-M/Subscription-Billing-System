import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, forkJoin, catchError, of } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { UserResponse, CreateSupportAgentRequest } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class SupportAgentService {
  private http = inject(HttpClient);

  /** AuthService base — stores agent in auth_db.users with SUPPORT role */
  private authBase    = `${environment.apiBaseUrl}/users/support-agents`;
  /** SupportService base — stores agent in support_db.support_agents for portal login */
  private supportBase = `${environment.apiBaseUrl}/support/agents`;

  getAllAgents(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(this.authBase);
  }

  /**
   * Creates the agent in BOTH services:
   *   1. AuthService  → auth_db.users   (for role-based auth / admin management)
   *   2. SupportService → support_agents (for support portal login)
   *
   * The AuthService call is authoritative — if it fails, the whole operation fails.
   * The SupportService call is best-effort; a conflict (agent already synced) is silently ignored.
   */
  createAgent(req: CreateSupportAgentRequest): Observable<UserResponse> {
    return new Observable(observer => {
      // Step 1: create in AuthService (source of truth for admin)
      this.http.post<UserResponse>(this.authBase, req).subscribe({
        next: authUser => {
          // Step 2: sync to SupportService so the agent can log in to the portal
          const supportPayload = {
            username:  req.username,
            email:     req.email,
            password:  req.password,   // SupportService BCrypts it again
            firstName: req.firstName,
            lastName:  req.lastName
          };
          this.http.post(this.supportBase, supportPayload).pipe(
            catchError(err => {
              // 409 = already exists in support_agents — not a real error
              if (err.status === 409) return of(null);
              // Other errors: log but don't block the admin UI (agent was created in AuthService)
              console.warn('SupportService agent sync failed:', err);
              return of(null);
            })
          ).subscribe(() => {
            observer.next(authUser);
            observer.complete();
          });
        },
        error: err => {
          observer.error(err);
        }
      });
    });
  }

  deactivateAgent(id: number): Observable<void> {
    return this.http.post<void>(`${environment.apiBaseUrl}/users/${id}/deactivate`, {});
  }

  reactivateAgent(id: number): Observable<void> {
    return this.http.post<void>(`${environment.apiBaseUrl}/users/${id}/reactivate`, {});
  }
}

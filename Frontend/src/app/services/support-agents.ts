import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { UserResponse, CreateSupportAgentRequest } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class SupportAgentService {
  private http = inject(HttpClient);
  private base = `${environment.apiBaseUrl}/users/support-agents`;

  getAllAgents(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(this.base);
  }

  createAgent(req: CreateSupportAgentRequest): Observable<UserResponse> {
    return this.http.post<UserResponse>(this.base, req);
  }

  deactivateAgent(id: number): Observable<void> {
    return this.http.post<void>(`${environment.apiBaseUrl}/users/${id}/deactivate`, {});
  }

  reactivateAgent(id: number): Observable<void> {
    return this.http.post<void>(`${environment.apiBaseUrl}/users/${id}/reactivate`, {});
  }
}

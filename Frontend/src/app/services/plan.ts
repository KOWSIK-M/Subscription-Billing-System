import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Plan, PlanRequest } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class PlanService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiBaseUrl}/plans`;

  getAllPlans(): Observable<Plan[]> {
    return this.http.get<Plan[]>(`${this.baseUrl}/all`);
  }

  getPlanById(id: number): Observable<Plan> {
    return this.http.get<Plan>(`${this.baseUrl}/${id}`);
  }

  // Admin only
  createPlan(request: PlanRequest): Observable<Plan> {
    return this.http.post<Plan>(this.baseUrl, request);
  }

  // Admin only
  updatePlan(id: number, request: PlanRequest): Observable<Plan> {
    return this.http.put<Plan>(`${this.baseUrl}/${id}`, request);
  }

  // Admin only
  deletePlan(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}

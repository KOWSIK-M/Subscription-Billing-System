import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Subscription, SubscribeRequest, SubscribeResponse } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class SubscriptionService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiBaseUrl}/subscriptions`;

  getMySubscriptions(): Observable<Subscription[]> {
    return this.http.get<Subscription[]>(`${this.baseUrl}/my`);
  }

  getSubscriptionById(id: number): Observable<Subscription> {
    return this.http.get<Subscription>(`${this.baseUrl}/${id}`);
  }

  // Admin only
  getSubscriptionsDueToday(): Observable<Subscription[]> {
    return this.http.get<Subscription[]>(`${this.baseUrl}/due-today`);
  }

  cancelSubscription(id: number): Observable<Subscription> {
    return this.http.put<Subscription>(`${this.baseUrl}/${id}/cancel`, {});
  }

  subscribe(request: SubscribeRequest): Observable<SubscribeResponse> {
    return this.http.post<SubscribeResponse>(`${this.baseUrl}/subscribe`, request);
  }

  // Called after payment to create/confirm a subscription
  confirmSubscription(status: string, planId: number): Observable<string> {
    const params = new HttpParams()
      .set('status', status)
      .set('planId', planId.toString());
    return this.http.post(
      `${this.baseUrl}/final-status`, {}, { params, responseType: 'text' }
    );
  }
}

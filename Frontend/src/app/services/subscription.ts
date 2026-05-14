import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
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

  getSubscriptionsDueToday(): Observable<Subscription[]> {
    return this.http.get<Subscription[]>(`${this.baseUrl}/due-today`);
  }

  cancelSubscription(id: number): Observable<Subscription> {
    return this.http.put<Subscription>(`${this.baseUrl}/${id}/cancel`, {});
  }

  subscribe(request: SubscribeRequest): Observable<SubscribeResponse> {
    return this.http.post<SubscribeResponse>(`${this.baseUrl}/subscribe`, request);
  }
}

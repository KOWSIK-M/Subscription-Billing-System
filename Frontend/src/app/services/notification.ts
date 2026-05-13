import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  NotificationRecord,
  NotificationTemplate,
  NotificationSendResponse
} from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private http = inject(HttpClient);
  private base = environment.apiBaseUrl;

  // ── Subscriber ──────────────────────────────────────────────────────────────

  getMyNotifications(): Observable<NotificationRecord[]> {
    return this.http.get<NotificationRecord[]>(`${this.base}/notifications/my`);
  }

  getMyNotificationCount(): Observable<{ count: number }> {
    return this.http.get<{ count: number }>(`${this.base}/notifications/my/count`);
  }

  // ── Admin ────────────────────────────────────────────────────────────────────

  getAllNotifications(): Observable<NotificationRecord[]> {
    return this.http.get<NotificationRecord[]>(`${this.base}/notifications`);
  }

  getAllTemplates(): Observable<NotificationTemplate[]> {
    return this.http.get<NotificationTemplate[]>(`${this.base}/templates`);
  }

  getTemplateById(id: number): Observable<NotificationTemplate> {
    return this.http.get<NotificationTemplate>(`${this.base}/templates/${id}`);
  }
}

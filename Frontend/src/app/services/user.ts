import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  UserResponse, UpdateUserRequest, ChangePasswordRequest,
  SubscriberResponse, UpdateSubscriberRequest
} from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class UserService {
  private http = inject(HttpClient);
  private usersUrl = `${environment.apiBaseUrl}/users`;
  private subscribersUrl = `${environment.apiBaseUrl}/subscribers`;

  // ── Self-service (any authenticated user) ──────────────────

  getMyProfile(): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${this.usersUrl}/me`);
  }

  updateMyProfile(request: UpdateUserRequest): Observable<UserResponse> {
    return this.http.put<UserResponse>(`${this.usersUrl}/me`, request);
  }

  changePassword(request: ChangePasswordRequest): Observable<any> {
    return this.http.post(`${this.usersUrl}/change-password`, request);
  }

  // ── Subscriber profile (subscribers only) ──────────────────

  getMySubscriberProfile(): Observable<SubscriberResponse> {
    return this.http.get<SubscriberResponse>(`${this.subscribersUrl}/me`);
  }

  updateMySubscriberProfile(request: UpdateSubscriberRequest): Observable<SubscriberResponse> {
    return this.http.put<SubscriberResponse>(`${this.subscribersUrl}/me`, request);
  }

  // ── Admin operations ────────────────────────────────────────

  getAllUsers(): Observable<UserResponse[]> {
    return this.http.get<UserResponse[]>(this.usersUrl);
  }

  getUserById(id: number): Observable<UserResponse> {
    return this.http.get<UserResponse>(`${this.usersUrl}/${id}`);
  }

  updateUser(id: number, request: UpdateUserRequest): Observable<UserResponse> {
    return this.http.put<UserResponse>(`${this.usersUrl}/${id}`, request);
  }

  deleteUser(id: number): Observable<any> {
    return this.http.delete(`${this.usersUrl}/${id}`);
  }

  deactivateUser(id: number): Observable<any> {
    return this.http.post(`${this.usersUrl}/${id}/deactivate`, {});
  }

  reactivateUser(id: number): Observable<any> {
    return this.http.post(`${this.usersUrl}/${id}/reactivate`, {});
  }

  getSubscriberByUserId(userId: number): Observable<SubscriberResponse> {
    return this.http.get<SubscriberResponse>(`${this.subscribersUrl}/${userId}`);
  }
}

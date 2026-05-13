import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  SupportTicket,
  TicketReply,
  AddReplyRequest,
  CreateTicketRequest,
  UpdateTicketRequest
} from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class SupportService {
  private http = inject(HttpClient);
  private base = `${environment.apiBaseUrl}/support/tickets`;

  // ── Subscriber ──────────────────────────────────────────────────────────────

  createTicket(request: CreateTicketRequest): Observable<SupportTicket> {
    return this.http.post<SupportTicket>(this.base, request);
  }

  getMyTickets(): Observable<SupportTicket[]> {
    return this.http.get<SupportTicket[]>(`${this.base}/my`);
  }

  getTicketById(id: number): Observable<SupportTicket> {
    return this.http.get<SupportTicket>(`${this.base}/${id}`);
  }

  // ── Admin ────────────────────────────────────────────────────────────────────

  getAllTickets(): Observable<SupportTicket[]> {
    return this.http.get<SupportTicket[]>(this.base);
  }

  getUnassignedTickets(): Observable<SupportTicket[]> {
    return this.http.get<SupportTicket[]>(`${this.base}/unassigned`);
  }

  getMyAssignedTickets(): Observable<SupportTicket[]> {
    return this.http.get<SupportTicket[]>(`${this.base}/my-assigned`);
  }

  assignTicket(id: number): Observable<SupportTicket> {
    return this.http.put<SupportTicket>(`${this.base}/${id}/assign`, {});
  }

  updateTicket(id: number, request: UpdateTicketRequest): Observable<SupportTicket> {
    return this.http.put<SupportTicket>(`${this.base}/${id}/update`, request);
  }

  // ── Replies ──────────────────────────────────────────────────────────────────

  getReplies(ticketId: number): Observable<TicketReply[]> {
    return this.http.get<TicketReply[]>(`${this.base}/${ticketId}/replies`);
  }

  addReply(ticketId: number, request: AddReplyRequest): Observable<TicketReply> {
    return this.http.post<TicketReply>(`${this.base}/${ticketId}/replies`, request);
  }
}

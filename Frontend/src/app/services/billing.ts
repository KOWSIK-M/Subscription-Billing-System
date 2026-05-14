import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  InvoiceResponse,
  BillingTriggerRequest,
  BillingTriggerResponse,
  InitiatePlanPaymentRequest,
  InitiatePlanPaymentResponse
} from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class BillingService {
  private http = inject(HttpClient);
  private baseUrl = `${environment.apiBaseUrl}/api/v1`;

  getMyInvoices(): Observable<InvoiceResponse[]> {
    return this.http.get<InvoiceResponse[]>(`${this.baseUrl}/my`);
  }

  getInvoiceById(id: number): Observable<InvoiceResponse> {
    return this.http.get<InvoiceResponse>(`${this.baseUrl}/${id}`);
  }

  // Admin / Subscriber: manually trigger billing for an existing subscription (renewal)
  triggerBilling(request: BillingTriggerRequest): Observable<BillingTriggerResponse> {
    return this.http.post<BillingTriggerResponse>(`${this.baseUrl}/trigger`, request);
  }

  // Subscriber: initiate billing + payment for a brand-new plan subscription
  initiateForPlan(request: InitiatePlanPaymentRequest): Observable<InitiatePlanPaymentResponse> {
    return this.http.post<InitiatePlanPaymentResponse>(`${this.baseUrl}/initiate-for-plan`, request);
  }

  // Subscriber: pay a pending billing-cycle invoice
  payPendingInvoice(invoiceNumber: string): Observable<InitiatePlanPaymentResponse> {
    return this.http.post<InitiatePlanPaymentResponse>(`${this.baseUrl}/invoices/${invoiceNumber}/pay`, {});
  }

  // Subscriber: cancel payment — marks invoice FAILED when user cancels or navigates away
  cancelPayment(invoiceNumber: string): Observable<void> {
    return this.http.post<void>(`${this.baseUrl}/cancel-payment/${invoiceNumber}`, {});
  }
}

import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { environment } from '../../environments/environment';
import { PaymentStatusResponse } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class PaymentService {
  private http    = inject(HttpClient);
  private baseUrl = `${environment.apiBaseUrl}/api/v1`;

  /** Polls BillingService invoice status — PENDING→PROCESSING, PAID→SUCCESS, FAILED→FAILED */
  getLatestByInvoice(invoiceNumber: string): Observable<PaymentStatusResponse> {
    return this.http
      .get<{ status: string; message: string }>(`${this.baseUrl}/invoice/${invoiceNumber}/status`)
      .pipe(
        map(res => ({
          paymentId: 0,
          providerPaymentId: null,
          status: res.status as PaymentStatusResponse['status'],
          message: res.message
        }))
      );
  }
}

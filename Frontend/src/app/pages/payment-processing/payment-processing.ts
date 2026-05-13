import { Component, OnInit, OnDestroy, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { interval, Subscription, switchMap, catchError, of } from 'rxjs';
import { PaymentService } from '../../services/payment';
import { BillingService } from '../../services/billing';
import { PaymentStatus } from '../../models/api.models';
import { environment } from '../../../environments/environment';

type PageState = 'polling' | 'success' | 'failed' | 'error';

@Component({
  selector: 'app-payment-processing',
  standalone: true,
  imports: [],
  templateUrl: './payment-processing.html',
  styleUrl: './payment-processing.css'
})
export class PaymentProcessing implements OnInit, OnDestroy {
  private route          = inject(ActivatedRoute);
  private router         = inject(Router);
  private paymentService = inject(PaymentService);
  private billingService = inject(BillingService);

  pageState     = signal<PageState>('polling');
  paymentStatus = signal<PaymentStatus>('INITIATED');
  statusMessage = signal('Initiating payment…');
  errorMessage  = signal('');

  invoiceNumber = '';
  provider      = '';
  amount        = '';
  currency      = 'INR';
  planName      = '';

  private pollSub?: Subscription;
  private pollAttempts = 0;
  private readonly MAX_POLL_ATTEMPTS = 60;

  /** beforeunload handler — uses fetch+keepalive so it fires even on hard reload/close. */
  private readonly beforeUnloadHandler = () => {
    if (this.pageState() === 'polling' && this.invoiceNumber) {
      fetch(
        `${environment.apiBaseUrl}/api/v1/cancel-payment/${this.invoiceNumber}`,
        { method: 'POST', keepalive: true, credentials: 'include' }
      );
    }
  };

  ngOnInit() {
    const p = this.route.snapshot.queryParamMap;
    this.invoiceNumber = p.get('invoiceNumber') ?? '';
    this.provider      = p.get('provider')      ?? '';
    this.amount        = p.get('amount')        ?? '';
    this.currency      = p.get('currency')      ?? 'INR';
    this.planName      = p.get('planName')      ?? '';

    if (!this.invoiceNumber) {
      this.pageState.set('error');
      this.errorMessage.set('Invalid payment session. Please start over.');
      return;
    }

    window.addEventListener('beforeunload', this.beforeUnloadHandler);
    this.startPolling();
  }

  ngOnDestroy() {
    this.pollSub?.unsubscribe();
    window.removeEventListener('beforeunload', this.beforeUnloadHandler);

    // If the user navigated away via the Angular router before payment completed,
    // cancel the pending invoice so it shows as FAILED rather than stuck on PENDING.
    if (this.pageState() === 'polling' && this.invoiceNumber) {
      this.billingService.cancelPayment(this.invoiceNumber).subscribe();
    }
  }

  get formattedAmount(): string {
    const n = parseFloat(this.amount);
    return isNaN(n) ? this.amount : n.toLocaleString('en-IN', { minimumFractionDigits: 2 });
  }

  get currencySymbol(): string {
    return this.currency === 'INR' ? '₹' : this.currency;
  }

  get providerLabel(): string {
    if (this.provider === 'UPI')        return 'UPI';
    if (this.provider === 'NETBANKING') return 'Net Banking';
    return this.provider;
  }

  private startPolling() {
    this.pollSub = interval(3000).pipe(
      switchMap(() =>
        this.paymentService.getLatestByInvoice(this.invoiceNumber).pipe(
          catchError(() => of(null))
        )
      )
    ).subscribe(response => {
      this.pollAttempts++;

      if (!response) {
        if (this.pollAttempts > this.MAX_POLL_ATTEMPTS) {
          this.stopAndShowTimeout();
        }
        return;
      }

      this.paymentStatus.set(response.status);
      this.updateStatusMessage(response.status);

      if (response.status === 'SUCCESS') {
        this.pollSub?.unsubscribe();
        this.pageState.set('success');
      } else if (response.status === 'FAILED') {
        this.pollSub?.unsubscribe();
        this.pageState.set('failed');
        this.errorMessage.set('Your payment was declined. Please try again with a different payment method.');
      } else if (this.pollAttempts > this.MAX_POLL_ATTEMPTS) {
        this.stopAndShowTimeout();
      }
    });
  }

  private updateStatusMessage(status: PaymentStatus) {
    switch (status) {
      case 'INITIATED':
        this.statusMessage.set('Payment received — connecting to your bank…');
        break;
      case 'PROCESSING':
        this.statusMessage.set('Bank is processing your payment…');
        break;
      case 'SUCCESS':
        this.statusMessage.set('Payment confirmed! Activating your subscription…');
        break;
      case 'FAILED':
        this.statusMessage.set('Payment failed.');
        break;
    }
  }

  private stopAndShowTimeout() {
    this.pollSub?.unsubscribe();
    this.pageState.set('error');
    this.errorMessage.set('Payment is taking longer than expected. Please check My Plan in a few minutes, or contact support if the issue persists.');
  }

  goToMyPlan()      { this.router.navigate(['/dashboard/my-plan']); }
  goToBrowsePlans() { this.router.navigate(['/dashboard/browse-plans']); }
  goToDashboard()   { this.router.navigate(['/dashboard/overview']); }
}

import { Component, OnInit, OnDestroy, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { BillingService } from '../../services/billing';
import { environment } from '../../../environments/environment';

type GatewayState = 'loading' | 'form' | 'authenticating';
type Provider = 'UPI' | 'NETBANKING';

interface Bank {
  id: string;
  name: string;
  short: string;
}

const BANKS: Bank[] = [
  { id: 'sbi',   name: 'State Bank of India', short: 'SBI' },
  { id: 'hdfc',  name: 'HDFC Bank',           short: 'HDFC' },
  { id: 'icici', name: 'ICICI Bank',           short: 'ICICI' },
  { id: 'axis',  name: 'Axis Bank',            short: 'Axis' },
  { id: 'kotak', name: 'Kotak Mahindra',       short: 'Kotak' },
  { id: 'pnb',   name: 'Punjab National Bank', short: 'PNB' },
];

@Component({
  selector: 'app-payment-gateway',
  standalone: true,
  imports: [],
  templateUrl: './payment-gateway.html',
  styleUrl: './payment-gateway.css'
})
export class PaymentGateway implements OnInit, OnDestroy {
  private route          = inject(ActivatedRoute);
  private router         = inject(Router);
  private billingService = inject(BillingService);

  state        = signal<GatewayState>('loading');
  provider     = signal<Provider>('UPI');

  invoiceNumber = '';
  amount        = '';
  currency      = 'INR';
  planName      = '';
  /** 'invoice' → billing-cycle payment initiated here; anything else → plan payment already initiated */
  mode          = '';

  upiId        = signal('user@sbi');
  upiError     = signal('');
  selectedBank = signal<string | null>(null);
  nbError      = signal('');
  nbUser       = signal('customer_demo');

  readonly banks = BANKS;

  private loadTimer?: ReturnType<typeof setTimeout>;
  private authTimer?: ReturnType<typeof setTimeout>;

  /** Set to true once the user clicks Pay and we navigate to payment-processing. */
  private paymentConfirmed = false;
  /** Set to true when cancel() is explicitly called to avoid double-cancelling in ngOnDestroy. */
  private cancelled = false;

  /** beforeunload handler — uses fetch+keepalive so the request survives page close/reload. */
  private readonly beforeUnloadHandler = () => {
    if (!this.paymentConfirmed && this.invoiceNumber) {
      fetch(
        `${environment.apiBaseUrl}/api/v1/cancel-payment/${this.invoiceNumber}`,
        { method: 'POST', keepalive: true, credentials: 'include' }
      );
    }
  };

  ngOnInit() {
    const p = this.route.snapshot.queryParamMap;
    this.invoiceNumber = p.get('invoiceNumber') ?? '';
    this.provider.set((p.get('provider') as Provider) ?? 'UPI');
    this.amount   = p.get('amount')   ?? '';
    this.currency = p.get('currency') ?? 'INR';
    this.planName = p.get('planName') ?? '';
    this.mode     = p.get('mode')     ?? '';

    if (!this.invoiceNumber) {
      this.router.navigate(['/dashboard/overview']);
      return;
    }

    // Register beforeunload so a page reload/close also cancels the pending invoice.
    window.addEventListener('beforeunload', this.beforeUnloadHandler);

    this.loadTimer = setTimeout(() => this.state.set('form'), 1800);
  }

  ngOnDestroy() {
    clearTimeout(this.loadTimer);
    clearTimeout(this.authTimer);
    window.removeEventListener('beforeunload', this.beforeUnloadHandler);

    // If the user navigated away via the Angular router (back button, sidebar, etc.)
    // without completing payment and without clicking Cancel, cancel the invoice now.
    if (!this.paymentConfirmed && !this.cancelled && this.invoiceNumber) {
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

  confirmUpiPayment() {
    const id = this.upiId().trim();
    if (!id || !id.includes('@')) {
      this.upiError.set('Enter a valid UPI ID — e.g. yourname@upi');
      return;
    }
    this.upiError.set('');
    this.authenticate();
  }

  confirmNetBanking() {
    if (!this.selectedBank()) {
      this.nbError.set('Please select your bank to continue.');
      return;
    }
    this.nbError.set('');
    this.authenticate();
  }

  selectBank(id: string) {
    this.selectedBank.set(id);
    this.nbError.set('');
  }

  private authenticate() {
    this.state.set('authenticating');
    this.startAuthTimer();
  }

  private startAuthTimer() {
    this.authTimer = setTimeout(() => {
      if (this.cancelled) return;

      const navigate = () => {
        if (this.cancelled) return;
        // Mark confirmed BEFORE navigating so ngOnDestroy doesn't fire a cancel.
        this.paymentConfirmed = true;
        this.router.navigate(['/dashboard/payment-processing'], {
          queryParams: {
            invoiceNumber: this.invoiceNumber,
            provider:      this.provider(),
            amount:        this.amount,
            currency:      this.currency,
            planName:      this.planName
          }
        });
      };

      // Start the payment simulation only now — when the user clicks "Pay".
      // Works for both new-plan invoices (subscriptionId=0) and billing-cycle renewals.
      this.billingService.payPendingInvoice(this.invoiceNumber).subscribe({
        next:  navigate,
        error: navigate // payment-processing page will reflect the final status
      });
    }, 2800);
  }

  getBankName(id: string | null): string {
    return this.banks.find(b => b.id === id)?.name ?? '';
  }

  cancel() {
    this.cancelled = true;
    clearTimeout(this.loadTimer);
    clearTimeout(this.authTimer);

    // Mark the invoice as FAILED so it doesn't linger as PENDING.
    if (this.invoiceNumber) {
      this.billingService.cancelPayment(this.invoiceNumber).subscribe();
    }

    if (this.mode === 'invoice') {
      this.router.navigate(['/dashboard/pay-bill']);
    } else {
      this.router.navigate(['/dashboard/browse-plans']);
    }
  }
}

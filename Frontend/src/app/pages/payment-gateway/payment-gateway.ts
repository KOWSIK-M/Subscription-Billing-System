import { Component, OnInit, OnDestroy, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { BillingService } from '../../services/billing';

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
  private cancelled = false;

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

    this.loadTimer = setTimeout(() => this.state.set('form'), 1800);
  }

  ngOnDestroy() {
    clearTimeout(this.loadTimer);
    clearTimeout(this.authTimer);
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
      // Backend simulation is fired ONLY after the user has successfully
      // completed the gateway auth wait. If they cancelled during the
      // 2.8s authenticating window, this never runs and the invoice stays PENDING.
      if (this.cancelled) return;

      const navigate = () => {
        if (this.cancelled) return;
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

      if (this.mode === 'invoice') {
        this.billingService.payPendingInvoice(this.invoiceNumber).subscribe({
          next:  navigate,
          error: navigate // processing page will reflect final state
        });
      } else {
        // Plan subscription: backend simulation was already started by initiateForPlan
        navigate();
      }
    }, 2800);
  }

  getBankName(id: string | null): string {
    return this.banks.find(b => b.id === id)?.name ?? '';
  }

  cancel() {
    this.cancelled = true;
    clearTimeout(this.loadTimer);
    clearTimeout(this.authTimer);
    if (this.mode === 'invoice') {
      this.router.navigate(['/dashboard/pay-bill']);
    } else {
      this.router.navigate(['/dashboard/browse-plans']);
    }
  }
}

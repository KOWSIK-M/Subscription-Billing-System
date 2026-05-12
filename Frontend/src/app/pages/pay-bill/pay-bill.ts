import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { BillingService } from '../../services/billing';
import { InvoiceResponse } from '../../models/api.models';

type Provider = 'UPI' | 'NETBANKING';

@Component({
  selector: 'app-pay-bill',
  standalone: true,
  imports: [],
  templateUrl: './pay-bill.html',
  styleUrl: './pay-bill.css'
})
export class PayBill implements OnInit {
  private billingService = inject(BillingService);
  private router = inject(Router);

  loading  = signal(true);
  paying   = signal(false);
  dueInvoice = signal<InvoiceResponse | null>(null);
  provider = signal<Provider>('UPI');
  error    = signal<string | null>(null);

  ngOnInit() {
    this.billingService.getMyInvoices().subscribe({
      next: invoices => {
        const due = invoices.find(inv => inv.status === 'PENDING' || inv.status === 'OVERDUE') ?? null;
        this.dueInvoice.set(due);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  selectProvider(p: Provider) {
    this.provider.set(p);
  }

  pay() {
    const inv = this.dueInvoice();
    if (!inv || this.paying()) return;
    this.paying.set(true);
    this.error.set(null);

    this.billingService.payPendingInvoice(inv.invoiceNumber).subscribe({
      next: res => {
        if (res.success) {
          this.router.navigate(['/dashboard/payment-gateway'], {
            queryParams: {
              invoiceNumber: res.invoiceNumber,
              provider:      this.provider(),
              amount:        res.amount,
              currency:      res.currency,
              planName:      'Bill payment'
            }
          });
        } else {
          this.error.set(res.error ?? 'Payment initiation failed.');
          this.paying.set(false);
        }
      },
      error: (e: any) => {
        this.error.set(e?.error?.message ?? 'Payment initiation failed. Please try again.');
        this.paying.set(false);
      }
    });
  }

  formatDate(d: string) {
    if (!d) return '—';
    return new Date(d).toLocaleDateString('en-GB', { day: 'numeric', month: 'long', year: 'numeric' });
  }

  formatAmount(amount: number) {
    return `₹${Number(amount).toLocaleString('en-IN', { minimumFractionDigits: 2 })}`;
  }

  cancel() { this.router.navigate(['/dashboard/overview']); }
}

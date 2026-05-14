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

  loading    = signal(true);
  dueInvoice = signal<InvoiceResponse | null>(null);
  provider   = signal<Provider>('UPI');

  ngOnInit() {
    this.billingService.getMyInvoices().subscribe({
      next: invoices => {
        // Only show renewal invoices (subscriptionId > 0) as dues.
        // New-plan invoices (subscriptionId === 0) are handled via the payment gateway flow.
        const due = invoices.find(inv =>
          (inv.status === 'PENDING' || inv.status === 'OVERDUE') && inv.subscriptionId > 0
        ) ?? null;
        this.dueInvoice.set(due);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  selectProvider(p: Provider) {
    this.provider.set(p);
  }

  /**
   * Navigate to the payment gateway.
   * The actual payment simulation is triggered only when the user
   * clicks "Pay" inside the gateway — not here.
   */
  pay() {
    const inv = this.dueInvoice();
    if (!inv) return;
    this.router.navigate(['/dashboard/payment-gateway'], {
      queryParams: {
        invoiceNumber: inv.invoiceNumber,
        provider:      this.provider(),
        amount:        inv.amount,
        currency:      inv.currency,
        planName:      'Bill payment',
        mode:          'invoice'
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

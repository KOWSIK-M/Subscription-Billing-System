import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { BillingService } from '../../services/billing';
import { InvoiceResponse } from '../../models/api.models';

type StatusFilter = 'ALL' | 'PAID' | 'PENDING' | 'FAILED';

@Component({
  selector: 'app-invoices',
  standalone: true,
  imports: [DatePipe, DecimalPipe],
  templateUrl: './invoices.html',
  styleUrl: './invoices.css'
})
export class Invoices implements OnInit {
  private billingService = inject(BillingService);

  loading  = signal(true);
  invoices = signal<InvoiceResponse[]>([]);
  error    = signal('');

  statusFilter = signal<StatusFilter>('ALL');
  readonly filterOptions: { key: StatusFilter; label: string }[] = [
    { key: 'ALL',     label: 'All'     },
    { key: 'PAID',    label: 'Paid'    },
    { key: 'PENDING', label: 'Pending' },
    { key: 'FAILED',  label: 'Failed'  }
  ];

  filteredInvoices = computed(() => {
    const f = this.statusFilter();
    if (f === 'ALL') return this.invoices();
    // PENDING filter also catches OVERDUE since they're both "unpaid".
    if (f === 'PENDING') return this.invoices().filter(i => i.status === 'PENDING' || i.status === 'OVERDUE');
    return this.invoices().filter(i => i.status === f);
  });

  setFilter(f: StatusFilter) { this.statusFilter.set(f); }

  ngOnInit() {
    this.billingService.getMyInvoices().subscribe({
      next: list => {
        this.invoices.set([...list].sort((a, b) =>
          new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
        ));
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Failed to load invoices. Please try again.');
        this.loading.set(false);
      }
    });
  }

  statusClass(status: string): string {
    switch (status) {
      case 'PAID':    return 'badge-paid';
      case 'FAILED':  return 'badge-failed';
      default:        return 'badge-pending';
    }
  }

  downloadInvoice(inv: InvoiceResponse) {
    const lineItemsHtml = inv.lineItems.map(li =>
      `<tr>
        <td>${li.description}</td>
        <td class="amount">&#8377;${Number(li.amount).toFixed(2)}</td>
      </tr>`
    ).join('');

    const html = `<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="UTF-8">
<title>Invoice ${inv.invoiceNumber}</title>
<style>
  * { margin:0; padding:0; box-sizing:border-box; }
  body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; color: #1a1a1a; background: #fff; padding: 48px; }
  .header { display:flex; justify-content:space-between; align-items:flex-start; margin-bottom:48px; border-bottom:2px solid #20b286; padding-bottom:24px; }
  .brand { font-size:24px; font-weight:700; color:#20b286; letter-spacing:-0.02em; }
  .brand span { color:#1a1a1a; }
  .invoice-meta { text-align:right; }
  .invoice-number { font-size:20px; font-weight:700; color:#1a1a1a; }
  .invoice-date { font-size:13px; color:#666; margin-top:4px; }
  .section { margin-bottom:32px; }
  .section-label { font-size:11px; font-weight:700; text-transform:uppercase; letter-spacing:0.1em; color:#999; margin-bottom:8px; }
  .section-value { font-size:14px; color:#1a1a1a; }
  .table { width:100%; border-collapse:collapse; margin-top:16px; }
  .table th { font-size:11px; font-weight:700; text-transform:uppercase; letter-spacing:0.08em; color:#999; padding:8px 0; border-bottom:1px solid #e5e5e5; text-align:left; }
  .table th.amount, .table td.amount { text-align:right; }
  .table td { padding:12px 0; font-size:14px; border-bottom:1px solid #f0f0f0; }
  .total-row td { font-weight:700; font-size:16px; border-bottom:none; padding-top:16px; }
  .status-badge { display:inline-block; padding:4px 12px; border-radius:999px; font-size:12px; font-weight:700; }
  .status-paid    { background:#d1fae5; color:#065f46; }
  .status-pending { background:#fef3c7; color:#92400e; }
  .status-failed  { background:#fee2e2; color:#991b1b; }
  .footer { margin-top:48px; padding-top:16px; border-top:1px solid #e5e5e5; font-size:12px; color:#999; text-align:center; }
  @media print { body { padding:24px; } button { display:none; } }
</style>
</head>
<body>
<div class="header">
  <div>
    <div class="brand">LEVI</div>
    <div style="font-size:12px;color:#666;margin-top:6px;">LEVI Networks Pvt. Ltd.</div>
  </div>
  <div class="invoice-meta">
    <div class="invoice-number">${inv.invoiceNumber}</div>
    <div class="invoice-date">Date: ${new Date(inv.createdAt).toLocaleDateString('en-GB', { day:'numeric', month:'long', year:'numeric' })}</div>
    <div class="invoice-date" style="margin-top:4px;">
      <span class="status-badge status-${inv.status.toLowerCase()}">${inv.status}</span>
    </div>
  </div>
</div>

<div style="display:flex;gap:48px;margin-bottom:40px;">
  <div class="section">
    <div class="section-label">Billed to</div>
    <div class="section-value">User ID: ${inv.userId}</div>
  </div>
  <div class="section">
    <div class="section-label">Invoice details</div>
    <div class="section-value">Due: ${new Date(inv.dueDate).toLocaleDateString('en-GB', { day:'numeric', month:'long', year:'numeric' })}</div>
    <div class="section-value">Currency: INR (&#8377;)</div>
  </div>
</div>

<table class="table">
  <thead>
    <tr>
      <th>Description</th>
      <th class="amount">Amount</th>
    </tr>
  </thead>
  <tbody>
    ${lineItemsHtml}
    <tr class="total-row">
      <td>Total</td>
      <td class="amount">&#8377;${Number(inv.amount).toFixed(2)}</td>
    </tr>
  </tbody>
</table>

<div class="footer">
  Thank you for your business. For queries, contact support@levi.in
</div>

<script>window.onload = () => window.print();</script>
</body>
</html>`;

    const win = window.open('', '_blank');
    if (win) {
      win.document.write(html);
      win.document.close();
    }
  }
}

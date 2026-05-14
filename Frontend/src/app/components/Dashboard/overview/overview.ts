import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../../services/auth';
import { SubscriptionService } from '../../../services/subscription';
import { BillingService } from '../../../services/billing';
import { Subscription, InvoiceResponse, InvoiceStatus } from '../../../models/api.models';

interface InvoiceRow {
  number: string;
  date: string;
  description: string;
  amount: string;
  status: 'paid' | 'due' | 'overdue' | 'failed';
}

interface UsageBar {
  label: string;
  height: number;
  active?: boolean;
}

@Component({
  selector: 'app-overview',
  standalone: true,
  imports: [],
  templateUrl: './overview.html',
  styleUrl: './overview.css'
})
export class Overview implements OnInit {
  private authService = inject(AuthService);
  private subscriptionService = inject(SubscriptionService);
  private billingService = inject(BillingService);
  private router = inject(Router);

  currentUser = this.authService.currentUser;

  get userName(): string {
    return this.currentUser()?.username ?? 'there';
  }

  todayString = new Date().toLocaleDateString('en-GB', {
    weekday: 'long', day: 'numeric', month: 'long'
  });

  activeSubscription = signal<Subscription | null>(null);
  invoices = signal<InvoiceRow[]>([]);
  dueRawInvoice = signal<InvoiceResponse | null>(null);
  loading = signal(true);

  // ── Plan getters ────────────────────────────────────────────

  get planName(): string {
    return this.activeSubscription()?.plan?.name ?? '—';
  }

  get planPrice(): string {
    const sub = this.activeSubscription();
    return sub?.plan ? `₹${sub.plan.price.toFixed(2)}` : '—';
  }

  get planMeta(): string {
    const sub = this.activeSubscription();
    if (!sub?.plan) return '—';
    const cat = sub.plan.category === 'HOME' ? 'Home' : 'Office';
    const cycle = sub.plan.billingCycle === 'MONTHLY' ? 'Monthly billing' : 'Yearly billing';
    return `${cat} · ${cycle}`;
  }

  get nextBillingDate(): string {
    const date = this.activeSubscription()?.nextBillingDate;
    if (!date) return '—';
    const d = new Date(date);
    return `${String(d.getDate()).padStart(2,'0')}/${String(d.getMonth()+1).padStart(2,'0')}/${d.getFullYear()}`;
  }

  get subscriptionActive(): boolean {
    return this.activeSubscription()?.status === 'ACTIVE';
  }

  get planSpeed(): string {
    return this.activeSubscription()?.plan?.speed ?? '—';
  }

  get planMaxDevices(): string {
    return this.activeSubscription()?.plan?.maxDevices ?? '—';
  }

  get planOttSupport(): boolean {
    return this.activeSubscription()?.plan?.ottSupport ?? false;
  }

  get subscriptionStartMonth(): string {
    const raw = this.activeSubscription()?.startDate;
    if (!raw) return '—';
    const d = new Date(raw);
    return `${String(d.getDate()).padStart(2,'0')}/${String(d.getMonth()+1).padStart(2,'0')}/${d.getFullYear()}`;
  }

  // ── Invoice getters ─────────────────────────────────────────

  /**
   * The bill hero card shows ONLY auto-billing cycle invoices (subscriptionId !== 0).
   * Plan-subscription payment invoices (subscriptionId === 0) are never shown here —
   * they are one-time charges that don't represent a recurring "bill due" to the user.
   */
  get currentDueInvoice(): InvoiceRow | null {
    const raw = this.dueRawInvoice();
    return raw ? this.mapInvoice(raw) : null;
  }

  // ── Usage chart (no usage API exists yet — placeholder data) ──

  usageBars: UsageBar[] = [
    { label: 'Wed',   height: 45 },
    { label: 'Thu',   height: 68 },
    { label: 'Fri',   height: 32 },
    { label: 'Sat',   height: 80 },
    { label: 'Sun',   height: 92 },
    { label: 'Mon',   height: 55 },
    { label: 'Today', height: 72, active: true }
  ];

  ngOnInit(): void {
    if (this.authService.isAdmin()) {
      this.router.navigate(['/dashboard/admin/analytics']);
      return;
    }

    this.subscriptionService.getMySubscriptions().subscribe({
      next: subs => {
        // Only ACTIVE counts as a "current plan" on the dashboard.
        // EXPIRED / CANCELLED / no-subscription all render the "No active plan" empty state.
        this.activeSubscription.set(subs.find(s => s.status === 'ACTIVE') ?? null);
      },
      error: () => this.activeSubscription.set(null)
    });

    this.billingService.getMyInvoices().subscribe({
      next: invoices => {
        const sorted = [...invoices].sort(
          (a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
        );
        // Bill hero: only auto-billing cycle renewals (subscriptionId !== 0) that are unpaid.
        // Plan-subscription invoices (subscriptionId === 0) are never "bills due" on the dashboard.
        const due = invoices.find(inv =>
          (inv.status === 'PENDING' || inv.status === 'OVERDUE') &&
          inv.subscriptionId !== 0
        ) ?? null;
        this.dueRawInvoice.set(due);
        this.invoices.set(sorted.slice(0, 4).map(inv => this.mapInvoice(inv)));
        this.loading.set(false);
      },
      error: () => {
        this.invoices.set([]);
        this.loading.set(false);
      }
    });
  }

  browsePlans()      { this.router.navigate(['/dashboard/browse-plans']); }
  upgradePlan()      { this.router.navigate(['/dashboard/upgrade']); }
  viewMyPlan()       { this.router.navigate(['/dashboard/my-plan']); }
  viewAllInvoices()  { this.router.navigate(['/dashboard/invoices']); }
  getMyInvoices()    { this.router.navigate(['/dashboard/invoices']); }
  payNow()           { this.router.navigate(['/dashboard/pay-bill']); }
  viewInvoice()      { this.router.navigate(['/dashboard/invoices']); }

  private mapInvoice(inv: InvoiceResponse): InvoiceRow {
    const date = new Date(inv.dueDate ?? inv.createdAt);
    const status: InvoiceRow['status'] =
      inv.status === 'PAID'                          ? 'paid'    :
      inv.status === 'OVERDUE'                       ? 'overdue' :
      (inv.status === 'FAILED' ||
       inv.status === 'CANCELLED')                   ? 'failed'  :
      inv.status === 'PENDING' && inv.subscriptionId === 0 ? 'failed'  : // abandoned plan payment
      'due';
    const description =
      inv.lineItems?.[0]?.description ??
      `${this.planName} · ${date.toLocaleDateString('en-GB', { month: 'long', year: 'numeric' })}`;
    return {
      number: inv.invoiceNumber,
      date: date.toLocaleDateString('en-GB', { day: 'numeric', month: 'short' }),
      description,
      amount: `₹${Number(inv.amount).toFixed(2)}`,
      status
    };
  }
}

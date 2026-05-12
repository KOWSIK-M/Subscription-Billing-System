import { Component, OnInit, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { SubscriptionService } from '../../../services/subscription';
import { BillingService } from '../../../services/billing';
import { Subscription } from '../../../models/api.models';

@Component({
  selector: 'app-admin-billing',
  standalone: true,
  imports: [],
  templateUrl: './billing.html',
  styleUrl: './billing.css'
})
export class AdminBilling implements OnInit {
  private subscriptionService = inject(SubscriptionService);
  private billingService      = inject(BillingService);

  loading     = signal(true);
  triggerBusy = signal<number | null>(null);
  toast       = signal<{ msg: string; type: 'ok' | 'err' } | null>(null);
  dueToday    = signal<Subscription[]>([]);

  ngOnInit() { this.loadDue(); }

  private loadDue() {
    this.subscriptionService.getSubscriptionsDueToday().subscribe({
      next: subs => { this.dueToday.set(subs); this.loading.set(false); },
      error: ()   => { this.dueToday.set([]);   this.loading.set(false); }
    });
  }

  triggerForSubscription(sub: Subscription) {
    this.triggerBusy.set(sub.id);
    this.billingService.triggerBilling({ subscriptionId: sub.id, provider: 'MOCK' }).subscribe({
      next: res => {
        this.triggerBusy.set(null);
        const msg = res.success ? `Billing triggered for subscription #${sub.id}.` : (res.error ?? 'Billing failed.');
        this.showToast(msg, res.success ? 'ok' : 'err');
      },
      error: (e: HttpErrorResponse) => {
        this.triggerBusy.set(null);
        this.showToast(e.error?.message || 'Trigger failed.', 'err');
      }
    });
  }

  formatDate(d: string) {
    return d ? new Date(d).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' }) : '—';
  }

  private showToast(msg: string, type: 'ok' | 'err') {
    this.toast.set({ msg, type });
    setTimeout(() => this.toast.set(null), 4000);
  }
}

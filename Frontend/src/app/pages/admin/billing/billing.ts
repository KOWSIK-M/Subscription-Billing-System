import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, Validators, ReactiveFormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { SubscriptionService } from '../../../services/subscription';
import { BillingService } from '../../../services/billing';
import { Subscription } from '../../../models/api.models';

@Component({
  selector: 'app-admin-billing',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './billing.html',
  styleUrl: './billing.css'
})
export class AdminBilling implements OnInit {
  private subscriptionService = inject(SubscriptionService);
  private billingService      = inject(BillingService);
  private fb                  = inject(FormBuilder);

  loading       = signal(true);
  triggerBusy   = signal<number | null>(null); // subscriptionId being triggered
  toast         = signal<{ msg: string; type: 'ok' | 'err' } | null>(null);
  dueToday      = signal<Subscription[]>([]);
  triggerResult = signal<string | null>(null);

  manualForm = this.fb.nonNullable.group({
    subscriptionId: [0, [Validators.required, Validators.min(1)]],
    provider:       ['MOCK']
  });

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

  submitManual() {
    if (this.manualForm.invalid) { this.manualForm.markAllAsTouched(); return; }
    const { subscriptionId, provider } = this.manualForm.getRawValue();
    this.triggerBusy.set(subscriptionId);
    this.billingService.triggerBilling({ subscriptionId, provider }).subscribe({
      next: res => {
        this.triggerBusy.set(null);
        this.triggerResult.set(JSON.stringify(res, null, 2));
        this.showToast(res.success ? 'Billing triggered.' : (res.error ?? 'Failed.'), res.success ? 'ok' : 'err');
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

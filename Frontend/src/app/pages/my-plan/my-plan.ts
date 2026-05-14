import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { SubscriptionService } from '../../services/subscription';
import { Subscription } from '../../models/api.models';

@Component({
  selector: 'app-my-plan',
  standalone: true,
  imports: [],
  templateUrl: './my-plan.html',
  styleUrl: './my-plan.css'
})
export class MyPlan implements OnInit {
  private subscriptionService = inject(SubscriptionService);
  private router = inject(Router);

  loading       = signal(true);
  cancelling    = signal(false);
  toast         = signal<{ msg: string; type: 'ok' | 'err' } | null>(null);
  confirmCancel = signal(false);

  activePlan = signal<Subscription | null>(null);
  pastPlans  = signal<Subscription[]>([]);

  ngOnInit() {
    this.loadSubscriptions();
  }

  private loadSubscriptions() {
    this.loading.set(true);
    this.subscriptionService.getMySubscriptions().subscribe({
      next: subs => {
        // Current plan = ACTIVE or EXPIRED (billing due, not yet paid).
        // Stays in "Current plan" section with an "Expired" badge until cancelled.
        const current = subs.find(s => s.status === 'ACTIVE' || s.status === 'EXPIRED') ?? null;
        this.activePlan.set(current);
        // Past plans = anything else that's CANCELLED/EXPIRED but isn't the current one.
        // (Keeps the existing EXPIRED filter intact for any older expired-and-replaced records.)
        this.pastPlans.set(
          subs
            .filter(s => s !== current && (s.status === 'CANCELLED' || s.status === 'EXPIRED'))
            .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
        );
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  /** True when the current plan's renewal bill is due (status flipped to EXPIRED). */
  isPlanExpired(): boolean {
    return this.activePlan()?.status === 'EXPIRED';
  }

  formatDate(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('en-GB', { day: 'numeric', month: 'long', year: 'numeric' });
  }

  formatShortDate(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
  }

  openCancelConfirm()  { this.confirmCancel.set(true); }
  closeCancelConfirm() { this.confirmCancel.set(false); }

  cancelPlan() {
    const active = this.activePlan();
    if (!active) return;
    this.cancelling.set(true);
    this.subscriptionService.cancelSubscription(active.id).subscribe({
      next: () => {
        this.confirmCancel.set(false);
        this.cancelling.set(false);
        this.loadSubscriptions();
        this.showToast('Your plan has been cancelled.', 'ok');
      },
      error: () => {
        this.cancelling.set(false);
        this.confirmCancel.set(false);
        this.showToast('Failed to cancel plan. Please try again.', 'err');
      }
    });
  }

  browsePlans() { this.router.navigate(['/dashboard/browse-plans']); }
  upgradePlan() { this.router.navigate(['/dashboard/upgrade']); }

  private showToast(msg: string, type: 'ok' | 'err') {
    this.toast.set({ msg, type });
    setTimeout(() => this.toast.set(null), 3500);
  }
}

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

  loading                = signal(true);
  cancelling             = signal(false);
  cancellingScheduled    = signal(false);
  toast                  = signal<{ msg: string; type: 'ok' | 'err' } | null>(null);
  confirmCancel          = signal(false);
  confirmCancelScheduled = signal(false);

  activePlan    = signal<Subscription | null>(null);
  scheduledPlan = signal<Subscription | null>(null);
  pastPlans     = signal<Subscription[]>([]);

  ngOnInit() {
    this.loadSubscriptions();
  }

  private loadSubscriptions() {
    this.loading.set(true);
    this.subscriptionService.getMySubscriptions().subscribe({
      next: subs => {
        this.activePlan.set(subs.find(s => s.status === 'ACTIVE') ?? null);
        this.scheduledPlan.set(subs.find(s => s.status === 'SCHEDULED') ?? null);
        this.pastPlans.set(
          subs
            .filter(s => s.status === 'CANCELLED' || s.status === 'EXPIRED')
            .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
        );
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  formatDate(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('en-GB', { day: 'numeric', month: 'long', year: 'numeric' });
  }

  formatShortDate(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
  }

  // ── Cancel active plan ──────────────────────────────────────────────────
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
        // Full reload — backend may have auto-activated the scheduled plan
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

  // ── Cancel upcoming (scheduled) plan ───────────────────────────────────
  openCancelScheduledConfirm()  { this.confirmCancelScheduled.set(true); }
  closeCancelScheduledConfirm() { this.confirmCancelScheduled.set(false); }

  cancelScheduledPlan() {
    const scheduled = this.scheduledPlan();
    if (!scheduled) return;
    this.cancellingScheduled.set(true);
    this.subscriptionService.cancelSubscription(scheduled.id).subscribe({
      next: () => {
        this.confirmCancelScheduled.set(false);
        this.cancellingScheduled.set(false);
        this.loadSubscriptions();
        this.showToast('Upcoming plan cancelled.', 'ok');
      },
      error: () => {
        this.cancellingScheduled.set(false);
        this.confirmCancelScheduled.set(false);
        this.showToast('Failed to cancel upcoming plan. Please try again.', 'err');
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

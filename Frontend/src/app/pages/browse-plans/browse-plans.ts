import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { forkJoin, catchError, of } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../services/auth';
import { PlanService } from '../../services/plan';
import { SubscriptionService } from '../../services/subscription';
import { BillingService } from '../../services/billing';
import { Plan, Subscription, Category } from '../../models/api.models';

// Dialog step sequence
// 'mode'     — choose IMMEDIATE vs AFTER_EXPIRY (only when different plan + has active)
// 'same-warn'— same plan warning (only when selecting current active plan)
// 'provider' — choose UPI / NETBANKING
type DialogStep = 'mode' | 'same-warn' | 'provider' | null;

@Component({
  selector: 'app-browse-plans',
  standalone: true,
  imports: [],
  templateUrl: './browse-plans.html',
  styleUrl: './browse-plans.css'
})
export class BrowsePlans implements OnInit {
  private authService         = inject(AuthService);
  private planService         = inject(PlanService);
  private subscriptionService = inject(SubscriptionService);
  private billingService      = inject(BillingService);
  private router              = inject(Router);

  get isAdmin() { return this.authService.isAdmin(); }

  loading      = signal(true);
  initiating   = signal(false);
  toast        = signal<{ msg: string; type: 'ok' | 'err' } | null>(null);

  plans        = signal<Plan[]>([]);
  activePlan   = signal<Subscription | null>(null);

  dialogStep   = signal<DialogStep>(null);
  selectedPlan = signal<Plan | null>(null);
  selectedMode = signal<'IMMEDIATE' | 'AFTER_EXPIRY'>('IMMEDIATE');

  readonly categories: Category[] = ['HOME', 'OFFICE'];

  ngOnInit() {
    const subs$ = this.isAdmin
      ? of([])
      : this.subscriptionService.getMySubscriptions().pipe(catchError(() => of([])));

    forkJoin({
      plans: this.planService.getAllPlans(),
      subs:  subs$
    }).subscribe({
      next: ({ plans, subs }) => {
        this.plans.set(plans.filter(p => p.active));
        this.activePlan.set(subs.find((s: Subscription) => s.status === 'ACTIVE') ?? null);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  plansByCategory(cat: Category): Plan[] {
    return this.plans().filter(p => p.category === cat);
  }

  isCurrentPlan(plan: Plan): boolean {
    return this.activePlan()?.plan?.id === plan.id;
  }

  openSubscribeDialog(plan: Plan) {
    this.selectedPlan.set(plan);
    const active = this.activePlan();

    if (!active) {
      // No active plan — go straight to provider selection
      this.selectedMode.set('IMMEDIATE');
      this.dialogStep.set('provider');
    } else if (active.plan?.id === plan.id) {
      // Same plan — show warning first
      this.selectedMode.set('AFTER_EXPIRY');
      this.dialogStep.set('same-warn');
    } else {
      // Different plan — ask activation mode first
      this.selectedMode.set('IMMEDIATE');
      this.dialogStep.set('mode');
    }
  }

  confirmSamePlan() {
    // Warn acknowledged — proceed to provider selection with AFTER_EXPIRY mode
    this.dialogStep.set('provider');
  }

  selectMode(mode: 'IMMEDIATE' | 'AFTER_EXPIRY') {
    this.selectedMode.set(mode);
    this.dialogStep.set('provider');
  }

  initiatePayment(provider: 'UPI' | 'NETBANKING') {
    const plan = this.selectedPlan();
    if (!plan) return;

    this.initiating.set(true);
    this.billingService.initiateForPlan({ planId: plan.id, provider, activationMode: this.selectedMode() }).subscribe({
      next: res => {
        this.initiating.set(false);
        this.dialogStep.set(null);
        if (!res.success) {
          this.showToast(res.error ?? 'Failed to initiate payment.', 'err');
          return;
        }
        this.router.navigate(['/dashboard/payment-gateway'], {
          queryParams: {
            invoiceNumber: res.invoiceNumber,
            provider,
            amount:   res.amount,
            currency: res.currency,
            planName: plan.name
          }
        });
      },
      error: (e: HttpErrorResponse) => {
        this.initiating.set(false);
        this.dialogStep.set(null);
        const msg = e.error?.error ?? e.error?.message ?? 'Payment initiation failed. Please try again.';
        this.showToast(msg, 'err');
      }
    });
  }

  closeDialog() {
    this.dialogStep.set(null);
    this.selectedPlan.set(null);
  }

  formatDate(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('en-GB', { day: 'numeric', month: 'long', year: 'numeric' });
  }

  private showToast(msg: string, type: 'ok' | 'err') {
    this.toast.set({ msg, type });
    setTimeout(() => this.toast.set(null), 4500);
  }
}

import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { forkJoin, catchError, of } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../services/auth';
import { PlanService } from '../../services/plan';
import { SubscriptionService } from '../../services/subscription';
import { BillingService } from '../../services/billing';
import { Plan, Subscription, Category, BillingCycle, Tier } from '../../models/api.models';

type CycleFilter = 'ALL' | BillingCycle;
type TierFilter  = 'ALL' | Tier;

type DialogStep = 'switch-confirm' | 'provider' | null;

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

  loading    = signal(true);
  initiating = signal(false);
  toast      = signal<{ msg: string; type: 'ok' | 'err' } | null>(null);

  plans      = signal<Plan[]>([]);
  activePlan = signal<Subscription | null>(null);

  dialogStep   = signal<DialogStep>(null);
  selectedPlan = signal<Plan | null>(null);

  readonly categories: Category[] = ['HOME', 'OFFICE'];

  // Filters
  cycleFilter = signal<CycleFilter>('ALL');
  tierFilter  = signal<TierFilter>('ALL');

  readonly cycleOptions: { key: CycleFilter; label: string }[] = [
    { key: 'ALL',     label: 'All'     },
    { key: 'MONTHLY', label: 'Monthly' },
    { key: 'YEARLY',  label: 'Yearly'  }
  ];

  readonly tierOptions: { key: TierFilter; label: string }[] = [
    { key: 'ALL',    label: 'All'    },
    { key: 'LITE',   label: 'Lite'   },
    { key: 'MEDIUM', label: 'Medium' },
    { key: 'HEAVY',  label: 'Heavy'  }
  ];

  setCycleFilter(c: CycleFilter) { this.cycleFilter.set(c); }
  setTierFilter(t: TierFilter)   { this.tierFilter.set(t); }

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
    const cycle = this.cycleFilter();
    const tier  = this.tierFilter();
    return this.plans().filter(p =>
      p.category === cat &&
      (cycle === 'ALL' || p.billingCycle === cycle) &&
      (tier  === 'ALL' || p.tier         === tier)
    );
  }

  isCurrentPlan(plan: Plan): boolean {
    return this.activePlan()?.plan?.id === plan.id;
  }

  openSubscribeDialog(plan: Plan) {
    if (this.isCurrentPlan(plan)) return; // already current plan — button is disabled anyway
    this.selectedPlan.set(plan);
    if (this.activePlan()) {
      // Has active plan — confirm cancel and switch
      this.dialogStep.set('switch-confirm');
    } else {
      // No active plan — go straight to payment
      this.dialogStep.set('provider');
    }
  }

  confirmSwitch() {
    this.dialogStep.set('provider');
  }

  initiatePayment(provider: 'UPI' | 'NETBANKING') {
    const plan = this.selectedPlan();
    if (!plan) return;

    this.initiating.set(true);
    this.billingService.initiateForPlan({ planId: plan.id, provider, activationMode: 'IMMEDIATE' }).subscribe({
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

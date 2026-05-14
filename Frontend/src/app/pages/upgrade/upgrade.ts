import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { HttpErrorResponse } from '@angular/common/http';
import { PlanService } from '../../services/plan';
import { SubscriptionService } from '../../services/subscription';
import { BillingService } from '../../services/billing';
import { Plan, Subscription, Category, BillingCycle, Tier } from '../../models/api.models';

type DialogStep = 'switch-confirm' | 'provider' | null;
type CycleFilter = 'ALL' | BillingCycle;
type TierFilter  = 'ALL' | Tier;

@Component({
  selector: 'app-upgrade',
  standalone: true,
  imports: [],
  templateUrl: './upgrade.html',
  styleUrl: './upgrade.css'
})
export class Upgrade implements OnInit {
  private planService         = inject(PlanService);
  private subscriptionService = inject(SubscriptionService);
  private billingService      = inject(BillingService);
  private router              = inject(Router);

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
    forkJoin({
      plans: this.planService.getAllPlans(),
      subs:  this.subscriptionService.getMySubscriptions()
    }).subscribe({
      next: ({ plans, subs }) => {
        this.activePlan.set(subs.find(s => s.status === 'ACTIVE') ?? null);
        this.plans.set(plans.filter(p => p.active));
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

  openSwitchDialog(plan: Plan) {
    if (this.isCurrentPlan(plan)) return;
    this.selectedPlan.set(plan);
    if (this.activePlan()) {
      this.dialogStep.set('switch-confirm');
    } else {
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

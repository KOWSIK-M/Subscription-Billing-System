import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, Validators, ReactiveFormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { PlanService } from '../../../services/plan';
import { Plan, BillingCycle, Category, Tier } from '../../../models/api.models';

@Component({
  selector: 'app-admin-plans',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './plans.html',
  styleUrl: './plans.css'
})
export class AdminPlans implements OnInit {
  private planService = inject(PlanService);
  private fb          = inject(FormBuilder);

  loading     = signal(true);
  formOpen    = signal(false);
  submitting  = signal(false);
  toast       = signal<{ msg: string; type: 'ok' | 'err' } | null>(null);
  plans       = signal<Plan[]>([]);

  editingPlanId = signal<number | null>(null);
  deleteConfirmId = signal<number | null>(null);
  deleting = signal(false);

  readonly categories: Category[]    = ['HOME', 'OFFICE'];
  readonly tiers: Tier[]             = ['LITE', 'MEDIUM', 'HEAVY'];
  readonly billingCycles: BillingCycle[] = ['MONTHLY', 'YEARLY'];

  form = this.fb.nonNullable.group({
    name:         ['', Validators.required],
    price:        [0,  [Validators.required, Validators.min(1)]],
    billingCycle: ['MONTHLY' as BillingCycle, Validators.required],
    category:     ['HOME' as Category,        Validators.required],
    tier:         ['LITE' as Tier,            Validators.required],
    speed:        ['', Validators.required],
    data:         ['', Validators.required],
    maxDevices:   [''],
    ottSupport:   [false]
  });

  ngOnInit() { this.load(); }

  private load() {
    this.planService.getAllPlans().subscribe({
      next: plans => { this.plans.set(plans); this.loading.set(false); },
      error: ()   => { this.plans.set([]);    this.loading.set(false); }
    });
  }

  openForm() {
    this.editingPlanId.set(null);
    this.formOpen.set(true);
    this.form.reset({ billingCycle: 'MONTHLY', category: 'HOME', tier: 'LITE', price: 0, name: '', speed: '', data: '', maxDevices: '', ottSupport: false });
  }

  openEditForm(plan: Plan) {
    this.editingPlanId.set(plan.id);
    this.formOpen.set(true);
    this.form.setValue({
      name:         plan.name,
      price:        plan.price,
      billingCycle: plan.billingCycle,
      category:     plan.category,
      tier:         plan.tier,
      speed:        plan.speed,
      data:         plan.data,
      maxDevices:   plan.maxDevices ?? '',
      ottSupport:   plan.ottSupport
    });
  }

  closeForm() {
    this.formOpen.set(false);
    this.editingPlanId.set(null);
  }

  submit() {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.submitting.set(true);
    const editId = this.editingPlanId();

    if (editId !== null) {
      this.planService.updatePlan(editId, this.form.getRawValue()).subscribe({
        next: updated => {
          this.plans.update(list => list.map(p => p.id === updated.id ? updated : p));
          this.submitting.set(false);
          this.formOpen.set(false);
          this.editingPlanId.set(null);
          this.showToast(`Plan "${updated.name}" updated.`, 'ok');
        },
        error: (e: HttpErrorResponse) => {
          this.submitting.set(false);
          this.showToast(e.error?.message || 'Failed to update plan.', 'err');
        }
      });
    } else {
      this.planService.createPlan(this.form.getRawValue()).subscribe({
        next: plan => {
          this.plans.update(list => [...list, plan]);
          this.submitting.set(false);
          this.formOpen.set(false);
          this.showToast(`Plan "${plan.name}" created.`, 'ok');
        },
        error: (e: HttpErrorResponse) => {
          this.submitting.set(false);
          this.showToast(e.error?.message || 'Failed to create plan.', 'err');
        }
      });
    }
  }

  confirmDelete(planId: number) {
    this.deleteConfirmId.set(planId);
  }

  cancelDelete() {
    this.deleteConfirmId.set(null);
  }

  deletePlan(planId: number) {
    this.deleting.set(true);
    this.planService.deletePlan(planId).subscribe({
      next: () => {
        this.plans.update(list => list.filter(p => p.id !== planId));
        this.deleteConfirmId.set(null);
        this.deleting.set(false);
        this.showToast('Plan deleted.', 'ok');
      },
      error: (e: HttpErrorResponse) => {
        this.deleting.set(false);
        this.deleteConfirmId.set(null);
        this.showToast(e.error?.message || 'Failed to delete plan.', 'err');
      }
    });
  }

  plansByCategory(cat: Category): Plan[] {
    return this.plans().filter(p => p.category === cat);
  }

  private showToast(msg: string, type: 'ok' | 'err') {
    this.toast.set({ msg, type });
    setTimeout(() => this.toast.set(null), 3500);
  }
}

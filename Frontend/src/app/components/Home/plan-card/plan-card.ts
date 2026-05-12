import { Component, Input } from '@angular/core';
import { RouterLink } from '@angular/router';

export interface PlanData {
  name: string;
  tagline: string;
  speed: string;
  unit: string;
  data: string;
  monthlyPrice: number;
  yearlyPrice: number;
  features: string[];
  featured?: boolean;
  badge?: string;
}

@Component({
  selector: 'app-plan-card',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './plan-card.html',
  styleUrl: './plan-card.css'
})
export class PlanCardComponent {
  @Input({ required: true }) plan!: PlanData;
  @Input() cycle: 'monthly' | 'yearly' = 'monthly';

  get displayPrice(): string {
    const price = this.cycle === 'monthly' ? this.plan.monthlyPrice : this.plan.yearlyPrice;
    return price.toLocaleString('en-IN');
  }

  get priceSuffix(): string {
    return this.cycle === 'monthly' ? '/month' : '/year';
  }

  get priceSubtext(): string {
    if (this.cycle === 'monthly') {
      return `or ₹${this.plan.yearlyPrice.toLocaleString('en-IN')} / year (save 16%)`;
    }
    return `≈ ₹${this.plan.monthlyPrice.toLocaleString('en-IN')} / month, billed yearly`;
  }
}
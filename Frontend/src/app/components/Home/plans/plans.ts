import { Component } from '@angular/core';
import { PlanCardComponent, PlanData } from '../plan-card/plan-card';

type Category = 'home' | 'office';
type Cycle = 'monthly' | 'yearly';

@Component({
  selector: 'app-plans',
  standalone: true,
  imports: [PlanCardComponent],
  templateUrl: './plans.html',
  styleUrl: './plans.css'
})
export class PlansComponent {
  category: Category = 'home';
  cycle: Cycle = 'monthly';

  // Plan data — later this will come from your backend API
  private plansData: Record<Category, PlanData[]> = {
    home: [
      {
        name: 'Lite',
        tagline: 'Browsing, video calls, HD streaming. For 1–2 person homes.',
        speed: '50', unit: 'Mbps',
        data: '1 TB monthly data',
        monthlyPrice: 499, yearlyPrice: 4990,
        features: ['Free dual-band router', 'Free installation', 'Up to 8 connected devices', 'Chat & email support']
      },
      {
        name: 'Medium',
        tagline: 'Streaming, gaming, work-from-home. For families & small teams.',
        speed: '150', unit: 'Mbps',
        data: 'Unlimited data',
        monthlyPrice: 799, yearlyPrice: 7990,
        features: ['Free Wi-Fi 6 router', 'Free installation', 'Up to 20 devices', '24/7 priority support', 'OTT bundle (4 apps)'],
        featured: true, badge: 'Most popular'
      },
      {
        name: 'Heavy',
        tagline: 'Power users, 4K streaming, serious gaming. For large households.',
        speed: '300', unit: 'Mbps',
        data: 'Unlimited data',
        monthlyPrice: 1299, yearlyPrice: 12990,
        features: ['Wi-Fi 6 mesh router', 'Free installation', 'Unlimited devices', 'Dedicated account support', 'OTT bundle (6 apps)']
      }
    ],
    office: [
      {
        name: 'Lite',
        tagline: 'Small offices, basic productivity needs.',
        speed: '100', unit: 'Mbps',
        data: '1.5 TB monthly data',
        monthlyPrice: 999, yearlyPrice: 9990,
        features: ['Free dual-band router', 'Free installation', 'Up to 15 devices', 'Business support']
      },
      {
        name: 'Medium',
        tagline: 'Growing teams, video conferencing, cloud apps.',
        speed: '300', unit: 'Mbps',
        data: 'Unlimited data',
        monthlyPrice: 1799, yearlyPrice: 17990,
        features: ['Free Wi-Fi 6 router', 'Free installation', 'Up to 40 devices', 'Static IP available', '24/7 priority support'],
        featured: true, badge: 'Most popular'
      },
      {
        name: 'Heavy',
        tagline: 'High-traffic offices, large teams, mission-critical uptime.',
        speed: '1', unit: 'Gbps',
        data: 'Unlimited data',
        monthlyPrice: 2999, yearlyPrice: 29990,
        features: ['Wi-Fi 6 mesh router', 'Free installation', 'Unlimited devices', 'Dedicated account manager', 'SLA guarantee']
      }
    ]
  };

  get currentPlans(): PlanData[] {
    return this.plansData[this.category];
  }

  setCategory(cat: Category) { this.category = cat; }
  setCycle(c: Cycle) { this.cycle = c; }
}
import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { SubscriptionService } from '../../services/subscription';
import { Subscription } from '../../models/api.models';

@Component({
  selector: 'app-ott',
  standalone: true,
  imports: [],
  templateUrl: './ott.html',
  styleUrl: './ott.css'
})
export class OttAddons implements OnInit {
  private subscriptionService = inject(SubscriptionService);
  private router = inject(Router);

  loading   = signal(true);
  activeSub = signal<Subscription | null>(null);

  ngOnInit() {
    this.subscriptionService.getMySubscriptions().subscribe({
      next: subs => {
        const active = subs.find(s => s.status === 'ACTIVE') ?? null;
        this.activeSub.set(active);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  get hasOtt(): boolean   { return this.activeSub()?.plan?.ottSupport ?? false; }
  get planName(): string  { return this.activeSub()?.plan?.name ?? '—'; }
  get hasPlan(): boolean  { return !!this.activeSub(); }

  upgrade()     { this.router.navigate(['/dashboard/upgrade']); }
  browsePlans() { this.router.navigate(['/dashboard/browse-plans']); }
}

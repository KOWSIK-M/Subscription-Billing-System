import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LowerCasePipe } from '@angular/common';
import { forkJoin, catchError, of } from 'rxjs';
import { UserService } from '../../../services/user';
import { PlanService } from '../../../services/plan';
import { SubscriptionService } from '../../../services/subscription';
import { AuthService } from '../../../services/auth';
import { UserResponse, Plan, Subscription } from '../../../models/api.models';

@Component({
  selector: 'app-admin-analytics',
  standalone: true,
  imports: [RouterLink, LowerCasePipe],
  templateUrl: './analytics.html',
  styleUrl: './analytics.css'
})
export class AdminAnalytics implements OnInit {
  private userService         = inject(UserService);
  private planService         = inject(PlanService);
  private subscriptionService = inject(SubscriptionService);
  private authService         = inject(AuthService);

  currentUser = this.authService.currentUser;
  todayString = new Date().toLocaleDateString('en-GB', { weekday: 'long', day: 'numeric', month: 'long' });

  loading = signal(true);
  users                 = signal<UserResponse[]>([]);
  plans                 = signal<Plan[]>([]);
  subscriptionsDueToday = signal<Subscription[]>([]);

  get totalUsers()    { return this.users().length; }
  get activeUsers()   { return this.users().filter(u => u.status === 'ACTIVE').length; }
  get inactiveUsers() { return this.users().filter(u => u.status !== 'ACTIVE').length; }
  get totalPlans()    { return this.plans().length; }
  get activePlans()   { return this.plans().filter(p => p.active).length; }
  get dueToday()      { return this.subscriptionsDueToday().length; }

  get recentUsers(): UserResponse[] {
    return [...this.users()]
      .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
      .slice(0, 6);
  }

  ngOnInit() {
    forkJoin({
      users: this.userService.getAllUsers().pipe(catchError(() => of<UserResponse[]>([]))),
      plans: this.planService.getAllPlans().pipe(catchError(() => of<Plan[]>([]))),
      due:   this.subscriptionService.getSubscriptionsDueToday().pipe(catchError(() => of<Subscription[]>([])))
    }).subscribe(({ users, plans, due }) => {
      this.users.set(users);
      this.plans.set(plans);
      this.subscriptionsDueToday.set(due);
      this.loading.set(false);
    });
  }

  formatDate(dateStr: string): string {
    if (!dateStr) return '—';
    return new Date(dateStr).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' });
  }

  userInitials(user: UserResponse): string {
    const f = user.firstName?.[0] ?? '';
    const l = user.lastName?.[0] ?? '';
    return (f + l).toUpperCase() || user.username.substring(0, 2).toUpperCase();
  }
}

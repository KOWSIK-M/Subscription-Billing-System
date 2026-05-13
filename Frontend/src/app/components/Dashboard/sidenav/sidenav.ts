import { Component, EventEmitter, Input, Output, inject, computed } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../../services/auth';

export interface NavLink {
  label: string;
  path: string;
  icon: string;
  badge?: string;
}

export interface NavSection {
  title: string;
  links: NavLink[];
}

@Component({
  selector: 'app-sidenav',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './sidenav.html',
  styleUrl: './sidenav.css'
})
export class Sidenav {
  @Input() open = true;
  @Output() linkClicked = new EventEmitter<void>();

  private authService = inject(AuthService);
  isAdmin = this.authService.isAdmin;
  currentUser = this.authService.currentUser;

  private subscriberSections: NavSection[] = [
    {
      title: 'Overview',
      links: [
        { label: 'Dashboard',        path: '/dashboard/overview',        icon: 'M3 3h7v7H3zM14 3h7v7h-7zM14 14h7v7h-7zM3 14h7v7H3z' },
        { label: 'My plan',          path: '/dashboard/my-plan',         icon: 'M22 11.08V12a10 10 0 1 1-5.93-9.14' }
      ]
    },
    {
      title: 'Billing',
      links: [
        { label: 'Pay bill',         path: '/dashboard/pay-bill',        icon: 'M1 4h22v16H1z M1 10h22', badge: 'DUE' },
        { label: 'Invoices',         path: '/dashboard/invoices',        icon: 'M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6' },
        { label: 'Payment methods',  path: '/dashboard/payment-methods', icon: 'M2 5h20v14H2z M2 10h20' }
      ]
    },
    {
      title: 'Plans',
      links: [
        { label: 'Browse plans',     path: '/dashboard/browse-plans',    icon: 'M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z' },
        { label: 'Upgrade',          path: '/dashboard/upgrade',         icon: 'M23 6 13.5 15.5 8.5 10.5 1 18 M17 6h6v6' }
      ]
    },
    {
      title: 'Support',
      links: [
        { label: 'Support tickets',  path: '/dashboard/tickets',         icon: 'M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z' }
      ]
    }
  ];

  private adminSections: NavSection[] = [
    {
      title: 'Overview',
      links: [
        { label: 'Analytics',         path: '/dashboard/admin/analytics', icon: 'M18 20V10 M12 20V4 M6 20v-6' }
      ]
    },
    {
      title: 'Users',
      links: [
        { label: 'All users',         path: '/dashboard/admin/users',     icon: 'M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2 M9 7a4 4 0 1 0 0 8 4 4 0 0 0 0-8z M23 21v-2a4 4 0 0 0-3-3.87 M16 3.13a4 4 0 0 1 0 7.75' }
      ]
    },
    {
      title: 'Plans',
      links: [
        { label: 'Manage plans',      path: '/dashboard/admin/plans',     icon: 'M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z' },
        { label: 'Browse plans',      path: '/dashboard/browse-plans',    icon: 'M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z M12 8v8 M8 12h8' }
      ]
    },
    {
      title: 'Billing',
      links: [
        { label: 'Billing & invoices', path: '/dashboard/admin/billing',  icon: 'M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z M14 2v6h6 M16 13H8 M16 17H8 M10 9H8' }
      ]
    }
  ];

  sections = computed(() =>
    this.isAdmin() ? this.adminSections : this.subscriberSections
  );

  onLinkClick() { this.linkClicked.emit(); }
}

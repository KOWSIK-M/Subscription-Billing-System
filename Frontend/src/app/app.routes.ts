import { Routes } from '@angular/router';
import { authGuard }    from './guards/auth-guard';
import { adminGuard }   from './guards/admin-guard';
import { guestGuard }   from './guards/guest-guard';
import { supportGuard } from './guards/support-guard';

/**
 * All page components are lazy-loaded via loadComponent().
 * Angular will code-split each route into its own bundle — the browser only
 * downloads a page's JS when the user navigates to it for the first time.
 *
 * Guards remain static imports because they execute synchronously before
 * the route resolves and are tiny — no benefit to lazy-loading them.
 */
export const routes: Routes = [

  // ── Public — redirect to dashboard if already logged in ──────────────────
  {
    path: '',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/home/home').then(m => m.HomeComponent)
  },
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/login/login').then(m => m.Login)
  },
  {
    path: 'register',
    canActivate: [guestGuard],
    data: { mode: 'register' },
    loadComponent: () => import('./pages/login/login').then(m => m.Login)
  },

  // ── Public info pages ─────────────────────────────────────────────────────
  { path: 'contact',  loadComponent: () => import('./pages/contact/contact').then(m => m.ContactPage) },
  { path: 'faq',      loadComponent: () => import('./pages/faq/faq').then(m => m.FaqPage) },
  { path: 'business', loadComponent: () => import('./pages/business/business').then(m => m.BusinessPage) },
  { path: 'coverage', loadComponent: () => import('./pages/coverage/coverage').then(m => m.CoveragePage) },

  // ── Password reset flow — public ──────────────────────────────────────────
  { path: 'forgot-password', loadComponent: () => import('./pages/forgot-password/forgot-password').then(m => m.ForgotPassword) },
  { path: 'verify-otp',      loadComponent: () => import('./pages/verify-otp/verify-otp').then(m => m.VerifyOtp) },
  { path: 'reset-password',  loadComponent: () => import('./pages/reset-password/reset-password').then(m => m.ResetPassword) },

  // ── Protected dashboard shell (shared topbar + sidenav) ───────────────────
  {
    path: 'dashboard',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/dashboard/dashboard').then(m => m.Dashboard),
    children: [
      { path: '', redirectTo: 'overview', pathMatch: 'full' },

      // Subscriber routes
      { path: 'overview',           loadComponent: () => import('./components/Dashboard/overview/overview').then(m => m.Overview) },
      { path: 'profile',            loadComponent: () => import('./pages/profile/profile').then(m => m.Profile) },
      { path: 'my-plan',            loadComponent: () => import('./pages/my-plan/my-plan').then(m => m.MyPlan) },
      { path: 'browse-plans',       loadComponent: () => import('./pages/browse-plans/browse-plans').then(m => m.BrowsePlans) },
      { path: 'upgrade',            loadComponent: () => import('./pages/upgrade/upgrade').then(m => m.Upgrade) },
      { path: 'payment-gateway',    loadComponent: () => import('./pages/payment-gateway/payment-gateway').then(m => m.PaymentGateway) },
      { path: 'payment-processing', loadComponent: () => import('./pages/payment-processing/payment-processing').then(m => m.PaymentProcessing) },
      { path: 'invoices',           loadComponent: () => import('./pages/invoices/invoices').then(m => m.Invoices) },
      { path: 'pay-bill',           loadComponent: () => import('./pages/pay-bill/pay-bill').then(m => m.PayBill) },
      { path: 'payment-methods',    loadComponent: () => import('./pages/payment-methods/payment-methods').then(m => m.PaymentMethods) },
      { path: 'ott',                loadComponent: () => import('./pages/ott/ott').then(m => m.OttAddons) },
      { path: 'notifications',      loadComponent: () => import('./pages/notifications/notifications').then(m => m.Notifications) },
      { path: 'tickets',            loadComponent: () => import('./pages/tickets/tickets').then(m => m.Tickets) },

      // Admin-only routes — double-guarded (authGuard on parent + adminGuard here)
      {
        path: 'admin',
        canActivate: [adminGuard],
        children: [
          { path: '', redirectTo: 'analytics', pathMatch: 'full' },
          { path: 'analytics',      loadComponent: () => import('./pages/admin/analytics/analytics').then(m => m.AdminAnalytics) },
          { path: 'users',          loadComponent: () => import('./pages/admin/users/users').then(m => m.AdminUsers) },
          { path: 'plans',          loadComponent: () => import('./pages/admin/plans/plans').then(m => m.AdminPlans) },
          { path: 'billing',        loadComponent: () => import('./pages/admin/billing/billing').then(m => m.AdminBilling) },
          { path: 'notifications',  loadComponent: () => import('./pages/admin/notifications/notifications').then(m => m.AdminNotifications) },
          { path: 'support',        loadComponent: () => import('./pages/admin/support/support').then(m => m.AdminSupport) },
          { path: 'support-agents', loadComponent: () => import('./pages/admin/support-agents/support-agents').then(m => m.AdminSupportAgents) },
        ]
      }
    ]
  },

  // ── Support staff — separate auth flow, own dashboard shell ──────────────
  { path: 'support-login', loadComponent: () => import('./pages/support-login/support-login').then(m => m.SupportLogin) },
  {
    path: 'support-portal',
    canActivate: [supportGuard],
    loadComponent: () => import('./pages/support-dashboard/support-dashboard').then(m => m.SupportDashboard),
    children: [
      { path: '',        redirectTo: 'tickets', pathMatch: 'full' },
      { path: 'tickets', loadComponent: () => import('./pages/support-portal/support-portal').then(m => m.SupportPortal) },
    ]
  },

  { path: '**', redirectTo: '' }
];

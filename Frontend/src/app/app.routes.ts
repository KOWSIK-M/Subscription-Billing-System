import { Routes } from '@angular/router';
import { HomeComponent } from './pages/home/home';
import { Login } from './pages/login/login';
import { Register } from './pages/register/register';
import { ForgotPassword } from './pages/forgot-password/forgot-password';
import { VerifyOtp } from './pages/verify-otp/verify-otp';
import { ResetPassword } from './pages/reset-password/reset-password';
import { Dashboard } from './pages/dashboard/dashboard';
import { authGuard } from './guards/auth-guard';
import { adminGuard } from './guards/admin-guard';
import { guestGuard } from './guards/guest-guard';
import { Overview } from './components/Dashboard/overview/overview';
import { Profile } from './pages/profile/profile';
import { MyPlan } from './pages/my-plan/my-plan';
import { BrowsePlans } from './pages/browse-plans/browse-plans';
import { Upgrade } from './pages/upgrade/upgrade';
import { PaymentProcessing } from './pages/payment-processing/payment-processing';
import { AdminAnalytics } from './pages/admin/analytics/analytics';
import { AdminUsers } from './pages/admin/users/users';
import { AdminPlans } from './pages/admin/plans/plans';
import { AdminBilling } from './pages/admin/billing/billing';
import { Invoices } from './pages/invoices/invoices';
import { PaymentGateway } from './pages/payment-gateway/payment-gateway';
import { PayBill } from './pages/pay-bill/pay-bill';
import { PaymentMethods } from './pages/payment-methods/payment-methods';
import { OttAddons } from './pages/ott/ott';
import { Notifications } from './pages/notifications/notifications';
import { Tickets } from './pages/tickets/tickets';
import { AdminNotifications } from './pages/admin/notifications/notifications';
import { AdminSupport } from './pages/admin/support/support';
import { AdminSupportAgents } from './pages/admin/support-agents/support-agents';
import { SupportLogin } from './pages/support-login/support-login';
import { SupportDashboard } from './pages/support-dashboard/support-dashboard';
import { SupportPortal } from './pages/support-portal/support-portal';
import { supportGuard } from './guards/support-guard';
import { ContactPage } from './pages/contact/contact';
import { FaqPage } from './pages/faq/faq';
import { BusinessPage } from './pages/business/business';
import { CoveragePage } from './pages/coverage/coverage';

export const routes: Routes = [
  // Public — redirect to dashboard if already logged in
  { path: '',                component: HomeComponent,  canActivate: [guestGuard] },
  { path: 'login',    component: Login, canActivate: [guestGuard] },
  { path: 'register', component: Login, canActivate: [guestGuard], data: { mode: 'register' } },

  // Public info pages
  { path: 'contact',  component: ContactPage },
  { path: 'faq',      component: FaqPage },
  { path: 'business', component: BusinessPage },
  { path: 'coverage', component: CoveragePage },

  // Password reset flow — public
  { path: 'forgot-password', component: ForgotPassword },
  { path: 'verify-otp',      component: VerifyOtp },
  { path: 'reset-password',  component: ResetPassword },

  // Protected dashboard shell (shared topbar + sidenav)
  {
    path: 'dashboard',
    component: Dashboard,
    canActivate: [authGuard],
    children: [
      { path: '', redirectTo: 'overview', pathMatch: 'full' },

      // Subscriber routes
      { path: 'overview',           component: Overview },
      { path: 'profile',            component: Profile },
      { path: 'my-plan',            component: MyPlan },
      { path: 'browse-plans',       component: BrowsePlans },
      { path: 'upgrade',            component: Upgrade },
      { path: 'payment-gateway',    component: PaymentGateway },
      { path: 'payment-processing', component: PaymentProcessing },
      { path: 'invoices',           component: Invoices },
      { path: 'pay-bill',           component: PayBill },
      { path: 'payment-methods',    component: PaymentMethods },
      { path: 'ott',                component: OttAddons },
      { path: 'notifications',      component: Notifications },
      { path: 'tickets',            component: Tickets },

      // Admin-only routes — double-guarded (authGuard on parent + adminGuard here)
      {
        path: 'admin',
        canActivate: [adminGuard],
        children: [
          { path: '',                redirectTo: 'analytics', pathMatch: 'full' },
          { path: 'analytics',       component: AdminAnalytics },
          { path: 'users',           component: AdminUsers },
          { path: 'plans',           component: AdminPlans },
          { path: 'billing',         component: AdminBilling },
          { path: 'notifications',   component: AdminNotifications },
          { path: 'support',         component: AdminSupport },
          { path: 'support-agents',  component: AdminSupportAgents },
        ]
      }
    ]
  },

  // Support staff — separate auth flow, own dashboard shell
  { path: 'support-login', component: SupportLogin },
  {
    path: 'support-portal',
    component: SupportDashboard,
    canActivate: [supportGuard],
    children: [
      { path: '',        redirectTo: 'tickets', pathMatch: 'full' },
      { path: 'tickets', component: SupportPortal },
    ]
  },

  { path: '**', redirectTo: '' }
];

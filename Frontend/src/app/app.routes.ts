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
import { ContactPage } from './pages/contact/contact';
import { FaqPage } from './pages/faq/faq';

export const routes: Routes = [
  // Public — redirect to dashboard if already logged in
  { path: '',                component: HomeComponent,  canActivate: [guestGuard] },
  { path: 'login',    component: Login, canActivate: [guestGuard] },
  { path: 'register', component: Login, canActivate: [guestGuard], data: { mode: 'register' } },

  // Public info pages
  { path: 'contact', component: ContactPage },
  { path: 'faq',     component: FaqPage },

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
      { path: 'overview',      component: Overview },
      { path: 'profile',       component: Profile },
      { path: 'my-plan',            component: MyPlan },
      { path: 'browse-plans',       component: BrowsePlans },
      { path: 'upgrade',            component: Upgrade },
      { path: 'payment-gateway',    component: PaymentGateway },
      { path: 'payment-processing', component: PaymentProcessing },
      { path: 'invoices',           component: Invoices },
      { path: 'pay-bill',           component: PayBill },
      { path: 'payment-methods',    component: PaymentMethods },
      { path: 'ott',                component: OttAddons },

      // Admin-only routes — double-guarded (authGuard on parent + adminGuard here)
      {
        path: 'admin',
        canActivate: [adminGuard],
        children: [
          { path: '',           redirectTo: 'analytics', pathMatch: 'full' },
          { path: 'analytics',  component: AdminAnalytics },
          { path: 'users',      component: AdminUsers },
          { path: 'plans',      component: AdminPlans },
          { path: 'billing',    component: AdminBilling },
        ]
      }
    ]
  },

  { path: '**', redirectTo: '' }
];

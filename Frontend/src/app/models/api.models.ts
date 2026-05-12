// Domain models — field names must match backend JSON exactly

// ─── User / Auth ───────────────────────────────────────────────
export interface UserResponse {
  id: number;
  username: string;
  email: string;
  firstName: string;
  lastName: string;
  status: string;
  roles: string[];
  createdAt: string;
  updatedAt: string;
}

export interface SubscriberResponse {
  subscriberId: number;
  userId: number;
  phone: string;
  companyName: string;
  billingAddress: string;
  city: string;
  state: string;
  country: string;
  zipCode: string;
  currency: string;
  timezone: string;
  createdAt: string;
  updatedAt: string;
}

export interface UpdateUserRequest {
  firstName?: string;
  lastName?: string;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

export interface UpdateSubscriberRequest {
  phone?: string;
  companyName?: string;
  billingAddress?: string;
  city?: string;
  state?: string;
  country?: string;
  zipCode?: string;
  currency?: string;
  timezone?: string;
}

// ─── Plans ─────────────────────────────────────────────────────
export type BillingCycle = 'MONTHLY' | 'YEARLY';
export type Category = 'HOME' | 'OFFICE';
export type Tier = 'LITE' | 'MEDIUM' | 'HEAVY';

export interface Plan {
  id: number;
  name: string;
  price: number;
  billingCycle: BillingCycle;
  category: Category;
  tier: Tier;
  active: boolean;
  data: string;
  speed: string;
  maxDevices: string | null;
  ottSupport: boolean;
}

export interface PlanRequest {
  name: string;
  price: number;
  billingCycle: BillingCycle;
  category: Category;
  tier: Tier;
  speed: string;
  data: string;
  maxDevices: string;
  ottSupport: boolean;
}

// ─── Subscriptions ─────────────────────────────────────────────
export type SubscriptionStatus = 'ACTIVE' | 'CANCELLED' | 'EXPIRED' | 'PENDING' | 'SCHEDULED';

export interface Subscription {
  id: number;
  userId: number;
  plan: Plan | null;
  status: SubscriptionStatus;
  startDate: string;
  nextBillingDate: string;
  createdAt: string;
}

export interface SubscribeRequest {
  planId: number;
  activationMode: 'IMMEDIATE' | 'AFTER_EXPIRY';
}

export interface SubscribeResponse {
  message: string;
  subscription: Subscription;
}

export interface InitiatePlanPaymentRequest {
  planId: number;
  provider: 'UPI' | 'NETBANKING';
  activationMode: 'IMMEDIATE' | 'AFTER_EXPIRY';
}

export interface InitiatePlanPaymentResponse {
  success: boolean;
  message: string;
  invoiceNumber: string;
  amount: number;
  currency: string;
  planId: number;
  error?: string;
}

export type PaymentStatus = 'INITIATED' | 'PROCESSING' | 'SUCCESS' | 'FAILED';

export interface PaymentStatusResponse {
  paymentId?: number;
  providerPaymentId?: string | null;
  status: PaymentStatus;
  message: string;
}

// ─── Billing / Invoices ────────────────────────────────────────
export type InvoiceStatus = 'PENDING' | 'PAID' | 'OVERDUE' | 'CANCELLED';

export interface InvoiceLineItem {
  description: string;
  amount: number;
}

export interface InvoiceResponse {
  id: number;
  invoiceNumber: string;
  subscriptionId: number;
  userId: number;
  amount: number;
  currency: string;
  status: InvoiceStatus;
  dueDate: string;
  createdAt: string;
  lineItems: InvoiceLineItem[];
}

export interface BillingTriggerRequest {
  subscriptionId: number;
  provider?: string;
}

export interface BillingTriggerResponse {
  success: boolean;
  message: string;
  subscriptionId: number;
  error?: string;
}

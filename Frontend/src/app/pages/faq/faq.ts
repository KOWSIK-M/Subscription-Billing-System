import { Component, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

interface FaqItem {
  q: string;
  a: string;
  open: boolean;
}

interface FaqCategory {
  label: string;
  icon: string;
  items: FaqItem[];
}

@Component({
  selector: 'app-faq',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './faq.html',
  styleUrl: './faq.css'
})
export class FaqPage {
  activeCategory = signal(0);

  categories: FaqCategory[] = [
    {
      label: 'Plans & Pricing',
      icon: 'M21 16V8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16z',
      items: [
        { q: 'What plans does LEVI Networks offer?', a: 'We offer a range of fiber broadband plans starting from 50 Mbps all the way up to 1 Gbps for homes, and dedicated leased-line options for offices. Visit our Plans page for the latest pricing.', open: false },
        { q: 'Can I switch plans after subscribing?', a: 'Yes. You can upgrade or downgrade your plan at any time from your dashboard. Upgrades take effect immediately; downgrades apply from the next billing cycle.', open: false },
        { q: 'Is there a free trial available?', a: 'We offer a 7-day free trial on select home plans for new customers. Contact our sales team or sign up online to check eligibility in your area.', open: false },
        { q: 'Are there any installation charges?', a: 'Installation is free for most residential areas within Chennai. A one-time equipment deposit of ₹500 is refundable when you return the router in good condition.', open: false },
        { q: 'Do prices include GST?', a: 'All displayed prices are exclusive of GST. An 18% GST is applied at checkout and reflected on your invoice. We are GST-registered (GSTIN 33ABCDE1234F1Z5).', open: false }
      ]
    },
    {
      label: 'Billing & Payments',
      icon: 'M1 4h22v16H1z M1 10h22',
      items: [
        { q: 'When is my bill generated?', a: 'Bills are generated on the same date each month based on your activation date. You will receive an email notification and can also view it under Invoices in your dashboard.', open: false },
        { q: 'What payment methods are accepted?', a: 'We accept UPI, net banking, debit/credit cards (Visa, Mastercard, RuPay), and NEFT/RTGS transfers. You can also set up auto-pay from your dashboard.', open: false },
        { q: 'Is auto-pay available?', a: 'Yes. You can enable auto-pay under Payment Methods in your dashboard. Your saved card or UPI handle will be charged automatically on the due date.', open: false },
        { q: 'What happens if I miss a payment?', a: 'A reminder is sent 3 days before the due date. If payment is not received within 7 days of the due date, services may be temporarily suspended until the outstanding amount is cleared.', open: false },
        { q: 'Can I get a refund?', a: 'Refunds are processed for unused full months if you cancel your plan within 48 hours of the billing cycle start. Partial month refunds are not available. See our Refund Policy for details.', open: false }
      ]
    },
    {
      label: 'Technical Support',
      icon: 'M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20z M12 8v4 M12 16h.01',
      items: [
        { q: 'My internet is slow — what should I do?', a: 'First, restart your router by unplugging it for 30 seconds. Check whether multiple devices are consuming bandwidth. If the issue persists, run a speed test at fast.com and raise a support ticket with the results.', open: false },
        { q: 'How do I reset my router?', a: 'Hold the Reset button on the back of your LEVI router for 10 seconds until the lights blink. The router will reboot with factory settings. You will need to re-enter your Wi-Fi name and password.', open: false },
        { q: 'What is the typical speed I should expect?', a: 'You can expect 85–95% of your subscribed plan speed during peak hours. Factors like Wi-Fi interference, cable length, and device capability can affect speeds. Connect via Ethernet for best results.', open: false },
        { q: 'How do I raise a support ticket?', a: 'Log in to your dashboard and go to Support Tickets. You can also email support@levinetworks.in or call +91 44 6000 1234. Tickets are typically resolved within 4–24 hours.', open: false },
        { q: 'Do you offer static IP addresses?', a: 'Yes, static IP is available as an add-on for office and enterprise plans. Contact our business team at business@levinetworks.in for pricing.', open: false }
      ]
    },
    {
      label: 'Account & Security',
      icon: 'M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z',
      items: [
        { q: 'How do I change my password?', a: 'Go to your profile in the dashboard and click Change Password, or use the Forgot Password link on the login page to reset it via email OTP.', open: false },
        { q: 'Can I add multiple users to my account?', a: 'Currently, each subscription is linked to a single account. Multi-user family plans with separate profiles are on our roadmap for Q3 2026.', open: false },
        { q: 'Is my data safe with LEVI Networks?', a: 'We use industry-standard TLS encryption for all data in transit and AES-256 for stored data. We are PCI-DSS compliant and never sell your data to third parties. See our Privacy Policy for full details.', open: false },
        { q: 'How do I cancel my subscription?', a: 'You can request cancellation from your dashboard under My Plan, or email us at support@levinetworks.in. Cancellations take effect at the end of the current billing cycle.', open: false }
      ]
    }
  ];

  toggle(catIdx: number, itemIdx: number) {
    this.categories[catIdx].items[itemIdx].open = !this.categories[catIdx].items[itemIdx].open;
  }
}

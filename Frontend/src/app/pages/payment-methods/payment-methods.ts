import { Component, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

type Provider = 'UPI' | 'NETBANKING';

const BANKS = [
  { id: 'sbi',   name: 'State Bank of India' },
  { id: 'hdfc',  name: 'HDFC Bank' },
  { id: 'icici', name: 'ICICI Bank' },
  { id: 'axis',  name: 'Axis Bank' },
  { id: 'kotak', name: 'Kotak Mahindra' },
  { id: 'pnb',   name: 'Punjab National Bank' },
];

@Component({
  selector: 'app-payment-methods',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './payment-methods.html',
  styleUrl: './payment-methods.css'
})
export class PaymentMethods implements OnInit {
  provider = signal<Provider>('UPI');
  upiId    = signal('');
  bank     = signal('');
  saved    = signal(false);

  readonly banks = BANKS;

  ngOnInit() {
    const p = localStorage.getItem('paymentProvider');
    if (p === 'UPI' || p === 'NETBANKING') this.provider.set(p);
    this.upiId.set(localStorage.getItem('paymentUpiId') ?? '');
    this.bank.set(localStorage.getItem('paymentBank') ?? '');
  }

  selectProvider(p: Provider) {
    this.provider.set(p);
    this.saved.set(false);
  }

  save() {
    localStorage.setItem('paymentProvider', this.provider());
    localStorage.setItem('paymentUpiId',    this.upiId());
    localStorage.setItem('paymentBank',     this.bank());
    this.saved.set(true);
    setTimeout(() => this.saved.set(false), 3500);
  }

  get upiIdValue() { return this.upiId(); }
  set upiIdValue(v: string) { this.upiId.set(v); }

  get bankValue() { return this.bank(); }
  set bankValue(v: string) { this.bank.set(v); }
}

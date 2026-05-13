import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SupportService } from '../../services/support';
import { SupportTicket, CreateTicketRequest, TicketCategory } from '../../models/api.models';

@Component({
  selector: 'app-tickets',
  standalone: true,
  imports: [DatePipe, FormsModule],
  templateUrl: './tickets.html',
  styleUrl: './tickets.css'
})
export class Tickets implements OnInit {
  private supportService = inject(SupportService);

  loading     = signal(true);
  tickets     = signal<SupportTicket[]>([]);
  error       = signal('');
  showForm    = signal(false);
  submitting  = signal(false);
  submitError = signal('');
  submitOk    = signal('');

  form: CreateTicketRequest = {
    category: 'BILLING',
    subject: '',
    description: ''
  };

  categories: TicketCategory[] = ['BILLING', 'CONNECTIVITY', 'SUBSCRIPTION', 'OTHER'];

  ngOnInit() {
    this.loadTickets();
  }

  loadTickets() {
    this.loading.set(true);
    this.supportService.getMyTickets().subscribe({
      next: list => {
        this.tickets.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Failed to load tickets. Please try again.');
        this.loading.set(false);
      }
    });
  }

  openForm() {
    this.form = { category: 'BILLING', subject: '', description: '' };
    this.submitError.set('');
    this.submitOk.set('');
    this.showForm.set(true);
  }

  closeForm() {
    this.showForm.set(false);
  }

  submit() {
    if (!this.form.subject.trim() || !this.form.description.trim()) {
      this.submitError.set('Subject and description are required.');
      return;
    }
    this.submitting.set(true);
    this.submitError.set('');
    this.supportService.createTicket(this.form).subscribe({
      next: ticket => {
        this.submitting.set(false);
        this.showForm.set(false);
        this.submitOk.set(`Ticket ${ticket.ticketNumber} raised successfully!`);
        this.loadTickets();
      },
      error: () => {
        this.submitting.set(false);
        this.submitError.set('Failed to raise ticket. Please try again.');
      }
    });
  }

  statusClass(status: string): string {
    switch (status) {
      case 'OPEN':        return 'badge-open';
      case 'ASSIGNED':    return 'badge-assigned';
      case 'IN_PROGRESS': return 'badge-inprogress';
      case 'RESOLVED':    return 'badge-resolved';
      case 'CLOSED':      return 'badge-closed';
      default:            return 'badge-open';
    }
  }

  statusLabel(status: string): string {
    return status.replace('_', ' ');
  }
}

import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SupportService } from '../../services/support';
import { SupportTicket, CreateTicketRequest, TicketCategory, TicketReply } from '../../models/api.models';

@Component({
  selector: 'app-tickets',
  standalone: true,
  imports: [DatePipe, FormsModule],
  templateUrl: './tickets.html',
  styleUrl: './tickets.css'
})
export class Tickets implements OnInit {
  private supportService = inject(SupportService);

  loading      = signal(true);
  tickets      = signal<SupportTicket[]>([]);
  error        = signal('');
  showForm     = signal(false);
  submitting   = signal(false);
  submitError  = signal('');
  submitOk     = signal('');

  // ── Thread view ────────────────────────────────────────────────────────────
  selectedTicket   = signal<SupportTicket | null>(null);
  threadReplies    = signal<TicketReply[]>([]);
  loadingThread    = signal(false);
  threadError      = signal('');
  replyText        = signal('');
  sendingReply     = signal(false);
  replyError       = signal('');

  form: CreateTicketRequest = { category: 'BILLING', subject: '', description: '' };
  categories: TicketCategory[] = ['BILLING', 'CONNECTIVITY', 'SUBSCRIPTION', 'OTHER'];

  ngOnInit() { this.loadTickets(); }

  // ── Ticket list ────────────────────────────────────────────────────────────

  loadTickets() {
    this.loading.set(true);
    this.supportService.getMyTickets().subscribe({
      next: list => { this.tickets.set(list); this.loading.set(false); },
      error: (err) => {
        const msg = err?.status === 0
          ? 'Support service is unreachable. Please ensure all services are running.'
          : (err?.error?.message ?? 'Failed to load tickets. Please refresh.');
        this.error.set(msg);
        this.loading.set(false);
      }
    });
  }

  // ── New ticket form ────────────────────────────────────────────────────────

  openForm() {
    this.form = { category: 'BILLING', subject: '', description: '' };
    this.submitError.set('');
    this.submitOk.set('');
    this.selectedTicket.set(null);
    this.showForm.set(true);
  }

  closeForm() { this.showForm.set(false); }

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
      error: (err) => {
        this.submitting.set(false);
        const msg = err?.status === 0
          ? 'Support service is unreachable. Please ensure all services are running and try again.'
          : (err?.error?.message ?? 'Failed to raise ticket. Please try again.');
        this.submitError.set(msg);
      }
    });
  }

  // ── Thread view ────────────────────────────────────────────────────────────

  openThread(ticket: SupportTicket) {
    if (this.selectedTicket()?.id === ticket.id) {
      // Toggle off
      this.selectedTicket.set(null);
      return;
    }
    this.selectedTicket.set(ticket);
    this.threadReplies.set([]);
    this.threadError.set('');
    this.replyText.set('');
    this.replyError.set('');
    this.loadThread(ticket.id!);
  }

  private loadThread(ticketId: number) {
    this.loadingThread.set(true);
    this.supportService.getTicketById(ticketId).subscribe({
      next: t => {
        this.threadReplies.set(t.replies ?? []);
        this.loadingThread.set(false);
      },
      error: () => {
        this.threadError.set('Could not load conversation.');
        this.loadingThread.set(false);
      }
    });
  }

  sendReply() {
    const msg = this.replyText().trim();
    if (!msg) return;
    const ticket = this.selectedTicket();
    if (!ticket?.id) return;

    this.sendingReply.set(true);
    this.replyError.set('');
    this.supportService.addReply(ticket.id, { message: msg, internal: false }).subscribe({
      next: reply => {
        this.threadReplies.update(r => [...r, reply]);
        this.replyText.set('');
        this.sendingReply.set(false);
        // Refresh list so status badge updates (e.g. if agent re-opened)
        this.loadTickets();
      },
      error: (err) => {
        this.replyError.set(err?.error?.message ?? 'Failed to send reply.');
        this.sendingReply.set(false);
      }
    });
  }

  // ── Helpers ────────────────────────────────────────────────────────────────

  canReply(ticket: SupportTicket): boolean {
    return ticket.status !== 'CLOSED';
  }

  statusClass(status: string): string {
    const map: Record<string, string> = {
      OPEN:        'badge-open',
      ASSIGNED:    'badge-assigned',
      IN_PROGRESS: 'badge-inprogress',
      RESOLVED:    'badge-resolved',
      CLOSED:      'badge-closed',
    };
    return map[status] ?? 'badge-open';
  }

  statusLabel(status: string): string {
    return status.replace(/_/g, ' ');
  }

  formatTime(dt: string): string {
    if (!dt) return '';
    const d = new Date(dt);
    return d.toLocaleString('en-GB', { day: '2-digit', month: 'short', year: 'numeric',
                                       hour: '2-digit', minute: '2-digit' });
  }
}

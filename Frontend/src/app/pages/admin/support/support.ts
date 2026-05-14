import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { SupportService } from '../../../services/support';
import { SupportTicket, TicketReply } from '../../../models/api.models';

@Component({
  selector: 'app-admin-support',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './support.html',
  styleUrl: './support.css'
})
export class AdminSupport implements OnInit {
  private supportService = inject(SupportService);

  activeTab  = signal<'unassigned' | 'all'>('unassigned');
  loadingU   = signal(true);
  loadingAll = signal(false);
  unassigned = signal<SupportTicket[]>([]);
  allTickets = signal<SupportTicket[]>([]);
  error      = signal('');

  // ── Thread expansion ────────────────────────────────────────────
  selectedTicket  = signal<SupportTicket | null>(null);
  threadReplies   = signal<TicketReply[]>([]);
  loadingThread   = signal(false);
  threadError     = signal('');

  ngOnInit() { this.loadUnassigned(); }

  switchTab(tab: 'unassigned' | 'all') {
    this.activeTab.set(tab);
    this.error.set('');
    this.closeThread();
    if (tab === 'unassigned') this.loadUnassigned();
    else this.loadAll();
  }

  loadUnassigned() {
    this.loadingU.set(true);
    this.supportService.getUnassignedTickets().subscribe({
      next: list => { this.unassigned.set(list); this.loadingU.set(false); },
      error: () => { this.error.set('Failed to load unassigned tickets.'); this.loadingU.set(false); }
    });
  }

  loadAll() {
    this.loadingAll.set(true);
    this.supportService.getAllTickets().subscribe({
      next: list => { this.allTickets.set(list); this.loadingAll.set(false); },
      error: () => { this.error.set('Failed to load all tickets.'); this.loadingAll.set(false); }
    });
  }

  // ── Thread ────────────────────────────────────────────────────────
  openThread(ticket: SupportTicket) {
    if (this.selectedTicket()?.id === ticket.id) {
      this.closeThread();
      return;
    }
    this.selectedTicket.set(ticket);
    this.threadReplies.set([]);
    this.threadError.set('');
    this.loadingThread.set(true);
    // Admin uses full ticket detail endpoint (includes internal notes — same getReplies returns all)
    this.supportService.getReplies(ticket.id).subscribe({
      next: replies => { this.threadReplies.set(replies); this.loadingThread.set(false); },
      error: () => { this.threadError.set('Could not load replies.'); this.loadingThread.set(false); }
    });
  }

  closeThread() {
    this.selectedTicket.set(null);
    this.threadReplies.set([]);
    this.threadError.set('');
  }

  // ── Helpers ───────────────────────────────────────────────────────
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

  statusLabel(s: string) { return s.replace(/_/g, ' '); }

  formatTime(dateStr: string): string {
    return new Date(dateStr).toLocaleString('en-GB', {
      day: '2-digit', month: 'short', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    });
  }

  openCount()       { return this.allTickets().filter(t => t.status === 'OPEN').length; }
  inProgressCount() { return this.allTickets().filter(t => t.status === 'IN_PROGRESS' || t.status === 'ASSIGNED').length; }
  resolvedCount()   { return this.allTickets().filter(t => t.status === 'RESOLVED' || t.status === 'CLOSED').length; }
}

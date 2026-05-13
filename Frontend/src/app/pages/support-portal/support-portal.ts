import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { SupportAuthService } from '../../services/support-auth';
import { SupportService } from '../../services/support';
import { SupportTicket, TicketStatus } from '../../models/api.models';

@Component({
  selector: 'app-support-portal',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './support-portal.html',
  styleUrl: './support-portal.css'
})
export class SupportPortal implements OnInit {
  private supportAuth    = inject(SupportAuthService);
  private supportService = inject(SupportService);
  private router         = inject(Router);

  // Agent identity
  currentAgent = this.supportAuth.currentAgent;

  // Tab / list state
  activeTab     = signal<'queue' | 'mine'>('queue');
  loadingList   = signal(false);
  queueTickets  = signal<SupportTicket[]>([]);
  myTickets     = signal<SupportTicket[]>([]);
  listError     = signal('');

  // Selected ticket (right-panel workspace)
  selectedTicket = signal<SupportTicket | null>(null);

  // Resolution form
  noteText      = signal('');
  newStatus     = signal<TicketStatus>('IN_PROGRESS');
  submitting    = signal(false);
  submitMsg     = signal('');
  submitError   = signal('');

  // Taking a ticket
  taking        = signal(false);

  // Available statuses an agent can set
  readonly workStatuses: { value: TicketStatus; label: string; desc: string }[] = [
    { value: 'IN_PROGRESS', label: 'In Progress', desc: 'Actively working on this' },
    { value: 'RESOLVED',    label: 'Resolved',    desc: 'Issue fixed, pending close' },
    { value: 'CLOSED',      label: 'Closed',      desc: 'Fully closed, no further action' },
  ];

  // Computed: current tab's ticket list
  currentList = computed(() =>
    this.activeTab() === 'queue' ? this.queueTickets() : this.myTickets()
  );

  ngOnInit() { this.loadQueue(); }

  // ── Tab switching ───────────────────────────────────────────────

  switchTab(tab: 'queue' | 'mine') {
    this.activeTab.set(tab);
    this.selectedTicket.set(null);
    this.clearMessages();
    if (tab === 'queue') this.loadQueue();
    else this.loadMine();
  }

  // ── Data loading ────────────────────────────────────────────────

  loadQueue() {
    this.loadingList.set(true);
    this.listError.set('');
    this.supportService.getUnassignedTickets().subscribe({
      next: list => { this.queueTickets.set(list); this.loadingList.set(false); },
      error: () => { this.listError.set('Failed to load queue.'); this.loadingList.set(false); }
    });
  }

  loadMine() {
    this.loadingList.set(true);
    this.listError.set('');
    this.supportService.getMyAssignedTickets().subscribe({
      next: list => { this.myTickets.set(list); this.loadingList.set(false); },
      error: () => { this.listError.set('Failed to load your tickets.'); this.loadingList.set(false); }
    });
  }

  // ── Ticket selection ────────────────────────────────────────────

  selectTicket(ticket: SupportTicket) {
    this.selectedTicket.set(ticket);
    this.clearMessages();
    // Pre-fill notes with existing agent notes, status with current status
    this.noteText.set(ticket.agentNotes ?? '');
    const current = ticket.status;
    const valid = this.workStatuses.map(s => s.value);
    this.newStatus.set(valid.includes(current as TicketStatus) ? current : 'IN_PROGRESS');
  }

  // ── Take ticket from queue ──────────────────────────────────────

  takeTicket(ticket: SupportTicket, event: Event) {
    event.stopPropagation();
    this.taking.set(true);
    this.clearMessages();
    this.supportService.assignTicket(ticket.id).subscribe({
      next: updated => {
        this.taking.set(false);
        // Remove from queue, refresh mine, open in workspace
        this.queueTickets.update(list => list.filter(t => t.id !== ticket.id));
        this.myTickets.update(list => [...list, updated]);
        this.activeTab.set('mine');
        this.selectTicket(updated);
        this.submitMsg.set(`Ticket ${updated.ticketNumber} is now yours.`);
      },
      error: () => { this.taking.set(false); this.listError.set('Failed to take ticket.'); }
    });
  }

  // ── Submit resolution update ────────────────────────────────────

  submitUpdate() {
    const ticket = this.selectedTicket();
    if (!ticket) return;
    if (!this.noteText().trim()) {
      this.submitError.set('Please add a note before saving.');
      return;
    }
    this.submitting.set(true);
    this.clearMessages();
    this.supportService.updateTicket(ticket.id, {
      status: this.newStatus(),
      agentNotes: this.noteText()
    }).subscribe({
      next: updated => {
        this.submitting.set(false);
        // Update ticket in list and workspace
        this.myTickets.update(list => list.map(t => t.id === updated.id ? updated : t));
        this.selectedTicket.set(updated);
        this.submitMsg.set(`Ticket ${updated.ticketNumber} updated to ${updated.status.replace('_', ' ')}.`);
        // If resolved/closed, move it out of active view after 2s
        if (updated.status === 'RESOLVED' || updated.status === 'CLOSED') {
          setTimeout(() => {
            this.myTickets.update(list => list.filter(t => t.id !== updated.id));
            this.selectedTicket.set(null);
          }, 2000);
        }
      },
      error: () => { this.submitting.set(false); this.submitError.set('Update failed. Please try again.'); }
    });
  }

  // ── Helpers ─────────────────────────────────────────────────────

  clearMessages() {
    this.submitMsg.set('');
    this.submitError.set('');
    this.listError.set('');
  }

  logout() {
    this.supportAuth.logout().subscribe(() => this.router.navigate(['/support-login']));
  }

  agentInitial() {
    return (this.currentAgent()?.firstName ?? this.currentAgent()?.username ?? 'A')[0].toUpperCase();
  }

  agentFullName() {
    const a = this.currentAgent();
    if (!a) return '';
    return (a.firstName && a.lastName) ? `${a.firstName} ${a.lastName}` : (a.username ?? '');
  }

  statusClass(status: string): string {
    const map: Record<string, string> = {
      OPEN: 'st-open', ASSIGNED: 'st-assigned', IN_PROGRESS: 'st-progress',
      RESOLVED: 'st-resolved', CLOSED: 'st-closed'
    };
    return map[status] ?? 'st-open';
  }

  statusLabel(s: string) { return s.replace('_', ' '); }

  categoryClass(cat: string): string {
    const map: Record<string, string> = {
      BILLING: 'cat-billing', CONNECTIVITY: 'cat-conn',
      SUBSCRIPTION: 'cat-sub', OTHER: 'cat-other'
    };
    return map[cat] ?? 'cat-other';
  }

  timeAgo(dateStr: string): string {
    const diff = Date.now() - new Date(dateStr).getTime();
    const m = Math.floor(diff / 60000);
    if (m < 1)  return 'just now';
    if (m < 60) return `${m}m ago`;
    const h = Math.floor(m / 60);
    if (h < 24) return `${h}h ago`;
    return `${Math.floor(h / 24)}d ago`;
  }

  canUpdate(ticket: SupportTicket): boolean {
    return ticket.status !== 'CLOSED' && ticket.status !== 'RESOLVED';
  }
}

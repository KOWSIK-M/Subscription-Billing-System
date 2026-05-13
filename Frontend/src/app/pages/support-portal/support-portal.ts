import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { Router } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { SupportAuthService } from '../../services/support-auth';
import { SupportService } from '../../services/support';
import { SupportTicket, TicketReply, TicketStatus } from '../../models/api.models';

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

  // ── Tab / list state ─────────────────────────────────────────
  activeTab     = signal<'queue' | 'mine'>('queue');
  loadingList   = signal(false);
  queueTickets  = signal<SupportTicket[]>([]);
  myTickets     = signal<SupportTicket[]>([]);
  listError     = signal('');

  // ── Selected ticket (right-panel workspace) ──────────────────
  selectedTicket = signal<SupportTicket | null>(null);
  replies        = signal<TicketReply[]>([]);
  loadingReplies = signal(false);

  // ── Quick status update ──────────────────────────────────────
  newStatus     = signal<TicketStatus>('IN_PROGRESS');
  submitting    = signal(false);
  submitMsg     = signal('');
  submitError   = signal('');

  // ── Reply composer ───────────────────────────────────────────
  replyText     = signal('');
  replyInternal = signal(false);
  sendingReply  = signal(false);
  replyError    = signal('');

  // ── Taking a ticket ──────────────────────────────────────────
  taking        = signal(false);

  // ── Available statuses an agent can set ─────────────────────
  readonly workStatuses: { value: TicketStatus; label: string; icon: string }[] = [
    { value: 'IN_PROGRESS', label: 'In Progress', icon: '⚙' },
    { value: 'RESOLVED',    label: 'Resolved',    icon: '✓' },
    { value: 'CLOSED',      label: 'Closed',      icon: '✕' },
  ];

  // ── Computed ─────────────────────────────────────────────────
  currentList = computed(() =>
    this.activeTab() === 'queue' ? this.queueTickets() : this.myTickets()
  );

  visibleReplies = computed(() =>
    this.replies().filter(r => !r.internal)
  );
  internalNotes = computed(() =>
    this.replies().filter(r => r.internal)
  );

  ngOnInit() { this.loadQueue(); }

  // ── Tab switching ─────────────────────────────────────────────

  switchTab(tab: 'queue' | 'mine') {
    this.activeTab.set(tab);
    this.selectedTicket.set(null);
    this.replies.set([]);
    this.clearMessages();
    if (tab === 'queue') this.loadQueue();
    else                 this.loadMine();
  }

  // ── Data loading ──────────────────────────────────────────────

  loadQueue() {
    this.loadingList.set(true);
    this.listError.set('');
    this.supportService.getUnassignedTickets().subscribe({
      next:  list => { this.queueTickets.set(list);  this.loadingList.set(false); },
      error: ()   => { this.listError.set('Failed to load queue.'); this.loadingList.set(false); }
    });
  }

  loadMine() {
    this.loadingList.set(true);
    this.listError.set('');
    this.supportService.getMyAssignedTickets().subscribe({
      next:  list => { this.myTickets.set(list);  this.loadingList.set(false); },
      error: ()   => { this.listError.set('Failed to load your tickets.'); this.loadingList.set(false); }
    });
  }

  // ── Ticket selection ──────────────────────────────────────────

  selectTicket(ticket: SupportTicket) {
    this.selectedTicket.set(ticket);
    this.replies.set([]);
    this.replyText.set('');
    this.replyInternal.set(false);
    this.clearMessages();
    const current = ticket.status as TicketStatus;
    this.newStatus.set(['IN_PROGRESS','RESOLVED','CLOSED'].includes(current) ? current : 'IN_PROGRESS');
    this.loadReplies(ticket.id);
  }

  loadReplies(ticketId: number) {
    this.loadingReplies.set(true);
    this.supportService.getReplies(ticketId).subscribe({
      next:  list => { this.replies.set(list); this.loadingReplies.set(false); },
      error: ()   => { this.loadingReplies.set(false); }
    });
  }

  // ── Take ticket from queue ────────────────────────────────────

  takeTicket(ticket: SupportTicket, event: Event) {
    event.stopPropagation();
    this.taking.set(true);
    this.clearMessages();
    this.supportService.assignTicket(ticket.id).subscribe({
      next: updated => {
        this.taking.set(false);
        this.queueTickets.update(list => list.filter(t => t.id !== ticket.id));
        this.myTickets.update(list => [...list, updated]);
        this.activeTab.set('mine');
        this.selectTicket(updated);
        this.submitMsg.set(`Ticket ${updated.ticketNumber} is now yours.`);
      },
      error: () => { this.taking.set(false); this.listError.set('Failed to take ticket.'); }
    });
  }

  // ── Send a reply / internal note ─────────────────────────────

  sendReply() {
    const ticket = this.selectedTicket();
    if (!ticket) return;
    const text = this.replyText().trim();
    if (!text) { this.replyError.set('Reply cannot be empty.'); return; }

    this.sendingReply.set(true);
    this.replyError.set('');
    this.supportService.addReply(ticket.id, {
      message: text,
      internal: this.replyInternal()
    }).subscribe({
      next: reply => {
        this.sendingReply.set(false);
        this.replies.update(list => [...list, reply]);
        this.replyText.set('');
        // If we added a visible reply and ticket was OPEN/ASSIGNED, service auto-sets IN_PROGRESS
        if (!reply.internal && ticket.status === 'OPEN') {
          const updated = { ...ticket, status: 'IN_PROGRESS' as TicketStatus };
          this.selectedTicket.set(updated);
          this.myTickets.update(list => list.map(t => t.id === updated.id ? updated : t));
        }
      },
      error: () => { this.sendingReply.set(false); this.replyError.set('Failed to send reply. Try again.'); }
    });
  }

  // ── Submit status update ──────────────────────────────────────

  submitUpdate() {
    const ticket = this.selectedTicket();
    if (!ticket) return;
    this.submitting.set(true);
    this.clearMessages();
    this.supportService.updateTicket(ticket.id, {
      status: this.newStatus(),
    }).subscribe({
      next: updated => {
        this.submitting.set(false);
        this.myTickets.update(list => list.map(t => t.id === updated.id ? updated : t));
        this.selectedTicket.set({ ...updated, replies: this.replies() });
        this.submitMsg.set(`Status updated to ${this.statusLabel(updated.status)}.`);
        if (updated.status === 'RESOLVED' || updated.status === 'CLOSED') {
          setTimeout(() => {
            this.myTickets.update(list => list.filter(t => t.id !== updated.id));
            this.selectedTicket.set(null);
            this.replies.set([]);
          }, 2500);
        }
      },
      error: () => { this.submitting.set(false); this.submitError.set('Update failed. Please try again.'); }
    });
  }

  // ── Helpers ──────────────────────────────────────────────────

  clearMessages() {
    this.submitMsg.set('');
    this.submitError.set('');
    this.listError.set('');
    this.replyError.set('');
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

  statusLabel(s: string) { return s.replace(/_/g, ' '); }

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

  formatTime(dateStr: string): string {
    return new Date(dateStr).toLocaleString('en-GB', {
      day: '2-digit', month: 'short', year: 'numeric',
      hour: '2-digit', minute: '2-digit'
    });
  }

  canUpdate(ticket: SupportTicket): boolean {
    return ticket.status !== 'CLOSED';
  }

  isMyTicket(ticket: SupportTicket): boolean {
    const agentId = this.currentAgent()?.userId;
    return ticket.assignedAgentId === agentId;
  }
}

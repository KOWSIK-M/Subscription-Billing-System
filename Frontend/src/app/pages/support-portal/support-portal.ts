import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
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
  private route          = inject(ActivatedRoute);

  currentAgent = this.supportAuth.currentAgent;

  // ── Tab / list state ─────────────────────────────────────────
  activeTab     = signal<'queue' | 'mine'>('queue');
  loadingList   = signal(false);
  queueTickets  = signal<SupportTicket[]>([]);
  myTickets     = signal<SupportTicket[]>([]);
  listError     = signal('');

  // ── Selected ticket ──────────────────────────────────────────
  selectedTicket = signal<SupportTicket | null>(null);
  replies        = signal<TicketReply[]>([]);
  loadingReplies = signal(false);

  // ── Status update ────────────────────────────────────────────
  newStatus   = signal<TicketStatus>('IN_PROGRESS');
  agentNotes  = signal('');
  submitting  = signal(false);
  submitMsg   = signal('');
  submitError = signal('');

  // ── Reply composer ───────────────────────────────────────────
  replyText     = signal('');
  replyInternal = signal(false);
  sendingReply  = signal(false);
  replyError    = signal('');

  // ── Taking ───────────────────────────────────────────────────
  taking = signal(false);

  readonly workStatuses: { value: TicketStatus; label: string }[] = [
    { value: 'IN_PROGRESS', label: 'In Progress' },
    { value: 'RESOLVED',    label: 'Resolved'    },
    { value: 'CLOSED',      label: 'Closed'      },
  ];

  currentList = computed(() =>
    this.activeTab() === 'queue' ? this.queueTickets() : this.myTickets()
  );

  ngOnInit() {
    // Read ?tab= query param set by sidenav links
    this.route.queryParamMap.subscribe(params => {
      const tab = params.get('tab') as 'queue' | 'mine' | null;
      if (tab === 'mine') {
        this.activeTab.set('mine');
        this.loadMine();
      } else {
        this.activeTab.set('queue');
        this.loadQueue();
      }
      this.selectedTicket.set(null);
      this.replies.set([]);
      this.clearMessages();
    });
  }

  // ── Tab switching ─────────────────────────────────────────────
  switchTab(tab: 'queue' | 'mine') {
    this.activeTab.set(tab);
    this.selectedTicket.set(null);
    this.replies.set([]);
    this.clearMessages();
    if (tab === 'queue') this.loadQueue(); else this.loadMine();
  }

  // ── Data loading ──────────────────────────────────────────────
  loadQueue() {
    this.loadingList.set(true); this.listError.set('');
    this.supportService.getUnassignedTickets().subscribe({
      next:  list => { this.queueTickets.set(list);  this.loadingList.set(false); },
      error: ()   => { this.listError.set('Failed to load queue.'); this.loadingList.set(false); }
    });
  }

  loadMine() {
    this.loadingList.set(true); this.listError.set('');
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
    this.agentNotes.set(ticket.agentNotes ?? '');
    this.clearMessages();
    const cur = ticket.status as TicketStatus;
    this.newStatus.set(['IN_PROGRESS','RESOLVED','CLOSED'].includes(cur) ? cur : 'IN_PROGRESS');
    this.loadReplies(ticket.id);
  }

  loadReplies(ticketId: number) {
    this.loadingReplies.set(true);
    this.supportService.getReplies(ticketId).subscribe({
      next:  list => { this.replies.set(list); this.loadingReplies.set(false); },
      error: ()   => { this.loadingReplies.set(false); }
    });
  }

  // ── Take ticket ───────────────────────────────────────────────
  takeTicket(ticket: SupportTicket, event: Event) {
    event.stopPropagation();
    this.taking.set(true); this.clearMessages();
    this.supportService.assignTicket(ticket.id).subscribe({
      next: updated => {
        this.taking.set(false);
        this.queueTickets.update(l => l.filter(t => t.id !== ticket.id));
        this.myTickets.update(l => [...l, updated]);
        this.activeTab.set('mine');
        this.selectTicket(updated);
        this.submitMsg.set(`Ticket ${updated.ticketNumber} is now yours.`);
      },
      error: () => { this.taking.set(false); this.listError.set('Failed to take ticket.'); }
    });
  }

  // ── Send reply ────────────────────────────────────────────────
  sendReply() {
    const ticket = this.selectedTicket();
    if (!ticket) return;
    const text = this.replyText().trim();
    if (!text) { this.replyError.set('Reply cannot be empty.'); return; }

    this.sendingReply.set(true); this.replyError.set('');
    this.supportService.addReply(ticket.id, { message: text, internal: this.replyInternal() }).subscribe({
      next: reply => {
        this.sendingReply.set(false);
        this.replies.update(l => [...l, reply]);
        this.replyText.set('');
      },
      error: () => { this.sendingReply.set(false); this.replyError.set('Failed to send. Try again.'); }
    });
  }

  // ── Quick-accept (ASSIGNED → IN_PROGRESS) ────────────────────
  quickAccept() {
    const ticket = this.selectedTicket();
    if (!ticket || ticket.status !== 'ASSIGNED') return;
    this.submitting.set(true);
    this.clearMessages();
    this.supportService.updateTicket(ticket.id, { status: 'IN_PROGRESS' }).subscribe({
      next: updated => {
        this.submitting.set(false);
        this.myTickets.update(l => l.map(t => t.id === updated.id ? updated : t));
        this.selectedTicket.set({ ...updated, replies: this.replies() });
        this.newStatus.set('IN_PROGRESS');
        this.submitMsg.set('Ticket accepted — status set to In Progress.');
      },
      error: () => { this.submitting.set(false); this.submitError.set('Could not accept ticket.'); }
    });
  }

  // ── Status update ─────────────────────────────────────────────
  submitUpdate() {
    const ticket = this.selectedTicket();
    if (!ticket) return;
    this.submitting.set(true); this.clearMessages();
    const notes = this.agentNotes().trim();
    this.supportService.updateTicket(ticket.id, {
      status: this.newStatus(),
      agentNotes: notes || undefined
    }).subscribe({
      next: updated => {
        this.submitting.set(false);
        this.myTickets.update(l => l.map(t => t.id === updated.id ? updated : t));
        this.selectedTicket.set({ ...updated, replies: this.replies() });
        this.agentNotes.set(updated.agentNotes ?? '');
        this.submitMsg.set(`Status updated to ${this.statusLabel(updated.status)}.`);
        if (updated.status === 'RESOLVED' || updated.status === 'CLOSED') {
          setTimeout(() => {
            this.myTickets.update(l => l.filter(t => t.id !== updated.id));
            this.selectedTicket.set(null); this.replies.set([]);
            this.agentNotes.set('');
          }, 2500);
        }
      },
      error: () => { this.submitting.set(false); this.submitError.set('Update failed. Please try again.'); }
    });
  }

  // ── Helpers ───────────────────────────────────────────────────
  clearMessages() {
    this.submitMsg.set(''); this.submitError.set('');
    this.listError.set(''); this.replyError.set('');
  }

  statusClass(status: string): string {
    const m: Record<string,string> = {
      OPEN:'badge-open', ASSIGNED:'badge-assigned', IN_PROGRESS:'badge-inprogress',
      RESOLVED:'badge-resolved', CLOSED:'badge-closed'
    };
    return m[status] ?? 'badge-open';
  }

  statusLabel(s: string) { return s.replace(/_/g, ' '); }

  categoryClass(cat: string): string {
    const m: Record<string,string> = {
      BILLING:'cat-billing', CONNECTIVITY:'cat-conn',
      SUBSCRIPTION:'cat-sub', OTHER:'cat-other'
    };
    return m[cat] ?? 'cat-other';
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

  canUpdate(ticket: SupportTicket) { return ticket.status !== 'CLOSED'; }
}

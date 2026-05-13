import { Component, OnInit, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SupportAuthService } from '../../services/support-auth';
import { SupportService } from '../../services/support';
import { SupportTicket, UpdateTicketRequest, TicketStatus } from '../../models/api.models';
import { AuthResponse } from '../../models/auth.models';

@Component({
  selector: 'app-support-portal',
  standalone: true,
  imports: [DatePipe, FormsModule],
  templateUrl: './support-portal.html',
  styleUrl: './support-portal.css'
})
export class SupportPortal implements OnInit {
  private supportAuth    = inject(SupportAuthService);
  private supportService = inject(SupportService);
  private router         = inject(Router);

  currentAgent = this.supportAuth.currentAgent;

  activeTab   = signal<'unassigned' | 'mine'>('unassigned');
  loadingU    = signal(true);
  loadingMine = signal(false);
  unassigned  = signal<SupportTicket[]>([]);
  myTickets   = signal<SupportTicket[]>([]);
  error       = signal('');
  actionMsg   = signal('');

  editingTicket = signal<SupportTicket | null>(null);
  updateForm: UpdateTicketRequest = { status: 'IN_PROGRESS', agentNotes: '' };
  updating      = signal(false);
  updateError   = signal('');

  statuses: TicketStatus[] = ['OPEN', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'];

  ngOnInit() { this.loadUnassigned(); }

  switchTab(tab: 'unassigned' | 'mine') {
    this.activeTab.set(tab);
    this.error.set('');
    this.actionMsg.set('');
    if (tab === 'unassigned') this.loadUnassigned();
    else this.loadMine();
  }

  loadUnassigned() {
    this.loadingU.set(true);
    this.supportService.getUnassignedTickets().subscribe({
      next: list => { this.unassigned.set(list); this.loadingU.set(false); },
      error: () => { this.error.set('Failed to load unassigned tickets.'); this.loadingU.set(false); }
    });
  }

  loadMine() {
    this.loadingMine.set(true);
    this.supportService.getMyAssignedTickets().subscribe({
      next: list => { this.myTickets.set(list); this.loadingMine.set(false); },
      error: () => { this.error.set('Failed to load your tickets.'); this.loadingMine.set(false); }
    });
  }

  takeTicket(ticket: SupportTicket) {
    this.supportService.assignTicket(ticket.id).subscribe({
      next: updated => {
        this.actionMsg.set(`Ticket ${updated.ticketNumber} assigned to you.`);
        this.loadUnassigned();
      },
      error: () => { this.error.set('Failed to take ticket. Please try again.'); }
    });
  }

  openUpdate(ticket: SupportTicket) {
    this.editingTicket.set(ticket);
    this.updateForm = { status: ticket.status, agentNotes: ticket.agentNotes ?? '' };
    this.updateError.set('');
  }

  closeUpdate() { this.editingTicket.set(null); }

  submitUpdate() {
    const ticket = this.editingTicket();
    if (!ticket) return;
    this.updating.set(true);
    this.supportService.updateTicket(ticket.id, this.updateForm).subscribe({
      next: updated => {
        this.updating.set(false);
        this.editingTicket.set(null);
        this.actionMsg.set(`Ticket ${updated.ticketNumber} updated to ${updated.status}.`);
        this.loadMine();
      },
      error: () => {
        this.updating.set(false);
        this.updateError.set('Update failed. Please try again.');
      }
    });
  }

  logout() {
    this.supportAuth.logout().subscribe(() => this.router.navigate(['/support-login']));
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

  statusLabel(s: string) { return s.replace('_', ' '); }
}

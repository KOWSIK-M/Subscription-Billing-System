import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { SupportService } from '../../../services/support';
import { SupportTicket } from '../../../models/api.models';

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

  ngOnInit() { this.loadUnassigned(); }

  switchTab(tab: 'unassigned' | 'all') {
    this.activeTab.set(tab);
    this.error.set('');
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

  openCount()       { return this.allTickets().filter(t => t.status === 'OPEN').length; }
  inProgressCount() { return this.allTickets().filter(t => t.status === 'IN_PROGRESS' || t.status === 'ASSIGNED').length; }
  resolvedCount()   { return this.allTickets().filter(t => t.status === 'RESOLVED' || t.status === 'CLOSED').length; }
}

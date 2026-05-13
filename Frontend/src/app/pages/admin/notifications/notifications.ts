import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { NotificationService } from '../../../services/notification';
import { NotificationRecord, NotificationTemplate } from '../../../models/api.models';

@Component({
  selector: 'app-admin-notifications',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css'
})
export class AdminNotifications implements OnInit {
  private notificationService = inject(NotificationService);

  activeTab       = signal<'records' | 'templates'>('records');
  loadingRecords  = signal(true);
  loadingTemplates= signal(false);
  records         = signal<NotificationRecord[]>([]);
  templates       = signal<NotificationTemplate[]>([]);
  error           = signal('');
  expandedBody    = signal<number | null>(null);

  ngOnInit() {
    this.loadRecords();
  }

  switchTab(tab: 'records' | 'templates') {
    this.activeTab.set(tab);
    this.error.set('');
    if (tab === 'records' && this.records().length === 0) this.loadRecords();
    if (tab === 'templates' && this.templates().length === 0) this.loadTemplates();
  }

  loadRecords() {
    this.loadingRecords.set(true);
    this.notificationService.getAllNotifications().subscribe({
      next: list => {
        this.records.set(
          [...list].sort((a, b) =>
            new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
          )
        );
        this.loadingRecords.set(false);
      },
      error: () => {
        this.error.set('Failed to load notification records.');
        this.loadingRecords.set(false);
      }
    });
  }

  loadTemplates() {
    this.loadingTemplates.set(true);
    this.notificationService.getAllTemplates().subscribe({
      next: list => {
        this.templates.set(list);
        this.loadingTemplates.set(false);
      },
      error: () => {
        this.error.set('Failed to load templates.');
        this.loadingTemplates.set(false);
      }
    });
  }

  toggleBody(id: number) {
    this.expandedBody.set(this.expandedBody() === id ? null : id);
  }

  statusClass(status: string): string {
    switch (status) {
      case 'SENT':    return 'badge-sent';
      case 'FAILED':  return 'badge-failed';
      default:        return 'badge-pending';
    }
  }

  sentCount()    { return this.records().filter(r => r.status === 'SENT').length; }
  failedCount()  { return this.records().filter(r => r.status === 'FAILED').length; }
  pendingCount() { return this.records().filter(r => r.status === 'PENDING').length; }
}

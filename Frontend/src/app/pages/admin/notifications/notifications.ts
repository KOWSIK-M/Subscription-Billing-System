import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { NotificationService } from '../../../services/notification';
import { NotificationRecord, NotificationTemplate } from '../../../models/api.models';

@Component({
  selector: 'app-admin-notifications',
  standalone: true,
  imports: [DatePipe, FormsModule],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css'
})
export class AdminNotifications implements OnInit {
  private notificationService = inject(NotificationService);

  // ── Tabs ─────────────────────────────────────────────────────────────────
  activeTab        = signal<'records' | 'templates'>('records');

  // ── Records ───────────────────────────────────────────────────────────────
  loadingRecords   = signal(true);
  records          = signal<NotificationRecord[]>([]);
  filterStatus     = signal<'ALL' | 'SENT' | 'FAILED' | 'PENDING'>('ALL');
  expandedBody     = signal<number | null>(null);
  resendingId      = signal<number | null>(null);
  resendMsg        = signal('');
  resendError      = signal('');

  filteredRecords = computed(() => {
    const f = this.filterStatus();
    return f === 'ALL'
      ? this.records()
      : this.records().filter(r => r.status === f);
  });

  // ── Templates ─────────────────────────────────────────────────────────────
  loadingTemplates = signal(false);
  templates        = signal<NotificationTemplate[]>([]);
  editingId        = signal<number | null>(null);
  editSubject      = signal('');
  editBody         = signal('');
  savingEdit       = signal(false);
  editMsg          = signal('');
  editError        = signal('');

  // ── Shared ────────────────────────────────────────────────────────────────
  error            = signal('');

  ngOnInit() { this.loadRecords(); }

  // ── Tab switching ─────────────────────────────────────────────────────────
  switchTab(tab: 'records' | 'templates') {
    this.activeTab.set(tab);
    this.error.set('');
    this.resendMsg.set('');
    this.resendError.set('');
    this.editMsg.set('');
    this.editError.set('');
    if (tab === 'records' && this.records().length === 0) this.loadRecords();
    if (tab === 'templates' && this.templates().length === 0) this.loadTemplates();
  }

  // ── Records ───────────────────────────────────────────────────────────────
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

  toggleBody(id: number) {
    this.expandedBody.set(this.expandedBody() === id ? null : id);
  }

  resend(id: number) {
    this.resendingId.set(id);
    this.resendMsg.set('');
    this.resendError.set('');
    this.notificationService.resendNotification(id).subscribe({
      next: res => {
        this.resendingId.set(null);
        if (res.status === 'SENT') {
          this.resendMsg.set(`Notification #${id} resent successfully.`);
          // Update record status in-place
          this.records.update(list =>
            list.map(r => r.id === id ? { ...r, status: 'SENT' as any } : r)
          );
        } else {
          this.resendError.set(`Resend failed for #${id}: ${res.message}`);
        }
      },
      error: () => {
        this.resendingId.set(null);
        this.resendError.set(`Could not resend notification #${id}.`);
      }
    });
  }

  // ── Templates ─────────────────────────────────────────────────────────────
  loadTemplates() {
    this.loadingTemplates.set(true);
    this.notificationService.getAllTemplates().subscribe({
      next: list => { this.templates.set(list); this.loadingTemplates.set(false); },
      error: () => {
        this.error.set('Failed to load templates.');
        this.loadingTemplates.set(false);
      }
    });
  }

  startEdit(t: NotificationTemplate) {
    this.editingId.set(t.id);
    this.editSubject.set(t.subject);
    this.editBody.set(t.body);
    this.editMsg.set('');
    this.editError.set('');
  }

  cancelEdit() {
    this.editingId.set(null);
    this.editMsg.set('');
    this.editError.set('');
  }

  saveEdit(t: NotificationTemplate) {
    this.savingEdit.set(true);
    this.editMsg.set('');
    this.editError.set('');
    this.notificationService.updateTemplate(t.id, {
      subject: this.editSubject(),
      body: this.editBody()
    }).subscribe({
      next: updated => {
        this.savingEdit.set(false);
        this.templates.update(list => list.map(x => x.id === updated.id ? updated : x));
        this.editingId.set(null);
        this.editMsg.set(`Template "${updated.name}" saved.`);
      },
      error: () => {
        this.savingEdit.set(false);
        this.editError.set('Failed to save template. Please try again.');
      }
    });
  }

  // ── Helpers ───────────────────────────────────────────────────────────────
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

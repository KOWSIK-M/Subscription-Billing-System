import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { NotificationService } from '../../services/notification';
import { NotificationRecord } from '../../models/api.models';

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css'
})
export class Notifications implements OnInit {
  private notificationService = inject(NotificationService);

  loading       = signal(true);
  notifications = signal<NotificationRecord[]>([]);
  error         = signal('');

  ngOnInit() {
    this.notificationService.getMyNotifications().subscribe({
      next: list => {
        this.notifications.set(
          [...list].sort((a, b) =>
            new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime()
          )
        );
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Failed to load notifications. Please try again.');
        this.loading.set(false);
      }
    });
  }

  statusClass(status: string): string {
    switch (status) {
      case 'SENT':    return 'badge-sent';
      case 'FAILED':  return 'badge-failed';
      default:        return 'badge-pending';
    }
  }
}

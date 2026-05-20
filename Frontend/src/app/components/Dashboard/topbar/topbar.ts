import { Component, EventEmitter, Output, signal, HostListener, ElementRef, inject, OnInit } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { DatePipe } from '@angular/common';
import { AuthService } from '../../../services/auth';
import { NotificationService } from '../../../services/notification';
import { NotificationRecord } from '../../../models/api.models';

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [DatePipe, RouterLink],
  templateUrl: './topbar.html',
  styleUrl: './topbar.css'
})
export class Topbar implements OnInit {
  @Output() toggleNav = new EventEmitter<void>();

  private authService  = inject(AuthService);
  private notifService = inject(NotificationService);
  private router       = inject(Router);

  profileOpen  = signal(false);
  notifOpen    = signal(false);
  notifCount   = signal(0);
  recentNotifs = signal<NotificationRecord[]>([]);
  notifLoading = signal(false);

  currentUser = this.authService.currentUser;

  constructor(private elRef: ElementRef) {}

  ngOnInit() {
    this.loadNotifCount();
  }

    // this loadNotifCount() was giving the load notification even though there are not notifications
//   loadNotifCount() {
//     this.notifService.getMyNotificationCount().subscribe({
//       next: res => this.notifCount.set(res['count'] ?? 0),
//       error: () => {}
//     });
//   }

     // new loadNotifCount() and it doesnt show that thing when there are no notifications
     loadNotifCount() {
       this.notifService.getMyNotificationCount().subscribe({
         next: res => this.notifCount.set(res['count'] ?? 0),
         error: () => this.notifCount.set(0)  // explicit reset
       });
     }

  toggleNotif(event: Event) {
    event.stopPropagation();
    const opening = !this.notifOpen();
    this.notifOpen.set(opening);
    this.profileOpen.set(false);
    if (opening) {
      this.notifLoading.set(true);
      this.notifService.getMyNotifications().subscribe({
        next: notifs => {
          const sorted = [...notifs]
            .sort((a, b) => new Date(b.createdAt).getTime() - new Date(a.createdAt).getTime())
            .slice(0, 5);
          this.recentNotifs.set(sorted);
          this.notifLoading.set(false);
        },
        error: () => { this.notifLoading.set(false); }
      });
    }
  }

  onBurgerClick() { this.toggleNav.emit(); }

  toggleProfile(event: Event) {
    event.stopPropagation();
    this.profileOpen.update(v => !v);
    this.notifOpen.set(false);
  }

  goToProfile() {
    this.profileOpen.set(false);
    this.router.navigate(['/dashboard/profile']);
  }

  viewAllNotifs() {
    this.notifOpen.set(false);
    this.router.navigate(['/dashboard/notifications']);
  }

  logout() {
    this.authService.currentUser.set(null);
    this.profileOpen.set(false);
    this.notifOpen.set(false);
    this.authService.logout().subscribe({
      next:  () => this.router.navigate(['/login']),
      error: () => this.router.navigate(['/login'])
    });
  }

  statusClass(status: string): string {
    switch (status) {
      case 'SENT':    return 'ns-sent';
      case 'FAILED':  return 'ns-failed';
      default:        return 'ns-pending';
    }
  }

  get userInitials(): string {
    const username = this.currentUser()?.username;
    return username ? username.substring(0, 2).toUpperCase() : '??';
  }

  @HostListener('document:click', ['$event'])
  onDocClick(event: MouseEvent) {
    if (!this.elRef.nativeElement.contains(event.target)) {
      this.profileOpen.set(false);
      this.notifOpen.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEsc() {
    this.profileOpen.set(false);
    this.notifOpen.set(false);
  }
}

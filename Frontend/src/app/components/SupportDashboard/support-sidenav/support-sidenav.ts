import { Component, OnInit, Input, Output, EventEmitter, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, Router } from '@angular/router';
import { SupportAuthService } from '../../../services/support-auth';
import { SupportService } from '../../../services/support';

@Component({
  selector: 'app-support-sidenav',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './support-sidenav.html',
  styleUrl: './support-sidenav.css'
})
export class SupportSidenav implements OnInit {
  @Input()  open = false;
  @Output() linkClicked = new EventEmitter<void>();

  private supportAuth    = inject(SupportAuthService);
  private supportService = inject(SupportService);
  private router         = inject(Router);

  currentAgent = this.supportAuth.currentAgent;
  queueCount   = signal(0);
  myCount      = signal(0);

  ngOnInit() { this.loadCounts(); }

  loadCounts() {
    this.supportService.getUnassignedTickets().subscribe({
      next: list => this.queueCount.set(list.length), error: () => {}
    });
    this.supportService.getMyAssignedTickets().subscribe({
      next: list => this.myCount.set(list.length), error: () => {}
    });
  }

  onLinkClick() { this.linkClicked.emit(); }

  logout() {
    this.supportAuth.logout().subscribe(() => this.router.navigate(['/support-login']));
  }

  agentInitial() {
    return (this.currentAgent()?.firstName ?? this.currentAgent()?.username ?? 'S')[0].toUpperCase();
  }

  agentFullName() {
    const a = this.currentAgent();
    if (!a) return '';
    return (a.firstName && a.lastName) ? `${a.firstName} ${a.lastName}` : (a.username ?? '');
  }
}

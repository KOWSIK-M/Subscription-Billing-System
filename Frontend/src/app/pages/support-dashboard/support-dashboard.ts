import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Topbar } from '../../components/Dashboard/topbar/topbar';
import { SupportSidenav } from '../../components/SupportDashboard/support-sidenav/support-sidenav';

@Component({
  selector: 'app-support-dashboard',
  standalone: true,
  imports: [RouterOutlet, Topbar, SupportSidenav],
  templateUrl: './support-dashboard.html',
  styleUrl: './support-dashboard.css'
})
export class SupportDashboard {
  navOpen = signal(true);

  toggleNav() { this.navOpen.update(v => !v); }

  closeNav() {
    if (window.innerWidth <= 980) this.navOpen.set(false);
  }
}

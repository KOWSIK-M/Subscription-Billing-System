import { Component, signal } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { Sidenav } from '../../components/Dashboard/sidenav/sidenav';
import { Topbar } from '../../components/Dashboard/topbar/topbar';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [RouterOutlet, Topbar, Sidenav],
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard {
  // Signal: reactive state, modern Angular way
  navOpen = signal(true);

  toggleNav() {
    this.navOpen.update(v => !v);
  }

  closeNav() {
    // Only collapse on mobile — on desktop the nav stays open
    if (window.innerWidth <= 980) {
      this.navOpen.set(false);
    }
  }
}
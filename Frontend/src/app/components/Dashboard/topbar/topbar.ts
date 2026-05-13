import { Component, EventEmitter, Output, signal, HostListener, ElementRef, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../services/auth';

@Component({
  selector: 'app-topbar',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './topbar.html',
  styleUrl: './topbar.css'
})
export class Topbar {
  @Output() toggleNav = new EventEmitter<void>();

  private authService = inject(AuthService);
  private router = inject(Router);

  profileOpen = signal(false);
  currentUser = this.authService.currentUser;

  constructor(private elRef: ElementRef) {}

  onBurgerClick() { this.toggleNav.emit(); }

  toggleProfile(event: Event) {
    event.stopPropagation();
    this.profileOpen.update(v => !v);
  }

  goToProfile() {
    this.profileOpen.set(false);
    this.router.navigate(['/dashboard/profile']);
  }

  logout() {
  // Optimistically clear state — even if backend call fails, frontend logs out
  this.authService.currentUser.set(null);
  this.profileOpen.set(false);

  this.authService.logout().subscribe({
    next: () => {
      this.router.navigate(['/login']);
    },
    error: (err) => {
      // Backend logout failed (token expired, network issue, etc.)
      // Doesn't matter — we already cleared frontend state. Go to login.
      console.warn('Backend logout failed, but logging out locally anyway:', err);
      this.router.navigate(['/login']);
    }
  });
}

  get userInitials(): string {
    const username = this.currentUser()?.username;
    return username ? username.substring(0, 2).toUpperCase() : '??';
  }

  @HostListener('document:click', ['$event'])
  onDocClick(event: MouseEvent) {
    if (!this.elRef.nativeElement.contains(event.target)) {
      this.profileOpen.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEsc() { this.profileOpen.set(false); }
}
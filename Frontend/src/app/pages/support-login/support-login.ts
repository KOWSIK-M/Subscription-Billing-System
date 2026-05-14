import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { SupportAuthService } from '../../services/support-auth';

@Component({
  selector: 'app-support-login',
  standalone: true,
  imports: [FormsModule, RouterLink],
  templateUrl: './support-login.html',
  styleUrl: './support-login.css'
})
export class SupportLogin {
  private supportAuth = inject(SupportAuthService);
  private router      = inject(Router);

  username    = '';
  password    = '';
  loading     = signal(false);
  error       = signal('');
  showPw      = signal(false);

  submit() {
    if (!this.username.trim() || !this.password.trim()) {
      this.error.set('Username and password are required.');
      return;
    }
    this.loading.set(true);
    this.error.set('');

    this.supportAuth.login(this.username, this.password).subscribe({
      next: () => {
        this.loading.set(false);
        this.router.navigate(['/support-portal/tickets']);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(
          err?.error?.message ?? 'Invalid credentials. Please try again.'
        );
      }
    });
  }
}

import { Component, OnInit, OnDestroy, inject, signal } from '@angular/core';
import { FormBuilder, Validators, ReactiveFormsModule } from '@angular/forms';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../services/auth';

@Component({
  selector: 'app-verify-otp',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './verify-otp.html',
  styleUrl: './verify-otp.css'
})
export class VerifyOtp implements OnInit, OnDestroy {
  private fb = inject(FormBuilder);
  private authService = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  loading = signal(false);
  resendLoading = signal(false);
  errorMessage = signal('');
  successMessage = signal('');
  email = signal('');
  resendCooldown = signal(0);

  private cooldownTimer: ReturnType<typeof setInterval> | null = null;

  form = this.fb.nonNullable.group({
    otp: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]]
  });

  ngOnInit() {
    const email = this.route.snapshot.queryParamMap.get('email') ?? '';
    if (!email) {
      this.router.navigate(['/forgot-password']);
      return;
    }
    this.email.set(email);
  }

  ngOnDestroy() {
    if (this.cooldownTimer) clearInterval(this.cooldownTimer);
  }

  onSubmit() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set('');

    const { otp } = this.form.getRawValue();

    this.authService.verifyOtp({ email: this.email(), otp }).subscribe({
      next: () => {
        this.loading.set(false);
        this.router.navigate(['/reset-password'], {
          queryParams: { email: this.email(), otp }
        });
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.errorMessage.set(err.error?.message || 'Invalid or expired OTP. Please try again.');
      }
    });
  }

  resendOtp() {
    if (this.resendCooldown() > 0 || this.resendLoading()) return;

    this.resendLoading.set(true);
    this.successMessage.set('');
    this.errorMessage.set('');

    this.authService.resendOtp({ email: this.email() }).subscribe({
      next: () => {
        this.resendLoading.set(false);
        this.successMessage.set('A new code has been sent to your email.');
        this.startCooldown(60);
      },
      error: (err: HttpErrorResponse) => {
        this.resendLoading.set(false);
        this.errorMessage.set(err.error?.message || 'Could not resend OTP. Please try again.');
      }
    });
  }

  private startCooldown(seconds: number) {
    this.resendCooldown.set(seconds);
    if (this.cooldownTimer) clearInterval(this.cooldownTimer);
    this.cooldownTimer = setInterval(() => {
      this.resendCooldown.update(v => {
        if (v <= 1) { clearInterval(this.cooldownTimer!); return 0; }
        return v - 1;
      });
    }, 1000);
  }

  get otp() { return this.form.controls.otp; }
}

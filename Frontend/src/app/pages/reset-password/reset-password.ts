import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, Validators, ReactiveFormsModule, AbstractControl, ValidationErrors } from '@angular/forms';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../services/auth';

function passwordsMatch(control: AbstractControl): ValidationErrors | null {
  const pw = control.get('newPassword')?.value;
  const confirm = control.get('confirmPassword')?.value;
  return pw && confirm && pw !== confirm ? { mismatch: true } : null;
}

@Component({
  selector: 'app-reset-password',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './reset-password.html',
  styleUrl: './reset-password.css'
})
export class ResetPassword implements OnInit {
  private fb = inject(FormBuilder);
  private authService = inject(AuthService);
  private router = inject(Router);
  private route = inject(ActivatedRoute);

  loading = signal(false);
  errorMessage = signal('');
  success = signal(false);
  showPassword = signal(false);
  showConfirm = signal(false);

  private _email = '';
  private _otp = '';

  form = this.fb.nonNullable.group({
    newPassword: ['', [Validators.required, Validators.minLength(8), Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&])[A-Za-z\d@$!%*?&]{8,}$/)]],
    confirmPassword: ['', [Validators.required]]
  }, { validators: passwordsMatch });

  ngOnInit() {
    this._email = this.route.snapshot.queryParamMap.get('email') ?? '';
    this._otp   = this.route.snapshot.queryParamMap.get('otp')   ?? '';
    if (!this._email || !this._otp) {
      this.router.navigate(['/forgot-password']);
    }
  }

  onSubmit() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.loading.set(true);
    this.errorMessage.set('');

    this.authService.resetPassword({
      email: this._email,
      otp: this._otp,
      newPassword: this.form.getRawValue().newPassword
    }).subscribe({
      next: () => {
        this.loading.set(false);
        this.success.set(true);
        setTimeout(() => this.router.navigate(['/login']), 2500);
      },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        this.errorMessage.set(err.error?.message || 'Password reset failed. The code may have expired.');
      }
    });
  }

  get newPassword()    { return this.form.controls.newPassword; }
  get confirmPassword(){ return this.form.controls.confirmPassword; }
  get passwordMismatch(){ return this.form.errors?.['mismatch'] && this.confirmPassword.touched; }
}

import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, Validators, ReactiveFormsModule, AbstractControl, ValidationErrors } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { forkJoin, catchError, of } from 'rxjs';
import { AuthService } from '../../services/auth';
import { UserService } from '../../services/user';
import { UserResponse, SubscriberResponse } from '../../models/api.models';

function passwordsMatch(control: AbstractControl): ValidationErrors | null {
  const pw      = control.get('newPassword')?.value;
  const confirm = control.get('confirmPassword')?.value;
  return pw && confirm && pw !== confirm ? { mismatch: true } : null;
}

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './profile.html',
  styleUrl: './profile.css'
})
export class Profile implements OnInit {
  private fb          = inject(FormBuilder);
  private authService = inject(AuthService);
  private userService = inject(UserService);

  currentUser = this.authService.currentUser;

  get isSubscriber() { return this.currentUser()?.roles?.includes('SUBSCRIBER') ?? false; }
  get isAdmin() { return this.currentUser()?.roles?.includes('ADMIN') ?? false; }

  loading           = signal(true);
  userProfile       = signal<UserResponse | null>(null);
  subscriberProfile = signal<SubscriberResponse | null>(null);

  infoSaving       = signal(false);
  subSaving        = signal(false);
  passwordSaving   = signal(false);
  showNewPw        = signal(false);
  showConfirmPw    = signal(false);
  toast            = signal<{ msg: string; type: 'ok' | 'err' } | null>(null);

  infoForm = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName:  ['', Validators.required]
  });

  subForm = this.fb.nonNullable.group({
    phone:          [''],
    companyName:    [''],
    billingAddress: [''],
    city:           [''],
    state:          [''],
    country:        [''],
    zipCode:        [''],
    currency:       [''],
    timezone:       ['']
  });

  passwordForm = this.fb.nonNullable.group({
    currentPassword: ['', Validators.required],
    newPassword:     ['', [Validators.required, Validators.minLength(8), Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&])[A-Za-z\d@$!%*?&]{8,}$/)]],
    confirmPassword: ['', Validators.required]
  }, { validators: passwordsMatch });

  ngOnInit() {
    const loadSub$ = this.isSubscriber
      ? this.userService.getMySubscriberProfile().pipe(catchError(() => of(null)))
      : of(null);

    forkJoin({
      user:       this.userService.getMyProfile(),
      subscriber: loadSub$
    }).subscribe({
      next: ({ user, subscriber }) => {
        this.userProfile.set(user);
        this.infoForm.patchValue({
          firstName: user.firstName ?? '',
          lastName:  user.lastName  ?? ''
        });
        if (subscriber) {
          this.subscriberProfile.set(subscriber);
          this.subForm.patchValue({
            phone:          subscriber.phone          ?? '',
            companyName:    subscriber.companyName    ?? '',
            billingAddress: subscriber.billingAddress ?? '',
            city:           subscriber.city           ?? '',
            state:          subscriber.state          ?? '',
            country:        subscriber.country        ?? '',
            zipCode:        subscriber.zipCode        ?? '',
            currency:       subscriber.currency       ?? '',
            timezone:       subscriber.timezone       ?? ''
          });
        }
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  saveInfo() {
    if (this.infoForm.invalid) { this.infoForm.markAllAsTouched(); return; }
    this.infoSaving.set(true);
    this.userService.updateMyProfile(this.infoForm.getRawValue()).subscribe({
      next: user => {
        this.userProfile.set(user);
        this.infoSaving.set(false);
        this.showToast('Profile updated successfully.', 'ok');
      },
      error: (e: HttpErrorResponse) => {
        this.infoSaving.set(false);
        this.showToast(e.error?.message || 'Update failed.', 'err');
      }
    });
  }

  saveSub() {
    this.subSaving.set(true);
    this.userService.updateMySubscriberProfile(this.subForm.getRawValue()).subscribe({
      next: sub => {
        this.subscriberProfile.set(sub);
        this.subSaving.set(false);
        this.showToast('Contact info updated.', 'ok');
      },
      error: (e: HttpErrorResponse) => {
        this.subSaving.set(false);
        this.showToast(e.error?.message || 'Update failed.', 'err');
      }
    });
  }

  savePassword() {
    if (this.passwordForm.invalid) { this.passwordForm.markAllAsTouched(); return; }
    this.passwordSaving.set(true);
    const { currentPassword, newPassword } = this.passwordForm.getRawValue();
    this.userService.changePassword({ currentPassword, newPassword }).subscribe({
      next: () => {
        this.passwordSaving.set(false);
        this.passwordForm.reset();
        this.showToast('Password changed successfully.', 'ok');
      },
      error: (e: HttpErrorResponse) => {
        this.passwordSaving.set(false);
        this.showToast(e.error?.message || 'Current password is incorrect.', 'err');
      }
    });
  }

  get userInitials(): string {
    const u = this.userProfile();
    if (!u) return '??';
    const f = u.firstName?.[0] ?? '', l = u.lastName?.[0] ?? '';
    return (f + l).toUpperCase() || u.username.substring(0, 2).toUpperCase();
  }

  get passwordMismatch() {
    return this.passwordForm.errors?.['mismatch'] && this.passwordForm.controls.confirmPassword.touched;
  }

  formatDate(d: string) {
    return d ? new Date(d).toLocaleDateString('en-GB', { day: 'numeric', month: 'long', year: 'numeric' }) : '—';
  }

  private showToast(msg: string, type: 'ok' | 'err') {
    this.toast.set({ msg, type });
    setTimeout(() => this.toast.set(null), 3500);
  }
}

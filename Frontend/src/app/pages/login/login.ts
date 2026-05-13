import { Component, inject, signal, OnInit } from '@angular/core';
import { FormBuilder, Validators, ReactiveFormsModule, AbstractControl } from '@angular/forms';
import { Router, RouterLink, ActivatedRoute } from '@angular/router';
import { HttpErrorResponse } from '@angular/common/http';
import { AuthService } from '../../services/auth';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './login.css'
})
export class Login implements OnInit {
  private fb          = inject(FormBuilder);
  private authService = inject(AuthService);
  private router      = inject(Router);
  private route       = inject(ActivatedRoute);

  isRegister    = signal(false);
  loading       = signal(false);
  loginError    = signal('');
  registerError = signal('');
  showLoginPw   = signal(false);
  showRegPw     = signal(false);

  loginForm = this.fb.nonNullable.group({
    username: ['', [Validators.required, Validators.minLength(3)]],
    password: ['', [Validators.required, Validators.minLength(6)]]
  });

  registerForm = this.fb.nonNullable.group({
    firstName:       ['', [Validators.required, Validators.minLength(2)]],
    lastName:        ['', [Validators.required, Validators.minLength(2)]],
    username:        ['', [Validators.required, Validators.minLength(3), Validators.pattern(/^(?=.*[a-zA-Z])[a-zA-Z0-9_]{3,}$/)]],
    email:           ['', [Validators.required, Validators.email]],
    password:        ['', [Validators.required, Validators.minLength(8),
                           Validators.pattern(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&])[A-Za-z\d@$!%*?&]{8,}$/)]],
    confirmPassword: ['', Validators.required]
  }, { validators: this.pwMatch });

  ngOnInit() {
    const data   = this.route.snapshot.data;
    const params = this.route.snapshot.queryParams;
    if (data['mode'] === 'register' || params['mode'] === 'register') {
      this.isRegister.set(true);
    }
  }

  setMode(m: 'login' | 'register') {
    this.isRegister.set(m === 'register');
    this.loginError.set('');
    this.registerError.set('');
  }

  toggleLoginPw()  { this.showLoginPw.update(v => !v); }
  toggleRegPw()    { this.showRegPw.update(v => !v); }

  pwMatch(g: AbstractControl) {
    return g.get('password')?.value === g.get('confirmPassword')?.value ? null : { mismatch: true };
  }

  onLoginSubmit() {
    if (this.loginForm.invalid) { this.loginForm.markAllAsTouched(); return; }
    this.loading.set(true);
    this.loginError.set('');
    this.authService.login(this.loginForm.getRawValue()).subscribe({
      next: () => { this.loading.set(false); this.router.navigate(['/dashboard']); },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        if (err.status === 401 || err.status === 403) this.loginError.set('Invalid username or password.');
        else if (err.status === 0)                    this.loginError.set('Cannot reach server. Is the backend running?');
        else                                          this.loginError.set(err.error?.message || 'Login failed. Please try again.');
      }
    });
  }

  onRegisterSubmit() {
    if (this.registerForm.invalid) { this.registerForm.markAllAsTouched(); return; }
    this.loading.set(true);
    this.registerError.set('');
    const { confirmPassword, ...payload } = this.registerForm.getRawValue();
    this.authService.register(payload).subscribe({
      next: () => { this.loading.set(false); this.router.navigate(['/dashboard']); },
      error: (err: HttpErrorResponse) => {
        this.loading.set(false);
        if (err.status === 409)      this.registerError.set(err.error?.message || 'Username or email already exists.');
        else if (err.status === 0)   this.registerError.set('Cannot reach server. Is the backend running?');
        else if (err.status === 400) this.registerError.set('Please check your inputs and try again.');
        else                         this.registerError.set('Registration failed. Please try again.');
      }
    });
  }

  // Login getters
  get lu() { return this.loginForm.controls.username; }
  get lp() { return this.loginForm.controls.password; }

  // Register getters
  get firstName()       { return this.registerForm.controls.firstName; }
  get lastName()        { return this.registerForm.controls.lastName; }
  get ru()              { return this.registerForm.controls.username; }
  get email()           { return this.registerForm.controls.email; }
  get password()        { return this.registerForm.controls.password; }
  get confirmPassword() { return this.registerForm.controls.confirmPassword; }
  get pwMismatch()      { return this.registerForm.errors?.['mismatch'] && this.confirmPassword.touched; }
}

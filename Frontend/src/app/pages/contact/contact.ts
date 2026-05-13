import { Component, inject, signal } from '@angular/core';
import { FormBuilder, Validators, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-contact',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './contact.html',
  styleUrl: './contact.css'
})
export class ContactPage {
  private fb = inject(FormBuilder);

  submitted = signal(false);
  sending   = signal(false);

  form = this.fb.nonNullable.group({
    name:    ['', [Validators.required, Validators.minLength(2)]],
    email:   ['', [Validators.required, Validators.email]],
    subject: ['', Validators.required],
    message: ['', [Validators.required, Validators.minLength(20)]]
  });

  get name()    { return this.form.controls.name; }
  get email()   { return this.form.controls.email; }
  get subject() { return this.form.controls.subject; }
  get message() { return this.form.controls.message; }

  onSubmit() {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    this.sending.set(true);
    // Simulate send — wire to a real API endpoint later
    setTimeout(() => { this.sending.set(false); this.submitted.set(true); }, 1200);
  }
}

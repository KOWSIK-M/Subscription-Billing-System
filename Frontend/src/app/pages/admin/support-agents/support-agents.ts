import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { SupportAgentService } from '../../../services/support-agents';
import { UserResponse, CreateSupportAgentRequest } from '../../../models/api.models';

@Component({
  selector: 'app-admin-support-agents',
  standalone: true,
  imports: [DatePipe, FormsModule],
  templateUrl: './support-agents.html',
  styleUrl: './support-agents.css'
})
export class AdminSupportAgents implements OnInit {
  private agentService = inject(SupportAgentService);

  agents    = signal<UserResponse[]>([]);
  loading   = signal(true);
  error     = signal('');
  actionMsg = signal('');

  showForm    = signal(false);
  creating    = signal(false);
  createError = signal('');
  showPw      = signal(false);

  form: CreateSupportAgentRequest = {
    username: '', email: '', password: '', firstName: '', lastName: ''
  };

  ngOnInit() { this.loadAgents(); }

  loadAgents() {
    this.loading.set(true);
    this.agentService.getAllAgents().subscribe({
      next:  list => { this.agents.set(list); this.loading.set(false); },
      error: ()   => { this.error.set('Failed to load support agents.'); this.loading.set(false); }
    });
  }

  toggleForm() {
    this.showForm.set(!this.showForm());
    this.createError.set('');
    if (!this.showForm()) this.resetForm();
  }

  resetForm() {
    this.form = { username: '', email: '', password: '', firstName: '', lastName: '' };
    this.showPw.set(false);
  }

  submitCreate() {
    const f = this.form;

    if (!f.firstName.trim() || !f.lastName.trim()) {
      this.createError.set('First and last name are required.');
      return;
    }
    if (f.username.trim().length < 3) {
      this.createError.set('Username must be at least 3 characters.');
      return;
    }
    const emailRe = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!f.email.trim() || !emailRe.test(f.email.trim())) {
      this.createError.set('A valid email address is required.');
      return;
    }
    if (f.password.length < 8) {
      this.createError.set('Password must be at least 8 characters.');
      return;
    }

    this.creating.set(true);
    this.createError.set('');
    this.agentService.createAgent(f).subscribe({
      next: agent => {
        this.creating.set(false);
        this.showForm.set(false);
        this.resetForm();
        this.actionMsg.set(`Agent ${agent.username} created. Share the credentials with them.`);
        this.loadAgents();
      },
      error: err => {
        this.creating.set(false);
        const body = err?.error;
        if (body && typeof body === 'object' && !body.message) {
          // Backend returned a field-error map (from @Valid): { field: "message" }
          const msgs = Object.values(body as Record<string, string>).join(' · ');
          this.createError.set(msgs || 'Validation failed. Check the form fields.');
        } else {
          this.createError.set(
            body?.message ?? (err.status === 409
              ? 'Username or email already exists.'
              : 'Failed to create agent. Please try again.')
          );
        }
      }
    });
  }

  deactivate(agent: UserResponse) {
    this.error.set('');
    this.agentService.deactivateAgent(agent.id).subscribe({
      next: () => {
        this.actionMsg.set(`${agent.username} has been deactivated.`);
        this.loadAgents();
      },
      error: () => { this.error.set('Failed to deactivate agent.'); }
    });
  }

  reactivate(agent: UserResponse) {
    this.error.set('');
    this.agentService.reactivateAgent(agent.id).subscribe({
      next: () => {
        this.actionMsg.set(`${agent.username} has been reactivated.`);
        this.loadAgents();
      },
      error: () => { this.error.set('Failed to reactivate agent.'); }
    });
  }

  isActive(agent: UserResponse)   { return agent.status === 'ACTIVE'; }
  activeCount()   { return this.agents().filter(a => a.status === 'ACTIVE').length; }
  inactiveCount() { return this.agents().filter(a => a.status !== 'ACTIVE').length; }
}

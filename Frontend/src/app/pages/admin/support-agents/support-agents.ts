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
    if (!f.username.trim() || !f.email.trim() || !f.password.trim() ||
        !f.firstName.trim() || !f.lastName.trim()) {
      this.createError.set('All fields are required.');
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
        this.createError.set(err?.error?.message ?? 'Failed to create agent. Username or email may already exist.');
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

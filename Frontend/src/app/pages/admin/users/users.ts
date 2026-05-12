import { Component, OnInit, inject, signal, computed } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { UserService } from '../../../services/user';
import { UserResponse } from '../../../models/api.models';

@Component({
  selector: 'app-admin-users',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './users.html',
  styleUrl: './users.css'
})
export class AdminUsers implements OnInit {
  private userService = inject(UserService);

  loading    = signal(true);
  actionBusy = signal<number | null>(null); // userId being actioned
  toast      = signal<{ msg: string; type: 'ok' | 'err' } | null>(null);
  searchTerm = signal('');
  confirmDeleteId = signal<number | null>(null);

  private allUsers = signal<UserResponse[]>([]);

  filteredUsers = computed(() => {
    const term = this.searchTerm().toLowerCase();
    if (!term) return this.allUsers();
    return this.allUsers().filter(u =>
      u.username.toLowerCase().includes(term) ||
      u.email.toLowerCase().includes(term) ||
      `${u.firstName} ${u.lastName}`.toLowerCase().includes(term)
    );
  });

  ngOnInit() {
    this.load();
  }

  private load() {
    this.loading.set(true);
    this.userService.getAllUsers().subscribe({
      next: users => { this.allUsers.set(users); this.loading.set(false); },
      error: ()    => { this.allUsers.set([]);   this.loading.set(false); }
    });
  }

  deactivate(user: UserResponse) {
    this.actionBusy.set(user.id);
    this.userService.deactivateUser(user.id).subscribe({
      next: () => { this.updateStatus(user.id, 'INACTIVE'); this.showToast(`${user.username} deactivated.`, 'ok'); },
      error: (e: HttpErrorResponse) => this.showToast(e.error?.message || 'Deactivation failed.', 'err')
    });
  }

  reactivate(user: UserResponse) {
    this.actionBusy.set(user.id);
    this.userService.reactivateUser(user.id).subscribe({
      next: () => { this.updateStatus(user.id, 'ACTIVE'); this.showToast(`${user.username} reactivated.`, 'ok'); },
      error: (e: HttpErrorResponse) => this.showToast(e.error?.message || 'Reactivation failed.', 'err')
    });
  }

  confirmDelete(id: number) { this.confirmDeleteId.set(id); }
  cancelDelete()            { this.confirmDeleteId.set(null); }

  deleteUser(user: UserResponse) {
    this.actionBusy.set(user.id);
    this.confirmDeleteId.set(null);
    this.userService.deleteUser(user.id).subscribe({
      next: () => { this.allUsers.update(list => list.filter(u => u.id !== user.id)); this.showToast(`${user.username} deleted.`, 'ok'); },
      error: (e: HttpErrorResponse) => this.showToast(e.error?.message || 'Delete failed.', 'err')
    });
  }

  private updateStatus(id: number, status: string) {
    this.allUsers.update(list => list.map(u => u.id === id ? { ...u, status } : u));
    this.actionBusy.set(null);
  }

  private showToast(msg: string, type: 'ok' | 'err') {
    this.toast.set({ msg, type });
    this.actionBusy.set(null);
    setTimeout(() => this.toast.set(null), 3500);
  }

  formatDate(d: string) {
    return d ? new Date(d).toLocaleDateString('en-GB', { day: 'numeric', month: 'short', year: 'numeric' }) : '—';
  }

  userInitials(u: UserResponse) {
    const f = u.firstName?.[0] ?? '', l = u.lastName?.[0] ?? '';
    return (f + l).toUpperCase() || u.username.substring(0, 2).toUpperCase();
  }
}

import { Injectable, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiService } from './api.service';
import { UserView } from './models';

const TOKEN_KEY = 'zly_token';
const USER_KEY = 'zly_user';
@Injectable({ providedIn: 'root' })
export class AuthService {
  private api = inject(ApiService);
  private router = inject(Router);
  user = signal<UserView | null>(this.readUser());
  sessionNotice = signal('');
  get token(): string | null { return localStorage.getItem(TOKEN_KEY); }
  get authenticated(): boolean { return !!this.token && !!this.user(); }
  get isWarehouse():boolean {return this.user()?.role==='WAREHOUSE';}
  get canStock():boolean {return this.isAdmin||this.isWarehouse;}
  get canSell():boolean {return this.isAdmin||this.user()?.role==='SELLER';}
  get isAdmin(): boolean { return this.user()?.role === 'ADMIN'; }
  async login(email: string, password: string): Promise<void> {
    this.sessionNotice.set('');
    const response = await firstValueFrom(this.api.login(email, password));
    localStorage.setItem(TOKEN_KEY, response.token);
    localStorage.setItem(USER_KEY, JSON.stringify(response.user));
    this.user.set(response.user);
  }
  logout(): void { this.sessionNotice.set(''); this.clearSession(); }
  expireSession(expectedToken: string): void {
    // A delayed response from an earlier login must not close a newer session.
    if (this.token !== expectedToken) return;
    this.sessionNotice.set('Tu sesión venció o ya no es válida. Inicia sesión nuevamente.');
    this.clearSession();
  }
  private clearSession(): void {
    localStorage.removeItem(TOKEN_KEY); localStorage.removeItem(USER_KEY); this.user.set(null);
    void this.router.navigateByUrl('/login');
  }
  private readUser(): UserView | null {
    try { const raw = localStorage.getItem(USER_KEY); return raw ? JSON.parse(raw) as UserView : null; } catch { return null; }
  }
}

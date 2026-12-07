import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  standalone: true, imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
  <div class="layout">
    <aside class="sidebar">
      <a class="brand" routerLink="/app"><span class="brand-mark">Z</span><span>Zly<small>FERRETERÍA</small></span></a>
      <div class="nav-caption">MENÚ PRINCIPAL</div>
      <nav>
        <a routerLink="/app" [routerLinkActiveOptions]="{exact:true}" routerLinkActive="active"><span>⌂</span>Resumen</a>
        <a routerLink="/app/products" routerLinkActive="active"><span>▦</span>Productos</a>
        <a routerLink="/app/sales" routerLinkActive="active"><span>◷</span>Ventas</a>
        <a routerLink="/app/sales/new" routerLinkActive="active"><span>＋</span>Nueva venta</a>
        @if (auth.isAdmin) { <div class="nav-caption team-label">ADMINISTRACIÓN</div><a routerLink="/app/team" routerLinkActive="active"><span>♙</span>Vendedores</a> }
      </nav>
      <div class="sidebar-bottom"><span class="status-dot"></span> Sistema conectado</div>
    </aside>
    <main class="main-area">
      <header class="topbar"><div class="crumb">Zly <span>/</span> <strong>{{ pageTitle }}</strong></div><div class="profile"><div class="avatar">{{ initials }}</div><div><strong>{{ auth.user()?.name }}</strong><small>{{ auth.isAdmin ? 'Administrador' : 'Vendedor' }}</small></div><button class="button button-quiet logout" type="button" (click)="confirmLogout()">Salir</button></div></header>
      <section class="content"><router-outlet /></section>
    </main>
  </div>`
})
export class ShellComponent {
  auth = inject(AuthService);
  confirmLogout(): void { if (window.confirm('¿Seguro que quieres cerrar sesión?')) this.auth.logout(); }
  get initials(): string { return (this.auth.user()?.name || 'Z').split(' ').slice(0, 2).map(s => s[0]).join('').toUpperCase(); }
  get pageTitle(): string { const path = location.pathname; return path.includes('/products') ? 'Productos' : path.includes('/team') ? 'Vendedores' : path.includes('/sales/new') ? 'Nueva venta' : path.includes('/receipt') ? 'Comprobante' : path.includes('/sales') ? 'Ventas' : 'Resumen'; }
}

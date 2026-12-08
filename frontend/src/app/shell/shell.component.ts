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
        <a routerLink="/app" [routerLinkActiveOptions]="{exact:true}" routerLinkActive="active" title="Resumen"><span>⌂</span>Resumen</a>
        @if(auth.canSell){<div class="nav-caption">GESTIÓN COMERCIAL</div>
          <a routerLink="/app/sales/new" routerLinkActive="active" title="Punto de venta"><span>＋</span>Punto de venta</a>
          <a routerLink="/app/sales" [routerLinkActiveOptions]="{exact:true}" routerLinkActive="active" title="Ventas"><span>◷</span>Ventas</a>
          <a routerLink="/app/cash" routerLinkActive="active" title="Caja"><span>▣</span>Control de caja</a>
          <a routerLink="/app/customers" routerLinkActive="active" title="Clientes"><span>♙</span>Clientes</a>
          <a routerLink="/app/quotes" routerLinkActive="active" title="Cotizaciones"><span>▤</span>Cotizaciones</a>
          @if(auth.isAdmin){<a routerLink="/app/returns" routerLinkActive="active" title="Devoluciones"><span>↶</span>Devoluciones</a>}}
        <div class="nav-caption">INVENTARIO</div><a routerLink="/app/products" routerLinkActive="active" title="Productos"><span>▦</span>Productos</a>
        @if(auth.isAdmin){<a routerLink="/app/categories" routerLinkActive="active" title="Categorías"><span>≡</span>Categorías</a>}
        @if(auth.canStock){<a routerLink="/app/inventory" routerLinkActive="active" title="Kardex"><span>⇄</span>Kardex</a><a routerLink="/app/suppliers" routerLinkActive="active" title="Proveedores"><span>▱</span>Proveedores</a><a routerLink="/app/purchases" routerLinkActive="active" title="Compras"><span>▧</span>Compras</a>}
        @if(auth.canSell){<div class="nav-caption">ADMINISTRACIÓN</div><a routerLink="/app/reports" routerLinkActive="active" title="Reportes"><span>↗</span>Reportes</a>}
        @if(auth.isAdmin){<a routerLink="/app/team" routerLinkActive="active" title="Usuarios"><span>♙</span>Usuarios y roles</a><a routerLink="/app/audit" routerLinkActive="active" title="Auditoría"><span>✓</span>Auditoría</a><a routerLink="/app/settings" routerLinkActive="active" title="Configuración"><span>⚙</span>Configuración</a>}
      </nav>
      <div class="sidebar-bottom"><span class="status-dot"></span> Sistema conectado</div>
    </aside>
    <main class="main-area">
      <header class="topbar"><div class="crumb">Zly <span>/</span> <strong>{{ pageTitle }}</strong></div><div class="profile"><div class="avatar">{{ initials }}</div><div><strong>{{ auth.user()?.name }}</strong><small>{{ auth.isAdmin ? 'Administrador' : auth.isWarehouse ? 'Almacenero' : 'Vendedor' }}</small></div><button class="button button-quiet logout" type="button" (click)="confirmLogout()">Salir</button></div></header>
      <section class="content"><router-outlet /></section>
    </main>
  </div>`
})
export class ShellComponent {
  auth = inject(AuthService);
  confirmLogout(): void { if (window.confirm('¿Seguro que quieres cerrar sesión?')) this.auth.logout(); }
  get initials(): string { return (this.auth.user()?.name || 'Z').split(' ').slice(0, 2).map(s => s[0]).join('').toUpperCase(); }
  get pageTitle(): string { const path = location.pathname; const titles:Record<string,string>={cash:'Control de caja',inventory:'Kardex',customers:'Clientes',suppliers:'Proveedores',categories:'Categorías',quotes:'Cotizaciones',purchases:'Compras',returns:'Devoluciones',reports:'Reportes',settings:'Configuración',audit:'Auditoría'};if(titles[path.split('/')[2]])return titles[path.split('/')[2]]; return path.includes('/products') ? 'Productos' : path.includes('/team') ? 'Usuarios y roles' : path.includes('/sales/new') ? 'Nueva venta' : path.includes('/receipt') ? 'Comprobante' : path.includes('/sales') ? 'Ventas' : 'Resumen'; }
}

import { Component, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MoneyPipe } from '../core/money.pipe';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Dashboard, Sale } from '../core/models';

@Component({standalone:true,imports:[MoneyPipe,DatePipe,RouterLink],template:`
  <div class="page-heading"><div><span class="eyebrow">VISTA GENERAL</span><h1>Resumen</h1><p class="muted">Controla el movimiento de tu ferretería.</p></div><a class="button button-primary" routerLink="/app/sales/new"><span>＋</span> Registrar venta</a></div>
  @if(error){<div class="error-banner">{{error}}</div>}
  <div class="stat-grid">
    <article class="stat-card"><div class="stat-icon green">▦</div><div class="stat-label">Productos activos</div><strong>{{stats?.products ?? '—'}}</strong><small>En catálogo</small></article>
    <article class="stat-card"><div class="stat-icon amber">⚑</div><div class="stat-label">Stock bajo</div><strong>{{stats?.lowStock ?? '—'}}</strong><small>5 unidades o menos</small></article>
    <article class="stat-card"><div class="stat-icon blue">◷</div><div class="stat-label">Ventas registradas</div><strong>{{stats?.sales ?? '—'}}</strong><small>Acumulado histórico</small></article>
    <article class="stat-card"><div class="stat-icon violet">$</div><div class="stat-label">Ingresos acumulados</div><strong>{{(stats?.revenue ?? 0) | money}}</strong><small>Ventas completadas</small></article>
  </div>
  <section class="panel recent-panel"><div class="panel-heading"><div><h2>Ventas recientes</h2><p class="muted">Últimos movimientos registrados</p></div><a routerLink="/app/sales" class="text-link">Ver todas →</a></div>
    @if(sales.length){<div class="table-wrap"><table><thead><tr><th>Folio</th><th>Fecha</th><th>Cliente</th><th>Atendió</th><th class="align-right">Total</th></tr></thead><tbody>@for(sale of sales.slice(0,5);track sale.id){<tr><td class="mono">ZL-{{sale.id}}</td><td>{{sale.soldAt|date:'dd MMM yyyy, HH:mm'}}</td><td>{{sale.customerName||'Público general'}}</td><td>{{sale.sellerName}}</td><td class="align-right amount">{{sale.total|money}}</td></tr>}</tbody></table></div>}@else{<div class="empty-state">Todavía no hay ventas. Registra la primera para verla aquí.</div>}
  </section>`})
export class DashboardComponent {
 private api=inject(ApiService); auth=inject(AuthService); stats:Dashboard|null=null;sales:Sale[]=[];error='';
 constructor(){this.api.dashboard().subscribe({next:v=>this.stats=v,error:()=>this.error='No se pudo cargar el resumen.'});this.api.sales().subscribe({next:v=>this.sales=v,error:()=>{}});}
}

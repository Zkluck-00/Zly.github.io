import { Component, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MoneyPipe } from '../core/money.pipe';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Dashboard, Sale } from '../core/models';
import { receiptFolio } from '../receipt/receipt-format';

@Component({standalone:true,imports:[MoneyPipe,DatePipe,RouterLink],template:`
  <div class="page-heading"><div><span class="eyebrow">VISTA GENERAL · ZLY</span><h1>Resumen</h1><p class="muted">Hola, {{auth.user()?.name}}. Aquí está el movimiento de tu ferretería.</p></div><a class="button button-primary" routerLink="/app/sales/new"><span>＋</span> Registrar venta</a></div>
  @if(error){<div class="error-banner">{{error}}</div>}
  <div class="stat-grid">
    <article class="stat-card"><div class="stat-icon blue">◷</div><div class="stat-label">Ventas de hoy</div><strong>{{stats?.salesToday ?? '—'}}</strong><small>Operaciones registradas</small></article>
    <article class="stat-card"><div class="stat-icon green">S/</div><div class="stat-label">Ingresos de hoy</div><strong>{{(stats?.revenueToday ?? 0) | money}}</strong><small>Pagos registrados</small></article>
    <article class="stat-card"><div class="stat-icon violet">↗</div><div class="stat-label">Ticket promedio de hoy</div><strong>{{(stats?.averageTicketToday ?? 0) | money}}</strong><small>Venta promedio</small></article>
    <article class="stat-card"><div class="stat-icon amber">▦</div><div class="stat-label">Productos activos</div><strong>{{stats?.products ?? '—'}}</strong><small>En catálogo</small></article>
    <article class="stat-card"><div class="stat-icon amber">⚑</div><div class="stat-label">Stock bajo</div><strong>{{stats?.lowStock ?? '—'}}</strong><small>5 unidades o menos</small></article>
    <article class="stat-card"><div class="stat-icon blue">◷</div><div class="stat-label">Ventas del mes</div><strong>{{stats?.salesThisMonth ?? '—'}}</strong><small>{{(stats?.revenueThisMonth ?? 0) | money}} en ingresos</small></article>
  </div>
  <div class="dashboard-lower"><section class="panel analytics-panel"><div class="panel-heading"><div><h2>Actividad de ventas</h2><p class="muted">Importe por día · últimos siete días</p></div><span class="chart-tag">7 DÍAS</span></div>
    <div class="mini-chart">@for(day of weekBars;track day.label){<div class="chart-column"><div class="chart-value">{{day.amount|money}}</div><div class="chart-track"><span [style.height.%]="day.height"></span></div><small>{{day.label}}</small></div>}</div>
    @if(!sales.length){<div class="empty-state chart-empty">Registra ventas para ver aquí la actividad.</div>}
  </section>
  <section class="panel recent-panel"><div class="panel-heading"><div><h2>Ventas recientes</h2><p class="muted">Últimos movimientos registrados</p></div><a routerLink="/app/sales" class="text-link">Ver todas →</a></div>
    @if(sales.length){<div class="table-wrap"><table><thead><tr><th>Folio</th><th>Fecha</th><th>Cliente</th><th>Atendió</th><th class="align-right">Total</th></tr></thead><tbody>@for(sale of sales.slice(0,5);track sale.id){<tr><td class="mono">{{folio(sale.id)}}</td><td>{{sale.soldAt|date:'dd MMM yyyy, HH:mm'}}</td><td>{{sale.customerName||'Público general'}}</td><td>{{sale.sellerName}}</td><td class="align-right amount">{{sale.total|money}}</td></tr>}</tbody></table></div>}@else{<div class="empty-state">Todavía no hay ventas. Registra la primera para verla aquí.</div>}
  </section></div>`})
export class DashboardComponent {
 private api=inject(ApiService); auth=inject(AuthService); readonly folio=receiptFolio; stats:Dashboard|null=null;sales:Sale[]=[];error='';
 constructor(){this.api.dashboard().subscribe({next:v=>this.stats=v,error:()=>this.error='No se pudo cargar el resumen.'});this.api.sales().subscribe({next:v=>this.sales=v,error:()=>{}});}
 get weekBars():{label:string;amount:number;height:number}[]{const now=new Date();const days=Array.from({length:7},(_,i)=>{const d=new Date(now);d.setHours(0,0,0,0);d.setDate(now.getDate()-(6-i));return d;});const totals=days.map(day=>this.sales.filter(s=>{const date=new Date(s.soldAt);return date.getFullYear()===day.getFullYear()&&date.getMonth()===day.getMonth()&&date.getDate()===day.getDate();}).reduce((n,s)=>n+s.total,0));const max=Math.max(...totals,0);return days.map((day,i)=>({label:new Intl.DateTimeFormat('es-PE',{weekday:'short'}).format(day).replace('.',''),amount:totals[i],height:totals[i]?Math.max(10,totals[i]/max*100):4}));}
}

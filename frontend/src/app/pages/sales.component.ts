import { Component, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MoneyPipe } from '../core/money.pipe';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Sale } from '../core/models';

@Component({standalone:true,imports:[MoneyPipe,DatePipe,RouterLink],template:`
  <div class="page-heading"><div><span class="eyebrow">MOVIMIENTOS</span><h1>Ventas</h1><p class="muted">Consulta el historial de ventas registradas.</p></div><a class="button button-primary" routerLink="/app/sales/new">＋ Nueva venta</a></div>
  @if(error){<div class="error-banner">{{error}}</div>}
  <section class="panel"><div class="panel-heading"><div><h2>Historial</h2><p class="muted">{{items.length}} ventas</p></div></div>
  <div class="table-wrap"><table><thead><tr><th>Folio</th><th>Fecha</th><th>Cliente</th>@if(auth.isAdmin){<th>Vendedor</th>}<th>Artículos</th><th class="align-right">Total</th></tr></thead><tbody>@for(s of items;track s.id){<tr><td class="mono">ZL-{{s.id}}</td><td>{{s.soldAt|date:'dd MMM yyyy, HH:mm'}}</td><td>{{s.customerName||'Público general'}}</td>@if(auth.isAdmin){<td>{{s.sellerName}}</td>}<td>{{s.items.length}}</td><td class="align-right amount">{{s.total|money}}</td></tr>}</tbody></table></div>
  @if(!items.length){<div class="empty-state">Aún no se registran ventas.</div>}</section>`})
export class SalesComponent { private api=inject(ApiService);auth=inject(AuthService);items:Sale[]=[];error='';constructor(){this.api.sales().subscribe({next:v=>this.items=v,error:()=>this.error='No se pudo cargar el historial.'});} }

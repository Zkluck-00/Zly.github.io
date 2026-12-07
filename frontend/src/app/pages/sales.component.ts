import { Component, inject } from '@angular/core';
import { MoneyPipe } from '../core/money.pipe';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Sale } from '../core/models';
import { ConfigService } from '../core/config.service';
import { PAYMENT_NAMES, receiptFolio, receiptDate, receiptMoney, receiptPayments } from '../receipt/receipt-format';

@Component({standalone:true,imports:[MoneyPipe,RouterLink],template:`
  <div class="page-heading"><div><span class="eyebrow">MOVIMIENTOS</span><h1>Ventas</h1><p class="muted">Consulta el historial y el desglose de los pagos registrados.</p></div><a class="button button-primary" routerLink="/app/sales/new">＋ Nueva venta</a></div>
  @if(error){<div class="error-banner">{{error}}</div>}
  <section class="panel"><div class="panel-heading"><div><h2>Historial</h2><p class="muted">{{items.length}} ventas</p></div></div>
  <div class="table-wrap"><table><thead><tr><th>Folio</th><th>Fecha</th><th>Cliente / Documento</th><th>Desglose de pago</th>@if(auth.isAdmin){<th>Vendedor</th>}<th>Artículos</th><th class="align-right">Total</th><th></th></tr></thead><tbody>@for(s of items;track s.id){<tr><td class="mono">{{folio(s.id)}}</td><td>{{date(s.soldAt)}}</td><td>{{s.customerName||'Público general'}}<small class="cell-sub">{{s.customerDocumentType ? s.customerDocumentType+' '+s.customerDocumentNumber : 'Sin documento'}}</small></td><td><strong>{{paymentSummary(s)}}</strong><small class="cell-sub">{{s.paymentConfirmed?'Pago recibido':'Pago pendiente'}}</small></td>@if(auth.isAdmin){<td>{{s.sellerName}}</td>}<td>{{s.items.length}}</td><td class="align-right amount">{{s.total|money}}</td><td><a class="button button-quiet receipt-button" [routerLink]="['/app/sales', s.id, 'receipt']">Ver comprobante</a></td></tr>}</tbody></table></div>
  @if(!items.length){<div class="empty-state">Aún no se registran ventas.</div>}</section>`})
export class SalesComponent {
 private api=inject(ApiService);auth=inject(AuthService);items:Sale[]=[];error='';
 private config=inject(ConfigService); readonly folio=receiptFolio; readonly date=receiptDate;
 constructor(){this.api.sales().subscribe({next:v=>this.items=v,error:()=>this.error='No se pudo cargar el historial.'});}
 paymentSummary(s:Sale):string {return receiptPayments(s).map(p=>`${PAYMENT_NAMES[p.paymentMethod]} ${receiptMoney(p.amount,this.config.currencyCode)}`).join(' · ');}
}

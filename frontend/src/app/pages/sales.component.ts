import { Component, inject } from '@angular/core';
import { DatePipe } from '@angular/common';
import { MoneyPipe } from '../core/money.pipe';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { PaymentMethod, Sale } from '../core/models';

@Component({standalone:true,imports:[MoneyPipe,DatePipe,RouterLink],template:`
  <div class="page-heading"><div><span class="eyebrow">MOVIMIENTOS</span><h1>Ventas</h1><p class="muted">Consulta el historial y el desglose de los pagos registrados.</p></div><a class="button button-primary" routerLink="/app/sales/new">＋ Nueva venta</a></div>
  @if(error){<div class="error-banner">{{error}}</div>}
  <section class="panel"><div class="panel-heading"><div><h2>Historial</h2><p class="muted">{{items.length}} ventas</p></div></div>
  <div class="table-wrap"><table><thead><tr><th>Folio</th><th>Fecha</th><th>Cliente / Documento</th><th>Desglose de pago</th>@if(auth.isAdmin){<th>Vendedor</th>}<th>Artículos</th><th class="align-right">Total</th><th></th></tr></thead><tbody>@for(s of items;track s.id){<tr><td class="mono">ZL-{{s.id}}</td><td>{{s.soldAt|date:'dd MMM yyyy, HH:mm'}}</td><td>{{s.customerName||'Público general'}}<small class="cell-sub">{{s.customerDocumentType ? s.customerDocumentType+' '+s.customerDocumentNumber : 'Sin documento'}}</small></td><td><strong>{{paymentSummary(s)}}</strong><small class="cell-sub">{{s.paymentConfirmed?'Pago recibido':'Pago pendiente'}}</small></td>@if(auth.isAdmin){<td>{{s.sellerName}}</td>}<td>{{s.items.length}}</td><td class="align-right amount">{{s.total|money}}</td><td><button type="button" class="button button-quiet receipt-button" (click)="printReceipt(s)">Imprimir</button></td></tr>}</tbody></table></div>
  @if(!items.length){<div class="empty-state">Aún no se registran ventas.</div>}</section>`})
export class SalesComponent {
 private api=inject(ApiService);auth=inject(AuthService);items:Sale[]=[];error='';
 paymentNames:Record<PaymentMethod,string>={CASH:'Efectivo',CARD:'Tarjeta',YAPE:'Yape',PLIN:'Plin',BANK_TRANSFER:'Transferencia',OTHER:'Otro'};
 constructor(){this.api.sales().subscribe({next:v=>this.items=v,error:()=>this.error='No se pudo cargar el historial.'});}
 paymentSummary(s:Sale):string {const rows=s.payments?.length?s.payments:[{paymentMethod:s.paymentMethod,amount:s.total}];return rows.map(p=>`${this.paymentNames[p.paymentMethod]} ${new Intl.NumberFormat('es-PE',{style:'currency',currency:'PEN'}).format(p.amount)}`).join(' · ');}
 printReceipt(s:Sale):void {
  const popup=window.open('','_blank','width=420,height=720');if(!popup){this.error='Permite las ventanas emergentes para imprimir el comprobante.';return;}
  const replacements:Record<string,string>={'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'};
  const esc=(v:string)=>v.replace(/[&<>"']/g,c=>replacements[c]);
  const money=(v:number)=>new Intl.NumberFormat('es-PE',{style:'currency',currency:'PEN'}).format(v);
  const rows=s.items.map(i=>`<tr><td>${esc(i.productName)}<small>${i.quantity} × ${money(i.unitPrice)}</small></td><td>${money(i.subtotal)}</td></tr>`).join('');
  const payments=(s.payments?.length?s.payments:[{paymentMethod:s.paymentMethod,amount:s.total}]).map(p=>`<p><span>${this.paymentNames[p.paymentMethod]}</span><b>${money(p.amount)}</b></p>`).join('');
  popup.document.write(`<!doctype html><html lang="es"><meta charset="utf-8"><title>Comprobante ZL-${s.id}</title><style>body{font:14px Arial,sans-serif;color:#203040;width:340px;margin:24px auto}header{text-align:center;border-bottom:1px dashed #9aa8b5;padding-bottom:14px}h1{font-size:22px;margin:0 0 4px}small{display:block;color:#68798a;margin-top:4px}h2{font-size:14px;margin:18px 0 8px}table{width:100%;border-collapse:collapse}td{padding:8px 0;border-bottom:1px solid #e5e9ed;vertical-align:top}td:last-child{text-align:right;white-space:nowrap}p{display:flex;justify-content:space-between;margin:7px 0}.total{border-top:2px solid #203040;padding-top:10px;font-size:18px;font-weight:bold}@media print{body{margin:0 auto}}</style><body><header><h1>ZLY · FERRETERÍA</h1><small>Comprobante de venta</small><h2>ZL-${s.id}</h2><small>${esc(new Date(s.soldAt).toLocaleString('es-PE'))}</small></header><h2>Cliente: ${esc(s.customerName||'Público general')}</h2><small>${esc(s.customerDocumentType?`${s.customerDocumentType} ${s.customerDocumentNumber}`:'Sin documento')}</small><h2>Detalle</h2><table>${rows}</table><h2>Medios de pago</h2>${payments}<p class="total"><span>Total</span><span>${money(s.total)}</span></p><small>Atendió: ${esc(s.sellerName)}</small><script>window.onload=()=>window.print()</script></body></html>`);
  popup.document.close();
 }
}

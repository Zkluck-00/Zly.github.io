import { Component } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { Product } from '../core/models';
import { Row } from './business-api';
import { BusinessPage, Column, DataTableComponent, PagerComponent, section } from './shared';
@Component({standalone:true,imports:[FormsModule,DataTableComponent,PagerComponent],template:`
<div class="page-heading"><div><span class="eyebrow">INVENTARIO / TRAZABILIDAD</span><h1>Kardex</h1><p class="muted">Entradas, salidas, recepciones y ajustes con saldo antes y después.</p></div></div>
@if(error){<div class="error-banner">{{error}}</div>}@if(ok){<div class="success-banner">{{ok}}</div>}
<section class="panel biz-panel"><h2>Ajuste de existencias</h2><p class="muted">Para recepción de compras usa el módulo Compras. Aquí registra inventario físico, pérdidas o correcciones justificadas.</p><form class="biz-form" (ngSubmit)="adjust()"><label>Producto<select [(ngModel)]="adjustId" name="product" required><option [ngValue]="null">Seleccionar</option>@for(p of products;track p.id){<option [ngValue]="p.id">{{p.sku}} · {{p.name}} ({{p.stock}} {{p.unit}})</option>}</select></label><label>Movimiento<select [(ngModel)]="direction" name="direction"><option value="IN">Entrada (+)</option><option value="OUT">Salida (−)</option></select></label><label>Cantidad<input type="number" [(ngModel)]="quantity" name="quantity" min="0.001" step="0.001" required></label><label>Motivo<input [(ngModel)]="reason" name="reason" maxlength="500" required></label><button class="button button-primary" [disabled]="busy||!adjustId||!quantity||quantity<=0||!reason.trim()">Registrar ajuste</button></form></section>
<section class="panel biz-panel"><div class="panel-heading"><div><h2>Movimientos</h2><p class="muted">El saldo migrado representa el stock existente al actualizar Zly.</p></div><div class="biz-actions"><button class="button button-quiet" (click)="export(false)">PDF de página</button><button class="button button-quiet" (click)="export(true)">Excel de página</button></div></div><div class="biz-form"><label>Filtrar producto<select [(ngModel)]="filterId" (ngModelChange)="loadPage(0)"><option [ngValue]="null">Todos</option>@for(p of products;track p.id){<option [ngValue]="p.id">{{p.sku}} · {{p.name}}</option>}</select></label></div>@if(filterProduct){<div class="biz-callout"><strong>Saldo actual: {{filterProduct.stock}} {{filterProduct.unit}}</strong> · Mínimo {{filterProduct.minimumStock??0}}</div>}<zly-data-table [columns]="cols" [rows]="rows"/><zly-pager [page]="page" [count]="rows.length" [limit]="100" [busy]="busy" (change)="loadPage($event)"/></section>
`})
export class InventoryComponent extends BusinessPage {
 products:Product[]=[];rows:Row[]=[];adjustId:number|null=null;filterId:number|null=null;quantity:number|null=null;direction='IN';reason='';
 cols:Column[]=[{key:'created_at',label:'Fecha',type:'date'},{key:'sku',label:'SKU'},{key:'product_name',label:'Producto'},{key:'kind',label:'Movimiento',type:'state'},{key:'quantity',label:'Variación'},{key:'stock_before',label:'Anterior'},{key:'stock_after',label:'Saldo'},{key:'reference_id',label:'Referencia'},{key:'reason',label:'Motivo'},{key:'user_name',label:'Responsable'}];
 get filterProduct(){return this.products.find(p=>p.id===this.filterId);}
 constructor(){super();void this.run(async()=>{this.products=await firstValueFrom(this.api.products('',true));await this.fetch(0);});}
 async fetch(page:number){this.rows=await this.biz.get<Row[]>('inventory',this.filterId?{page,productId:this.filterId}:{page});this.page=page;}
 loadPage(page:number){return this.run(()=>this.fetch(page));}
 adjust(){if(!confirm('¿Registrar este ajuste de stock? El movimiento quedará en el Kardex.'))return;return this.run(async()=>{await this.biz.post('inventory/adjust',{productId:this.adjustId,delta:(this.direction==='IN'?1:-1)*Number(this.quantity),reason:this.reason});this.filterId=this.adjustId;this.products=await firstValueFrom(this.api.products('',true));await this.fetch(0);this.reason='';this.quantity=null;this.ok='Ajuste registrado.';});}
 export(excel:boolean){const s=section('Movimientos',this.cols,this.rows,excel);if(excel)this.xlsx('Kardex-'+(this.page+1),[s]);else this.pdf('Kardex-'+(this.page+1),'Inventario · Página '+(this.page+1),[s]);}
}

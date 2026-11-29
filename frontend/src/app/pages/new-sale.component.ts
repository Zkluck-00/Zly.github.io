import { Component, inject } from '@angular/core';
import { MoneyPipe } from '../core/money.pipe';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Product } from '../core/models';

interface CartLine { product: Product; quantity: number; }
@Component({standalone:true,imports:[MoneyPipe,FormsModule,RouterLink],template:`
  <div class="page-heading"><div><span class="eyebrow">PUNTO DE VENTA</span><h1>Nueva venta</h1><p class="muted">Agrega productos y confirma el cobro.</p></div><a class="button button-quiet" routerLink="/app/sales">← Volver a ventas</a></div>
  @if(error){<div class="error-banner">{{error}}</div>}@if(ok){<div class="success-banner">{{ok}}</div>}
  <div class="sale-layout"><section class="panel sale-products"><div class="panel-heading"><div><h2>Agregar productos</h2><p class="muted">Selecciona del inventario disponible.</p></div></div>
    <input class="search-input full-width" type="search" placeholder="Buscar producto" (input)="search($event)">
    <div class="product-pick-list">@for(p of products;track p.id){<button type="button" class="product-pick" (click)="add(p)"><span class="pick-icon">▦</span><span class="pick-name"><strong>{{p.name}}</strong><small>{{p.sku}} · {{p.stock}} disponibles</small></span><span class="pick-price">{{p.price|money}}</span><span class="pick-add">＋</span></button>}</div>
    @if(!products.length){<div class="empty-state">No se encontraron productos disponibles.</div>}
  </section>
  <section class="panel cart-panel"><div class="panel-heading"><div><h2>Resumen de venta</h2><p class="muted">{{cart.length}} productos agregados</p></div></div>
    <label>Cliente (opcional)<input [(ngModel)]="customerName" maxlength="140" placeholder="Público general"></label>
    <div class="cart-list">@for(line of cart;track line.product.id){<div class="cart-line"><div class="cart-product"><strong>{{line.product.name}}</strong><small>{{line.product.price|money}} por unidad</small></div><div class="quantity-control"><button type="button" (click)="change(line,-1)">−</button><span>{{line.quantity}}</span><button type="button" (click)="change(line,1)">＋</button></div><strong class="line-total">{{line.product.price*line.quantity|money}}</strong><button type="button" class="remove-line" (click)="remove(line)">×</button></div>}</div>
    @if(!cart.length){<div class="empty-state cart-empty">Agrega productos para armar la venta.</div>}
    <div class="cart-total"><span>Total</span><strong>{{total|money}}</strong></div>
    <button class="button button-primary checkout" type="button" [disabled]="!cart.length||busy" (click)="checkout()">{{busy?'Procesando…':'Confirmar venta'}}</button>
  </section></div>`})
export class NewSaleComponent {
 private api=inject(ApiService);private router=inject(Router);products:Product[]=[];cart:CartLine[]=[];customerName='';error='';ok='';busy=false;
 constructor(){this.load();}
 load(q=''){this.api.products(q).subscribe({next:v=>this.products=v.filter(p=>p.active&&p.stock>0),error:()=>this.error='No se pudo cargar el catálogo.'});}
 search(e:Event){this.load((e.target as HTMLInputElement).value);}
 add(p:Product){const found=this.cart.find(x=>x.product.id===p.id);if(found){if(found.quantity<p.stock)found.quantity++;else this.error='No hay más unidades disponibles de este producto.';}else{this.cart.push({product:p,quantity:1});}this.error='';}
 change(line:CartLine,d:number){const next=line.quantity+d;if(next<=0){this.remove(line);return;}if(next>line.product.stock){this.error='La cantidad supera las existencias disponibles.';return;}line.quantity=next;this.error='';}
 remove(line:CartLine){this.cart=this.cart.filter(x=>x!==line);}
 get total():number{return this.cart.reduce((sum,line)=>sum+line.product.price*line.quantity,0);}
 checkout(){if(!this.cart.length)return;this.busy=true;this.error='';this.api.createSale({customerName:this.customerName,items:this.cart.map(x=>({productId:x.product.id,quantity:x.quantity}))}).subscribe({next:s=>{this.busy=false;this.ok='Venta ZL-'+s.id+' registrada correctamente.';setTimeout(()=>void this.router.navigateByUrl('/app/sales'),900);},error:e=>{this.busy=false;this.error=e?.error?.message||'No se pudo registrar la venta. Verifica las existencias.';this.load();}});}
}

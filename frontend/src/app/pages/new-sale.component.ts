import { Component, inject } from '@angular/core';
import { MoneyPipe } from '../core/money.pipe';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { CustomerDocumentType, PaymentMethod, Product, SalePayment } from '../core/models';

interface CartLine { product: Product; quantity: number; }
interface PaymentLine { paymentMethod: PaymentMethod; amount: number | null; }

@Component({standalone:true,imports:[MoneyPipe,FormsModule,RouterLink],template:`
  <div class="page-heading"><div><span class="eyebrow">PUNTO DE VENTA</span><h1>Nueva venta</h1><p class="muted">Busca productos, arma el carrito y registra uno o varios métodos de pago.</p></div><a class="button button-quiet" routerLink="/app/sales">← Volver a ventas</a></div>
  @if(error){<div class="error-banner">{{error}}</div>}@if(ok){<div class="success-banner">{{ok}}</div>}
  <div class="sale-layout"><section class="panel sale-products"><div class="panel-heading"><div><h2>Catálogo</h2><p class="muted">{{products.length}} productos disponibles</p></div></div>
    <input class="search-input full-width" type="search" placeholder="Buscar por producto o SKU" (input)="search($event)">
    <div class="product-pick-list">@for(p of products;track p.id){<button type="button" class="product-pick" (click)="add(p)"><span class="pick-icon">▦</span><span class="pick-name"><strong>{{p.name}}</strong><small>{{p.sku}} · {{p.stock}} disponibles</small></span><span class="pick-price">{{p.price|money}}</span><span class="pick-add">＋</span></button>}</div>
    @if(!products.length){<div class="empty-state">No se encontraron productos disponibles.</div>}
  </section>
  <section class="panel cart-panel"><div class="panel-heading"><div><h2>Resumen de venta</h2><p class="muted">{{cart.length}} tipos de producto en el carrito</p></div><span class="sale-step">01 / 02</span></div>
    <label>Cliente (opcional)<input [(ngModel)]="customerName" maxlength="140" placeholder="Público general" name="customerName"></label>
    <div class="document-fields"><label>Documento<select [(ngModel)]="documentType" (ngModelChange)="documentNumber='';documentTouched=false" name="documentType"><option [ngValue]="null">Sin documento</option><option value="DNI">DNI</option><option value="RUC">RUC</option></select></label>@if(documentType){<label>Número de {{documentType}}<input [(ngModel)]="documentNumber" name="documentNumber" inputmode="numeric" [maxlength]="documentType==='DNI'?8:11" [placeholder]="documentType==='DNI'?'8 dígitos':'11 dígitos'" (input)="sanitizeDocument()"><small class="field-error">{{documentError}}</small></label>}</div>
    <div class="cart-list">@for(line of cart;track line.product.id){<div class="cart-line"><div class="cart-product"><strong>{{line.product.name}}</strong><small>{{line.product.price|money}} por unidad</small></div><div class="quantity-control"><button type="button" aria-label="Disminuir cantidad" (click)="change(line,-1)">−</button><span>{{line.quantity}}</span><button type="button" aria-label="Aumentar cantidad" (click)="change(line,1)">＋</button></div><strong class="line-total">{{line.product.price*line.quantity|money}}</strong><button type="button" class="remove-line" aria-label="Quitar producto" (click)="remove(line)">×</button></div>}</div>
    @if(!cart.length){<div class="empty-state cart-empty">Selecciona productos del catálogo para comenzar.</div>}
    <div class="cart-total"><span>Total de la venta</span><strong>{{total|money}}</strong></div>
    <div class="payments-box"><div class="payment-title"><div><h3>Desglose del pago</h3><p>Combina efectivo, Yape, tarjeta y otros.</p></div><button class="button button-quiet add-payment" type="button" [disabled]="payments.length>=6" (click)="addPayment()">＋ Agregar método</button></div>
      @for(payment of payments;track $index;let i=$index){<div class="payment-row"><label>Método<select [(ngModel)]="payment.paymentMethod" [name]="'paymentMethod'+i" (ngModelChange)="paymentTouched=true"><option value="CASH">Efectivo</option><option value="YAPE">Yape</option><option value="PLIN">Plin</option><option value="CARD">Tarjeta</option><option value="BANK_TRANSFER">Transferencia</option><option value="OTHER">Otro</option></select></label><label>Importe<input type="number" min="0.01" step="0.01" [(ngModel)]="payment.amount" [name]="'paymentAmount'+i" placeholder="0.00" (ngModelChange)="paymentTouched=true"></label><button class="icon-button danger payment-remove" type="button" aria-label="Quitar método" [disabled]="payments.length===1" (click)="removePayment(i)">×</button></div>}
      @if(paymentError){<small class="field-error payment-error">{{paymentError}}</small>}
      <div class="payment-balance" [class.balance-due]="remaining>0.009" [class.balance-over]="remaining < -0.009"><span>{{remaining>0.009?'Falta por pagar':remaining < -0.009?'Excede el total':'Pago completo'}}</span><strong>{{absRemaining|money}}</strong></div>
    </div>
    <label class="payment-check"><input type="checkbox" [(ngModel)]="paymentConfirmed" name="paymentConfirmed"> Confirmo que recibí el pago completo.</label>
    <button class="button button-primary checkout" type="button" [disabled]="!canCheckout||busy" (click)="checkout()">{{busy?'Procesando…':'Confirmar venta'}}</button>
    <p class="secure-note">El precio y el stock se verifican nuevamente al guardar.</p>
  </section></div>`})
export class NewSaleComponent {
 private api=inject(ApiService);private router=inject(Router);products:Product[]=[];cart:CartLine[]=[];payments:PaymentLine[]=[{paymentMethod:'CASH',amount:null}];customerName='';documentType:CustomerDocumentType|null=null;documentNumber='';documentTouched=false;paymentTouched=false;paymentConfirmed=false;error='';ok='';busy=false;
 constructor(){this.load();}
 load(q=''){this.api.products(q).subscribe({next:v=>this.products=v.filter(p=>p.active&&p.stock>0),error:()=>this.error='No se pudo cargar el catálogo.'});}
 search(e:Event){this.load((e.target as HTMLInputElement).value);}
 get documentError():string {if(!this.documentType||!this.documentNumber)return '';const length=this.documentType==='DNI'?8:11;return new RegExp(`^\\d{${length}}$`).test(this.documentNumber)?'':`El ${this.documentType} debe tener ${length} dígitos.`;}
 get total():number{return this.cart.reduce((sum,line)=>sum+line.product.price*line.quantity,0);}
 get paymentTotal():number{return this.payments.reduce((sum,p)=>sum+(Number(p.amount)||0),0);}
 get remaining():number{return Math.round((this.total-this.paymentTotal)*100)/100;}
 get absRemaining():number{return Math.abs(this.remaining);}
 get paymentError():string {if(!this.paymentTouched)return '';if(this.payments.some(p=>!p.amount||p.amount<=0))return 'Ingresa un importe mayor que cero para cada método.';if(new Set(this.payments.map(p=>p.paymentMethod)).size!==this.payments.length)return 'Selecciona un método distinto en cada fila.';if(this.remaining>0.009)return 'Los importes deben cubrir el total de la venta.';if(this.remaining < -0.009)return 'La suma de pagos supera el total.';return '';}
 get canCheckout():boolean{return this.cart.length>0&&this.paymentConfirmed&&!this.documentError&&(!this.documentType||this.documentNumber.length>0)&&this.payments.every(p=>!!p.amount&&p.amount>0)&&new Set(this.payments.map(p=>p.paymentMethod)).size===this.payments.length&&Math.abs(this.remaining)<0.009;}
 sanitizeDocument(){this.documentNumber=this.documentNumber.replace(/\D/g,'').slice(0,this.documentType==='DNI'?8:11);this.documentTouched=true;}
 add(p:Product){const found=this.cart.find(x=>x.product.id===p.id);if(found){if(found.quantity<p.stock)found.quantity++;else this.error='No hay más unidades disponibles de este producto.';}else{this.cart.push({product:p,quantity:1});}this.error='';}
 change(line:CartLine,d:number){const next=line.quantity+d;if(next<=0){this.remove(line);return;}if(next>line.product.stock){this.error='La cantidad supera las existencias disponibles.';return;}line.quantity=next;this.error='';}
 remove(line:CartLine){this.cart=this.cart.filter(x=>x!==line);}
 addPayment(){if(this.payments.length>=6)return;const used=new Set(this.payments.map(p=>p.paymentMethod));const methods:PaymentMethod[]=['CASH','YAPE','PLIN','CARD','BANK_TRANSFER','OTHER'];const paymentMethod=methods.find(m=>!used.has(m));if(paymentMethod)this.payments=[...this.payments,{paymentMethod,amount:this.remaining>0?this.remaining:null}];}
 removePayment(index:number){if(this.payments.length>1)this.payments=this.payments.filter((_,i)=>i!==index);}
 checkout(){if(!this.canCheckout)return;this.busy=true;this.error='';const payments=this.payments.map(p=>({paymentMethod:p.paymentMethod,amount:Number(p.amount)}));this.api.createSale({customerName:this.customerName.trim()||null,customerDocumentType:this.documentType,customerDocumentNumber:this.documentType?this.documentNumber:null,payments,paymentMethod:payments[0].paymentMethod,paymentConfirmed:this.paymentConfirmed,items:this.cart.map(x=>({productId:x.product.id,quantity:x.quantity}))}).subscribe({next:s=>{this.busy=false;this.ok='Venta ZL-'+s.id+' registrada correctamente.';setTimeout(()=>void this.router.navigateByUrl('/app/sales'),900);},error:e=>{this.busy=false;this.error=e?.error?.message||'No se pudo registrar la venta. Verifica las existencias y los importes.';this.load();}});}
}

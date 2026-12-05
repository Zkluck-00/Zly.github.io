import { Component, inject } from '@angular/core';
import { MoneyPipe } from '../core/money.pipe';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Product } from '../core/models';

@Component({standalone:true,imports:[MoneyPipe,ReactiveFormsModule],template:`
  <div class="page-heading"><div><span class="eyebrow">CATÁLOGO</span><h1>Productos</h1><p class="muted">Administra productos, precios y existencias.</p></div></div>
  @if(error){<div class="error-banner">{{error}}</div>}@if(ok){<div class="success-banner">{{ok}}</div>}
  <section class="panel product-panel">
    <div class="panel-heading"><div><h2>Inventario</h2><p class="muted">{{items.length}} productos encontrados</p></div><input class="search-input" type="search" placeholder="Buscar por nombre o SKU" (input)="search($event)"></div>
    @if(auth.isAdmin){<form class="product-form" [formGroup]="form" (ngSubmit)="save()">
      <div class="form-title">{{editingId ? 'Editar producto' : 'Agregar producto'}}</div>
      <div class="form-grid"><label>Código SKU <span class="sku-control"><input formControlName="sku" placeholder="SKU-001"><button type="button" class="button button-quiet" [disabled]="skuBusy" (click)="suggestSku()">{{skuBusy?'…':'Sugerir'}}</button></span></label><label>Nombre<input formControlName="name" placeholder="Tornillo galvanizado"></label><label>Categoría<input formControlName="category" placeholder="Tornillería"></label><label>Marca <span class="optional-label">Opcional</span><input formControlName="brand" placeholder="Marca"></label><label>Unidad<select formControlName="unit"><option>Unidad</option><option>Caja</option><option>Metro</option><option>Kilogramo</option><option>Litro</option><option>Par</option></select></label><label>Precio de venta<input type="number" step="0.01" min="0.01" formControlName="price"></label><label>Precio de compra <span class="optional-label">Opcional</span><input type="number" step="0.01" min="0" formControlName="costPrice"></label><label>Existencias<input type="number" min="0" step="1" formControlName="stock"></label><label>Stock mínimo<input type="number" min="0" step="1" formControlName="minimumStock"></label><label>Código de barras <span class="optional-label">Opcional</span><input formControlName="barcode"></label><label>Proveedor <span class="optional-label">Opcional</span><input formControlName="supplierName"></label><label class="description-field">Descripción<input formControlName="description" placeholder="Descripción breve"></label></div>
      @if(form.invalid && form.touched){<small class="field-error">Completa los campos obligatorios con precio mayor que cero y stock válido.</small>}
      <div class="form-actions"><button type="button" class="button button-quiet" (click)="reset()">Limpiar</button><button class="button button-primary" [disabled]="busy || form.invalid">{{busy?'Guardando…':editingId?'Guardar cambios':'Agregar producto'}}</button></div>
    </form>}
    <div class="table-wrap"><table><thead><tr><th>Producto</th><th>SKU / categoría</th><th>Precio</th><th>Existencias</th><th>Estado</th>@if(auth.isAdmin){<th>Acciones</th>}</tr></thead><tbody>
      @for(p of items;track p.id){<tr><td><strong>{{p.name}}</strong><small class="cell-sub">{{p.brand||'Sin marca'}} · {{p.unit||'Unidad'}}{{p.barcode?' · '+p.barcode:''}}</small><small class="cell-sub">{{p.description}}</small></td><td class="mono">{{p.sku}}<small class="cell-sub">{{p.category}}</small></td><td class="amount">{{p.price|money}}<small class="cell-sub">Costo {{p.costPrice ? (p.costPrice|money) : '—'}}</small></td><td><span class="stock-pill" [class.stock-low]="p.stock<=(p.minimumStock||5)">{{p.stock}} {{p.unit||'uds.'}}</span><small class="cell-sub">Mín. {{p.minimumStock||0}}</small></td><td><span class="badge" [class.badge-off]="!p.active">{{p.active?'Activo':'Inactivo'}}</span></td>@if(auth.isAdmin){<td><div class="row-actions"><button type="button" class="icon-button" title="Editar" (click)="edit(p)">✎</button>@if(p.active){<button type="button" class="icon-button danger" title="Desactivar" (click)="deactivate(p)">×</button>}</div></td>}</tr>}
    </tbody></table></div>
    @if(!items.length){<div class="empty-state">No hay productos para mostrar.</div>}
  </section>`})
export class ProductsComponent {
 private api=inject(ApiService); private fb=inject(FormBuilder).nonNullable; auth=inject(AuthService); items:Product[]=[];editingId:number|null=null;busy=false;skuBusy=false;error='';ok='';
 form=this.fb.group({sku:['',[Validators.required,Validators.pattern(/^[A-Za-z0-9][A-Za-z0-9._-]{0,39}$/)]],name:['',[Validators.required,Validators.pattern(/\S/),Validators.maxLength(140)]],category:['',[Validators.required,Validators.pattern(/\S/),Validators.maxLength(80)]],brand:[''],unit:['Unidad',[Validators.required]],description:[''],price:[0,[Validators.required,Validators.min(0.01)]],costPrice:[null as number|null,[Validators.min(0)]],stock:[0,[Validators.required,Validators.min(0)]],minimumStock:[0,[Validators.required,Validators.min(0)]],barcode:['',[Validators.pattern(/^[A-Za-z0-9._-]{0,80}$/)]],supplierName:['']});
 constructor(){this.load();}
 load(q=''){this.api.products(q,this.auth.isAdmin).subscribe({next:v=>this.items=v,error:()=>this.error='No se pudo cargar el inventario.'});}
 search(e:Event){this.load((e.target as HTMLInputElement).value);}
 suggestSku(){this.skuBusy=true;this.error='';this.api.suggestSku().subscribe({next:v=>{this.form.controls.sku.setValue(v.sku);this.skuBusy=false;},error:e=>{this.error=e?.error?.message||'No se pudo sugerir un SKU.';this.skuBusy=false;}});}
 save(){if(this.form.invalid)return;this.busy=true;this.error='';this.ok='';const body=this.form.getRawValue();const req=this.editingId?this.api.updateProduct(this.editingId,body):this.api.createProduct(body);req.subscribe({next:()=>{this.ok=this.editingId?'Producto actualizado.':'Producto agregado.';this.reset();this.load();this.busy=false;},error:e=>{this.error=e?.error?.message||'No se pudo guardar el producto.';this.busy=false;}});}
 edit(p:Product){this.editingId=p.id;this.form.patchValue({sku:p.sku,name:p.name,category:p.category,brand:p.brand??'',unit:p.unit??'Unidad',description:p.description??'',price:p.price,costPrice:p.costPrice??null,stock:p.stock,minimumStock:p.minimumStock??0,barcode:p.barcode??'',supplierName:p.supplierName??''});this.ok='';window.scrollTo({top:0,behavior:'smooth'});}
 deactivate(p:Product){if(!confirm('¿Desactivar ' + p.name + '?'))return;this.api.deactivateProduct(p.id).subscribe({next:()=>{this.ok='Producto desactivado.';this.load();},error:()=>this.error='No se pudo desactivar el producto.'});}
 reset(){this.editingId=null;this.form.reset({sku:'',name:'',category:'',brand:'',unit:'Unidad',description:'',price:0,costPrice:null,stock:0,minimumStock:0,barcode:'',supplierName:''});}
}

import { Component, Input, Output, EventEmitter, inject, Directive } from '@angular/core';
import { BusinessApi, Row, message, dateLima, money, state, method } from './business-api';
import { AuthService } from '../core/auth.service';
import { ApiService } from '../core/api.service';
import { Cell, ExportSection, downloadBusinessPdf, downloadWorkbook } from './business-export';

export interface Column {key:string;label:string;type?:'money'|'date'|'state'|'method'|'boolean';}
export function cell(row:Row,c:Column):Cell {const v=row[c.key];if(v===null||v===undefined)return '—';switch(c.type){case 'money':return money(v);case 'date':return dateLima(v);case 'state':return state(v);case 'method':return method(v);case 'boolean':return v?'Sí':'No';default:return typeof v==='object'?JSON.stringify(v):v;}}
export function section(title:string,columns:Column[],rows:Row[],raw=false):ExportSection{return {title,headers:columns.map(c=>c.label),rows:rows.map(r=>columns.map(c=>raw&&c.type==='money'&&r[c.key]!=null?Number(r[c.key]):cell(r,c))) };}
@Component({selector:'zly-data-table',standalone:true,template:`<div class="table-wrap"><table><thead><tr>@for(c of columns;track c.key){<th>{{c.label}}</th>}@if(action){<th>Acciones</th>}</tr></thead><tbody>@for(r of rows;track $index){<tr>@for(c of columns;track c.key){<td [class.amount]="c.type==='money'">{{format(r,c)}}</td>}@if(action){<td><button type="button" class="button button-quiet receipt-button" (click)="selected.emit(r)">{{action}}</button></td>}</tr>}</tbody></table></div>@if(!rows.length){<div class="empty-state">No hay registros para mostrar.</div>}`})
export class DataTableComponent {@Input() rows:Row[]=[];@Input() columns:Column[]=[];@Input() action='';@Output() selected=new EventEmitter<Row>();readonly format=cell;}
@Component({selector:'zly-pager',standalone:true,template:`<div class="biz-actions pager"><button class="button button-quiet" [disabled]="page===0||busy" (click)="change.emit(page-1)">← Anterior</button><span class="muted">Página {{page+1}}</span><button class="button button-quiet" [disabled]="count<limit||busy" (click)="change.emit(page+1)">Siguiente →</button></div>`})
export class PagerComponent {@Input() page=0;@Input() count=0;@Input() limit=50;@Input() busy=false;@Output() change=new EventEmitter<number>();}
@Directive()
export abstract class BusinessPage {
  protected biz=inject(BusinessApi);protected api=inject(ApiService);auth=inject(AuthService);busy=false;error='';ok='';page=0;
  readonly date=dateLima;readonly money=money;readonly state=state;readonly method=method;
  async run(task:()=>Promise<void>){if(this.busy)return;this.busy=true;this.error='';this.ok='';try{await task();}catch(e){this.error=message(e);}finally{this.busy=false;}}
  pdf(title:string,subtitle:string,sections:ExportSection[]){try{downloadBusinessPdf(title,subtitle,sections);}catch(e){this.error=message(e);}}
  xlsx(title:string,sections:ExportSection[]){try{downloadWorkbook(title,sections);}catch(e){this.error=message(e);}}
}

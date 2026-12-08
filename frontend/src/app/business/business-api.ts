import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { ConfigService } from '../core/config.service';
import { PAYMENT_NAMES, receiptDate, receiptMoney } from '../receipt/receipt-format';
import type { PaymentMethod } from '../core/models';

// The business endpoints return SQL projections; keys are explicit in each page.
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export type Row = any;
@Injectable({providedIn:'root'})
export class BusinessApi {
  private http=inject(HttpClient);private config=inject(ConfigService);
  get<T=Row>(path:string,params:Record<string,string|number|boolean>={}) {return firstValueFrom(this.http.get<T>(this.config.apiUrl+'/business/'+path,{params:new HttpParams({fromObject:params})}));}
  post<T=Row>(path:string,body:unknown){return firstValueFrom(this.http.post<T>(this.config.apiUrl+'/business/'+path,body));}
  put<T=Row>(path:string,body:unknown){return firstValueFrom(this.http.put<T>(this.config.apiUrl+'/business/'+path,body));}
}
export const round=(n:number)=>Math.round((n+Number.EPSILON)*100)/100;
export const roundQty=(n:number)=>Math.round((n+Number.EPSILON)*1000)/1000;
export const todayLima=()=>new Intl.DateTimeFormat('en-CA',{timeZone:'America/Lima',year:'numeric',month:'2-digit',day:'2-digit'}).format(new Date());
export function dateLima(v:unknown){if(!v)return '—';if(typeof v==='string'&&/^\d{4}-\d{2}-\d{2}$/.test(v))return v.split('-').reverse().join('/');try{return receiptDate(String(v));}catch{return String(v);}}
export function money(v:unknown){return receiptMoney(Number(v??0),'PEN');}
export const method=(v:PaymentMethod)=>PAYMENT_NAMES[v]||v;
export const state=(v:string)=>({PENDING:'Pendiente',APPROVED:'Aprobada',REJECTED:'Rechazada',CONVERTED:'Convertida',EXPIRED:'Vencida',RECEIVED:'Recepcionada',CANCELLED:'Cancelada',BASELINE:'Saldo inicial migrado',INITIAL:'Alta inicial',SALE:'Venta',ADJUSTMENT:'Ajuste',PURCHASE:'Compra',RETURN:'Devolución',IN:'Ingreso',OUT:'Egreso',RETAIL:'Minorista',WHOLESALE:'Mayorista',FREQUENT:'Frecuente',WAREHOUSE:'Almacenero',SELLER:'Vendedor',ADMIN:'Administrador'} as Record<string,string>)[v]||v;
export function operationKey():string {if(globalThis.crypto?.randomUUID)return globalThis.crypto.randomUUID();return Array.from(globalThis.crypto.getRandomValues(new Uint8Array(16)),b=>b.toString(16).padStart(2,'0')).join('');}
export function message(e:unknown):string{const err=e as {error?:{message?:string;fields?:Record<string,string>};message?:string};return err?.error?.message||err?.message||'No se pudo completar la operación.';}

import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { ConfigService } from './config.service';
import { Dashboard, PaymentMethod, Product, Sale, UserView, CustomerDocumentType, SalePayment } from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private config = inject(ConfigService);
  private get base(): string { return this.config.apiUrl; }
  login(email: string, password: string) { return this.http.post<{token: string; user: UserView}>(this.base + '/auth/login', { email, password }); }
  me() { return this.http.get<UserView>(this.base + '/auth/me'); }
  dashboard() { return this.http.get<Dashboard>(this.base + '/dashboard'); }
  products(q = '', all = false) {
    let params = new HttpParams().set('all', all);
    if (q.trim()) params = params.set('q', q.trim());
    return this.http.get<Product[]>(this.base + '/products', { params });
  }
  createProduct(body: Partial<Product>) { return this.http.post<Product>(this.base + '/products', body); }
  suggestSku() { return this.http.get<{sku:string}>(this.base + '/products/next-sku'); }
  updateProduct(id: number, body: Partial<Product>) { return this.http.put<Product>(this.base + '/products/' + id, body); }
  deactivateProduct(id: number) { return this.http.delete<void>(this.base + '/products/' + id); }
  sales(page=0) { return this.http.get<Sale[]>(this.base + '/sales',{params:new HttpParams().set('page',page)}); }
  sale(id:number){return this.http.get<Sale>(this.base+'/sales/'+id);}
  activateProduct(id:number){return this.http.patch<Product>(this.base+'/products/'+id+'/activate',{});}
  createSale(body: {customerName: string | null; customerDocumentType: CustomerDocumentType | null; customerDocumentNumber: string | null; payments: SalePayment[]; paymentMethod: PaymentMethod; paymentConfirmed: boolean; items: {productId: number; quantity: number;discountPercent?:number}[];requestKey?:string;discountPercent?:number;cashReceived?:number|null;quoteId?:number|null}) { return this.http.post<Sale>(this.base + '/sales', body); }
  users() { return this.http.get<UserView[]>(this.base + '/users'); }
  createSeller(body: {name: string; email: string; password: string;role?:string}) { return this.http.post<UserView>(this.base + '/users', body); }
  updateSeller(id: number, body: {name: string; email: string; password: string | null;role?:string}) { return this.http.put<UserView>(this.base + '/users/' + id, body); }
  setSellerEnabled(id: number, enabled: boolean) { return this.http.patch<UserView>(this.base + '/users/' + id + '/enabled', {enabled}); }
}

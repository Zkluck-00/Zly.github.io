import { Component, DestroyRef, inject, OnInit } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { ConfigService } from '../core/config.service';
import { MoneyPipe } from '../core/money.pipe';
import { BusinessApi } from '../business/business-api';
import { Sale } from '../core/models';
import { PAYMENT_NAMES, RECEIPT_NOTICE, ReceiptFormat, receiptDate, receiptFolio, receiptPayments } from './receipt-format';
import { ReceiptDocument, downloadReceipt, printReceipt, renderReceipt } from './receipt-document';

@Component({
  selector: 'zly-receipt', standalone: true, imports: [RouterLink, MoneyPipe],
  template: `
  <div class="page-heading receipt-heading">
    <div><span class="eyebrow">VENTAS / DOCUMENTOS</span><h1>Comprobante de venta</h1><p class="muted">Vista previa, impresión y descarga del comprobante interno.</p></div>
    <a class="button button-quiet" routerLink="/app/sales">← Historial de ventas</a>
  </div>
  @if (loading) { <section class="panel receipt-message" role="status">Cargando venta…</section> }
  @if (loadError) { <section class="panel receipt-message"><div class="error-banner" role="alert">{{ loadError }}</div><button type="button" class="button button-quiet" (click)="load()">Reintentar</button></section> }
  @if (sale; as current) {
    <div class="receipt-layout">
      <aside class="panel receipt-controls">
        <span class="eyebrow">{{ folio(current.id) }}</span>
        <h2>{{ (current.refundedTotal||0)>=current.total?'Venta devuelta':(current.refundedTotal||0)>0?'Devolución parcial':current.paymentConfirmed ? 'Venta registrada' : 'Pago pendiente' }}</h2>
        <p class="muted">{{ date(current.soldAt) }} · Hora de Perú</p>
        <div class="receipt-total"><span>{{ current.refundedTotal ? 'Total original' : current.paymentConfirmed ? 'Total pagado' : 'Total de venta' }}</span><strong>{{ current.total | money }}</strong></div>
        @if(current.refundedTotal){<div class="receipt-refunded"><strong>Reembolsado: {{current.refundedTotal|money}}</strong><p>Neto de la venta: {{(current.total-current.refundedTotal)|money}}</p></div>}
        <h3>Formato del documento</h3>
        <div class="receipt-format-options" role="group" aria-label="Formato del comprobante">
          <button class="receipt-format" type="button" [class.selected]="format==='a4'" [attr.aria-pressed]="format==='a4'" (click)="selectFormat('a4')"><span class="receipt-paper-icon" aria-hidden="true">A4</span><span><strong>Hoja A4</strong><small>210 × 297 mm</small></span></button>
          <button class="receipt-format" type="button" [class.selected]="format==='thermal'" [attr.aria-pressed]="format==='thermal'" (click)="selectFormat('thermal')"><span class="receipt-paper-icon thermal-icon" aria-hidden="true">80</span><span><strong>Ticket térmico</strong><small>80 mm de ancho</small></span></button>
        </div>
        <p class="muted receipt-format-note">{{ format==='a4' ? 'Ideal para impresoras de oficina y envío digital.' : 'Diseño monocromático para impresoras de rollo de 80 mm.' }}</p>
        @if (actionError) { <div class="error-banner" role="alert">{{ actionError }}</div> }
        <div class="receipt-actions">
          <button class="button button-primary" type="button" [disabled]="!document || rendering || printing" (click)="download()">Descargar PDF</button>
          <button class="button button-quiet" type="button" [disabled]="!document || rendering || printing" (click)="print()">{{ printing ? 'Preparando impresión…' : 'Imprimir comprobante' }}</button>
          @if (!document && !rendering) { <button class="button button-quiet" type="button" (click)="prepare()">Regenerar documento</button> }
          <a class="button button-quiet" routerLink="/app/sales/new">＋ Nueva venta</a>
        </div>
        <div class="receipt-note">{{ notice }}</div>
      </aside>
      <section class="receipt-preview" aria-label="Vista previa del comprobante" [attr.aria-busy]="rendering">
        <div class="receipt-preview-top"><div><strong>Vista previa</strong><small>{{ format==='a4' ? 'A4 · Color' : 'Ticket 80 mm · Blanco y negro' }}</small></div>@if (document; as ready) { <span>{{ ready.pages.length }} {{ ready.pages.length===1 ? 'página' : 'páginas' }}</span> }</div>
        @if (rendering) { <div class="receipt-preview-loading" role="status">Preparando el documento…</div> }
        @if (document; as ready) {
          <div class="receipt-sheets" [class.thermal-sheets]="format==='thermal'">
            @for (page of ready.pages; track $index) {
              <figure class="receipt-sheet" [style.max-width.px]="page.width * 1.333333">
                <img [src]="page.image" [attr.width]="page.pixelWidth" [attr.height]="page.pixelHeight" [alt]="'Comprobante '+folio(current.id)+', página '+($index+1)+' de '+ready.pages.length">
                @if (ready.pages.length>1) { <figcaption>Página {{ $index+1 }} de {{ ready.pages.length }}</figcaption> }
              </figure>
            }
          </div>
        }
        <details class="receipt-text-details"><summary>Consultar datos del comprobante en texto</summary>
          <p><strong>Cliente:</strong> {{ current.customerName || 'Público general' }}<br><strong>Documento:</strong> {{ current.customerDocumentType && current.customerDocumentNumber ? current.customerDocumentType + ' ' + current.customerDocumentNumber : 'No consignado' }}<br><strong>Vendedor:</strong> {{ current.sellerName }}</p>
          <div class="table-wrap"><table><thead><tr><th>Producto</th><th>Cant.</th><th>Precio</th><th>Descuento</th><th>Importe</th></tr></thead><tbody>@for (item of current.items; track item.productId) { <tr><td>{{ item.productName }}</td><td>{{ item.quantity }}</td><td>{{ item.unitPrice | money }}</td><td>{{ (item.discount||0) | money }}</td><td>{{ item.subtotal | money }}</td></tr> }</tbody></table></div>
          <p><strong>Medios de pago:</strong></p><ul>@for (payment of payments(current); track payment.paymentMethod) { <li>{{ paymentNames[payment.paymentMethod] }}: {{ payment.amount | money }}</li> }</ul><p><strong>Total original:</strong> {{ current.total | money }}</p>@if(current.cashReceived!=null&&current.cashReceived>0){<p>Efectivo recibido: {{current.cashReceived|money}} · Vuelto: {{(current.cashChange||0)|money}}</p>}@if(current.refundedTotal){<p>Reembolsado: {{current.refundedTotal|money}} · Neto: {{(current.total-current.refundedTotal)|money}}</p>}
        </details>
      </section>
    </div>
  }`,
  styleUrl: './receipt.component.scss'
})
export class ReceiptComponent implements OnInit {
  private api = inject(ApiService);
  private biz = inject(BusinessApi);
  private config = inject(ConfigService);
  private route = inject(ActivatedRoute);
  private destroyRef = inject(DestroyRef);
  private generation = 0;
  private destroyed = false;
  sale: Sale | null = null;
  document: ReceiptDocument | null = null;
  format: ReceiptFormat = 'a4';
  loading = true;
  rendering = false;
  printing = false;
  loadError = '';
  actionError = '';
  readonly folio = receiptFolio;
  readonly date = receiptDate;
  readonly payments = receiptPayments;
  readonly paymentNames = PAYMENT_NAMES;
  readonly notice = RECEIPT_NOTICE;
  ngOnInit(): void {
    this.destroyRef.onDestroy(() => { this.destroyed = true; this.generation++; });
    this.route.paramMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.load());
  }
  load(): void {
    const raw = this.route.snapshot.paramMap.get('id') || '';
    const id = Number(raw);
    const ticket = ++this.generation;
    this.sale = null; this.document = null; this.loadError = ''; this.actionError = ''; this.rendering = false; this.loading = true;
    if (!/^\d+$/.test(raw) || !Number.isSafeInteger(id) || id < 1) { this.loading = false; this.loadError = 'El folio de la venta no es válido.'; return; }
    this.api.sale(id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: found => {
        if (this.destroyed || ticket !== this.generation) return;
        this.loading = false; this.sale = found; void this.prepare();
      },
      error: () => { if (!this.destroyed && ticket === this.generation) { this.loading = false; this.loadError = 'No se encontró la venta o no tienes permiso para consultar este comprobante.'; } }
    });
  }
  selectFormat(format: ReceiptFormat): void {
    if (this.format === format && this.document) return;
    this.format = format; void this.prepare();
  }
  async prepare(): Promise<void> {
    if (!this.sale) return;
    const ticket = ++this.generation;
    this.document = null; this.actionError = ''; this.rendering = true;
    try {
      const base=this.config.receiptBusiness;
      let business=base;
      try{const cfg=await this.biz.get('settings');business={name:cfg.business_name||base.name,legalName:cfg.legal_name??base.legalName,ruc:cfg.ruc??base.ruc,address:cfg.address??base.address,phone:cfg.phone??base.phone,email:cfg.email??base.email,logoPath:cfg.logo_path??base.logoPath};}catch{/* conserva configuración de despliegue si no se puede consultar */}
      const result = await renderReceipt(this.sale, business, this.config.currencyCode, this.format);
      if (!this.destroyed && ticket === this.generation) this.document = result;
    } catch {
      if (!this.destroyed && ticket === this.generation) this.actionError = 'No se pudo generar el comprobante. Intenta nuevamente.';
    } finally { if (!this.destroyed && ticket === this.generation) this.rendering = false; }
  }
  download(): void {
    if (!this.document || this.rendering || this.printing) return;
    this.actionError = '';
    try { downloadReceipt(this.document); }
    catch { this.actionError = 'No se pudo descargar el PDF. Puedes intentar imprimirlo.'; }
  }
  async print(): Promise<void> {
    if (!this.document || this.rendering || this.printing) return;
    this.printing = true; this.actionError = '';
    try { await printReceipt(this.document); }
    catch { this.actionError = 'No se pudo iniciar la impresión. Descarga el PDF e imprímelo desde tu lector de PDF.'; }
    finally { this.printing = false; }
  }
}

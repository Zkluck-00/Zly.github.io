import type { Sale } from '../core/models';
import { amountInWords, PAYMENT_NAMES, RECEIPT_NOTICE, ReceiptBusiness, ReceiptFormat, receiptDate, receiptFolio, receiptMoney, receiptPayments } from './receipt-format';

// Coordinates are PDF points (72 points per inch). All outputs share the same layout.
const MM = 72 / 25.4;
const DPI_SCALE = 3; // 216 dpi; crisp text without extra dependencies.
export interface ReceiptPage { width: number; height: number; pixelWidth: number; pixelHeight: number; image: string; }
export interface ReceiptDocument { format: ReceiptFormat; pages: ReceiptPage[]; title: string; }
interface DraftPage { canvas: HTMLCanvasElement; ctx: CanvasRenderingContext2D; }

function canvasPage(width: number, height: number): DraftPage {
  const canvas = document.createElement('canvas');
  canvas.width = Math.ceil(width * DPI_SCALE); canvas.height = Math.ceil(height * DPI_SCALE);
  const ctx = canvas.getContext('2d');
  if (!ctx) throw new Error('El navegador no permite generar el documento.');
  ctx.scale(canvas.width / width, canvas.height / height);
  ctx.fillStyle = '#ffffff'; ctx.fillRect(0, 0, width, height);
  ctx.textBaseline = 'top';
  return { canvas, ctx };
}
async function businessLogo(path: string): Promise<HTMLImageElement | null> {
  if (!path || !( /^\/[A-Za-z0-9/_\-.]+\.(png|jpe?g|webp)$/i.test(path) && !path.startsWith('//') || /^https:\/\/[^\s]+$/i.test(path))) return null;
  return new Promise(resolve => {
    const img = new Image();
    const timer = window.setTimeout(() => resolve(null), 4000);
    img.onload = () => { window.clearTimeout(timer); resolve(img); };
    img.onerror = () => { window.clearTimeout(timer); resolve(null); };
    if(path.startsWith('https://')) img.crossOrigin='anonymous';
    img.src = path;
  });
}

export async function renderReceipt(sale: Sale, business: ReceiptBusiness, currency: string, format: ReceiptFormat): Promise<ReceiptDocument> {
  const thermal = format === 'thermal';
  const width = (thermal ? 80 : 210) * MM;
  const height = (thermal ? 250 : 297) * MM;
  const margin = (thermal ? 4.5 : 14) * MM;
  const right = width - margin;
  const contentWidth = right - margin;
  const ink = thermal ? '#000000' : '#18283d';
  const muted = thermal ? '#222222' : '#4e6176';
  const accent = thermal ? '#000000' : '#17647a';
  const border = thermal ? '#333333' : '#cbd8e3';
  const font = thermal ? 8.8 : 10.5;
  const lineH = thermal ? 12 : 14.5;
  const footerReserve = thermal ? 70 : 58;
  const bottom = height - margin - footerReserve;
  const folio = receiptFolio(sale.id);
  const refunded=Number(sale.refundedTotal||0);
  const paymentStatus=refunded>=sale.total&&refunded>0?'Venta devuelta totalmente':refunded>0?'Venta con devolución parcial':sale.paymentConfirmed?'Pago registrado':'Pago pendiente';
  const money = (n: number) => receiptMoney(n, currency);
  const logo = thermal ? null : await businessLogo(business.logoPath);
  const drafts: DraftPage[] = [];
  let page: DraftPage;
  let y = margin;

  function setFont(size: number, bold = false) { page.ctx.font = `${bold ? '700' : '400'} ${size}px Arial, sans-serif`; }
  function text(value: string, x: number, top: number, size = font, bold = false, color = ink, align: CanvasTextAlign = 'left', maxWidth?: number) {
    setFont(size, bold); page.ctx.fillStyle = color; page.ctx.textAlign = align;
    if (maxWidth === undefined) page.ctx.fillText(value, x, top);
    else page.ctx.fillText(value, x, top, maxWidth);
  }
  function rect(x: number, top: number, w: number, h: number, color: string) { page.ctx.fillStyle = color; page.ctx.fillRect(x, top, w, h); }
  function rule(top: number, color = border) { rect(margin, top, contentWidth, thermal ? 0.55 : 0.7, color); }
  function wrap(value: string, maxWidth: number, size = font, bold = false): string[] {
    setFont(size, bold);
    const measure = (v: string) => page.ctx.measureText(v).width;
    const lines: string[] = []; let line = '';
    for (const word of value.trim().split(/\s+/)) {
      if (!word) continue;
      if (line && measure(`${line} ${word}`) <= maxWidth) { line += ` ${word}`; continue; }
      if (line) { lines.push(line); line = ''; }
      for (const char of word) {
        if (line && measure(line + char) > maxWidth) { lines.push(line); line = ''; }
        line += char;
      }
    }
    if (line) lines.push(line);
    return lines.length ? lines : ['—'];
  }
  function paragraph(value: string, x: number, top: number, maxWidth: number, size = font, bold = false, color = ink, spacing = lineH, center = false): number {
    const lines = wrap(value, maxWidth, size, bold);
    lines.forEach((line, i) => text(line, center ? x + maxWidth / 2 : x, top + i * spacing, size, bold, color, center ? 'center' : 'left'));
    return lines.length * spacing;
  }
  function section(label: string) { text(label, margin, y, thermal ? 9 : 11, true, accent); y += thermal ? 15 : 19; }
  function start(first: boolean) {
    page = canvasPage(width, height); drafts.push(page); y = margin;
    if (thermal) {
      y += paragraph(business.name, margin, y, contentWidth, 13, true, ink, 16, true);
      if (first) {
        const details = [business.legalName && business.legalName !== business.name ? business.legalName : '', business.ruc ? `RUC: ${business.ruc}` : '', business.address, business.phone ? `Tel.: ${business.phone}` : '', business.email].filter(Boolean);
        for (const detail of details) y += paragraph(detail, margin, y, contentWidth, 8.2, false, muted, 11, true);
      }
      y += 6; rule(y); y += 8;
      text('COMPROBANTE INTERNO', width / 2, y, 9, true, ink, 'center'); y += 13;
      text(folio, width / 2, y, 15, true, ink, 'center', contentWidth); y += 21;
      if (!first) { text('Continuación del detalle', width / 2, y, font, false, muted, 'center'); y += 15; }
    } else {
      rect(margin, y, contentWidth, 3, accent); y += 14;
      const mark = 39; const brandX = margin + mark + 10; const brandW = contentWidth - mark - 10;
      if (first) {
        if (logo) {
          const scale = Math.min(mark / logo.naturalWidth, mark / logo.naturalHeight);
          page.ctx.drawImage(logo, margin + (mark - logo.naturalWidth * scale) / 2, y + (mark - logo.naturalHeight * scale) / 2, logo.naturalWidth * scale, logo.naturalHeight * scale);
        } else {
          rect(margin, y, mark, mark, '#f3a63b'); text('Z', margin + mark / 2, y + 5, 29, true, '#14263e', 'center');
        }
        let brandY = y;
        brandY += paragraph(business.name, brandX, brandY, brandW, 20, true, ink, 24);
        const details = [business.legalName && business.legalName !== business.name ? business.legalName : '', business.ruc ? `RUC: ${business.ruc}` : '', business.address, [business.phone ? `Tel.: ${business.phone}` : '', business.email].filter(Boolean).join('  ·  ')].filter(Boolean);
        for (const detail of details) brandY += paragraph(detail, brandX, brandY, brandW, 9.2, false, muted, 13);
        y = Math.max(y + mark, brandY) + 17;
        rect(margin, y, contentWidth, 49, '#eaf2f5');
        text('COMPROBANTE INTERNO DE VENTA', margin + 12, y + 9, 10, true, accent);
        text(paymentStatus, margin + 12, y + 27, 10, false, muted);
        text(folio, right - 12, y + 15, 21, true, ink, 'right', 195); y += 64;
      } else {
        y += paragraph(business.name, margin, y, contentWidth, 14, true, ink, 18);
        text('COMPROBANTE INTERNO · CONTINUACIÓN', margin, y, 9.5, true, accent);
        text(folio, right, y - 2, 14, true, ink, 'right', 170); y += 24;
      }
    }
    if (first) {
      const client = sale.customerName?.trim() || 'Público general';
      const document = sale.customerDocumentType && sale.customerDocumentNumber ? `${sale.customerDocumentType} ${sale.customerDocumentNumber}` : 'No consignado';
      const fields = [['Cliente', client], ['Documento', document], ['Fecha de emisión (Perú)', receiptDate(sale.soldAt)], ['Atendido por', sale.sellerName || 'No consignado']];
      if (thermal) {
        for (const [label, value] of fields) y += paragraph(`${label}: ${value}`, margin, y, contentWidth, font, false, ink, lineH);
        y += 5; rule(y); y += 11;
        text(paymentStatus, margin, y, font, true); y += 17;
      } else {
        const gap = 20; const col = (contentWidth - gap) / 2;
        for (let index = 0; index < fields.length; index += 2) {
          let depth = 0;
          for (let j = 0; j < 2; j++) {
            const [label, value] = fields[index + j]; const x = margin + j * (col + gap);
            text(label.toUpperCase(), x, y, 8.1, true, muted);
            depth = Math.max(depth, paragraph(value, x, y + 12, col, font, true));
          }
          y += 12 + depth + 9;
        }
      }
    }
  }
  function tableHead() {
    section('DETALLE DE PRODUCTOS');
    if (thermal) {
      text('Producto / cantidad × P. unit.', margin, y, 8, true); text('Importe', right, y, 8, true, ink, 'right');
      y += 14; rule(y); y += 6;
    } else {
      rect(margin, y, contentWidth, 24, '#edf2f6');
      text('DESCRIPCIÓN', margin + 8, y + 8, 8.3, true, muted);
      text('CANT.', margin + contentWidth * .58, y + 8, 8.3, true, muted, 'right');
      text('P. UNITARIO', margin + contentWidth * .79, y + 8, 8.3, true, muted, 'right');
      text('IMPORTE', right - 8, y + 8, 8.3, true, muted, 'right');
      y += 29;
    }
  }
  start(true); tableHead();
  for (const item of sale.items) {
    const descriptionWidth = thermal ? contentWidth : contentWidth * .45;
    const note=[item.unit ? item.unit : '',item.discount ? 'Descuento '+money(item.discount) : ''].filter(Boolean).join(' · ');
    const lines = wrap(item.productName+(note?' — '+note:''), descriptionWidth, font, thermal);
    const rowHeight = lines.length * lineH + (thermal ? 21 : 13);
    if (y + rowHeight > bottom) { start(false); tableHead(); }
    if (thermal) {
      for (let i = 0; i < lines.length; i++) text(lines[i], margin, y + i * lineH, font, true);
      y += lines.length * lineH;
      text(`${item.quantity} × ${money(item.unitPrice)}`, margin, y, 8.2, false, muted, 'left', contentWidth * .49);
      text(money(item.subtotal), right, y, 8.8, true, ink, 'right', contentWidth * .49);
      y += 15; rule(y); y += 6;
    } else {
      for (let i = 0; i < lines.length; i++) text(lines[i], margin + 8, y + i * lineH + 3, font);
      text(String(item.quantity), margin + contentWidth * .58, y + 3, font, false, ink, 'right', contentWidth * .10);
      text(money(item.unitPrice), margin + contentWidth * .79, y + 3, font, false, ink, 'right', contentWidth * .19);
      text(money(item.subtotal), right - 8, y + 3, font, true, ink, 'right', contentWidth * .18);
      y += rowHeight - 6; rule(y); y += 6;
    }
  }
  const payments = receiptPayments(sale);
  const words = `SON: ${amountInWords(sale.total, currency)}.`;
  const wordsHeight = wrap(words, contentWidth - (thermal ? 0 : 24), thermal ? 8 : 9, true).length * (thermal ? 11 : 13);
  const discountTotal = Math.round(sale.items.reduce((n,i)=>n+Number(i.discount||0),0)*100)/100;
  const extras: [string,number][]=[];
  if(discountTotal>0){extras.push(['Subtotal antes de descuentos',sale.total+discountTotal],['Descuentos',discountTotal]);}
  if(Number(sale.cashReceived||0)>0){extras.push(['Efectivo recibido',Number(sale.cashReceived)],['Vuelto',Number(sale.cashChange||0)]);}
  if(refunded>0){extras.push(['Reembolsado',refunded],['Importe neto',Math.round((sale.total-refunded)*100)/100]);}
  const summaryHeight = (thermal ? 100 : 125) + (payments.length+extras.length) * (thermal ? 15 : 18) + wordsHeight;
  if (y + summaryHeight > bottom) start(false);
  y += thermal ? 8 : 16;
  section('RESUMEN Y MEDIOS DE PAGO');
  const count = sale.items.length;
  text('Líneas de productos', margin, y, font, false, muted); text(String(count), right, y, font, true, ink, 'right'); y += thermal ? 16 : 19;
  for (const payment of payments) {
    text(PAYMENT_NAMES[payment.paymentMethod] || 'Otro', margin, y, font, false, ink);
    text(money(payment.amount), right, y, font, true, ink, 'right', contentWidth * .52); y += thermal ? 15 : 18;
  }
  for(const [label,value] of extras){text(label,margin,y,font,false,muted,'left',contentWidth*.63);text(money(value),right,y,font,true,ink,'right',contentWidth*.36);y+=thermal?15:18;}
  y += 4;
  if (!thermal) rect(margin, y, contentWidth, 39 + wordsHeight, '#eaf2f5');
  else { rule(y); }
  const totalLabel = refunded>0?'TOTAL ORIGINAL':sale.paymentConfirmed ? 'TOTAL PAGADO' : 'TOTAL DE VENTA';
  const inner = thermal ? 0 : 12;
  text(totalLabel, margin + inner, y + 9, thermal ? 9 : 12, true, accent);
  text(money(sale.total), right - inner, y + 6, thermal ? 12 : 20, true, ink, 'right', contentWidth * .53);
  y += thermal ? 27 : 34;
  y += paragraph(words, margin + inner, y, contentWidth - inner * 2, thermal ? 8 : 9, true, muted, thermal ? 11 : 13);
  y += 11;

  // A4 has a fixed footer. Short tickets use exactly the paper length needed;
  // multi-page tickets use a uniform 250 mm page length to suit print drivers.
  const finalHeight = thermal && drafts.length === 1 ? Math.min(height, Math.max(100 * MM, y + footerReserve + margin)) : height;
  const pages = drafts.map((draft, i): ReceiptPage => {
    page = draft;
    const h = drafts.length === 1 ? finalHeight : height;
    const footerY = h - margin - footerReserve + 9;
    rule(footerY);
    if (i === drafts.length - 1) text('Gracias por su compra', width / 2, footerY + 7, thermal ? 9 : 10, true, ink, 'center');
    else text('Continúa en la siguiente página', width / 2, footerY + 7, thermal ? 8 : 9, false, muted, 'center');
    const noticeH = paragraph(RECEIPT_NOTICE, margin, footerY + 21, contentWidth, thermal ? 7.3 : 8.5, false, muted, thermal ? 9 : 11, true);
    text(`${folio}  ·  ${i + 1} / ${drafts.length}`, width / 2, footerY + 24 + noticeH, thermal ? 7.5 : 8, false, muted, 'center');
    let canvas = draft.canvas;
    if (h < height) {
      canvas = document.createElement('canvas'); canvas.width = draft.canvas.width; canvas.height = Math.ceil(draft.canvas.height * h / height);
      const ctx = canvas.getContext('2d'); if (!ctx) throw new Error('No se pudo preparar el ticket.');
      ctx.drawImage(draft.canvas, 0, 0);
    }
    return { width, height: h, pixelWidth: canvas.width, pixelHeight: canvas.height, image: canvas.toDataURL('image/jpeg', thermal ? .96 : .94) };
  });
  return {format, pages, title: `Comprobante-${folio}-${format === 'a4' ? 'A4' : '80mm'}`};
}

// PDF 1.4 container with a JPEG XObject per page. No server, external fonts or packages.
export function receiptPdf(receipt: ReceiptDocument): Blob {
  const encoder = new TextEncoder();
  const chunks: BlobPart[] = [];
  const offsets: number[] = [0]; let bytes = 0;
  function append(data: string | Uint8Array) {
    const part = typeof data === 'string' ? encoder.encode(data) : new Uint8Array(data);
    chunks.push(part); bytes += part.byteLength;
  }
  function object(id: number, data: string) { offsets[id] = bytes; append(`${id} 0 obj\n${data}\nendobj\n`); }
  append('%PDF-1.4\n');
  object(1, '<< /Type /Catalog /Pages 2 0 R >>');
  object(2, `<< /Type /Pages /Count ${receipt.pages.length} /Kids [${receipt.pages.map((_, i) => `${3 + i * 3} 0 R`).join(' ')}] >>`);
  for (const [index, page] of receipt.pages.entries()) {
    const id = 3 + index * 3; const w = page.width.toFixed(4); const h = page.height.toFixed(4);
    object(id, `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${w} ${h}] /Resources << /XObject << /Im0 ${id + 1} 0 R >> >> /Contents ${id + 2} 0 R >>`);
    const raw = atob(page.image.split(',')[1]); const jpeg = Uint8Array.from(raw, char => char.charCodeAt(0));
    offsets[id + 1] = bytes;
    append(`${id + 1} 0 obj\n<< /Type /XObject /Subtype /Image /Width ${page.pixelWidth} /Height ${page.pixelHeight} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.byteLength} >>\nstream\n`);
    append(jpeg); append('\nendstream\nendobj\n');
    const content = `q\n${w} 0 0 ${h} 0 0 cm\n/Im0 Do\nQ\n`;
    object(id + 2, `<< /Length ${encoder.encode(content).byteLength} >>\nstream\n${content}endstream`);
  }
  const xref = bytes;
  append(`xref\n0 ${offsets.length}\n0000000000 65535 f \n`);
  for (let id = 1; id < offsets.length; id++) append(`${String(offsets[id]).padStart(10, '0')} 00000 n \n`);
  append(`trailer\n<< /Size ${offsets.length} /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF\n`);
  return new Blob(chunks, {type: 'application/pdf'});
}
export function downloadReceipt(receipt: ReceiptDocument): void {
  const url = URL.createObjectURL(receiptPdf(receipt));
  const link = document.createElement('a'); link.href = url; link.download = `${receipt.title}.pdf`;
  document.body.appendChild(link); link.click(); link.remove(); window.setTimeout(() => URL.revokeObjectURL(url), 60000);
}

// Print a clean, isolated document. No popup, no concatenation of user-provided HTML.
export async function printReceipt(receipt: ReceiptDocument): Promise<void> {
  document.getElementById('zly-receipt-print')?.remove();
  const frame = document.createElement('iframe'); frame.id = 'zly-receipt-print'; frame.title = 'Impresión de comprobante';
  frame.style.cssText = `position:fixed;left:-10000px;top:0;width:${receipt.pages[0].width / MM}mm;height:${receipt.pages[0].height / MM}mm;border:0;`;
  document.body.appendChild(frame);
  try {
    const doc = frame.contentDocument; const win = frame.contentWindow;
    if (!doc || !win) throw new Error('No se pudo abrir la impresión.');
    doc.title = receipt.title;
    const {width, height} = receipt.pages[0];
    const style = doc.createElement('style');
    style.textContent = `@page { size: ${width / MM}mm ${height / MM}mm; margin: 0; } html,body{margin:0;padding:0;} img{display:block;break-after:page;page-break-after:always;} img:last-child{break-after:auto;page-break-after:auto;}`;
    doc.head.appendChild(style);
    const images = receipt.pages.map(page => {
      const img = doc.createElement('img'); img.alt = 'Comprobante de venta';
      img.style.width = `${page.width / MM}mm`; img.style.height = `${page.height / MM - 0.1}mm`; img.style.objectFit = 'contain';
      img.src = page.image; doc.body.appendChild(img); return img;
    });
    await Promise.all(images.map(img => img.decode()));
    win.addEventListener('afterprint', () => frame.remove(), {once: true});
    win.focus(); win.print();
  } catch (error) { frame.remove(); throw error; }
}

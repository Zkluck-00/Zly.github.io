import type { PaymentMethod, Sale, SalePayment } from '../core/models';

export type ReceiptFormat = 'a4' | 'thermal';
export interface ReceiptBusiness {
  name: string;
  legalName: string;
  ruc: string;
  address: string;
  phone: string;
  email: string;
  logoPath: string;
}
export const DEFAULT_BUSINESS: ReceiptBusiness = {
  name: 'Zly Ferretería', legalName: '', ruc: '', address: '', phone: '', email: '', logoPath: ''
};
export const PAYMENT_NAMES: Record<PaymentMethod, string> = {
  CASH: 'Efectivo', CARD: 'Tarjeta', YAPE: 'Yape', PLIN: 'Plin', BANK_TRANSFER: 'Transferencia', OTHER: 'Otro'
};
export const RECEIPT_NOTICE = 'Comprobante interno sin validez tributaria. No es una boleta ni factura electrónica emitida ante SUNAT.';
export function receiptFolio(id: number): string { return `ZL-${String(id).padStart(6, '0')}`; }
export function receiptDate(date: string): string {
  return new Intl.DateTimeFormat('es-PE', {
    timeZone: 'America/Lima', day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit', hourCycle: 'h23'
  }).format(new Date(date));
}
export function receiptMoney(amount: number, currency = 'PEN'): string {
  return new Intl.NumberFormat('es-PE', {style: 'currency', currency, minimumFractionDigits: 2, maximumFractionDigits: 2}).format(amount);
}
export function receiptPayments(sale: Sale): SalePayment[] {
  return sale.payments?.length ? sale.payments : [{paymentMethod: sale.paymentMethod, amount: sale.total}];
}
const SMALL = ['cero','uno','dos','tres','cuatro','cinco','seis','siete','ocho','nueve','diez','once','doce','trece','catorce','quince','dieciséis','diecisiete','dieciocho','diecinueve','veinte','veintiuno','veintidós','veintitrés','veinticuatro','veinticinco','veintiséis','veintisiete','veintiocho','veintinueve'];
const TENS = ['', '', '', 'treinta', 'cuarenta', 'cincuenta', 'sesenta', 'setenta', 'ochenta', 'noventa'];
const HUNDREDS = ['', 'ciento', 'doscientos', 'trescientos', 'cuatrocientos', 'quinientos', 'seiscientos', 'setecientos', 'ochocientos', 'novecientos'];
function apocopate(text: string): string { return text.replace(/veintiuno$/, 'veintiún').replace(/uno$/, 'un'); }
function integerWords(n: number): string {
  if (n < 30) return SMALL[n];
  if (n < 100) return TENS[Math.floor(n / 10)] + (n % 10 ? ' y ' + SMALL[n % 10] : '');
  if (n === 100) return 'cien';
  if (n < 1000) return HUNDREDS[Math.floor(n / 100)] + (n % 100 ? ' ' + integerWords(n % 100) : '');
  if (n < 1000000) {
    const thousands = Math.floor(n / 1000);
    return (thousands === 1 ? 'mil' : apocopate(integerWords(thousands)) + ' mil') + (n % 1000 ? ' ' + integerWords(n % 1000) : '');
  }
  const millions = Math.floor(n / 1000000);
  return (millions === 1 ? 'un millón' : apocopate(integerWords(millions)) + ' millones') + (n % 1000000 ? ' ' + integerWords(n % 1000000) : '');
}
export function amountInWords(value: number, currency = 'PEN'): string {
  const cents = Math.round(value * 100);
  if (!Number.isSafeInteger(cents) || cents < 0 || cents >= 1e12) throw new Error('Importe fuera del rango del comprobante.');
  const whole = Math.floor(cents / 100);
  const fraction = String(cents % 100).padStart(2, '0');
  const names: Record<string, [string, string]> = {PEN: ['sol', 'soles'], USD: ['dólar', 'dólares'], EUR: ['euro', 'euros']};
  const unit = names[currency]?.[whole === 1 ? 0 : 1] ?? currency;
  const phrase = whole === 1 ? `un ${unit} con ${fraction}/100` : `${integerWords(whole)} con ${fraction}/100 ${unit}`;
  return phrase.toLocaleUpperCase('es-PE');
}

import { mkdir, writeFile } from 'node:fs/promises';
import { resolve } from 'node:path';

const apiUrl = (process.env.NG_APP_API_URL || 'http://localhost:8080/api').replace(/\/$/, '');
const currencyCode = (process.env.NG_APP_CURRENCY || 'PEN').toUpperCase();
const env = (key, max) => (process.env[key] || '').trim().slice(0, max);
const ruc = (process.env.NG_APP_RECEIPT_RUC || '').trim();
if (ruc && !/^\d{11}$/.test(ruc)) throw new Error('NG_APP_RECEIPT_RUC debe tener 11 dígitos.');
const logoPath = env('NG_APP_RECEIPT_LOGO', 200);
if (logoPath && (!/^\/[A-Za-z0-9/_\-.]+\.(png|jpe?g|webp)$/i.test(logoPath) || logoPath.startsWith('//'))) throw new Error('NG_APP_RECEIPT_LOGO debe ser una ruta de imagen local, por ejemplo /receipt-logo.png.');
const receiptBusiness = {
  name: env('NG_APP_RECEIPT_NAME', 100) || 'Zly Ferretería',
  legalName: env('NG_APP_RECEIPT_LEGAL_NAME', 140), ruc,
  address: env('NG_APP_RECEIPT_ADDRESS', 180), phone: env('NG_APP_RECEIPT_PHONE', 40),
  email: env('NG_APP_RECEIPT_EMAIL', 100), logoPath
};
const publicDir = resolve('public');
await mkdir(publicDir, { recursive: true });
await writeFile(resolve(publicDir, 'zly-config.json'), JSON.stringify({ apiUrl, currencyCode, receiptBusiness }, null, 2) + '\n', 'utf8');
console.log('Configuración pública generada para Zly.');

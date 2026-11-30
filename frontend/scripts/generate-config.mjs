import { mkdir, writeFile } from 'node:fs/promises';
import { resolve } from 'node:path';

const apiUrl = (process.env.NG_APP_API_URL || 'http://localhost:8080/api').replace(/\/$/, '');
const currencyCode = (process.env.NG_APP_CURRENCY || 'PEN').toUpperCase();
const publicDir = resolve('public');
await mkdir(publicDir, { recursive: true });
await writeFile(resolve(publicDir, 'zly-config.json'), JSON.stringify({ apiUrl, currencyCode }, null, 2) + '\n', 'utf8');
console.log('Configuración pública generada para Zly.');

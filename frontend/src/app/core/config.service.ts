import { Injectable } from '@angular/core';
import { DEFAULT_BUSINESS, ReceiptBusiness } from '../receipt/receipt-format';

interface RuntimeConfig { apiUrl?: string; currencyCode?: string; receiptBusiness?: Partial<ReceiptBusiness>; }
@Injectable({ providedIn: 'root' })
export class ConfigService {
  apiUrl = 'http://localhost:8080/api';
  currencyCode = 'PEN';
  receiptBusiness: ReceiptBusiness = {...DEFAULT_BUSINESS};
  async load(): Promise<void> {
    try {
      const response = await fetch('/zly-config.json', { cache: 'no-store' });
      if (response.ok) {
        const config = await response.json() as RuntimeConfig;
        if (config.apiUrl) this.apiUrl = config.apiUrl.replace(/\/$/, '');
        const business = config.receiptBusiness;
        if (business && typeof business === 'object') {
          const clean = (value: unknown, max: number) => typeof value === 'string' ? value.trim().slice(0, max) : '';
          const ruc = typeof business.ruc === 'string' ? business.ruc.trim() : '';
          this.receiptBusiness = {
            name: clean(business.name, 100) || DEFAULT_BUSINESS.name, legalName: clean(business.legalName, 140),
            ruc: /^\d{11}$/.test(ruc) ? ruc : '', address: clean(business.address, 180),
            phone: clean(business.phone, 40), email: clean(business.email, 100), logoPath: clean(business.logoPath, 200)
          };
        }
        if (config.currencyCode && /^[A-Z]{3}$/.test(config.currencyCode.toUpperCase())) this.currencyCode = config.currencyCode.toUpperCase();
      }
    } catch { /* El entorno local conserva la URL de API predeterminada. */ }
  }
}

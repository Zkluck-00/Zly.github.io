import { Injectable } from '@angular/core';

interface RuntimeConfig { apiUrl?: string; currencyCode?: string; }
@Injectable({ providedIn: 'root' })
export class ConfigService {
  apiUrl = 'http://localhost:8080/api';
  currencyCode = 'PEN';
  async load(): Promise<void> {
    try {
      const response = await fetch('/zly-config.json', { cache: 'no-store' });
      if (response.ok) {
        const config = await response.json() as RuntimeConfig;
        if (config.apiUrl) this.apiUrl = config.apiUrl.replace(/\/$/, '');
        if (config.currencyCode && /^[A-Z]{3}$/.test(config.currencyCode.toUpperCase())) this.currencyCode = config.currencyCode.toUpperCase();
      }
    } catch { /* El entorno local conserva la URL de API predeterminada. */ }
  }
}

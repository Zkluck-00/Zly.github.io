import assert from 'node:assert/strict';
import { mkdtempSync, rmSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { createRequire } from 'node:module';
import { spawnSync } from 'node:child_process';

const folder = mkdtempSync(join(tmpdir(), 'zly-receipt-'));
try {
  const check = spawnSync(process.platform === 'win32' ? 'tsc.cmd' : 'tsc', [
    '--strict', '--target', 'ES2022', '--module', 'commonjs', '--lib', 'ES2022,DOM', '--outDir', folder,
    'src/app/receipt/receipt-format.ts', 'src/app/receipt/receipt-document.ts'
  ], {stdio:'inherit', shell:process.platform === 'win32'});
  if (check.error || check.status !== 0) throw check.error || new Error('No se pudo compilar el generador.');
  const require = createRequire(import.meta.url);
  const {amountInWords, receiptFolio, receiptDate, receiptPayments, receiptMoney} = require(join(folder, 'receipt', 'receipt-format.js'));
  const examples = [
    [0, 'CERO CON 00/100 SOLES'], [1, 'UN SOL CON 00/100'], [21.01, 'VEINTIUNO CON 01/100 SOLES'],
    [100, 'CIEN CON 00/100 SOLES'], [101.25, 'CIENTO UNO CON 25/100 SOLES'], [147.5, 'CIENTO CUARENTA Y SIETE CON 50/100 SOLES'],
    [1000, 'MIL CON 00/100 SOLES'], [21000, 'VEINTIÚN MIL CON 00/100 SOLES'], [1000000, 'UN MILLÓN CON 00/100 SOLES'],
    [9999999999.99, 'NUEVE MIL NOVECIENTOS NOVENTA Y NUEVE MILLONES NOVECIENTOS NOVENTA Y NUEVE MIL NOVECIENTOS NOVENTA Y NUEVE CON 99/100 SOLES']
  ];
  for (const [value, expected] of examples) assert.equal(amountInWords(value), expected);
  assert.equal(amountInWords(12.34, 'USD'), 'DOCE CON 34/100 DÓLARES');
  assert.equal(amountInWords(1.25, 'EUR'), 'UN EURO CON 25/100');
  assert.throws(() => amountInWords(-1));
  assert.throws(() => amountInWords(Infinity));
  assert.throws(() => amountInWords(10000000000));
  assert.equal(receiptFolio(12), 'ZL-000012');
  assert.equal(receiptFolio(1234567), 'ZL-1234567');
  assert.match(receiptDate('2026-12-07T03:30:00Z'), /06\/12\/2026.*22:30/);
  assert.deepEqual(receiptPayments({payments:[], paymentMethod:'CASH', total:10}), [{paymentMethod:'CASH', amount:10}]);
  const split = [{paymentMethod:'CASH',amount:5},{paymentMethod:'YAPE',amount:5}];
  assert.deepEqual(receiptPayments({payments:split, paymentMethod:'CASH', total:10}), split);
  assert.match(receiptMoney(147.5, 'PEN'), /147\.50/);
  console.log('OK: 21 comprobaciones de importes, moneda, folio, fecha y pagos; TypeScript estricto del generador.');
} finally { rmSync(folder, {recursive:true, force:true}); }

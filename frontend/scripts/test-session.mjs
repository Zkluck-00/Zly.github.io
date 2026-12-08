import assert from 'node:assert/strict';
import {mkdtempSync, rmSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {createRequire} from 'node:module';
import {spawnSync} from 'node:child_process';
const dir=mkdtempSync(join(tmpdir(),'zly-session-'));
try {
  const result=spawnSync(process.platform==='win32'?'tsc.cmd':'tsc',['--strict','--target','ES2022','--module','commonjs','--outDir',dir,'src/app/core/session-policy.ts'],{stdio:'inherit',shell:process.platform==='win32'});
  if(result.error||result.status!==0)throw result.error||Error('No se pudo compilar la politica de sesion.');
  const {shouldCheckSession:check,sessionStateForProbeError:state,shouldExpireSession:expire}=createRequire(import.meta.url)(join(dir,'session-policy.js'));
  assert.equal(check(401,'a','a'),true);
  assert.equal(check(401,'a','b'),false);
  assert.equal(check(401,'a',null),false);
  for(const status of [0,400,403,404,409,500,503])assert.equal(check(status,'a','a'),false);
  assert.equal(state(401),'invalid');
  for(const status of [0,403,404,500,503])assert.equal(state(status),'unknown');
  assert.equal(expire('invalid','a','a'),true);
  assert.equal(expire('invalid','a','b'),false);
  assert.equal(expire('invalid','a',null),false);
  assert.equal(expire('valid','a','a'),false);
  assert.equal(expire('unknown','a','a'),false);
  console.log('OK: 21 comprobaciones aisladas de la politica de sesion (TypeScript estricto).');
} finally {rmSync(dir,{recursive:true,force:true});}

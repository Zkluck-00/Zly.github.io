import assert from 'node:assert/strict';
import {mkdtempSync, rmSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {createRequire} from 'node:module';
import {spawnSync} from 'node:child_process';
const folder=mkdtempSync(join(tmpdir(),'zly-business-'));
try {
 const check=spawnSync(process.platform==='win32'?'tsc.cmd':'tsc',['--strict','--target','ES2022','--module','commonjs','--lib','ES2022,DOM','--outDir',folder,'src/app/business/business-export.ts'],{stdio:'inherit',shell:process.platform==='win32'});
 if(check.error||check.status!==0)throw check.error||Error('Error al compilar exportador');
 const {workbook}=createRequire(import.meta.url)(join(folder,'business','business-export.js'));
 const blob=workbook([{title:'Ventas',headers:['Cliente','Total'],rows:[['=SUM(1,2)',12.5],['A&B <C>',0]]},{title:'Inventario',headers:['Producto'],rows:[['Cemento']]}]);
 assert.equal(blob.type,'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet');
 const bytes=new Uint8Array(await blob.arrayBuffer()),view=new DataView(bytes.buffer),decoder=new TextDecoder(),files={};
 let offset=0;
 while(view.getUint32(offset,true)===0x04034b50){const size=view.getUint32(offset+18,true),n=view.getUint16(offset+26,true),x=view.getUint16(offset+28,true),name=decoder.decode(bytes.slice(offset+30,offset+30+n)),start=offset+30+n+x;files[name]=decoder.decode(bytes.slice(start,start+size));offset=start+size;}
 assert.match(files['xl/workbook.xml'],/2 Inventario/);
 assert.match(files['xl/worksheets/sheet1.xml'],/t="inlineStr"><is><t xml:space="preserve">=SUM\(1,2\)/);
 assert.match(files['xl/worksheets/sheet1.xml'],/<v>12\.5<\/v>/);
 assert.match(files['xl/worksheets/sheet1.xml'],/A&amp;B &lt;C&gt;/);
 assert.doesNotMatch(files['xl/worksheets/sheet1.xml'],/<f>/);
 assert.match(files['xl/worksheets/sheet2.xml'],/Cemento/);
 assert.equal(view.getUint32(offset,true),0x02014b50);
 console.log('OK: 8 comprobaciones XLSX; compilacion TypeScript estricta del exportador.');
} finally {rmSync(folder,{recursive:true,force:true});}

import fs from 'node:fs';
import path from 'node:path';
import {home,read,write,hash,json} from './index.mjs';
export const base='build/item-catalog';
export const current=base+'/current';
const web=name=>read(path.join(home,'web',name));
export function html(r,session){
 const assets={};
 for(const [key,file] of Object.entries(r.resources)){
   const bytes=fs.readFileSync(file);
   if(!key.startsWith(hash(bytes).slice(0,24)))throw Error('贴图已变更，请重新导出');
   assets[key]='data:image/png;base64,'+bytes.toString('base64');
 }
 const data=JSON.stringify({...r.catalog,assets}).replaceAll('<','\\u003c');
 return web('index.html').replace('/*css*/',()=>web('theme.css'))
   .replace('/*app*/',()=>web('app.js')).replace('/*edit*/',()=>session?
    'const session='+JSON.stringify(session)+';\n'+web('edit.js'):'').replace('__DATA__',()=>data);
}
export function publish(r){
 const {items,manifest,details,styles,stats,images}=r.catalog;
 const staging=base+'/next',old=base+'/previous';
 fs.rmSync(staging,{recursive:true,force:true});
 for(const [name,value] of Object.entries({items,details,bindings:r.bindings,diagnostics:r.issues,resources:{styles,stats,images},manifest}))
    write(staging+'/'+name+'.json',json(value));
 for(const [id,file] of Object.entries(r.resources))write(staging+'/assets/'+id,fs.readFileSync(file));
 write(staging+'/catalog.html',html(r));
 fs.rmSync(old,{recursive:true,force:true});
 if(fs.existsSync(current))fs.renameSync(current,old);
 try{fs.renameSync(staging,current)}catch(e){if(fs.existsSync(old))fs.renameSync(old,current);throw e}
 fs.rmSync(old,{recursive:true,force:true});
}
export function check(r){
 const {items,manifest,details,stats}=r.catalog;
 if(!items.length||items.length!==new Set(items.map(i=>i.id)).size||r.issues.some(e=>e.error==='注册冲突'))throw Error('注册 ID 冲突或缺失');
 for(const item of items){
   for(const m of [...item.recipe,...item.inject])if(!details[m.id]||!(m.count>0))throw Error('无效材料 '+item.id);
   for(const a of item.stats)if(!stats[a.key]||!Number.isFinite(a.raw))throw Error('无效属性 '+item.id);
   for(const list of Object.values(r.bindings[item.id]))for(const b of list){
     if(!b.old||r.snap.sources.get(b.file).slice(b.start,b.end)!==b.old)throw Error('绑定失效 '+item.id);
   }
 }
 return manifest;
}

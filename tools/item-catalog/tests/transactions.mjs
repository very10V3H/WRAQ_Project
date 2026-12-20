import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import assert from 'node:assert/strict';
import {spawn} from 'node:child_process';
import {once} from 'node:events';
import {createInterface} from 'node:readline';
import {build} from '../exporter/catalog.mjs';
import {preview,apply,undoPreview,recover} from '../exporter/edit.mjs';
import {read,home,write,json} from '../exporter/index.mjs';
const dir=fs.mkdtempSync(path.join(os.tmpdir(),'vmd-catalog-test-')),root=path.resolve(home,'../..');
const sword='src/main/java/fun/wraq/series/overworld/chapter2/sea/Sword/SeaSword.java';
try{
 for(const f of ['build.gradle',sword,'src/main/java/fun/wraq/common/registry/ModItems.java',
 'src/main/java/fun/wraq/blocks/blocks/forge/ForgeRecipe.java','src/main/java/fun/wraq/common/equip/WraqSword.java',
 'src/main/java/fun/wraq/common/equip/WraqMainHandEquip.java','src/main/resources/assets/vmd/lang/zh_cn.json'])
   write(path.join(dir,f),fs.readFileSync(path.join(root,f)));
 process.chdir(dir);
 const a=build(),id='vmd:seasword0';
 const changes=[['stats.attackDamage.raw',10,12],['stats.coolDownDecrease.raw',0.05,0.08],
 ['effects.0.ratio',0.5,0.6],['name','灵魂救赎者','测试样本'],['recipe.0.count',40,42]]
 .map(([key,old,value])=>({key,old,value}));
 const req={id,version:a.catalog.manifest.version,changes};
 assert.throws(()=>preview(a,{...req,changes:[{key:'../build.gradle'}]}));
 const plan=preview(a,req);
 assert.equal(plan.rows.length,3);
 assert(plan.result.effects[0].lines.flat().some(s=>s.text.includes('60%')));
 const b=apply(plan);
 assert(read(sword).includes('* 0.6;'));
 assert.equal(JSON.parse(read('build/item-catalog/current/items.json')).find(x=>x.id===id).name,'测试样本');
 const c=apply(undoPreview(b));
 assert.equal(c.catalog.manifest.version,a.catalog.manifest.version);
 for(const r of plan.rows)assert.equal(read(r.file),r.before);
 const original=read(sword);write(sword,original+'\n// concurrent');
 assert.throws(()=>apply(plan),/工作区/);
 assert(read(sword).endsWith('// concurrent'));
 write(sword,original);
 write('build/item-catalog/pending.json',json(plan));
 write(plan.rows[0].file,plan.rows[0].after);
 assert(recover());assert.equal(read(sword),original);
 assert.throws(()=>apply(planWithConflict()),/文件已在外部修改/);
 function planWithConflict(){return {...plan,rows:[{file:sword,before:'stale'}]}}
 console.log('PASS: isolated multi-file edits, paired ratio, undo, conflict, recovery and invalid key');
 fs.cpSync(home,'tools/item-catalog',{recursive:true});
 const child=spawn(process.execPath,['tools/item-catalog/catalog.mjs','edit','--no-open'],{stdio:['ignore','pipe','inherit']});
 const exited=once(child,'exit');
 const timer=setTimeout(()=>child.kill(),60000);
 try{
   let origin;
   for await(const line of createInterface({input:child.stdout})){
     if(line.includes('http://127.0.0.1:')){origin=new URL(line.split(' ').at(-1)).origin;break}
   }
   assert(origin);
   const page=await (await fetch(origin)).text();
   const headers={'X-Catalog':page.match(/const session="([a-f0-9]+)"/)[1],Origin:origin,'Content-Type':'application/json'};
   const post=(route,data,h=headers)=>fetch(origin+'/api/'+route,{method:'POST',headers:h,body:JSON.stringify(data)});
   assert.equal((await post('preview',req,{...headers,Origin:'https://example.org'})).status,403);
   const {version}=await (await fetch(origin+'/api/catalog?id='+id,{headers})).json();
   const {token}=await (await post('preview',{...req,version})).json();
   assert(token);
   const saved=await (await post('apply',{token})).json();
   assert(saved.version&&read(sword).includes('* 0.6;'));
   assert.equal((await post('apply',{token})).status,409);
   const undo=await (await post('undo',{version:saved.version})).json();
   assert.equal((await post('apply',{token:undo.token})).status,200);
   for(const row of plan.rows)assert.equal(read(row.file),row.before);
   console.log('PASS: HTTP preview, apply, undo, origin and replay checks');
 }finally{clearTimeout(timer);child.kill();await exited}
}finally{
 process.chdir(root);
 if(path.dirname(dir)===os.tmpdir()&&path.basename(dir).startsWith('vmd-catalog-test-'))fs.rmSync(dir,{recursive:true,force:true});
}

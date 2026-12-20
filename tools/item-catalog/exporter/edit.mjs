import fs from 'node:fs';
import path from 'node:path';
import {randomUUID} from 'node:crypto';
import {read,write,hash,json,snapshot} from './index.mjs';
import {build} from './catalog.mjs';
import {base,publish,check} from './output.mjs';
const pending=base+'/pending.json',history=base+'/history';
const fail=m=>{throw Error(m)};
const assert=(ok,msg)=>{if(!ok)fail(msg)};
function guard(f){
 assert(/^src\/main\/(?:java\/[\w/]+\.java|resources\/assets\/vmd\/lang\/zh_cn\.json)$/.test(f),'禁止写入 '+f);
 assert(fs.realpathSync(f)===path.resolve(f)&&fs.statSync(f).nlink===1,'拒绝链接文件 '+f);
}
function atomic(f,text){
 const tmp=f+'.'+randomUUID()+'.tmp';
 try{
   write(tmp,text);
   const fd=fs.openSync(tmp,'r+');try{fs.fsyncSync(fd)}finally{fs.closeSync(fd)}
   fs.renameSync(tmp,f);
 }finally{fs.rmSync(tmp,{force:true})}
}
function currentValue(item,key){
 const [k,id]=key.split('.');
 if(k==='stats')return item.stats.find(a=>a.key===id)?.raw;
 if(k==='effects')return item.effects[+id]?.params.ratio;
 if(k==='recipe')return item.recipe[+id].count;
 return item[k];
}
export function fields(r,item){
 return Object.entries(r.bindings[item.id]).map(([key,sites])=>({
   key,value:currentValue(item,key),kind:sites[0].kind,
   scale:key.startsWith('stats.')?r.catalog.stats[key.split('.')[1]].scale:sites[0].kind==='ratio'?100:1,
   sites:sites.map(b=>b.file+':'+b.line)
 }));
}
function encode(b,v){
 if(b.kind==='name'){
   assert(typeof v==='string'&&v.trim()===v&&v.length>0&&v.length<=80&&!/[\u0000-\u001f§]/.test(v),'名称无效');
   return JSON.stringify(v);
 }
 assert(typeof v==='number'&&Number.isFinite(v)&&v>=0&&v<=1000000,'数值超出范围');
 if(b.kind==='level'||b.kind==='count')assert(Number.isInteger(v)&&v>=(b.kind==='count'?1:0)&&v<=65535,'需要有效整数');
 if(b.kind==='ratio'||b.kind==='percent')assert(v<=10,'倍率过高');
 const num=+(b.kind==='percent'?v*100:v).toFixed(8);
 const suffix=b.old.match(/[dDfF]$/)?.[0]||'';
 if(!suffix&&!b.old.includes('.')&&b.kind==='number')assert(Number.isInteger(num),'此处仅允许整数');
 return String(num)+(!suffix&&b.old.includes('.')&&Number.isInteger(num)&&b.kind!=='percent'?'.0':'')+suffix;
}
function validate(rows){
 for(const {file,before} of rows){guard(file);assert(read(file)===before,'文件已在外部修改，请刷新 '+file)}
}
export function preview(r,request){
 const {id,changes,version}=request;
 assert(version===r.catalog.manifest.version,'页面已过期，请刷新');
 const item=r.catalog.items.find(x=>x.id===id);
 assert(item&&Array.isArray(changes)&&changes.length&&changes.length<=60,'请选择变更项');
 const edits=new Map(),diff=[],seen=new Set();
 for(const {key,old,value} of changes){
   const sites=r.bindings[id][key];
   assert(Array.isArray(sites)&&!seen.has(key)&&currentValue(item,key)===old,'字段只读、重复或旧值不匹配');
   seen.add(key);
   for(const b of sites){
     const replacement=encode(b,value);
     if(!edits.has(b.file))edits.set(b.file,[]);
     edits.get(b.file).push({...b,replacement});
     const line=r.snap.sources.get(b.file).split('\n')[b.line-1].trim();
     const start=b.start-r.snap.sources.get(b.file).lastIndexOf('\n',b.start-1)-1;
     const full=r.snap.sources.get(b.file).split('\n')[b.line-1];
     diff.push(b.file+':'+b.line+'\n- '+line+'\n+ '+(full.slice(0,start)+replacement+full.slice(start+b.old.length)).trim());
   }
 }
 const rows=[];
 for(const [file,list] of edits){
   const before=r.snap.sources.get(file);let after=before;
   for(const b of list.sort((a,b)=>b.start-a.start)){
     assert(after.slice(b.start,b.end)===b.old,'绑定不匹配');
     after=after.slice(0,b.start)+b.replacement+after.slice(b.end);
   }
   if(after!==before)rows.push({file,before,after});
 }
 assert(rows.length,'没有实际变更');validate(rows);
 const candidate=build(base,new Map(rows.map(x=>[x.file,x.after])));check(candidate);
 const result=candidate.catalog.items.find(x=>x.id===id);
 assert(result,'目标物品不再存在');
 for(const c of changes)assert(currentValue(result,c.key)===c.value,'重新导出与期望值不一致 '+c.key);
 const changed=candidate.catalog.items.filter((x,i)=>JSON.stringify(x)!==JSON.stringify(r.catalog.items[i]));
 assert(changed.length===1&&changed[0].id===id,'变更影响其他物品，请检查共享来源');
 return {id,rows,version,next:candidate.catalog.manifest.version,diff,result};
}
export function recover(){
 if(!fs.existsSync(pending))return false;
 const tx=JSON.parse(read(pending));
 for(const row of tx.rows){
   guard(row.file);
   const now=read(row.file);
   assert(now===row.before||now===row.after,'恢复冲突，请人工检查 '+row.file);
 }
 for(const row of tx.rows)if(read(row.file)===row.after)atomic(row.file,row.before);
 if(tx.entry&&/^[\w-]+\.json$/.test(tx.entry))fs.rmSync(history+'/'+tx.entry,{force:true});
 fs.unlinkSync(pending);
 return true;
}
export function undoPreview(r){
 const list=fs.existsSync(history)?fs.readdirSync(history).filter(n=>n.endsWith('.json')).sort():[];
 const past=list.map(n=>JSON.parse(read(history+'/'+n)));
 const undone=new Set(past.map(t=>t.undoOf));
 const last=past.reverse().find(t=>!t.undoOf&&!undone.has(t.entry));
 assert(last,'没有可以撤销的修改');
 const rows=last.rows.map(({file,before,after})=>({file,before:after,after:before}));
 validate(rows);
 const candidate=build(base,new Map(rows.map(x=>[x.file,x.after])));check(candidate);
 return {rows,version:r.catalog.manifest.version,next:candidate.catalog.manifest.version,id:last.id,
   result:candidate.catalog.items.find(x=>x.id===last.id),undoOf:last.entry,diff:last.diff.map(s=>s.split('\n').map(l=>l.startsWith('+ ')?'- '+l.slice(2):l.startsWith('- ')?'+ '+l.slice(2):l).join('\n'))};
}
export function apply(plan){
 assert(!fs.existsSync(pending),'存在未完成事务');
 assert(snapshot().version===plan.version,'工作区已改变，取消保存，请刷新页面');
 validate(plan.rows);
 const tx={...plan,entry:Date.now()+'-'+randomUUID()+'.json'};
 atomic(pending,json(tx));
 try{
   for(const row of tx.rows){validate([row]);atomic(row.file,row.after)}
   const r=build();check(r);
   assert(r.catalog.manifest.version===plan.next,'保存时检测到并发修改');
   publish(r);atomic(history+'/'+tx.entry,json(tx));fs.unlinkSync(pending);
   return r;
 }catch(e){
   recover();publish(build());throw e;
 }
}

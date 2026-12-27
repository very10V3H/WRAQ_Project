import fs from 'node:fs';
import path from 'node:path';
import {index,snapshot,hash,json,read,write,home} from './index.mjs';
import {stats,alias,number,randomInfo,series,slots,categories} from './rules.mjs';

const root='src/main/resources/assets/',asset=root+'vmd/',langFile=asset+'lang/zh_cn.json';
const escape=s=>s.replace(/[.*+?^$()|[\]\\]/g,'\\$&');
const literal=/^\d+(?:\.\d+)?[dfDF]?$/;
const slice=(file,n)=>file.src.slice(n.start,n.end);
const unquote=s=>{try{return JSON.parse(s)}catch{return s.slice(1,-1)}};
function applicable(src,node,slot,variant){
 const prefix=src.slice(0,node.start);
 const last=prefix.lastIndexOf('switch (type)');
 if(slot&&last>=0&&prefix.lastIndexOf('\n        }')<last){
    const c=[...prefix.slice(last).matchAll(/case\s+(\w+)\s*->/g)].at(-1);
    if(c&&c[1]!==slot)return false;
 }
 const cond=[...prefix.matchAll(/if\s*\(type(?:\.equals\(Type\.(\w+)\)|\s*==\s*(\d+))\)\s*\{/g)].at(-1);
 if(cond){
   const tail=prefix.slice(cond.index);
   if(!tail.includes('}')&&((cond[1]&&cond[1]!==slot)||(cond[2]&&cond[2]!==variant)))return false;
   if(cond[2]&&tail.includes('} else {')&&!tail.split('} else {')[1].includes('}')&&cond[2]===variant)return false;
 }
 return true;
}
function evaluate(expr,args,source){
 const substituted=expr.replace(/\b[a-zA-Z_]\w*\b/g,s=>Object.hasOwn(args,s)&&number(args[s])!==null?args[s]:s);
 const value=substituted.replace(/(?:new\s+(?:int|double|float)\s*\[\]\s*\{([^{}]*)\}|(\w+))\s*\[(\d+)\]/g,(_,inline,key,i)=>{
   const list=inline||source.match(new RegExp('\\b'+key+'\\s*=\\s*(?:new\\s+\\w+\\[\\])?\\s*\\{([^{}]+)\\}'))?.[1];
   return '('+(list?.split(',')[+i]||'?')+')';
 });
 return number(value);
}
function allowed(guard,args){
 if(!guard)return true;
 for(const clause of guard.split('&&')){
   const g=clause.replace(/[()\s]/g,'').replace('.equals','==');
   const match=g.match(/^(!?)(\w+)(?:==([\w.]+))?$/);
   if(!match||!Object.hasOwn(args,match[2]))return null;
   const actual=args[match[2]].split('.').at(-1);
   if((actual===(match[3]||'true').split('.').at(-1))===!!match[1])return false;
 }
 return true;
}
function effects(cls,reg,item,refs,src){
 const blocks=[], issues=item.issues;
 const body=cls.nodes.find(n=>n.kind==='M'&&/^(getAdditionalComponents|additionHoverText|getAdditionDescription)$/.test(n.args[0]));
 if(!body)return blocks;
 const code=slice(cls,body);
 let block;
 for(const m of code.matchAll(/(?:\b(?:ComponentUtils|Compute)\.[dD]escription(Passive|Active)|\bcomponents\.add)\s*\(([\s\S]*?)\);/g)){
   if(!applicable(cls.src,{start:body.start+m.index},item.slot,reg.variant))continue;
   const tierCheck=code.slice(0,m.index).match(/if\s*\(tier\s*==\s*(\d+)\)\s*\{?\s*$/);
   if(tierCheck && reg.variant!=null && tierCheck[1]!==reg.variant)continue;
   const line=m[2].replace(/ComponentUtils\.getAutoAdaptDamageDescription\("([^"]+)"\)/g, '"$1自适应伤害"'),spans=[];
   for(const part of line.matchAll(/AttributeDescription\.(\w+)\("([^"]*)"\)|"((?:\\.|[^"\\])*)"|(\w+Items\.\w+)\.get\(\)|AttributeIcons\.(\w+)/g)){
     if(part[1]){
       const key=alias[part[1]]||part[1],stat=stats[key];
       spans.push({text:part[2]+(stat?.name||({lossHealth:'已损失生命值',damageTaken:'受到的伤害',damageDirectDecrease:'伤害减免'})[key]||''),key});
       if(!stat&&!['lossHealth','damageTaken','damageDirectDecrease'].includes(key))issues.push('属性函数 '+key);
     }else if(part[4]){
       const id=refs[part[4]];if(id)spans.push({text:id,item:id});
     }else if(part[5]){
       const key=part[5]==='ATTACK'?'attackDamage':part[5]==='MANADAMAGE'?'manaDamage':null;
       if(key)spans.push({key,text:''});
     }else if(part[3]){
       const text=unquote('"'+part[3]+'"');
       const style=line.slice(part.index+part[0].length).match(/^(?:\)\.withStyle\(|,\s*)(?:CustomStyle\.|ChatFormatting\.)(\w+)/)?.[1];
       spans.push({text,style});
     }
   }
   const str=spans.map(t=>t.text).join('').trim();
   if(m[1]||/^[- ]*(主动|被动)/.test(str)){
     block={kind:m[1]==='Active'||str.includes('主动')?'主动':'被动',name:str.replace(/^[- ]*(主动|被动)\s*/,''),lines:[]};
     blocks.push(block);continue;
   }
   if(!str){issues.push('动态描述');continue}
   if(!block){block={kind:'效果',name:'附加效果',lines:[]};blocks.push(block)}
   if(/右键/.test(str)&&block.kind!=='主动'){
     block={kind:'主动',name:'右键使用',lines:[]};blocks.push(block);
   }
   if(/String\.format|\+\s*[a-zA-Z]|\.get\(\w+\)|\bplayer\b/.test(line))issues.push('条件或动态数值');
   block.lines.push(spans);
 }
 if(/if\s*\(|switch\s*\(/.test(code)&&!['ForestArmor','GoldenAttackOffhand'].includes(item.className))issues.push('含条件分支，请核对');
 if(!blocks.length&&!/return (?:List\.of\(\)|components);/.test(code))issues.push('效果需适配');
 if(code.includes('getCritDamageInfluenceDescription')&&block)block.lines.push([{text:'伤害受暴击几率与暴击伤害影响'}]);
 if(item.className==='GoldenAttackOffhand'&&block?.lines.length>1){
   block.lines=block.lines.map(line=>line.map(t=>({...t,text:t.text.replace(/^ [123]\.$/,'')})));
   blocks.shift();
 }
 return blocks;
}
export function build(base='build/item-catalog',changes=new Map()){
 const snap=snapshot(changes), {digests,sources}=snap;
 const lang=JSON.parse(sources.get(langFile).replace(/^\uFEFF/,''));
 const units=index(snap,base);
 const types=new Map(),simple=new Map(),regs=[],refs={},bindings={},issues=[],resources={},images={},items=[];
 const curioSlots=new Map();
 const labels={back:'背饰',belt:'腰带',body:'身体',bracelet:'手环',charm:'护符',crest:'纹章',hands:'手部',head:'头部',holy:'圣痕',necklace:'项链',ring:'戒指'};
 for(const [file,src] of sources){
   const key=file.match(/\/data\/curios\/tags\/items\/(\w+)\.json$/)?.[1];
   if(!labels[key])continue;
   for(const entry of JSON.parse(src.replace(/^\uFEFF/,'')).values){
     const id=entry.id??entry;
     curioSlots.set(id,[...(curioSlots.get(id)||[]),labels[key]]);
   }
 }
 for(const f of units){
   for(const c of f.nodes.filter(n=>n.kind==='C')){
     const name=c.args[0], key=f.pkg+'.'+name;
     const cls={...f,name,key,nodes:f.nodes.filter(n=>n.start>=c.start&&n.end<=c.end),parents:[c.args[1],...(c.args[2]||'').split(',')].map(x=>x.trim().split('<')[0]).filter(x=>x&&x!=='null')};
     types.set(key,cls);
     if(!simple.has(name))simple.set(name,[]);
     simple.get(name).push(cls);
   }
 }
 const lookup=(f,name)=>{
   const group=simple.get(name)||[];
   return types.get(name)||types.get(f.pkg+'.'+name)||group.find(c=>f.src.includes('import '+c.key+';'))||
    group.find(c=>f.src.includes('import '+c.pkg+'.*;'))||(group.length===1?group[0]:null);
 };
 const fileOf=name=>simple.get(name)?.[0];
 const src=name=>fileOf(name)?.src||'';
 const order=Array.from(src('VMD').matchAll(/(\w+\.\w+)\.register\(modEvenBus\)/g),m=>m[1]);
 let discovered=0;
 for(const f of units){
   for(const n of f.nodes.filter(n=>n.kind==='R')){
     const [field,typ,call]=n.args;
     if(!/RegistryObject<(?:\w*Item|Item)>/.test(typ)&&!/^ITEMS\./.test(call))continue;
     discovered++;
     const raw=slice(f,n),idMatch=raw.match(/\.register\(\s*"([\w./-]+)"\s*,/);
     const owner=path.basename(f.file,'.java');
     if(!idMatch){issues.push({file:f.file,field,error:'动态注册名'});continue}
     const id='vmd:'+idMatch[1],ref=owner+'.'+field;
     if(regs.some(r=>r.id===id)){issues.push({id,field,error:'注册冲突'});continue}
     refs[ref]=id;
     const className=raw.match(/(?:->\s*new\s+|,\s*)([\w.]+)(?=\(|::new)/)?.[1];
     const cls=className&&lookup(f,className);
     const pos=order.indexOf(owner+'.'+call.split('.')[0]);
     regs.push({id,ref,f,n,raw,cls,className,order:pos<0?999:pos,variant:raw.match(/,\s*(\d+)\s*\)\s*\);/)?.[1]});
   }
 }
 regs.sort((a,b)=>a.order-b.order);
 const details={}, refFor=(ref,owner='ModItems')=>refs[ref.includes('.')?ref:owner+'.'+ref];
 const refName=id=>lang['item.'+id.replace(':','.')]||lang['block.'+id.replace(':','.')]||id;
 function where(f,start,end,kind){
   return {file:f.file,start,end,old:f.src.slice(start,end),kind,digest:digests[f.file],line:f.src.slice(0,start).split('\n').length};
 }
 function image(rel){
   if(!digests[rel])return;
   const key=digests[rel].slice(0,24)+'.png';
   resources[key]=rel;return key;
 }
 function layers(id){
   let model=id.replace(':',':item/'),textures={},seen=new Set();
   while(model&&!seen.has(model)){
     seen.add(model);
     const p=root+model.replace(':','/models/')+'.json';
     if(!sources.has(p))break;
     let data;
     try{data=JSON.parse(sources.get(p).replace(/^\uFEFF/,''))}catch{issues.push({id,error:'模型 JSON 无法解析'});break}
     textures={...data.textures,...textures};model=data.parent;
   }
   const paths=Object.keys(textures).filter(k=>/^layer\d+$/.test(k)).sort().map(k=>{
     let v=textures[k];for(let i=0;v?.startsWith('#')&&i<10;i++)v=textures[v.slice(1)];
     return v&&root+v.replace(':','/textures/')+'.png';
   });
   if(!paths.length){
     const texture=textures['0']||textures.particle;
     if(texture?.includes(':'))paths.push(root+texture.replace(':','/textures/')+'.png');
     paths.push(root+id.replace(':','/textures/item/')+'.png');
     return paths.map(image).filter(Boolean).slice(0,1);
   }
   return paths.map(image).filter(Boolean);
 }
 for(const r of regs)details[r.id]={name:refName(r.id),images:layers(r.id)};
 for(const v of Object.values(stats))images[v.icon]=image(asset+'textures/hud/'+v.icon+'.png');
 const recipes={},zones={},drops={},inject={};
 function recipe(f,start,end,id,editable){
   const body=f.src.slice(start,end),out=[];
   for(const m of body.matchAll(/new ItemStack\(\s*((?:\w+\.)?\w+)\.get\(\)\s*(?:,\s*(\d+)\s*)?\)/g)){
     const target=refFor(m[1]);
     if(!target){issues.push({id,error:'未知材料 '+m[1]});continue}
     const index=out.length;out.push({id:target,count:+(m[2]||1)});
     if(editable&&m[2]){
       const at=start+m.index+m[0].lastIndexOf(m[2]);
       (bindings[id]??={})['recipe.'+index+'.count']=[where(f,at,at+m[2].length,'count')];
     }
   }
   if(out.length)recipes[id]=out;
 }
 const forge=fileOf('ForgeRecipe');
 for(const n of forge?.nodes||[]){
   if(n.kind!=='P'||n.args[0]!=='recipes.put')continue;
   const id=refFor(n.args[1].split('.get(')[0]);if(id)recipe(forge,n.start,n.end,id,true);
 }
 const z=src('ForgeEquipUtils');
 const zoneNames=Object.fromEntries(Array.from(z.matchAll(/(\w+)_NAME\s*=\s*Te\.s\("([^"]+)"/g),m=>[m[1],m[2]]));
 for(const m of z.matchAll(/List<Item>\s+(\w+)\s*=\s*List\.of\(([\s\S]*?)\);/g)){
   const zone=z.match(new RegExp('zoneForgeItemListMap\\.put\\((\\w+),[^;]*?\\b'+m[1]+'\\.forEach'))?.[1];
   if(zone)for(const a of m[2].matchAll(/(\w+\.\w+)\.get\(/g))if(refs[a[1]])zones[refs[a[1]]]=zoneNames[zone]||zone;
 }
 for(const m of src('InjectRecipe').matchAll(/\.put\((\w+\.\w+)\.get\(\),\s*new InjectingRecipe\((\w+\.\w+)\.get\(\),\s*(\d+),\s*(\w+\.\w+)\.get\(\)/g)){
   if(refs[m[4]]&&refs[m[1]]&&refs[m[2]])inject[refs[m[4]]]=[{id:refs[m[1]],count:1},{id:refs[m[2]],count:+m[3]}];
 }
 for(const f of units){
   const mob=f.src.match(/String\s+mobName\s*=\s*"([^"]+)"/)?.[1];
   if(mob)for(const m of f.src.matchAll(/new ItemAndRate\((\w+\.\w+)\.get\(\),\s*([\d.]+)\s*\)/g)){
     if(refs[m[1]])(drops[refs[m[1]]]??=[]).push({mob,rate:+m[2]});
   }
 }

 const langKeys={};
 for(const m of sources.get(langFile).matchAll(/"(item\.vmd\.[\w./-]+)"\s*:\s*("(?:\\.|[^"\\])*")/g)){
   const at=m.index+m[0].length-m[2].length;
   langKeys[m[1]]=langKeys[m[1]]?false:where({file:langFile,src:sources.get(langFile)},at,at+m[2].length,'name');
 }
 for(const reg of regs){
   const {id,cls,className,raw}=reg;
   if(!cls){
     if(!['Item','BlockItem'].includes(className))issues.push({id,ref:reg.ref,error:'未展开的工厂或外部类型',className});
     continue;
   }
   const chain=[],names=new Set();
   function walk(c){
     if(!c||chain.includes(c))return;
     chain.push(c);names.add(c.name);
     for(const p of c.parents){names.add(p);walk(lookup(c,p))}
   }
   walk(cls);
   const category=Object.keys(categories).find(c=>names.has(c));
   if(!category){if(!names.has('Item')||/Curio|Armor|Sword|Bow|Shield|Knife|Sceptre|Gem/.test(className))issues.push({id,error:'未归类',className});continue}
   const slot=raw.match(/Type\.(HELMET|CHESTPLATE|LEGGINGS|BOOTS)/)?.[1];
   const nameKey='item.'+id.replace(':','.');
   const item={id,nameKey,...details[id],className:cls.name,category:categories[category],slot,
     subtype:slots[slot]||curioSlots.get(id)?.join('、')||(['WraqBow','WraqSword','WraqSceptre'].find(c=>names.has(c))?.slice(4))||categories[category],
     series:series(id,cls.name,slot),level:null,stats:[],effects:[],issues:[],zone:zones[id],drops:drops[id]||[],inject:inject[id]||[],source:cls.file,registry:reg.ref};
   items.push(item);
   if(!item.images.length)item.issues.push('缺少平面纹理');
   if(!lang[nameKey])item.issues.push('未解析名称');
   const fields=bindings[id]??={};
   if(langKeys[nameKey])fields.name=[langKeys[nameKey]];
   const single=regs.filter(r=>r.cls===cls).length===1;
   const params=reg.n.args[3] ? reg.n.args[3].split('§§') : [];
   const values=new Map();
   for(const c of [...chain].reverse()){
     const ctors=c.nodes.filter(n=>n.kind==='M'&&n.args[0]==='<init>');
     for(const n of c.nodes.filter(n=>n.kind==='P'&&n.args[1]==='this'&&ctors.some(m=>m.start<n.start&&m.end>n.end))){
       const ctor=ctors.find(m=>m.start<n.start&&m.end>n.end);
       const names=ctor.args[1]?ctor.args[1].split(','):[];
       if(c===cls&&params.length&&params.length!==names.length)continue;
       const args=c===cls?Object.fromEntries(names.map((k,i)=>[k,params[i]||'?'])):{};
       let key=n.args[0].match(/^(?:Utils|Element)\.(\w+)\.put$/)?.[1];
       if(n.args[0]==='elementValueMap.put')key=args.elementValueMap?.split('.').at(-1);
       if(!key||(!stats[key]&&key!=='levelRequire'))continue;
       const valid=allowed(n.args[4],args);
       if(valid===null)item.issues.push('条件未求值 '+key);
       if(!valid)continue;
       const a=+n.args[2],b=+n.args[3],expr=c.src.slice(a,b),rawValue=evaluate(expr,args,c.src);
       const field=key==='levelRequire'?'level':'stats.'+key+'.raw';
       if(rawValue===null){item.issues.push('未求值 '+key+' = '+expr.slice(0,80));continue}
       if(values.has(key))item.issues.push('多处赋值 '+key);
       if(c===cls&&single&&ctors.length===1&&literal.test(expr)&&!values.has(key)&&
          !types.values().some(x=>x.parents.includes(c.name))&&!/\b(if|switch|for)\s*\(/.test(slice(c,ctors[0]))){
         fields[field]=[where(c,a,b,key==='levelRequire'?'level':'number')];
       }else delete fields[field];
       values.set(key,rawValue);
     }
   }
   for(const m of (cls.src+'\n'+raw).matchAll(/new (?:WraqGem\.)?AttributeMapValue\(Utils\.(\w+),\s*([\d.]+)[dD]?\)/g)){
     if(stats[m[1]]&&category==='WraqGem')values.set(m[1],+m[2]);
   }
   item.level=values.get('levelRequire')??null;values.delete('levelRequire');
   item.stats=Array.from(values,([key,raw])=>({key,raw}));
   const desc=chain.find(c=>c.nodes.some(n=>n.kind==='M'&&/^(getAdditionalComponents|additionHoverText|getAdditionDescription)$/.test(n.args[0])));
   if(desc)item.effects=effects(desc,reg,item,refs,src);
   if(names.has('RandomCurios')){
     const setter=cls.nodes.find(n=>n.kind==='M'&&n.args[0]==='setAttribute');
     item.rolls=randomInfo(src,(setter?slice(cls,setter):'')+'\n'+(cls.src.match(/double fullRate\(\)[^}]*}/)?.[0]||''),cls.name);
     if(!item.rolls.length||/Harbinger|Moontain/.test(cls.name))item.issues.push('特殊随机分支未完全展开');
   }
   if(/Utils\.shieldTag\.put/.test(cls.src)&&reg.variant!=='1')item.effects.push({kind:'被动',name:'坚盾',lines:[[{text:'未处于攻击或施法状态时，受到的伤害降低 20%'}]]});
   if(['SeaSword','HuskSword'].includes(cls.name)){
     const method=cls.nodes.find(n=>n.kind==='M'&&n.args[0]==='consumeNextAttackTrueDamage');
     const logic=method&&/return PlayerAttributes\.(?:attackDamage|manaDamage)\(player\) \* ([\d.]+);/d.exec(slice(cls,method));
     const label=/" ([\d.]+)%(?:物理|魔法)攻击"/d.exec(cls.src);
     if(logic&&label&&Math.abs(+logic[1]*100-Number(label[1]))<1e-8&&single&&item.effects.length){
       const ef=item.effects[0];ef.params={ratio:+logic[1]};
       fields['effects.0.ratio']=[where(cls,...logic.indices[1].map(v=>v+method.start),'ratio'),where(cls,...label.indices[1],'percent')];
     }else item.issues.push('效果与战斗倍率未匹配，禁止回写');
   }
   const fm=cls.nodes.find(n=>n.kind==='M'&&n.args[0]==='forgeRecipe');
   if(fm&&!recipes[id])recipe(cls,fm.start,fm.end,id,single&&!/switch\s*\(|if\s*\(/.test(slice(cls,fm)));
   item.recipe=recipes[id]||[];
   if(!item.zone){
     const z=cls.nodes.find(n=>n.kind==='M'&&n.args[0]==='forgeZones');
     if(z)item.zone=Array.from(slice(cls,z).matchAll(/ForgeEquipUtils\.(\w+)/g),m=>zoneNames[m[1]]||m[1]).join('、');
   }
   if(!item.stats.length&&!item.effects.length&&!item.rolls?.length)item.issues.push('未提取属性或效果');
   item.issues=[...new Set(item.issues)];
   item.quality=item.issues.length?'partial':'static';
   for(const error of item.issues)issues.push({id,error});
 }
 const styles=Object.fromEntries(Array.from(src('CustomStyle').matchAll(/(styleOf\w+)\s*=.*?parseColor\("(#[\da-fA-F]{6})"/g),m=>[m[1],m[2]]));
 for(const id of Object.keys(bindings))if(!items.some(i=>i.id===id))delete bindings[id];
 const manifest={schema:1,version:snap.version,modVersion:read('build.gradle').match(/^version\s*=\s*'([^']+)'/m)?.[1],locale:'zh_cn',context:'illustrate',files:units.length,discovered,registered:regs.length,items:items.length,partial:items.filter(x=>x.issues.length).length,editable:Object.values(bindings).reduce((n,m)=>n+Object.keys(m).length,0)};
 const catalog={manifest,items,details,stats,images,styles};
 return {catalog,bindings,issues,resources,snap};
}

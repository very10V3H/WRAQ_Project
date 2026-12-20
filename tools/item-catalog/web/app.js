'use strict';
const $=id=>document.getElementById(id);
const {items,manifest,details,images,assets,styles,stats}=JSON.parse($('data').textContent);
const lookup=new Map(items.map(x=>[x.id,x]));
const E=(tag,text='',cls='')=>{const e=document.createElement(tag);e.className=cls;e.textContent=text;return e};
const button=(name,fn)=>{const b=E('button',name);b.onclick=fn;return b};
const color=(t,c)=>{const e=E('span',t);if(c)e.style.color=c;return e};
const num=n=>String(+n.toFixed(5));
function pic(src,cls=''){const i=E('img','',cls);i.alt='';i.src=assets[src];return i}
function art(id,small=false){
 const paths=details[id]?.images||[];
 const e=E('span',paths.length?'':'◇','art'+(small?' tiny':''));
 paths.forEach(p=>e.append(pic(p)));return e;
}
function statLine(key,v){
 const st=stats[key],row=E('div','','stat');
 if(st&&images[st.icon])row.append(pic(images[st.icon],'glyph'));
 row.append(color(st?.name||key,st?.color),E('span',v,'val'));return row;
}
const val=(key,n)=>num(n*(stats[key]?.scale||1))+(stats[key]?.suffix||'');
const category=x=>x.category===x.subtype?x.category:x.category+' · '+({Sword:'近战',Bow:'长弓',Sceptre:'权杖'}[x.subtype]||x.subtype);
let selected=lookup.get(location.hash.slice(1))||lookup.get('vmd:seasword0')||items[0],cat='',page=0,size=10,compare=[],shift=false;
const labels={WHITE:'#fff',GREEN:'#96ed9e',AQUA:'#8ae5ef',GRAY:'#abbaca',GOLD:'#ffbf70',RED:'#ff7777',LIGHT_PURPLE:'#ff87eb'};
function panel(x,expanded=true){
 const p=E('div','','panel'),title=E('div','','title'),label=E('div');
 label.append(E('b',x.name),E('span',x.id,'id'));
 title.append(art(x.id),label);p.append(title,E('div',category(x)+(x.level!==null?'   ·   Lv.'+x.level:''),'note'));
 if(x.stats.length||x.rolls?.length)p.append(E('h3','基础属性'));
 for(const a of x.stats)p.append(statLine(a.key,(a.raw>=0?'+':'')+val(a.key,a.raw)));
 for(const r of x.rolls||[]){
   p.append(E('div','随机 '+r.count+' 次 · '+(r.distinct?'不重复':'同名叠加')+' · 单条范围（不含上限）','note'));
   for(const o of r.options)p.append(statLine(o.key,val(o.key,o.min)+' ~ '+val(o.key,o.max)));
 }
 if(x.effects.length)p.append(E('h3','额外属性'));
 for(const ef of x.effects){
   const e=E('div','','effect');e.append(E('b',ef.kind+'  ·  '+ef.name));
   for(const spans of ef.lines){
     const line=E('div');
     for(const t of spans){
       const a=stats[t.key];
       if(a&&images[a.icon])line.append(pic(images[a.icon],'glyph'));
       line.append(color(t.item?details[t.item]?.name||t.item:t.text,t.text.includes('真实伤害')?styles.styleOfSea:a?.color||styles[t.style]||labels[t.style]));
     }
     e.append(line);
   }
   p.append(e);
 }
 if(x.issues.length)p.append(E('div','待核对 · '+(expanded?x.issues.join(' / '):'含动态或未解析内容'),'warn'));
 if(expanded){
   p.append(E('h3','来源与用途'));
   if(x.zone)p.append(E('div','锻造 · '+x.zone));
   for(const d of x.drops)p.append(E('div',d.mob+' · 掉落 '+num(d.rate*100)+'%'));
   const links=(name,arr)=>{
     if(!arr.length)return;
     p.append(E('small',name));const row=E('div','','buttons');
     for(const a of arr){
       const link=button(' '+(details[a.id]?.name||a.id)+(a.count?' ×'+a.count:''),()=>choose(a.id));
       link.prepend(art(a.id,true));link.title=a.id;row.append(link);
     }
     p.append(row);
   };
   links('锻造材料',x.recipe);links('灌注材料',x.inject);
   links('可用于',items.filter(i=>[...i.recipe,...i.inject].some(a=>a.id===x.id)));
   if(!x.zone&&!x.drops.length&&!x.recipe.length&&!x.inject.length)p.append(E('small','暂无可静态识别的来源'));
   p.append(E('h3','开发信息'),E('div',x.registry+' · '+x.className,'note'),E('div',x.source,'note'));
 }else p.append(E('small','按住 Shift 展开来源 · 单击固定'));
 return p;
}
function choose(id){
 const x=lookup.get(id);
 if(!x){modal('材料详情');$('content').append(art(id),E('h2',details[id]?.name||id),E('div',id,'id'));
  items.filter(i=>[...i.recipe,...i.inject].some(a=>a.id===id)).forEach(i=>$('content').append(button(i.name,()=>{$('dialog').close();choose(i.id)})));return}
 selected=x;location.hash=id;hide();detail();draw();
 if(innerWidth<=800)$('detail').scrollIntoView({behavior:'smooth'});
}
function modal(title){hide();$('dialogTitle').textContent=title;$('content').replaceChildren();$('dialog').showModal()}
$('close').onclick=()=>$('dialog').close();
function notify(t){$('toast').textContent=t;$('toast').hidden=false;clearTimeout(notify.timer);notify.timer=setTimeout(()=>$('toast').hidden=true,2800)}
function detail(){
 const x=selected,buttons=E('div','','buttons');
 buttons.append(button('复制 ID',async()=>{try{await navigator.clipboard.writeText(x.id);notify('已复制')}catch{prompt('物品 ID',x.id)}}),
 button(compare.includes(x)?'移出对比':'加入对比',()=>{
   if(compare.includes(x))compare=compare.filter(y=>x!==y);
   else compare=[...compare.slice(-1),x];
   $('compare').textContent='对比 '+compare.length+' / 2';detail();
 }));
 window.attachEditor?.(buttons,x);
 const group=items.filter(y=>y.series===x.series&&y.category===x.category);
 if(group.length>1){
   const row=E('div','','buttons');row.append(E('small','同系列'));
   group.forEach(y=>{const b=button('',()=>choose(y.id));b.append(art(y.id,true));b.title=y.name;b.className=y===x?'chosen':'';row.append(b)});
   buttons.append(row);
 }
 $('detail').replaceChildren(buttons,panel(x));$('detail').scrollTop=0;
}
$('compare').onclick=()=>{modal('装备对比');const row=E('div','','cols');row.append(...compare.map(x=>panel(x)));$('content').append(row);if(compare.length<2)row.append(E('p','请在装备详情中选择两件装备加入对比。'))};
let hover;
function hide(){hover=null;$('tip').hidden=true}
function tip(x,rect){hover=[x,rect];const t=$('tip');t.replaceChildren(panel(x,shift));t.hidden=false;
 t.style.left=Math.max(6,rect.right+12+t.offsetWidth<innerWidth?rect.right+12:rect.left-t.offsetWidth-12)+'px';
 t.style.top=Math.max(6,Math.min(rect.top,innerHeight-t.offsetHeight-10))+'px';
}
for(const evt of ['keydown','keyup'])addEventListener(evt,e=>{if(e.key==='Shift'){shift=e.shiftKey;if(hover)tip(...hover)}if(e.key==='Escape')hide()});
addEventListener('scroll',hide,true);addEventListener('blur',()=>{shift=false;hide()});
const search=x=>[x.name,x.id,x.className,x.zone,x.subtype,x.stats.map(a=>stats[a.key]?.name),x.rolls?.flatMap(r=>r.options.map(a=>stats[a.key]?.name)),x.effects.map(e=>e.name+e.lines.flat().map(t=>t.text).join(''))].join(' ').toLowerCase();
const haystack=new Map(items.map(i=>[i,search(i)]));
function draw(){
 const q=$('q').value.trim().toLowerCase(),typ=$('type').value,z=$('zone').value,l=$('level').value;
 const found=items.filter(x=>(!cat||x.category===cat)&&(!typ||x.subtype===typ)&&(!z||x.zone===z)&&(!l||x.level!==null&&x.level<=+l)&&(!$('partial').checked||x.issues.length)&&haystack.get(x).includes(q));
 const entries=[...Map.groupBy(found,x=>$('group').checked?x.category+x.series:x.id).values()];
 const pages=Math.max(1,Math.ceil(entries.length/size));page=Math.max(0,Math.min(page,pages-1));
 $('total').textContent=found.length+' 件 · '+entries.length+' 组';$('page').textContent=(page+1)+' / '+pages;
 $('prev').disabled=!page;$('next').disabled=page>=pages-1;
 const cards=$('cards');cards.replaceChildren();
 for(const group of entries.slice(page*size,page*size+size)){
   const x=group.includes(selected)?selected:group[0],b=button('',()=>choose(x.id));
   b.className='card'+(x===selected?' chosen':'');
   const label=E('div');label.append(E('strong',x.name),E('small',[x.category,x.level===null?'':'Lv.'+x.level,group.length>1?group.length+' 件系列':'',x.issues.length?'待核对':''].filter(Boolean).join(' · ')));
   b.append(art(x.id),label);
   b.onmouseenter=b.onfocus=()=>tip(x,b.getBoundingClientRect());b.onmouseleave=b.onblur=hide;cards.append(b);
 }
 if(!entries.length)cards.append(E('p','没有匹配的装备，请调整筛选条件。'));
 for(const b of $('cats').children)b.className=b.dataset.cat===cat?'chosen':'';
}
for(const c of ['',...new Set(items.map(x=>x.category))]){
 const b=button(c||'全部装备',()=>{cat=c;page=0;draw()});b.dataset.cat=c;
 b.append(E('small',items.filter(x=>!c||x.category===c).length));$('cats').append(b);
}
for(const key of ['type','zone']){
 $(key).append(new Option('全部',''));
 for(const s of new Set(items.map(i=>i[key==='type'?'subtype':key]).filter(Boolean)))$(key).append(new Option(({Sword:'近战',Bow:'长弓',Sceptre:'权杖'})[s]||s,s));
}
for(const k of ['q','zone','level','type','group','partial'])$(k).oninput=()=>{page=0;draw()};
$('reset').onclick=()=>{for(const k of ['q','zone','level','type'])$(k).value='';cat='';page=0;$('group').checked=true;$('partial').checked=false;draw()};
$('prev').onclick=()=>{page--;draw()};$('next').onclick=()=>{page++;draw()};
$('mode').onclick=()=>{size=size===10?30:10;$('mode').textContent='每页 '+size+' 件';page=0;draw()};
$('ver').textContent='V '+manifest.modVersion+'  /  '+manifest.items+' 件';
detail();draw();

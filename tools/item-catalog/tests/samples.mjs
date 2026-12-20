import assert from 'node:assert/strict';
import {home,read} from '../exporter/index.mjs';
export function samples(r){
 const fixtures=JSON.parse(read(home+'/tests/samples.json'));
 for(const [key,f] of Object.entries(fixtures)){
    const id='vmd:'+key,x=r.catalog.items.find(x=>x.id===id);
    assert(x,id);assert.equal(x.name,f.name);assert(x.images.length,id+' 缺少图片');
    for(const [k,n] of Object.entries(f.stats||{})){
       assert.equal(x.stats.find(a=>a.key===k)?.raw,n,id+' '+k);
       assert(r.catalog.images[r.catalog.stats[k].icon],id+' missing icon '+k);
    }
    if(f.effect)assert(JSON.stringify(x.effects).includes(f.effect),id+' '+f.effect);
    if(f.options)assert.equal(x.rolls[0].options.length,f.options);
    if(f.zone)assert.equal(x.zone,f.zone);
    if(f.source)assert(JSON.stringify([x.recipe,x.inject,x.drops]).includes(f.source),id+' '+f.source);
    if(f.edit)assert(r.bindings[id][f.edit]);
    if(f.lock)assert(!r.bindings[id][f.lock]);
 }
 console.log(Object.keys(fixtures).length+' 个样本校验通过');
}

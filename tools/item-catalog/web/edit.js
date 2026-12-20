async function api(action,data){
 const res=await fetch('/api/'+action,{method:data?'POST':'GET',headers:{'Content-Type':'application/json','X-Catalog':session},body:data?JSON.stringify(data):undefined});
 const reply=await res.json();if(!res.ok)throw Error(reply.error);return reply;
}
function showError(e){$('content').append(E('div',e.message,'warn'))}
function review(x,response){
 modal('确认变更 · '+x.name);
 const c=$('content'),pair=E('div','','cols');
 pair.append(panel(x),panel(response.result));c.append(E('p','左侧为当前版本，右侧为重新解析的结果。确认后将写入本地项目。'),pair);
 for(const d of response.diff)c.append(E('pre',d));
 const apply=button('确认写入',async()=>{
   apply.disabled=true;
   try{await api('apply',{token:response.token});location.hash=x.id;location.reload()}catch(e){showError(e)}
 });
 c.append(apply);
}
window.attachEditor=(buttons,x)=>{
 buttons.append(button('编辑',async()=>{
  modal('编辑 · '+x.name);
  const content=$('content'),inputs=[];
  try{
    const data=await api('catalog?id='+encodeURIComponent(x.id));
    if(data.version!==manifest.version)throw Error('快照已变更，请刷新');
    const pairs=E('div','','cols'),form=E('div'),live=E('div');
    live.append(panel(x));pairs.append(form,live);content.append(pairs);
    for(const f of data.fields){
      const key=f.key.split('.')[1],stat=stats[key];
      const label=E('label',({name:'物品名称',level:'需求等级',ratio:'被动倍率 (%)',count:'配方 · '+(details[x.recipe[key]?.id]?.name||'材料')})[f.kind]||stat?.name+(stat?.suffix?' (%)':''));
      const input=E('input');input.type=f.kind==='name'?'text':'number';input.step='any';
      input.value=f.kind==='name'?f.value:num(f.value*f.scale);label.append(input,E('small',f.sites.map(s=>s.split('/').at(-1)).join(' + ')));form.append(label);
      inputs.push({input,f,initial:input.value});
    }
    function changes(){
      return inputs.filter(({input,initial})=>input.value!==initial).map(({input,f})=>({key:f.key,old:f.value,value:f.kind==='name'?input.value:+(input.valueAsNumber/f.scale).toFixed(8)})).filter(v=>v.value!==v.old);
    }
    form.oninput=()=>{
      const draft=structuredClone(x);
      for(const {key,value} of changes()){
        const [part,id]=key.split('.');
        if(part==='stats')draft.stats.find(s=>s.key===id).raw=value;
        else if(part==='recipe')draft.recipe[id].count=value;
        else if(part==='effects')for(const line of draft.effects[id].lines)for(const span of line)span.text=span.text.replace(/[\d.]+%(?=物理攻击|魔法攻击)/,num(value*100)+'%');
        else draft[part]=value;
      }
      live.replaceChildren(panel(draft));
    };
    form.append(E('p','仅显示可安全回写的字段。共享公式与未解析效果只读。','note'));
    const go=button('预览源码差异',async()=>{
      go.disabled=true;try{review(x,await api('preview',{id:x.id,changes:changes(),version:manifest.version}))}catch(e){showError(e)}finally{go.disabled=false}
    });form.append(go);
  }catch(e){showError(e)}
 }));
 buttons.append(button('撤销上次修改',async()=>{
   modal('检查撤销记录');try{const r=await api('undo',{version:manifest.version});review(lookup.get(r.result.id),r)}catch(e){showError(e)}
 }));
};
$('ver').textContent+=' · 本地编辑';detail();

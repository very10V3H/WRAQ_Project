export const stats={};
for(const row of [
'adaptivePower 适应之力 element 1 #55ffff',
'attackDamage 物理攻击 attack0 1 #55ffff','manaDamage 魔法攻击 manadamage0 1 #ff80ee','defence 护甲 defence0 1 #c6cdda','manaDefence 魔法抗性 manadefence0 1 #9898ff',
'maxHealth 最大生命值 maxhealth 1 #69ed78','maxMana 最大法力值 maxmana 1 #ff80ee','healthRecover 生命回复 healthrecover 1 #69ed78','manaRecover 法力回复 manareply 1 #ff80ee',
'critRate 暴击几率 critrate0 % #ff80ee','critDamage 暴击伤害 critdamage0 % #9898ff','coolDownDecrease 技能急速 cooldown0 100 #55ffff',
'attackSpeedEnhance 攻击速度 attack_speed % #79ed95','movementSpeedCommon 移动速度 speed0 % #79ed95','movementSpeedWithoutBattle 脱战移动速度 speed0 % #79ed95',
'defencePenetration0 护甲穿透 breakdefence0 1 #c6cdda','defencePenetration 护甲穿透 breakdefence % #c6cdda','manaPenetration0 法术穿透 manabreakdefence0 1 #9898ff','manaPenetration 法术穿透 manadefencebreak0 % #9898ff',
'expUp 经验加成 expup % #ff80ee','swiftnessUp 迅捷加成 swift 1 #76eda6','healingAmplification 治疗强度 health_strength % #79ed95','healthSteal 生命偷取 healsteal0 % #ff6060','manaHealthSteal 法术吸血 mana_health_steal % #ff80ee',
'percentAttackDamageEnhance 物理攻击 attack0 % #55ffff','percentManaDamageEnhance 魔法攻击 manadamage0 % #ff80ee','percentMaxHealthEnhance 最大生命值 maxhealth % #69ed78','percentDefenceEnhance 护甲 defence0 % #c6cdda','percentManaDefenceEnhance 魔法抗性 manadefence0 % #9898ff',
'percentHealthRecover 生命回复 healthrecover % #69ed78','elementStrength 元素强度 element % #55ffff','commonDamageEnhance 普通伤害 common_damage_enhance % #ffb65d','finalDamageEnhance 最终伤害 attack0 % #ffaada','attackDamageEnhance 物理伤害 attack0 % #ffac55','manaDamageEnhance 魔法伤害 manadamage0 % #ff80ee'
]){
 const [key,name,icon,unit,color]=row.split(' ');
 stats[key]={key,name,icon,scale:unit==='1'?1:100,suffix:unit==='%'?'%':'',color};
}
for(const [type,name] of Object.entries({life:'生命',water:'水',fire:'火',stone:'岩',ice:'冰',lightning:'雷',wind:'风'})){
 const key=type+'ElementValue';stats[key]={key,name:name+'元素强度',scale:100,suffix:'%',icon:'element',color:'#82dded'};
}
for(const key of ['attackDamage','manaDamage','defence','manaDefence','maxHealth','maxMana']){
 const attr='xpLevel'+key[0].toUpperCase()+key.slice(1);
 stats[attr]={...stats[key],key:attr,name:'每级'+stats[key].name};
}
stats.manaRecover.icon='manareply0';stats.defencePenetration.icon='breakdefence0';
stats.manaPenetration0.icon='manadefencebreak0';stats.manaPenetration.icon='manadefencebreak0';
export const alias={coolDown:'coolDownDecrease',movementSpeed:'movementSpeedWithoutBattle',commonMovementSpeed:'movementSpeedCommon',healEffectUp:'healingAmplification',percentAttackDamage:'percentAttackDamageEnhance',releaseSpeed:'coolDownDecrease',commonDamage:'commonDamageEnhance',swiftness:'swiftnessUp',health:'maxHealth',exAttackDamage:'attackDamage',exManaDamage:'manaDamage'};
export const categories={WraqMainHandEquip:'主手',WraqOffHandItem:'副手',WraqArmor:'防具',WraqCurios:'饰品',ICurioItem:'饰品',WraqGem:'宝石',WraqPassiveEquip:'器灵'};
export const slots={CHESTPLATE:'胸甲',LEGGINGS:'护腿',HELMET:'头盔',BOOTS:'靴子'};
export const series=(id,cls,slot)=>slot?cls+' · '+id.replace(/(helmet|leggings|boots|chestplate|chest)(?=_?\d*$)/,'').replace(/_?\d+$/,''):id.replace(/_?\d+$/,'');
export function randomInfo(s,src,cls){
 const util=s('RandomCuriosAttributesUtil');
 const base=Object.fromEntries(Array.from(util.matchAll(/put\(StringUtils.RandomAttributes\.(\w+),\s*([\d.]+)/g),m=>[m[1],+m[2]]));
 const rules=[];
 const rate=Number(src.match(/double fullRate\(\)\s*\{\s*return ([\d.]+)/)?.[1]);
 for(const m of src.matchAll(/random(Attack|Defence|Function)?AttributeProvide\(stack,\s*(\d+),\s*(fullRate\(\)|[\d.]+)(,\s*true)?/g)){
   const pool=m[1]?.toUpperCase(), mult=m[3]==='fullRate()'?rate:+m[3];
   if(!Number.isFinite(mult))continue;
   const list=pool?util.split(pool+'_POOL = List.of(')[1]?.split(');')[0]:util.split('// 以下是特殊类型')[0];
   const keys=Array.from((list||'').matchAll(/StringUtils.RandomAttributes\.(\w+)/g),a=>a[1]);
   rules.push({group:pool||'ALL',count:+m[2],distinct:!!m[4],options:keys.map(k=>({key:alias[k]||k,min:base[k]*mult*0.25,max:base[k]*mult}))});
 }
 return rules;
}
// A scalar evaluator for literal arithmetic only. No project expressions are executed.
export function number(input){
 const tokens=input.trim().match(/(?:\d+\.?\d*|\.\d+)(?:[Ee][+-]?\d+)?[dDfFlL]?|[^\s]/g)||[];
 let i=0;
 function atom(){
   const a=tokens[i++];
   if(a==='-')return -atom();
   if(a==='+')return atom();
   if(a==='('){const v=sum();return tokens[i++]===')'?v:NaN}
   return a?Number(a.replace(/[dDfFlL]$/,'')):NaN;
 }
 function product(){let v=atom();while(['*','/'].includes(tokens[i])){const op=tokens[i++],r=atom();v=op==='*'?v*r:v/r}return v}
 function sum(){let v=product();while(['+','-'].includes(tokens[i]))v+=tokens[i++]==='+'?product():-product();return v}
 const value=sum();return i===tokens.length&&Number.isFinite(value)?value:null;
}

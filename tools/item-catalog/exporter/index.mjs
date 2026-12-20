import fs from 'node:fs';
import path from 'node:path';
import {spawnSync} from 'node:child_process';
import {createHash} from 'node:crypto';
import {fileURLToPath} from 'node:url';
export const home=fileURLToPath(new URL('../',import.meta.url));
export const hash=s=>createHash('sha256').update(s).digest('hex');
export const json=x=>JSON.stringify(x,null,2)+'\n';
export const read=p=>fs.readFileSync(p,'utf8');
export function write(p,s){fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,s)}
export function files(dir){
  return fs.readdirSync(dir,{recursive:true,withFileTypes:true}).filter(f=>f.isFile())
    .map(f=>path.join(f.parentPath,f.name).replaceAll('\\','/')).sort();
}
export function snapshot(changes=new Map()){
  const sources=new Map(),digests={};
  for(const f of files('src/main').filter(p=>p.endsWith('.java')||p.includes('/data/curios/tags/items/')||/\/assets\/[^/]+\/(models|textures|lang|font)\//.test(p))){
    const bytes=changes.has(f)?Buffer.from(changes.get(f)):fs.readFileSync(f);
    digests[f]=hash(bytes);
    if(f.endsWith('.java')||f.endsWith('.json'))sources.set(f,bytes.toString('utf8'));
  }
  const tool=files(home).filter(f=>/\.(java|mjs|css|html|js|json)$/.test(f)).map(f=>hash(fs.readFileSync(f)));
  return {sources,digests,changes,version:hash(json([digests,tool,hash(read('build.gradle'))]))};
}
function exec(cmd,args,input){
  const r=spawnSync(cmd,args,{input,encoding:'utf8',maxBuffer:128*1024*1024,windowsHide:true});
  if(r.status!==0)throw Error(r.error?.message||r.stderr||cmd+' failed');
  return r.stdout;
}
export function index(snapshot,cache){
  const {sources,digests}=snapshot;
  const java=path.join(home,'exporter/Index.java'),id=hash(read(java));
  const dir=cache+'/parser-'+id.slice(0,12);
  if(!fs.existsSync(dir+'/Index.class')){
    fs.mkdirSync(dir,{recursive:true});
    exec('javac',['-encoding','UTF-8','--release','17','-d',dir,java]);
  }
  const db=fs.existsSync(dir+'/cache.json')?JSON.parse(read(dir+'/cache.json')):{};
  const names=[...sources.keys()].filter(p=>p.endsWith('.java'));
  const dirty=names.filter(p=>db[p]?.digest!==digests[p]);
  if(dirty.length){
    const input=dirty.map(p=>{
      if(!snapshot.changes.has(p))return p;
      const staged=dir+'/staged/'+p;
      write(staged,sources.get(p));return staged;
    });
    const output=exec('java',['-Dfile.encoding=UTF-8','-cp',dir,'Index'],input.join('\n')+'\n');
    let current;
    const errors=[];
    for(const line of output.trimEnd().split(/\r?\n/)){
      const [kind,a,b,...args]=line.split('\t');
      if(kind==='!'){errors.push(line);continue}
      if(kind==='@'){const file=a.replace(dir+'/staged/','');current=db[file]={digest:digests[file],pkg:b,nodes:[]};continue}
      current.nodes.push({kind,start:+a,end:+b,args});
    }
    if(errors.length)throw Error('Java 语法错误\n'+errors.slice(0,12).join('\n'));
    write(dir+'/cache.json.tmp',JSON.stringify(db));fs.renameSync(dir+'/cache.json.tmp',dir+'/cache.json');
  }
  return names.map(file=>({...db[file],file,src:sources.get(file)}));
}

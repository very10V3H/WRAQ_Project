import fs from 'node:fs';
import path from 'node:path';
import http from 'node:http';
import {randomBytes} from 'node:crypto';
import {spawn} from 'node:child_process';
import {build} from './exporter/catalog.mjs';
import {base,current,html,publish,check} from './exporter/output.mjs';
import {fields,apply,preview,undoPreview,recover} from './exporter/edit.mjs';
import {home,snapshot} from './exporter/index.mjs';
import {samples} from './tests/samples.mjs';
const command=process.argv[2]||'export';
process.chdir(path.resolve(home,'../..'));
if(!['browse','export','edit','check'].includes(command))throw Error('export / browse / edit / check');
function open(url){
 if(process.argv.includes('--no-open'))return;
 const child=spawn('rundll32.exe',['url.dll,FileProtocolHandler',url],{windowsHide:true,detached:true,stdio:'ignore'});
 child.on('error',()=>console.log(url));child.unref();
}
if(command==='browse'&&fs.existsSync(current+'/catalog.html')&&!fs.existsSync(base+'/pending.json')){
 open(path.resolve(current+'/catalog.html'));process.exit();
}
fs.mkdirSync(base,{recursive:true});
const lock=base+'/writer.pid';
if(fs.existsSync(lock)){
 const pid=Number(fs.readFileSync(lock));
 try{process.kill(pid,0);throw Error('图鉴正在运行，进程 '+pid)}
 catch(e){if(e.code!=='ESRCH')throw e;fs.unlinkSync(lock)}
}
fs.writeFileSync(lock,String(process.pid),{flag:'wx'});
process.on('exit',()=>fs.rmSync(lock,{force:true}));
process.on('SIGINT',()=>process.exit());
process.on('SIGTERM',()=>process.exit());
recover();
let r=build();console.log(check(r));
if(command==='check')samples(r);
publish(r);
console.log(path.resolve(current+'/catalog.html'));
if(command==='browse')open(path.resolve(current+'/catalog.html'));
if(command==='edit'){
 const secret=()=>randomBytes(24).toString('hex'),session=secret();
 let origin,plan;
 const server=http.createServer(async(req,res)=>{
   const send=(code,value,type='application/json')=>{
     res.writeHead(code,{'Content-Type':type+'; charset=utf-8','Cache-Control':'no-store','X-Frame-Options':'DENY',
       'Content-Security-Policy':"default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; img-src data:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'"});
     res.end(type==='text/html'?value:JSON.stringify(value));
   };
   try{
     if('http://'+req.headers.host!==origin||req.headers.origin&&req.headers.origin!==origin)return send(403,{error:'非法来源'});
     if(req.method==='GET'&&req.url==='/'){
       if(snapshot().version!==r.catalog.manifest.version){
         plan=null;
         const updated=build();
         check(updated);publish(updated);r=updated;
       }
       return send(200,html(r,session),'text/html');
     }
     if(req.headers['x-catalog']!==session)return send(403,{error:'会话失效'});
     const url=new URL(req.url,origin);
     if(req.method==='GET'&&url.pathname==='/api/catalog'){
       const id=url.searchParams.get('id'),item=r.catalog.items.find(x=>x.id===id);
       return send(200,item?{version:r.catalog.manifest.version,fields:fields(r,item)}:r.catalog);
     }
     if(req.method!=='POST'||req.headers.origin!==origin||req.headers['content-type']!=='application/json')return send(403,{error:'非法请求'});
     let body='';req.setEncoding('utf8');
     for await(const chunk of req){body+=chunk;if(body.length>32768)return send(413,{error:'请求过长'})}
     const arg=JSON.parse(body);
     if(req.url==='/api/apply'){
       if(!plan||arg.token!==plan.token||Date.now()>plan.until)throw Error('请重新预览');
       const staged=plan;plan=null;r=apply(staged);return send(200,r.catalog.manifest);
     }
     if(!['/api/preview','/api/undo'].includes(req.url))return send(404,{error:'接口不存在'});
     if(arg.version!==r.catalog.manifest.version)throw Error('页面已过期');
     const data=req.url==='/api/undo'?undoPreview(r):preview(r,arg);
     plan={...data,token:secret(),until:Date.now()+300000};
     send(200,{token:plan.token,result:data.result,diff:data.diff});
   }catch(e){send(409,{error:e.message})}
 });
 server.listen(0,'127.0.0.1',()=>{
   origin='http://127.0.0.1:'+server.address().port;
   console.log('编辑地址 '+origin+'/');open(origin+'/');
 });
}

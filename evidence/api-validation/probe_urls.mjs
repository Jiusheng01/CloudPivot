import http from 'node:http'; import WebSocket from 'ws';
const getJson=(u)=>new Promise((res,rej)=>{http.get(u,r=>{let b='';r.on('data',c=>b+=c);r.on('end',()=>res(JSON.parse(b)))}).on('error',rej)});
const pages=await getJson('http://127.0.0.1:9223/json');
const page=pages.find(p=>(p.url||'').includes('zc.quanlianbao.cn'));
const ws=new WebSocket(page.webSocketDebuggerUrl,{perMessageDeflate:false,maxPayload:64*1024*1024});
await new Promise(r=>ws.on('open',r));
let id=0; const pend=new Map(); ws.on('message',m=>{const d=JSON.parse(m.toString()); if(d.id&&pend.has(d.id)){pend.get(d.id)(d);pend.delete(d.id);}});
const send=(method,params)=>new Promise(r=>{const i=++id;pend.set(i,r);ws.send(JSON.stringify({id:i,method,params}))});
const evalJs=async(e)=>{const r=await send('Runtime.evaluate',{expression:e,awaitPromise:true,returnByValue:true,timeout:60000}); if(r.result?.exceptionDetails) return 'EXC:'+(r.result.exceptionDetails.exception?.description||r.result.exceptionDetails.text); return r.result?.result?.value;};
console.log('config:', await evalJs(`JSON.stringify({apiHost:window.config.apiHost,oauthHost:window.config.oauthHost,origin:location.origin,path:location.pathname})`));
const exp=`(async()=>{
 const t=localStorage.getItem('token')||''; const c=localStorage.getItem('corpId')||'';
 const H={'Authorization':'Bearer '+t}; if(c)H['X-LowCode-Corpid']=c;
 const urls=['/api/organization/user/info_login','/api/api/organization/user/info_login','/api/public/getKey','/user/public/getKey','/api/runtime/workflow/get_work_count','/api/api/runtime/workflow/get_work_count'];
 const out=[];
 for(const u of urls){ try{ const r=await fetch(u,{headers:H,credentials:'include'}); const t2=await r.text(); out.push(u+' -> '+r.status+' '+t2.slice(0,90).replace(/\\s+/g,' ')); }catch(e){ out.push(u+' -> ERR '+e); } }
 return JSON.stringify(out);
})()`;
const res=await evalJs(exp); console.log(JSON.parse(res).join('\n'));
ws.close();

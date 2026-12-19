import http from 'node:http'; import WebSocket from 'ws';
const getJson=(u)=>new Promise((res,rej)=>{http.get(u,r=>{let b='';r.on('data',c=>b+=c);r.on('end',()=>res(JSON.parse(b)))}).on('error',rej)});
const pages=await getJson('http://127.0.0.1:9223/json');
const page=pages.find(p=>(p.url||'').includes('zc.quanlianbao.cn'));
const ws=new WebSocket(page.webSocketDebuggerUrl,{perMessageDeflate:false,maxPayload:64*1024*1024});
await new Promise(r=>ws.on('open',r));
let id=0; const pend=new Map(); ws.on('message',m=>{const d=JSON.parse(m.toString()); if(d.id&&pend.has(d.id)){pend.get(d.id)(d);pend.delete(d.id);}});
const send=(method,params)=>new Promise(r=>{const i=++id;pend.set(i,r);ws.send(JSON.stringify({id:i,method,params}))});
const r=await send('Runtime.evaluate',{expression:`JSON.stringify(performance.getEntriesByType('resource').map(e=>e.name).filter(u=>u.includes('/api')).slice(-15))`,returnByValue:true});
const arr=JSON.parse(r.result.result.value||'[]');
for(const u of arr){ try{ const pu=new URL(u); console.log(pu.pathname); }catch(e){} }
ws.close();

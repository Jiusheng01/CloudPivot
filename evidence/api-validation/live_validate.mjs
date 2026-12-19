// 只读接口验证脚本（经本机调试通道在验证包 WebView 内发起，使用已授权会话）
// 隐私原则：原始响应不落盘；仅记录 HTTP 状态、errcode/errmsg、数据结构摘要（键名/类型/数组长度/少量布尔与计数）。
import http from 'node:http';
import fs from 'node:fs';
import WebSocket from 'ws';

const PORT = process.env.CDP_PORT || '9223';
const OUT = process.argv[2];
const INPUT = process.argv[3];
if (!OUT || !INPUT) { console.error('usage: node live_validate.mjs <out.json> <input.json>'); process.exit(1); }

const getJson = (url) => new Promise((res, rej) => {
  http.get(url, (r) => { let b=''; r.on('data', c => b+=c); r.on('end', () => { try { res(JSON.parse(b)); } catch(e){ rej(e);} }); }).on('error', rej);
});

function summarize(v, depth, path, acc) {
  if (acc.fields.length > 160) return;
  if (v === null) { acc.fields.push(`${path}: null`); return; }
  const t = Array.isArray(v) ? 'array' : typeof v;
  if (t === 'array') {
    acc.fields.push(`${path}: array(${v.length})`);
    if (v.length > 0 && depth < 5) summarize(v[0], depth+1, path+'[]', acc);
    if (v.length > 1 && depth < 2 && typeof v[0] === 'object' && v[0] && typeof v[1] === 'object') {
      // 仅记录数组元素键集合是否一致
      const k0 = Object.keys(v[0]).sort().join(','); const k1 = Object.keys(v[1]||{}).sort().join(',');
      acc.fields.push(`${path}[].keysConsistent: ${k0===k1}`);
    }
    return;
  }
  if (t === 'object') {
    const ks = Object.keys(v);
    acc.fields.push(`${path}: object{${ks.slice(0,40).join(',')}${ks.length>40?',…':''}}`);
    if (depth < 5) for (const k of ks.slice(0, 60)) summarize(v[k], depth+1, path+'.'+k, acc);
    return;
  }
  if (t === 'string') {
    if (depth <= 2 && (path.endsWith('.errcode') || path.endsWith('.errmsg') || path.endsWith('.message'))) { acc.fields.push(`${path}: ${JSON.stringify(String(v).slice(0,80))}`); return; }
    acc.fields.push(`${path}: string(len=${v.length})`);
    return;
  }
  if (t === 'number') {
    const last = path.split('.').pop();
    if (/^(code|errcode|status|total|totalCount|count|size|page|pageSize|pageIndex|pages|totalElements|totalPages|level|type|groupType|userType|deptType|isAdmin|isSuperAdmin|admin|enabled|disabled|sort|order|index|tenantId|dataType|visible|isRead|readed)$/i.test(last)) acc.fields.push(`${path}: number(${v})`);
    else acc.fields.push(`${path}: number`);
    return;
  }
  if (t === 'boolean') { acc.fields.push(`${path}: ${v}`); return; }
  acc.fields.push(`${path}: ${t}`);
}

async function main() {
  const pages = await getJson(`http://127.0.0.1:${PORT}/json`);
  const page = pages.find(p => (p.url||'').includes('zc.quanlianbao.cn')) || pages[0];
  const ws = new WebSocket(page.webSocketDebuggerUrl, { perMessageDeflate: false, maxPayload: 64*1024*1024 });
  await new Promise((res, rej) => { ws.on('open', res); ws.on('error', rej); });
  let id = 0; const pending = new Map();
  ws.on('message', (m) => { const d = JSON.parse(m.toString()); if (d.id && pending.has(d.id)) { pending.get(d.id)(d); pending.delete(d.id); } });
  const send = (method, params) => new Promise((res) => { const i = ++id; pending.set(i, res); ws.send(JSON.stringify({ id: i, method, params })); });
  const evalJs = async (expr) => {
    const r = await send('Runtime.evaluate', { expression: expr, awaitPromise: true, returnByValue: true, timeout: 60000 });
    if (r.result?.exceptionDetails) return { error: JSON.stringify(r.result.exceptionDetails.exception?.description || r.result.exceptionDetails.text).slice(0, 250) };
    return { value: r.result?.result?.value };
  };

  const input = JSON.parse(fs.readFileSync(INPUT, 'utf-8'));
  const out = { run_at: new Date().toISOString(), mode: 'authorized read-only validation via debug build WebView session', privacy: 'raw responses are NOT persisted; only status/errcode/errmsg/structure summary', session: {}, results: [] };

  // 1) session summary (no secrets)
  const s = await evalJs(`(()=>{try{const u=JSON.parse(sessionStorage.getItem('user')||'{}');const keys=k=>{const v=localStorage.getItem(k)||'';return {present:!!v,len:v.length};};return JSON.stringify({href:location.href.split('?')[0],token:keys('token'),refresh:keys('refresh_token'),expireTime:keys('expireTime'),corpId:keys('corpId'),tenantId:keys('tenantId'),localKeys:Object.keys(localStorage),sessionKeys:Object.keys(sessionStorage),userKeys:Object.keys(u||{}),userSummary:{hasName:!!u.name,hasId:!!(u.id||u.userId),hasDept:!!(u.department||u.deptId||u.departments),isAdminFlag:(typeof u.isAdmin==='boolean'?u.isAdmin:null),adminFlag:(typeof u.admin==='boolean'?u.admin:null)}})}catch(e){return JSON.stringify({error:String(e)})}})()`);
  try { out.session = JSON.parse(s.value || '{}'); } catch(e) { out.session = {parse_error:String(e), raw_type:typeof s.value}; }

  // 2) endpoints
  for (const item of input) {
    const url = item.url;
    const method = item.method || 'GET';
    const expr = `(async()=>{try{
      const token=localStorage.getItem('token')||''; const corpId=localStorage.getItem('corpId')||''; const tenantId=localStorage.getItem('tenantId')||'';
      const h={'Authorization':'Bearer '+token}; if(corpId)h['X-LowCode-Corpid']=corpId; if(tenantId)h['X-LowCode-Enginecode']=tenantId;
      let u=${JSON.stringify(url)};
      if(u.includes('{rootDeptId}')){ const tr=await fetch('/api/api/organization/department/tree',{headers:h,credentials:'include'}).then(x=>x.json()); const fid=(tr&&tr.data&&tr.data.departmentList&&tr.data.departmentList[0]&&tr.data.departmentList[0].id)||''; u=u.replace('{rootDeptId}',encodeURIComponent(fid)); }
      if(u.includes('{ownId}')||u.includes('{myDeptId}')){ const su=JSON.parse(sessionStorage.getItem('user')||'{}'); u=u.replace('{ownId}',encodeURIComponent(su.id||su.userId||'')).replace('{myDeptId}',encodeURIComponent(su.currentDeptId||'')); }
      const r=await fetch(u,{method:${JSON.stringify(method)},headers:h,credentials:'include'});
      const t=await r.text(); let j=null; try{j=JSON.parse(t)}catch(e){}
      return JSON.stringify({status:r.status,ct:r.headers.get('content-type')||'',len:t.length,json:j});
    }catch(e){return JSON.stringify({error:String(e)})}})()`;
    const r = await evalJs(expr);
    const rec = { key: item.key, url, method, checked_at: new Date().toISOString() };
    if (!r.value) { rec.error = r.error || 'no result'; out.results.push(rec); console.log('ERR', item.key, rec.error); continue; }
    let raw; try { raw = JSON.parse(r.value); } catch(e) { rec.error = 'bad json from evaluate'; out.results.push(rec); console.log('ERR', item.key, rec.error); continue; }
    if (raw.error) { rec.error = raw.error; out.results.push(rec); console.log('ERR', item.key, raw.error); continue; }
    rec.http_status = raw.status; rec.content_type = raw.ct; rec.response_bytes = raw.len;
    if (raw.json && typeof raw.json === 'object') {
      rec.top_keys = Object.keys(raw.json).slice(0,20);
      rec.errcode = raw.json.errcode ?? raw.json.code ?? null;
      if (typeof raw.json.errmsg === 'string') rec.errmsg = raw.json.errmsg.slice(0, 80);
      if (typeof raw.json.message === 'string') rec.message = raw.json.message.slice(0, 80);
      const acc = { fields: [] };
      summarize(raw.json, 0, '$', acc);
      rec.structure = acc.fields;
      // data preview kind
      const d = raw.json.data;
      if (Array.isArray(d)) rec.data_kind = `array(${d.length})`;
      else if (d && typeof d === 'object') rec.data_kind = `object{${Object.keys(d).slice(0,20).join(',')}}`;
      else rec.data_kind = typeof d;
    } else { rec.non_json = true; }
    out.results.push(rec);
    console.log(String(rec.http_status), String(rec.errcode ?? '-'), item.key, '|', rec.data_kind || rec.error || 'non-json', '| bytes', rec.response_bytes ?? '-');
  }
  fs.writeFileSync(OUT, JSON.stringify(out, null, 1));
  ws.close();
}
main().catch(e => { console.error('FATAL', e); process.exit(2); });

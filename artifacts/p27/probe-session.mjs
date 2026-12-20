// 只读 CDP 会话探测：不修改页面、不读取 Token/Cookie 明文
// 用法: node probe-session.mjs [port] [wsPath]
const WebSocket = require('ws');
const port = process.argv[2] || '9223';
const wsPath = process.argv[3] || '';

async function main() {
  const list = await fetch(`http://127.0.0.1:${port}/json/list`).then(r => r.json());
  const page = list.find(t => t.type === 'page');
  if (!page) { console.log(JSON.stringify({ error: 'no page target' })); process.exit(2); }
  const ws = new WebSocket(page.webSocketDebuggerUrl);
  let id = 0; const pending = {};
  const send = (method, params) => new Promise((res) => {
    const i = ++id; pending[i] = res;
    ws.send(JSON.stringify({ id: i, method, params: params || {} }));
  });
  ws.on('message', (m) => { const d = JSON.parse(m); if (d.id && pending[d.id]) { pending[d.id](d.result); delete pending[d.id]; } });
  await new Promise(r => ws.on('open', r));

  const evalJs = async (expr) => {
    const r = await send('Runtime.evaluate', { expression: expr, returnByValue: true });
    return r.result ? r.result.value : undefined;
  };

  const href = await evalJs('location.href');
  const title = await evalJs('document.title');
  // 只记录键存在性与长度，不输出值
  const ls = await evalJs(`(function(){
    const keys = ['token','refresh_token','expireTime','corpId','tenantId'];
    const o = {};
    keys.forEach(k => { const v = localStorage.getItem(k); o[k] = { present: v !== null, len: v ? v.length : 0 }; });
    return o;
  })()`);
  const bodyText = await evalJs(`(function(){
    const t = (document.body && document.body.innerText) || '';
    return t.replace(/\\s+/g, ' ').slice(0, 200);
  })()`);
  console.log(JSON.stringify({
    href, title, localStorage: ls, bodySnippet: bodyText,
    hint: 'session validity must be confirmed via info_login errcode=0, not by URL/title/localStorage presence'
  }, null, 1));
  ws.close();
  process.exit(0);
}
main().catch(e => { console.log(JSON.stringify({ error: String(e).slice(0, 200) })); process.exit(1); });

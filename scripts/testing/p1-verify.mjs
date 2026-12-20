#!/usr/bin/env node
/**
 * P1 专项验证工具（debug 验证包 com.quanlian.office.debug，模拟器 emulator-5554）。
 * 通过 adb + WebView CDP 对已安装的 debug 包进行黑盒行为取证：
 *   info  当前页面、桥对象暴露面、令牌状态
 *   f01   下载桥令牌来源隔离（缺失/错误令牌、沙箱跨域 iframe、同源 iframe、刷新轮换、重启轮换）
 *   f02   saveBase64 文件处理（16B/1MB/12MB/超限/非法 Base64/非法 MIME/重名/超长文件名/退出中断）
 *   f05   iframe 导航矩阵（可信/不可信 https、http、tel/mailto/geo/intent/file/content/blob）
 * 证据输出到 artifacts/testing/p1/*.json。仅使用只读查询与测试文件，不涉及云枢生产数据。
 */
import http from 'node:http';
import { execFileSync } from 'node:child_process';
import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import WebSocket from 'ws';

const ADB = process.env.ADB || 'D:/android-dev/sdk/platform-tools/adb.exe';
const SERIAL = process.env.SERIAL || 'emulator-5554';
const PKG = 'com.quanlian.office.debug';
const CDP_PORT = Number(process.env.CDP_PORT || 9223);
const OUT_DIR = process.env.P1_OUT || 'artifacts/testing/p1';
const DL = '/sdcard/Download';
const QL_PREFIX = 'ql_p1_';

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function adb(...args) {
  return execFileSync(ADB, ['-s', SERIAL, ...args], {
    encoding: 'utf8',
    maxBuffer: 128 * 1024 * 1024,
    timeout: 240000,
  }).replace(/\r/g, '');
}
function sh(cmd) {
  return adb('shell', cmd);
}
function log(...a) {
  console.log(new Date().toISOString().slice(11, 19), ...a);
}

function httpJson(url) {
  return new Promise((res, rej) => {
    http
      .get(url, (r) => {
        let b = '';
        r.on('data', (c) => (b += c));
        r.on('end', () => {
          try {
            res(JSON.parse(b));
          } catch (e) {
            rej(e);
          }
        });
      })
      .on('error', rej);
  });
}

function ensureForward() {
  const pid = sh(`pidof ${PKG}`).trim().split(/\s+/)[0];
  if (!pid) throw new Error('app not running');
  adb('forward', `tcp:${CDP_PORT}`, `localabstract:webview_devtools_remote_${pid}`);
  return pid;
}

async function pageTarget() {
  const pages = await httpJson(`http://127.0.0.1:${CDP_PORT}/json`);
  const p = pages.find((x) => x.type === 'page');
  if (!p) throw new Error('no page target');
  return p;
}

async function cdp(method, params = {}, timeout = 120000) {
  const p = await pageTarget();
  const ws = new WebSocket(p.webSocketDebuggerUrl, { perMessageDeflate: false, maxPayload: 256 * 1024 * 1024 });
  await new Promise((res, rej) => {
    ws.once('open', res);
    ws.once('error', rej);
  });
  try {
    return await new Promise((res, rej) => {
      const id = 1;
      const timer = setTimeout(() => {
        try { ws.close(); } catch {}
        rej(new Error(`cdp timeout ${method}`));
      }, timeout);
      ws.on('message', (raw) => {
        let d;
        try { d = JSON.parse(raw.toString()); } catch { return; }
        if (d.id === id) {
          clearTimeout(timer);
          if (d.error) rej(new Error(JSON.stringify(d.error)));
          else res(d.result);
        }
      });
      ws.send(JSON.stringify({ id, method, params }));
    });
  } finally {
    try { ws.close(); } catch {}
  }
}

async function evalJs(expression, { timeout = 180000, awaitPromise = false } = {}) {
  const r = await cdp('Runtime.evaluate', { expression, returnByValue: true, awaitPromise }, timeout + 10000);
  if (r.exceptionDetails) {
    throw new Error('JS exception: ' + (r.exceptionDetails.exception?.description || r.exceptionDetails.text));
  }
  return r.result?.value;
}

function fileExists(p) {
  return sh(`[ -f "${p}" ] && echo 1 || echo 0`).trim() === '1';
}
function fileSha(p) {
  try {
    const out = sh(`sha256sum "${p}" 2>/dev/null || true`).trim();
    return out ? out.split(/\s+/)[0] : null;
  } catch {
    return null;
  }
}
function fileSize(p) {
  try {
    const out = sh(`stat -c %s "${p}" 2>/dev/null || true`).trim();
    return out ? Number(out) : null;
  } catch {
    return null;
  }
}
function listQl() {
  return sh(`ls -1 ${DL}/ 2>/dev/null | grep '^${QL_PREFIX}' || true`).trim().split('\n').filter(Boolean);
}
function cleanQl() {
  sh(`rm -f ${DL}/${QL_PREFIX}* 2>/dev/null; echo cleaned`);
}
function logcatGrep(pattern, lines = 800) {
  try {
    return sh(`logcat -d -t ${lines} 2>/dev/null | grep -E '${pattern}' | tail -20`).trim();
  } catch (e) {
    return String(e);
  }
}

async function waitFile(p, timeoutMs = 30000) {
  const t0 = Date.now();
  while (Date.now() - t0 < timeoutMs) {
    if (fileExists(p)) return { found: true, ms: Date.now() - t0 };
    await sleep(200);
  }
  return { found: false, ms: Date.now() - t0 };
}

async function waitReady(timeoutMs = 180000) {
  const t0 = Date.now();
  while (Date.now() - t0 < timeoutMs) {
    try {
      ensureForward();
      const v = await evalJs(
        `JSON.stringify({href:location.href,ready:document.readyState,tok:(window.__qlBridgeToken||'').length,t:document.title})`,
        { timeout: 8000 }
      );
      const o = JSON.parse(v);
      if (o.ready === 'complete' && o.tok === 32) return { ok: true, waitedMs: Date.now() - t0, ...o };
    } catch {}
    await sleep(2000);
  }
  return { ok: false, waitedMs: Date.now() - t0 };
}

function topActivity() {
  try {
    return (sh(`dumpsys activity activities 2>/dev/null | grep -E 'topResumedActivity' | head -1`).trim() || '').replace(/\s+/g, ' ');
  } catch (e) {
    return String(e);
  }
}

function saveJson(name, data) {
  fs.mkdirSync(OUT_DIR, { recursive: true });
  const file = path.join(OUT_DIR, `${name}-${new Date().toISOString().replace(/[:.]/g, '-')}.json`);
  fs.writeFileSync(file, JSON.stringify(data, null, 2), 'utf8');
  log('saved', file);
  return file;
}

function makeRecorder() {
  const steps = [];
  return {
    steps,
    add(name, data) {
      steps.push({ name, ...data });
      log(`[${name}]`, JSON.stringify(data));
    },
  };
}

// ---------------- commands ----------------

async function cmdInfo() {
  ensureForward();
  const v = await evalJs(`JSON.stringify({
    href: location.href, title: document.title, ready: document.readyState,
    tokenLen: (window.__qlBridgeToken||'').length, tokenHex: /^[0-9a-f]{32}$/.test(window.__qlBridgeToken||''),
    hooked: !!window.__qlDownloadHooked, compatHooked: !!window.__qlCompatHooked,
    bridgeType: typeof window.CloudPivotDownload,
    bridgeKeys: window.CloudPivotDownload ? Object.keys(window.CloudPivotDownload) : null,
    bridgeOwn: window.CloudPivotDownload ? Object.getOwnPropertyNames(window.CloudPivotDownload) : null,
    bridgeProto: window.CloudPivotDownload ? Object.getOwnPropertyNames(Object.getPrototypeOf(window.CloudPivotDownload)||{}) : null,
    globals: Object.keys(window).filter(k=>/CloudPivot|__ql|Bridge/i.test(k)),
    scripts: document.scripts.length, resources: performance.getEntriesByType('resource').length,
    topActivity: ${JSON.stringify(topActivity())}
  })`);
  console.log(JSON.stringify(JSON.parse(v), null, 2));
  saveJson('info', { at: new Date().toISOString(), ...JSON.parse(v) });
}

async function cmdF01() {
  ensureForward();
  const out = { at: new Date().toISOString(), pkg: PKG, model: sh('getprop ro.product.model').trim(), sdk: sh('getprop ro.build.version.sdk').trim() };
  const { steps, add } = makeRecorder();
  out.steps = steps;
  cleanQl();

  const token0 = await evalJs(`window.__qlBridgeToken||''`);
  add('token_initial', { length: token0.length, hex32: /^[0-9a-f]{32}$/.test(token0) });

  const surface = JSON.parse(await evalJs(`JSON.stringify({
    bridgeType: typeof window.CloudPivotDownload,
    bridgeKeys: window.CloudPivotDownload ? Object.keys(window.CloudPivotDownload) : null,
    bridgeProto: window.CloudPivotDownload ? Object.getOwnPropertyNames(Object.getPrototypeOf(window.CloudPivotDownload)||{}) : null,
    globals: Object.keys(window).filter(k=>/CloudPivot|__ql|Bridge/i.test(k)),
    hooked: !!window.__qlDownloadHooked, compatHooked: !!window.__qlCompatHooked
  })`));
  add('bridge_surface', surface);

  // 1) 3-arg call (missing token)
  const r3 = await evalJs(`(()=>{try{window.CloudPivotDownload.saveBase64('ql_p1_f01_noarg.txt','text/plain','aGVsbG8=');return 'no_throw';}catch(e){return 'ERR:'+e.name+':'+e.message;}})()`);
  await sleep(400);
  add('missing_token_3arg', { result: r3, fileCreated: fileExists(`${DL}/ql_p1_f01_noarg.txt`) });

  // 2) empty token
  const rEmpty = await evalJs(`(()=>{try{window.CloudPivotDownload.saveBase64('ql_p1_f01_empty.txt','text/plain','aGVsbG8=','');return 'no_throw';}catch(e){return 'ERR:'+e.name+':'+e.message;}})()`);
  await sleep(400);
  add('empty_token', { result: rEmpty, fileCreated: fileExists(`${DL}/ql_p1_f01_empty.txt`) });

  // 3) wrong token (32 zeros / 31 chars)
  const rWrong = await evalJs(`(()=>{try{window.CloudPivotDownload.saveBase64('ql_p1_f01_wrong.txt','text/plain','aGVsbG8=','${'0'.repeat(32)}');return 'no_throw';}catch(e){return 'ERR:'+e.name+':'+e.message;}})()`);
  const rShort = await evalJs(`(()=>{try{window.CloudPivotDownload.saveBase64('ql_p1_f01_short.txt','text/plain','aGVsbG8=','${'0'.repeat(31)}');return 'no_throw';}catch(e){return 'ERR:'+e.name+':'+e.message;}})()`);
  await sleep(400);
  add('wrong_token_32', { result: rWrong, fileCreated: fileExists(`${DL}/ql_p1_f01_wrong.txt`) });
  add('wrong_token_31', { result: rShort, fileCreated: fileExists(`${DL}/ql_p1_f01_short.txt`) });

  // 4) valid token accepted
  const okB64 = Buffer.from('P1-F01-OK\n').toString('base64');
  const rOk = await evalJs(`(()=>{try{window.CloudPivotDownload.saveBase64('ql_p1_f01_ok.txt','text/plain','${okB64}',window.__qlBridgeToken);return 'called';}catch(e){return 'ERR:'+e.name+':'+e.message;}})()`);
  const okWait = await waitFile(`${DL}/ql_p1_f01_ok.txt`, 6000);
  add('valid_token', {
    result: rOk, fileCreated: okWait.found, sha256: fileSha(`${DL}/ql_p1_f01_ok.txt`),
    expectedSha256: crypto.createHash('sha256').update('P1-F01-OK\n').digest('hex'),
    content: okWait.found ? sh(`cat ${DL}/ql_p1_f01_ok.txt`).trim() : null,
  });

  // 5) sandboxed cross-origin iframe (opaque origin) cannot read token or call bridge
  const sandboxSrcdoc =
    `<!doctype html><meta charset="utf-8"><script>(function(){var r=[];` +
    `try{r.push('token='+(parent.__qlBridgeToken||'').length);}catch(e){r.push('token_blocked:'+e.name);}` +
    `try{parent.CloudPivotDownload.saveBase64('ql_p1_f01_iframe_sandbox.txt','text/plain','SGFjaw==','00000000000000000000000000000000');r.push('call_attempted');}catch(e){r.push('call_blocked:'+e.name);}` +
    `try{r.push('parent_keys='+Object.keys(parent).length);}catch(e){r.push('parent_keys_blocked:'+e.name);}` +
    `try{parent.postMessage('QLP1:'+r.join('|'),'*');}catch(e){}})();</script>`;
  await evalJs(`(()=>{
    window.__p1Msgs=window.__p1Msgs||[];
    if(!window.__p1Handler){
      window.__p1Handler=(e)=>{if(typeof e.data==='string'&&/^QLP1S?:/.test(e.data))window.__p1Msgs.push(e.data);};
      window.addEventListener('message', window.__p1Handler);
    }
    const f=document.createElement('iframe');
    f.id='ql_p1_sandbox_frame'; f.setAttribute('sandbox','allow-scripts'); f.srcdoc=${JSON.stringify(sandboxSrcdoc)};
    document.documentElement.appendChild(f); return 'injected';
  })()`);
  let msgs = [];
  for (let i = 0; i < 25 && msgs.length === 0; i++) {
    await sleep(300);
    try { msgs = JSON.parse(await evalJs(`JSON.stringify(window.__p1Msgs||[])`)); } catch {}
  }
  add('sandboxed_cross_origin_iframe', {
    messages: msgs,
    attackFileCreated: fileExists(`${DL}/ql_p1_f01_iframe_sandbox.txt`),
  });

  // 6) same-origin iframe (srcdoc inherits trusted origin) - documented trust boundary
  const sameSrcdoc =
    `<!doctype html><meta charset="utf-8"><script>(function(){var r=[];try{r.push('token_len='+(parent.__qlBridgeToken||'').length);}catch(e){r.push('err:'+e.name);}` +
    `try{parent.CloudPivotDownload.saveBase64('ql_p1_f01_iframe_sameorigin.txt','text/plain','U0FNRQ==',parent.__qlBridgeToken);r.push('call_ok');}catch(e){r.push('call_err:'+e.name);}` +
    `try{parent.postMessage('QLP1S:'+r.join('|'),'*');}catch(e){}})();</script>`;
  await evalJs(`(()=>{
    const f=document.createElement('iframe'); f.id='ql_p1_sameorigin_frame'; f.srcdoc=${JSON.stringify(sameSrcdoc)};
    document.documentElement.appendChild(f); return 'injected';
  })()`);
  let msgs2 = [];
  for (let i = 0; i < 25 && msgs2.length === 0; i++) {
    await sleep(300);
    try { msgs2 = JSON.parse(await evalJs(`JSON.stringify((window.__p1Msgs||[]).filter(x=>x.indexOf('QLP1S:')===0))`)); } catch {}
  }
  add('same_origin_iframe', {
    messages: msgs2,
    callFileCreated: fileExists(`${DL}/ql_p1_f01_iframe_sameorigin.txt`),
    note: 'srcdoc 继承主页面同源：与主页面同属可信边界，可读取令牌并调用；桥仅保存文件能力（≤20MB，名称净化），不含读/执行/认证',
  });

  // cleanup iframe elements
  try {
    await evalJs(`(()=>{['ql_p1_sandbox_frame','ql_p1_sameorigin_frame'].forEach(id=>{const e=document.getElementById(id);if(e)e.remove();});return 'removed';})()`);
  } catch {}

  // 7) page reload rotates token; old token rejected, new token accepted
  const oldToken = token0;
  log('reloading page via CDP...');
  await cdp('Page.reload', { ignoreCache: false }, 15000);
  const ready1 = await waitReady(180000);
  add('reload', { pageReady: ready1.ok, waitedMs: ready1.waitedMs, href: ready1.href || null });
  if (ready1.ok) {
    const newToken = await evalJs(`window.__qlBridgeToken||''`);
    const hookedAfter = await evalJs(`!!window.__qlDownloadHooked`);
    await evalJs(`(()=>{try{window.CloudPivotDownload.saveBase64('ql_p1_f01_oldtoken.txt','text/plain','aGVsbG8=','${oldToken}');return 'called';}catch(e){return 'ERR:'+e.name+':'+e.message;}})()`);
    await sleep(600);
    const oldRejected = !fileExists(`${DL}/ql_p1_f01_oldtoken.txt`);
    await evalJs(`(()=>{try{window.CloudPivotDownload.saveBase64('ql_p1_f01_newtoken.txt','text/plain','aGVsbG8=',window.__qlBridgeToken);return 'called';}catch(e){return 'ERR:'+e.name+':'+e.message;}})()`);
    const nw = await waitFile(`${DL}/ql_p1_f01_newtoken.txt`, 6000);
    add('token_rotation_on_reload', {
      rotated: newToken !== oldToken && newToken.length === 32,
      oldTokenRejected: oldRejected,
      newTokenAccepted: nw.found,
      hookedAfterReload: hookedAfter,
    });
  }

  // 8) app process restart rotates token; previous token rejected
  const tokenBeforeRestart = ready1.ok ? await evalJs(`window.__qlBridgeToken||''`) : oldToken;
  log('restarting app process...');
  sh(`am force-stop ${PKG}`);
  await sleep(1500);
  sh(`am start -n ${PKG}/com.quanlian.office.SplashActivity >/dev/null`);
  const ready2 = await waitReady(200000);
  add('app_restart', { pageReady: ready2.ok, waitedMs: ready2.waitedMs, href: ready2.href || null });
  if (ready2.ok) {
    const tokenAfter = await evalJs(`window.__qlBridgeToken||''`);
    await evalJs(`(()=>{try{window.CloudPivotDownload.saveBase64('ql_p1_f01_oldrestart.txt','text/plain','aGVsbG8=','${tokenBeforeRestart}');return 'called';}catch(e){return 'ERR:'+e.name+':'+e.message;}})()`);
    await sleep(600);
    add('token_rotation_on_process_restart', {
      rotated: tokenAfter !== tokenBeforeRestart && tokenAfter.length === 32,
      previousTokenRejected: !fileExists(`${DL}/ql_p1_f01_oldrestart.txt`),
    });
  }

  // 9) crash/log check
  add('logcat_fatal', { matches: logcatGrep('FATAL EXCEPTION|AndroidRuntime.*quanlian|ANR in com.quanlian', 1500) || 'none' });
  cleanQl();
  saveJson('f01', out);
}

/** deterministic 768-byte pattern repeated to build large base64 without transferring the payload over CDP */
const BLOCK = Buffer.alloc(768);
for (let i = 0; i < BLOCK.length; i++) BLOCK[i] = (i * 37 + 11) & 0xff;
const BLOCK_B64 = BLOCK.toString('base64'); // 1024 chars, 768 bytes (multiple of 3)
function expectedSha(blocks) {
  const h = crypto.createHash('sha256');
  for (let i = 0; i < blocks; i++) h.update(BLOCK);
  return h.digest('hex');
}

async function callSave(name, mime, b64Expr, { timeout = 300000 } = {}) {
  const expr = `(()=>{try{window.CloudPivotDownload.saveBase64(${JSON.stringify(name)},${JSON.stringify(mime)},${b64Expr},window.__qlBridgeToken);return 'returned';}catch(e){return 'ERR:'+e.name+':'+e.message;}})()`;
  const t0 = Date.now();
  const result = await evalJs(expr, { timeout });
  return { result, callReturnMs: Date.now() - t0 };
}

async function cmdF02() {
  ensureForward();
  const out = { at: new Date().toISOString(), pkg: PKG, model: sh('getprop ro.product.model').trim(), sdk: sh('getprop ro.build.version.sdk').trim() };
  const { steps, add } = makeRecorder();
  out.steps = steps;
  cleanQl();
  try { sh('logcat -c'); } catch {}
  const tokenLen = await evalJs(`(window.__qlBridgeToken||'').length`);
  add('precondition', { tokenLen, topActivity: topActivity() });

  // 1) 16B
  {
    const content = '0123456789abcdef';
    const b64 = Buffer.from(content).toString('base64');
    const call = await callSave('ql_p1_f02_16b.txt', 'text/plain', JSON.stringify(b64));
    const w = await waitFile(`${DL}/ql_p1_f02_16b.txt`, 8000);
    const sha = fileSha(`${DL}/ql_p1_f02_16b.txt`);
    add('16b', { ...call, fileCreated: w.found, size: fileSize(`${DL}/ql_p1_f02_16b.txt`), sha256: sha, expectedSha256: crypto.createHash('sha256').update(content).digest('hex'), contentOk: w.found && sh(`cat ${DL}/ql_p1_f02_16b.txt`).trim() === content });
  }

  // 2) 1MB (768 * 1365 = 1,048,320 B)
  {
    const blocks = 1365;
    const call = await callSave('ql_p1_f02_1m.bin', 'application/octet-stream', `${JSON.stringify(BLOCK_B64)}.repeat(${blocks})`);
    const w = await waitFile(`${DL}/ql_p1_f02_1m.bin`, 20000);
    add('1mb', { ...call, fileCreated: w.found, waitMs: w.ms, size: fileSize(`${DL}/ql_p1_f02_1m.bin`), expectedSize: blocks * 768, shaMatch: fileSha(`${DL}/ql_p1_f02_1m.bin`) === expectedSha(blocks) });
  }

  // 3) 12MB (768 * 16384 = 12,582,912 B) - measure async return vs file availability
  {
    const blocks = 16384;
    const call = await callSave('ql_p1_f02_12m.bin', 'application/octet-stream', `${JSON.stringify(BLOCK_B64)}.repeat(${blocks})`);
    const w = await waitFile(`${DL}/ql_p1_f02_12m.bin`, 40000);
    add('12mb', { ...call, fileCreated: w.found, waitMs: w.ms, size: fileSize(`${DL}/ql_p1_f02_12m.bin`), expectedSize: blocks * 768, shaMatch: fileSha(`${DL}/ql_p1_f02_12m.bin`) === expectedSha(blocks) });
  }

  // 4) decoded bytes > 20MB but base64 chars == 28M (post-decode limit, within pre-decode guard)
  {
    const blocks = 28672; // 1024*28672 = 29,360,128 chars == MAX_BRIDGE_BASE64_CHARS
    const call = await callSave('ql_p1_f02_over_decoded.bin', 'application/octet-stream', `${JSON.stringify(BLOCK_B64)}.repeat(${blocks})`);
    await sleep(6000);
    add('over_20mb_after_decode', { ...call, decodedBytes: blocks * 768, fileCreated: fileExists(`${DL}/ql_p1_f02_over_decoded.bin`) });
  }

  // 5) base64 chars > 28M (pre-decode guard)
  {
    const call = await callSave('ql_p1_f02_over_chars.bin', 'application/octet-stream', `${JSON.stringify(BLOCK_B64)}.repeat(28672)+'A'`);
    await sleep(1500);
    add('over_28m_chars_predecode', { ...call, chars: 28672 * 1024 + 1, fileCreated: fileExists(`${DL}/ql_p1_f02_over_chars.bin`) });
  }

  // 6) invalid base64
  {
    const call = await callSave('ql_p1_f02_invalidb64.bin', 'text/plain', JSON.stringify('@@@not_base64###'));
    await sleep(1500);
    add('invalid_base64', { ...call, fileCreated: fileExists(`${DL}/ql_p1_f02_invalidb64.bin`), size: fileSize(`${DL}/ql_p1_f02_invalidb64.bin`), log: logcatGrep('bridge save failed|Base64|IllegalArgument', 300) || 'none' });
  }

  // 7) invalid MIME
  {
    const call = await callSave('ql_p1_f02_badmime.bin', 'invalid mime/type', JSON.stringify('aGVsbG8='));
    await sleep(1500);
    add('invalid_mime', { ...call, fileCreated: fileExists(`${DL}/ql_p1_f02_badmime.bin`), size: fileSize(`${DL}/ql_p1_f02_badmime.bin`), log: logcatGrep('bridge save failed|IllegalArgument|mime', 300) || 'none' });
  }

  // 8) duplicate file name
  {
    await callSave('ql_p1_f02_dup.txt', 'text/plain', JSON.stringify(Buffer.from('first-content').toString('base64')));
    await waitFile(`${DL}/ql_p1_f02_dup.txt`, 5000);
    await callSave('ql_p1_f02_dup.txt', 'text/plain', JSON.stringify(Buffer.from('second-content').toString('base64')));
    await sleep(2000);
    add('duplicate_name', { files: listQl().filter((f) => f.startsWith('ql_p1_f02_dup')) });
  }

  // 9) over-long file name
  {
    const longName = 'ql_p1_f02_' + 'x'.repeat(220) + '.bin';
    const call = await callSave(longName, 'application/octet-stream', JSON.stringify('aGVsbG8='));
    await sleep(1500);
    add('long_filename', { nameLen: longName.length, ...call, matchedFiles: listQl().filter((f) => f.startsWith('ql_p1_f02_xxx')) });
  }

  // 10) activity destroyed while 12MB save in flight
  {
    const blocks = 16384;
    const call = await callSave('ql_p1_f02_destroy.bin', 'application/octet-stream', `${JSON.stringify(BLOCK_B64)}.repeat(${blocks})`);
    // immediately exit via double back
    const tExit = Date.now();
    sh(`input keyevent 4; sleep 0.4; input keyevent 4`);
    await sleep(7000);
    const pidAfter = sh(`pidof ${PKG}`).trim();
    const topAfter = topActivity();
    const exists = fileExists(`${DL}/ql_p1_f02_destroy.bin`);
    add('destroy_during_save', {
      ...call,
      exitIssuedAt: tExit,
      // 进程可能作为 cached 进程短暂存活（系统行为）；关键是前台已不是本应用 Activity
      foregroundIsApp: topAfter.includes(PKG),
      topActivityAfter: topAfter,
      processStillCached: !!pidAfter,
      fileCreated: exists,
      size: fileSize(`${DL}/ql_p1_f02_destroy.bin`),
      expectedSize: blocks * 768,
      shaMatch: exists && fileSha(`${DL}/ql_p1_f02_destroy.bin`) === expectedSha(blocks),
      fatalLog: logcatGrep('FATAL EXCEPTION|AndroidRuntime.*quanlian|ANR in com.quanlian|webview destroy failed|bridge save rejected', 1200) || 'none',
      downloadFiles: listQl(),
    });
  }

  saveJson('f02', out);
}

async function frameUrls() {
  try {
    const r = await cdp('Page.getFrameTree', {}, 12000);
    const list = [];
    (function walk(n) {
      if (!n) return;
      list.push({ url: (n.frame?.url || '').slice(0, 140), name: n.frame?.name || '', mime: n.frame?.mimeType || '' });
      (n.childFrames || []).forEach(walk);
    })(r.frameTree);
    return list;
  } catch (e) {
    return [{ error: String(e) }];
  }
}

async function cmdF05() {
  ensureForward();
  const out = { at: new Date().toISOString(), pkg: PKG };
  const { steps, add } = makeRecorder();
  out.steps = steps;

  const state = async () =>
    JSON.parse(
      await evalJs(`JSON.stringify({href:location.href,token:(window.__qlBridgeToken||''),frames:window.frames.length})`)
    );

  const base = await state();
  add('baseline', { href: base.href, tokenLen: base.token.length, top: topActivity(), frameUrls: await frameUrls() });

  async function tryFrame(id, url, waitMs = 2500) {
    const before = await state();
    await evalJs(`(()=>{const f=document.createElement('iframe');f.id=${JSON.stringify(id)};f.name=${JSON.stringify(id)};f.src=${JSON.stringify(url)};f.style.cssText='width:200px;height:100px';document.documentElement.appendChild(f);return 'added';})()`);
    await sleep(waitMs);
    const after = await state();
    const frames = await frameUrls();
    const top = topActivity();
    let host = '';
    try { host = new URL(url).host; } catch {}
    add(id, {
      target: url,
      mainHrefUnchanged: after.href === before.href,
      tokenUnchanged: after.token === before.token && after.token.length === 32,
      frameInTree: frames.some((f) => (f.name || '') === id || (!!host && (f.url || '').includes(host))),
      frameUrls: frames.map((f) => `${f.url}${f.name ? ' [' + f.name + ']' : ''}`),
      top,
    });
    return { top, after, frames };
  }

  await tryFrame('p1_iframe_trusted_https', 'https://zc.quanlianbao.cn/favicon.ico', 3500);
  await tryFrame('p1_iframe_untrusted_https', 'https://example.com/', 3500);
  await tryFrame('p1_iframe_trusted_http', 'http://zc.quanlianbao.cn/mobile/', 3500);
  await tryFrame('p1_iframe_tel', 'tel:10086', 1500);
  await tryFrame('p1_iframe_mailto', 'mailto:p1test@example.com', 1500);
  await tryFrame('p1_iframe_geo', 'geo:0,0?q=cloudpivot', 1500);
  await tryFrame('p1_iframe_intent', 'intent:#Intent;action=android.intent.action.VIEW;end', 1500);
  await tryFrame('p1_iframe_file', 'file:///sdcard/Download/', 1500);
  await tryFrame('p1_iframe_content', 'content://media/external/images/media/1', 1500);

  // blob iframe
  {
    const before = await state();
    await evalJs(`(()=>{const u=URL.createObjectURL(new Blob(['<h1>p1 blob</h1>'],{type:'text/html'}));window.__p1BlobUrl=u;const f=document.createElement('iframe');f.id='p1_iframe_blob';f.src=u;document.documentElement.appendChild(f);return 'added';})()`);
    await sleep(1500);
    const after = await state();
    add('p1_iframe_blob', { target: 'blob:...', mainHrefUnchanged: after.href === before.href, tokenUnchanged: after.token === before.token && after.token.length === 32, top: topActivity() });
  }

  // final: main SPA still functional (hash route change only, no reload) and no crash
  const finalHref = await evalJs(`location.href`);
  const finalToken = await evalJs(`window.__qlBridgeToken||''`);
  add('final_state', {
    href: finalHref,
    tokenUnchanged: finalToken === base.token,
    top: topActivity(),
    focus: (sh(`dumpsys window 2>/dev/null | grep -E 'mCurrentFocus' | head -1`).trim() || '').replace(/\s+/g, ' '),
    fatalLog: logcatGrep('FATAL EXCEPTION|AndroidRuntime.*quanlian|ANR in com.quanlian', 1200) || 'none',
  });
  saveJson('f05', out);
}

// ---------------- main ----------------
const cmd = process.argv[2] || 'info';
try {
  if (cmd === 'info') await cmdInfo();
  else if (cmd === 'f01') await cmdF01();
  else if (cmd === 'f02') await cmdF02();
  else if (cmd === 'f05') await cmdF05();
  else {
    console.error('unknown command', cmd);
    process.exit(2);
  }
} catch (e) {
  console.error('FAILED:', e && e.stack ? e.stack : e);
  process.exit(1);
}

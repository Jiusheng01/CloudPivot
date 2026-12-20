// WebView-side performance sampling over Chrome DevTools Protocol (debug verification package only).
// Collects, per reload: navigation timing (DNS/TCP/TLS/TTFB/response/DCL/load), FCP, resource load
// summary, duplicate requests, and JS long tasks. Output contains only timings/counts/sanitized URLs
// (no query strings, no tokens, no response bodies, no cookies).
//
// Prerequisite (debug package com.quanlian.office.debug, logged-in or login page):
//   adb -s emulator-5554 forward tcp:9223 localabstract:webview_devtools_remote_<pid>
// Usage:
//   node scripts/testing/perf-webview.mjs --port 9223 --repeats 10 --out artifacts/perf/webview-baseline.json
//   optional: --cold-cache (CDP Network.setCacheDisabled before each reload)

import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import WebSocket from 'ws';

function arg(name, def) {
  const i = process.argv.indexOf('--' + name);
  if (i === -1) return def;
  const v = process.argv[i + 1];
  return (v === undefined || v.startsWith('--')) ? true : v;
}

const PORT = String(arg('port', process.env.CDP_PORT || '9223'));
const REPEATS = parseInt(arg('repeats', '10'), 10);
const OUT = arg('out', 'artifacts/perf/webview-baseline.json');
const COLD_CACHE = !!arg('cold-cache', false);
const SETTLE_MS = parseInt(arg('settle-ms', '1500'), 10);

const getJson = (url) => new Promise((res, rej) => {
  http.get(url, (r) => {
    let b = '';
    r.on('data', (c) => (b += c));
    r.on('end', () => { try { res(JSON.parse(b)); } catch (e) { rej(e); } });
  }).on('error', rej);
});

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function median(vals) {
  const a = vals.filter((v) => typeof v === 'number' && Number.isFinite(v)).sort((x, y) => x - y);
  if (!a.length) return null;
  const m = Math.floor(a.length / 2);
  return a.length % 2 ? a[m] : (a[m - 1] + a[m]) / 2;
}
function p90(vals) {
  const a = vals.filter((v) => typeof v === 'number' && Number.isFinite(v)).sort((x, y) => x - y);
  if (!a.length) return null;
  return a[Math.min(a.length - 1, Math.ceil(0.9 * a.length) - 1)];
}
function stats(vals) {
  const a = vals.filter((v) => typeof v === 'number' && Number.isFinite(v));
  if (!a.length) return null;
  return { n: a.length, min: Math.round(Math.min(...a) * 10) / 10, median: Math.round(median(a) * 10) / 10, p90: Math.round(p90(a) * 10) / 10, max: Math.round(Math.max(...a) * 10) / 10 };
}

// Read-only in-page probe. Returns plain JSON-serializable object.
const PROBE = `(() => {
  const safeUrl = (u) => { try { const x = new URL(u, location.href); return x.origin + x.pathname; } catch (e) { return 'invalid'; } };
  const nav = performance.getEntriesByType('navigation')[0];
  const out = { url: safeUrl(location.href), title: document.title || '', readyState: document.readyState, nav: null, paints: {}, resources: {}, duplicates: [], longTasks: { count: 0, totalMs: 0, maxMs: 0 } };
  if (nav) {
    const sec = (a, b) => (a > 0 && b > 0 && b >= a) ? b - a : null;
    out.nav = {
      dnsMs: sec(nav.domainLookupStart, nav.domainLookupEnd),
      tcpMs: sec(nav.connectStart, nav.connectEnd),
      tlsMs: nav.secureConnectionStart > 0 ? sec(nav.secureConnectionStart, nav.connectEnd) : null,
      ttfbMs: sec(nav.requestStart, nav.responseStart),
      responseMs: sec(nav.responseStart, nav.responseEnd),
      domContentLoadedMs: nav.domContentLoadedEventEnd > 0 ? Math.max(0, nav.domContentLoadedEventEnd - nav.startTime) : null,
      loadMs: nav.loadEventEnd > 0 ? Math.max(0, nav.loadEventEnd - nav.startTime) : null,
      transferSize: nav.transferSize || 0,
      encodedBodySize: nav.encodedBodySize || 0
    };
  }
  for (const p of performance.getEntriesByType('paint') || []) out.paints[p.name] = Math.round(p.startTime * 10) / 10;
  const res = performance.getEntriesByType('resource') || [];
  const byType = {}; let totalTransfer = 0, totalEncoded = 0; const names = new Map(); const slow = [];
  for (const r of res) {
    const t = r.initiatorType || 'other';
    if (!byType[t]) byType[t] = { count: 0, transferSize: 0, durationMs: 0 };
    byType[t].count += 1; byType[t].transferSize += r.transferSize || 0; byType[t].durationMs += r.duration || 0;
    totalTransfer += r.transferSize || 0; totalEncoded += r.encodedBodySize || 0;
    const key = safeUrl(r.name);
    names.set(key, (names.get(key) || 0) + 1);
    slow.push({ url: key, type: t, durationMs: Math.round((r.duration || 0) * 10) / 10, transferSize: r.transferSize || 0 });
  }
  slow.sort((a, b) => b.durationMs - a.durationMs);
  out.resources = { count: res.length, totalTransferSize: totalTransfer, totalEncodedBodySize: totalEncoded, byType, slowest: slow.slice(0, 8) };
  for (const [k, v] of names) if (v > 1) out.duplicates.push({ url: k, count: v });
  out.duplicates.sort((a, b) => b.count - a.count);
  out.duplicates = out.duplicates.slice(0, 10);
  const lt = window.__cpPerfLongTasks || [];
  out.longTasks.count = lt.length;
  out.longTasks.totalMs = Math.round(lt.reduce((s, x) => s + x, 0) * 10) / 10;
  out.longTasks.maxMs = Math.round((lt.reduce((m, x) => Math.max(m, x), 0)) * 10) / 10;
  return out;
})()`;

const LONG_TASK_HOOK = `(() => {
  if (window.__cpPerfHook) return; window.__cpPerfHook = true;
  window.__cpPerfLongTasks = [];
  try {
    const po = new PerformanceObserver((list) => {
      for (const e of list.getEntries()) window.__cpPerfLongTasks.push(e.duration);
    });
    po.observe({ type: 'longtask', buffered: true });
  } catch (e) {}
})();`;

async function main() {
  const pages = await getJson(`http://127.0.0.1:${PORT}/json`);
  const page = pages.find((p) => (p.url || '').includes('zc.quanlianbao.cn')) || pages.find((p) => p.type === 'page') || pages[0];
  if (!page || !page.webSocketDebuggerUrl) throw new Error('no debuggable page found on port ' + PORT);
  const ws = new WebSocket(page.webSocketDebuggerUrl, { perMessageDeflate: false, maxPayload: 64 * 1024 * 1024 });
  await new Promise((res, rej) => { ws.on('open', res); ws.on('error', rej); });
  let id = 0;
  const pending = new Map();
  const events = [];
  ws.on('message', (m) => {
    const d = JSON.parse(m.toString());
    if (d.id && pending.has(d.id)) { pending.get(d.id)(d); pending.delete(d.id); }
    else if (d.method) events.push(d.method);
  });
  const send = (method, params) => new Promise((res) => { const i = ++id; pending.set(i, res); ws.send(JSON.stringify({ id: i, method, params: params || {} })); });
  const evalJs = async (expression) => {
    const r = await send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true, timeout: 30000 });
    if (r.result && r.result.exceptionDetails) throw new Error('evaluate failed: ' + JSON.stringify(r.result.exceptionDetails).slice(0, 300));
    return r.result && r.result.result ? r.result.result.value : undefined;
  };
  const waitFor = async (method, timeoutMs) => {
    const t0 = Date.now();
    while (Date.now() - t0 < timeoutMs) {
      const i = events.indexOf(method);
      if (i !== -1) { events.splice(i, 1); return true; }
      await sleep(50);
    }
    return false;
  };

  await send('Page.enable');
  await send('Network.enable');
  await send('Page.addScriptToEvaluateOnNewDocument', { source: LONG_TASK_HOOK });
  const ver = await send('Browser.getVersion').catch(() => null);

  const runs = [];
  for (let i = 1; i <= REPEATS; i++) {
    await send('Network.setCacheDisabled', { cacheDisabled: COLD_CACHE });
    events.length = 0;
    await send('Page.reload', { ignoreCache: COLD_CACHE });
    const loaded = await waitFor('Page.loadEventFired', 45000);
    await sleep(SETTLE_MS);
    let probe;
    try { probe = JSON.parse(JSON.stringify(await evalJs(PROBE))); } catch (e) { probe = null; }
    runs.push({ run: i, loadEventFired: loaded, probe });
    const n = probe && probe.nav ? probe.nav : {};
    console.log(`  run#${i} load=${loaded} dns=${n.dnsMs ?? '-'} tcp=${n.tcpMs ?? '-'} tls=${n.tlsMs ?? '-'} ttfb=${n.ttfbMs ?? '-'} dcl=${n.domContentLoadedMs ?? '-'} load=${n.loadMs ?? '-'} fcp=${probe && probe.paints ? probe.paints['first-contentful-paint'] ?? '-' : '-'} res=${probe && probe.resources ? probe.resources.count : '-'} dup=${probe ? probe.duplicates.length : '-'} lt=${probe ? probe.longTasks.count : '-'}`);
  }

  const metrics = {
    dnsMs: [], tcpMs: [], tlsMs: [], ttfbMs: [], responseMs: [], domContentLoadedMs: [], loadMs: [], fcpMs: [],
    resourceCount: [], transferSize: [], duplicateGroups: [], longTaskCount: [], longTaskTotalMs: []
  };
  for (const r of runs) {
    const p = r.probe; if (!p) continue;
    if (p.nav) {
      for (const k of ['dnsMs', 'tcpMs', 'tlsMs', 'ttfbMs', 'responseMs', 'domContentLoadedMs', 'loadMs']) {
        if (typeof p.nav[k] === 'number') metrics[k].push(p.nav[k]);
      }
      if (typeof p.nav.transferSize === 'number') metrics.transferSize.push(p.nav.transferSize);
    }
    if (p.paints && typeof p.paints['first-contentful-paint'] === 'number') metrics.fcpMs.push(p.paints['first-contentful-paint']);
    if (p.resources) metrics.resourceCount.push(p.resources.count);
    metrics.duplicateGroups.push(p.duplicates.length);
    metrics.longTaskCount.push(p.longTasks.count);
    metrics.longTaskTotalMs.push(p.longTasks.totalMs);
  }
  const summary = {};
  for (const [k, v] of Object.entries(metrics)) summary[k] = stats(v);
  const outObj = {
    meta: {
      timestamp: new Date().toISOString(), port: PORT, repeats: REPEATS, coldCache: COLD_CACHE, settleMs: SETTLE_MS,
      pageUrlSafe: runs[0] && runs[0].probe ? runs[0].probe.url : null,
      browser: ver && ver.result ? ver.result.product : null
    },
    summary,
    runs: runs.map((r) => ({ run: r.run, loadEventFired: r.loadEventFired, probe: r.probe }))
  };
  fs.mkdirSync(path.dirname(OUT), { recursive: true });
  fs.writeFileSync(OUT, JSON.stringify(outObj, null, 2));
  console.log('== Summary ==');
  for (const [k, s] of Object.entries(summary)) {
    if (s) console.log(`  ${k.padEnd(20)} n=${s.n} min=${s.min} median=${s.median} p90=${s.p90} max=${s.max}`);
  }
  console.log('[OK] saved: ' + OUT);
  ws.close();
}

main().catch((e) => { console.error('[FAIL] ' + (e && e.stack ? e.stack : e)); process.exit(1); });

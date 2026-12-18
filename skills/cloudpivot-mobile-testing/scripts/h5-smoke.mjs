#!/usr/bin/env node
/**
 * 移动端 H5 冒烟测试（普通 Android Chrome UA，非钉钉容器）。
 * 用途：验证 /mobile/ 在普通移动浏览器/WebView 中可加载、登录页可渲染、登录接口行为可观测。
 * 不写入任何凭据到文件/日志；如需登录测试，通过环境变量 TEST_USER / TEST_PWD 传入。
 *
 * 用法：node scripts/testing/h5-smoke.mjs
 * 可选环境变量：BASE_URL（默认 https://zc.quanlianbao.cn）、BROWSER_PATH、HEADFUL=1
 */
import { chromium } from 'playwright-core';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '../..');
const OUT = path.join(ROOT, 'evidence');
const SHOTS = path.join(OUT, 'screenshots');
const RESULTS = path.join(OUT, 'test-results');
fs.mkdirSync(SHOTS, { recursive: true });
fs.mkdirSync(RESULTS, { recursive: true });

const BASE = (process.env.BASE_URL || 'https://zc.quanlianbao.cn').replace(/\/$/, '');
const BROWSER = process.env.BROWSER_PATH || 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe';
const UA = 'Mozilla/5.0 (Linux; Android 13; Pixel 6) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36';
const results = [];
const record = (name, ok, detail) => { results.push({ name, ok, detail, time: new Date().toISOString() }); console.log((ok ? 'PASS' : 'FAIL') + ' | ' + name + ' | ' + detail); };

const browser = await chromium.launch({ executablePath: BROWSER, headless: process.env.HEADFUL !== '1' });
const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, deviceScaleFactor: 2, isMobile: true, hasTouch: true, locale: 'zh-CN', userAgent: UA });
const page = await ctx.newPage();
const consoleErrors = [];
const apiLog = [];
page.on('console', m => { if (m.type() === 'error') consoleErrors.push(m.text().slice(0, 200)); });
page.on('pageerror', e => consoleErrors.push('pageerror: ' + String(e).slice(0, 200)));
page.on('response', async r => {
  const u = r.url();
  if (/\/user\/login\/Authentication\/|\/api\/runtime\/workflow\/get_work_count|\/api\/organization\/user\/info_login/.test(u)) {
    let body = '';
    try { body = (await r.text()).slice(0, 300); } catch {}
    apiLog.push({ status: r.status(), url: u.replace(BASE, ''), body: body.replace(/"(token|code|access_token|refresh_token|password)":"[^"]+"/g, '"$1":"***"') });
  }
});

// 1. 入口可访问
const t0 = Date.now();
const resp = await page.goto(BASE + '/mobile/#/login', { waitUntil: 'domcontentloaded', timeout: 60000 });
record('H5-01 入口 /mobile/ 可访问', resp && resp.status() === 200, 'HTTP ' + (resp ? resp.status() : 'no-response'));

// 2. 登录页渲染（首次加载因 chunk 较多可能较慢，最多等 45s）
let rendered = true;
try {
  await page.waitForSelector('input[type=password]', { timeout: 45000 });
} catch { rendered = false; }
const loadMs = Date.now() - t0;
record('H5-02 登录页渲染（账号+密码输入框）', rendered, '耗时 ' + loadMs + 'ms，URL=' + page.url());
if (rendered) {
  const ph = await page.$$eval('input', els => els.map(e => e.placeholder));
  record('H5-03 登录表单字段', ph.includes('请输入账号') && ph.includes('请输入密码'), JSON.stringify(ph));
  const bodyText = await page.evaluate(() => document.body.innerText.replace(/\s+/g, ' ').slice(0, 200));
  record('H5-04 页面中文与品牌展示', /云枢|登录/.test(bodyText), bodyText);
  await page.screenshot({ path: path.join(SHOTS, 'h5-01-login-page.png') });

  // 3. 可选：使用环境变量中的测试账号验证登录（不打印凭据）
  const user = process.env.TEST_USER, pwd = process.env.TEST_PWD;
  if (user && pwd) {
    const state = await page.evaluate(async ({ user, pwd }) => {
      const root = document.querySelector('#app').__vue__;
      const stack = [root]; let target = null;
      while (stack.length) {
        const vm = stack.pop(); if (!vm) continue;
        if (vm.$data && 'passWord' in vm.$data) target = vm;
        (vm.$children || []).forEach(c => stack.push(c));
      }
      if (!target) return { err: 'login component not found' };
      target.userName = user; target.passWord = pwd; target.loginDisabled = true;
      await target.$nextTick();
      try { await target.login(); return { ok: true }; } catch (e) { return { err: String(e).slice(0, 200) }; }
    }, { user, pwd });
    await page.waitForTimeout(6000);
    const codeResp = apiLog.find(x => x.url.includes('get_code'));
    const token = await page.evaluate(() => !!localStorage.getItem('token'));
    let errcode = null;
    if (codeResp) { try { errcode = JSON.parse(codeResp.body).errcode; } catch {} }
    record('H5-05 测试账号登录（get_code）', !!(codeResp && errcode === 200 && token), 'errcode=' + errcode + ', hasToken=' + token + (codeResp ? ', errmsg=' + (JSON.parse(codeResp.body).errmsg || '') : ''));
    await page.screenshot({ path: path.join(SHOTS, 'h5-02-after-login-attempt.png') });
    if (token) {
      // 登录成功后依次访问工作台/待办并截图
      for (const [name, hash] of [['home', '#/my-instances/workitems'], ['apps', '#/apps'], ['portal', '#/portal-page']]) {
        await page.goto(BASE + '/mobile/' + hash, { waitUntil: 'domcontentloaded', timeout: 60000 });
        await page.waitForTimeout(6000);
        await page.screenshot({ path: path.join(SHOTS, `h5-10-${name}.png`) });
        const txt = await page.evaluate(() => document.body.innerText.replace(/\s+/g, ' ').slice(0, 160));
        record('H5-10 页面 ' + name, txt.length > 0, txt);
      }
    }
  } else {
    record('H5-05 测试账号登录', false, 'SKIPPED：未提供 TEST_USER/TEST_PWD 环境变量');
  }
}

record('H5-06 控制台无致命错误', consoleErrors.length === 0, consoleErrors.slice(0, 5).join(' || ') || '无');

const summary = { generatedAt: new Date().toISOString(), base: BASE, userAgent: UA, results, apiLog, consoleErrors: consoleErrors.slice(0, 20) };
fs.writeFileSync(path.join(RESULTS, 'h5-smoke-result.json'), JSON.stringify(summary, null, 2));
await browser.close();
const failed = results.filter(r => !r.ok && !r.detail.startsWith('SKIPPED'));
console.log(`\nSUMMARY: ${results.filter(r => r.ok).length}/${results.length} passed, failed=${failed.length}`);
process.exit(failed.length ? 1 : 0);

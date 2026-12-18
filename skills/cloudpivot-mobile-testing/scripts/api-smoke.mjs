#!/usr/bin/env node
/**
 * 云枢接口连通性与认证行为冒烟测试（只读为主）。
 * 不输出/不落盘任何 Token、密码、Cookie；仅输出 errcode/errmsg/字段名。
 * 若提供 TEST_USER / TEST_PWD 环境变量，会尝试登录（只读验证用户信息与待办数量，不写业务数据）。
 *
 * 用法：TEST_USER=... TEST_PWD=... node scripts/testing/api-smoke.mjs
 */
import crypto from 'crypto';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '../..');
const OUT = path.join(ROOT, 'evidence', 'test-results');
fs.mkdirSync(OUT, { recursive: true });
const BASE = (process.env.BASE_URL || 'https://zc.quanlianbao.cn').replace(/\/$/, '');
const results = [];
const record = (name, ok, detail) => { results.push({ name, ok, detail, time: new Date().toISOString() }); console.log((ok ? 'PASS' : 'FAIL') + ' | ' + name + ' | ' + detail); };
const safeJson = async (r) => { const t = await r.text(); try { return JSON.parse(t); } catch { return { raw: t.slice(0, 120) }; } };

// 1. 移动端入口
let r = await fetch(BASE + '/mobile/', { redirect: 'follow' });
let body = await r.text();
record('API-01 /mobile/ 入口', r.status === 200 && /id="app"/.test(body), 'HTTP ' + r.status + ', ' + body.length + ' bytes');

// 2. 配置
r = await fetch(BASE + '/mobile/config.js');
body = await r.text();
record('API-02 /mobile/config.js', r.status === 200 && /isMobile:\s*true/.test(body), 'HTTP ' + r.status + ', isMobile=' + /isMobile:\s*true/.test(body));

// 3. RSA 公钥
r = await fetch(BASE + '/user/public/getKey');
let keyRes = await safeJson(r);
record('API-03 /user/public/getKey', r.status === 200 && !!keyRes.key && !!keyRes.index, 'HTTP ' + r.status + ', hasKey=' + !!keyRes.key + ', indexLen=' + (keyRes.index || '').length);

// 4. 未认证访问业务接口应返回 401 + errcode 401
for (const p of ['/api/runtime/workflow/get_work_count', '/api/organization/user/info_login', '/api/runtime/query/list']) {
  r = await fetch(BASE + p);
  const j = await safeJson(r);
  record('API-04 未认证 ' + p, r.status === 401 && j.errcode === 401, 'HTTP ' + r.status + ', errcode=' + j.errcode + ', errmsg=' + (j.errmsg || '').slice(0, 60));
}

// 5. 可选：测试账号登录（只读验证）
const user = process.env.TEST_USER, pwd = process.env.TEST_PWD;
if (user && pwd) {
  const pem = '-----BEGIN PUBLIC KEY-----\n' + keyRes.key.replace(/\s+/g, '').match(/.{1,64}/g).join('\n') + '\n-----END PUBLIC KEY-----\n';
  const enc = crypto.publicEncrypt({ key: pem, padding: crypto.constants.RSA_PKCS1_PADDING }, Buffer.from(pwd)).toString('base64');
  const corpRes = await safeJson(await fetch(BASE + '/user/public/relatedcorp/all_corp_info'));
  const mainCorp = (corpRes.data || []).find(c => c.orgType === 'MAIN') || (corpRes.data || [])[0] || {};
  const redirect = BASE + '/user/login?redirect_uri=' + encodeURIComponent(BASE + '/user/oauth/authorize?client_id=api&response_type=code&scope=read&redirect_uri=' + BASE + '/mobile/oauth');
  r = await fetch(BASE + '/user/login/Authentication/get_code', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ username: user, password: enc, url: redirect, portal: true, index: keyRes.index, corpId: mainCorp.corpId || '', tenantId: '' }) });
  const codeRes = await safeJson(r);
  record('API-05 测试账号登录 get_code', codeRes.errcode === 200 && !!codeRes.code, 'errcode=' + codeRes.errcode + ', errmsg=' + (codeRes.errmsg || '') + ', hasCode=' + !!codeRes.code);
  if (codeRes.code) {
    const qs = new URLSearchParams({ code: codeRes.code, url: BASE + '/user', client_secret: '', client_id: 'api', redirect_uri: BASE + '/mobile/oauth', corpId: mainCorp.corpId || '', tenantId: '' });
    const tok = await safeJson(await fetch(BASE + '/user/login/Authentication/get_token?' + qs));
    const token = tok.data && (tok.data.token || tok.data.access_token);
    record('API-06 code 换 token', !!token, 'errcode=' + tok.errcode + ', dataKeys=' + (tok.data ? Object.keys(tok.data).join(',') : '') + ', hasToken=' + !!token);
    if (token) {
      const H = { Authorization: 'Bearer ' + token };
      const info = await safeJson(await fetch(BASE + '/api/organization/user/info_login', { headers: H }));
      record('API-07 当前用户信息', info.errcode === 0 && !!info.data, 'errcode=' + info.errcode + ', keys=' + (info.data ? Object.keys(info.data).slice(0, 10).join(',') : ''));
      const cnt = await safeJson(await fetch(BASE + '/api/runtime/workflow/get_work_count', { headers: H }));
      record('API-08 待办数量', cnt.errcode === 0, 'errcode=' + cnt.errcode + ', data=' + JSON.stringify(cnt.data).slice(0, 120));
    }
  }
} else {
  record('API-05 测试账号登录 get_code', false, 'SKIPPED：未提供 TEST_USER/TEST_PWD 环境变量');
}

const summary = { generatedAt: new Date().toISOString(), base: BASE, results };
fs.writeFileSync(path.join(OUT, 'api-smoke-result.json'), JSON.stringify(summary, null, 2));
const failed = results.filter(x => !x.ok && !x.detail.startsWith('SKIPPED'));
console.log(`\nSUMMARY: ${results.filter(x => x.ok).length}/${results.length} passed, failed=${failed.length}`);
process.exit(failed.length ? 1 : 0);

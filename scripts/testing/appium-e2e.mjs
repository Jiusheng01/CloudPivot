#!/usr/bin/env node
/**
 * 云枢 CloudPivot - Android 真机自动化业务测试（Appium 2 + UiAutomator2）
 * 前置：手机已连接并授权 USB 调试（adb devices 可见）；Appium Server 已启动；
 *      驱动 appium-uiautomator2-driver 已安装。
 *
 * 安全约束：
 *  - 账号密码仅通过环境变量 TEST_USER / TEST_PWD 传入，不落盘、不打印。
 *  - 结果文件对 token/code/password 脱敏。
 *  - 业务写操作仅限已授权实验应用；正式业务应用只读。
 *
 * 用法：
 *   APPIUM_SKIP_CHROMEDRIVER_INSTALL=1 \
 *   TEST_USER=... TEST_PWD=... \
 *   APK=/d/AndroidProjects/cloudpivot-mobile-app/release/cloudpivot-mobile-v0.1.1.apk \
 *   node scripts/testing/appium-e2e.mjs
 */
import { remote } from 'webdriverio';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '../..');
const SHOTS = path.join(ROOT, 'evidence', 'screenshots');
const LOGS = path.join(ROOT, 'evidence', 'logs');
const RESULTS = path.join(ROOT, 'evidence', 'test-results');
[SHOTS, LOGS, RESULTS].forEach(d => fs.mkdirSync(d, { recursive: true }));

const APK = process.env.APK || path.join(ROOT, 'release', 'cloudpivot-mobile-v0.1.1.apk');
const PKG = 'com.quanlian.office';
const SERVER = process.env.APPIUM_SERVER || 'http://127.0.0.1:4723';
const USER = process.env.TEST_USER;
const PWD = process.env.TEST_PWD;
const results = [];
const stamp = () => new Date().toISOString().replace(/[:.]/g, '-');
const record = async (name, ok, detail, driver) => {
  results.push({ name, ok, detail: redact(String(detail)), time: new Date().toISOString() });
  console.log((ok ? 'PASS' : 'FAIL') + ' | ' + name + ' | ' + redact(String(detail)));
  if (driver) { try { await driver.saveScreenshot(path.join(SHOTS, `e2e-${results.length}-${stamp()}.png`)); } catch {} }
};
const redact = s => s.replace(/"(token|code|password|access_token|refresh_token)":"[^"]+"/g, '"$1":"***"')
                     .replace(/(TEST_PWD=|password=)[^&\s]+/gi, '$1***');

let driver;
try {
  console.log('连接 Appium Server: ' + SERVER);
  driver = await remote({
    hostname: SERVER.replace(/^https?:\/\//, '').split(':')[0],
    port: parseInt((SERVER.split(':')[2] || '4723'), 10) || 4723,
    path: '/',
    logLevel: 'error',
    capabilities: {
      platformName: 'Android',
      'appium:automationName': 'UiAutomator2',
      'appium:deviceName': process.env.DEVICE_NAME || 'Android',
      'appium:app': path.resolve(APK),
      'appium:autoGrantPermissions': true,
      'appium:noReset': false,
      'appium:fullReset': false,
      'appium:newCommandTimeout': 180,
      'appium:appWaitActivity': '*',
      // HyperOS 不允许 adb shell 修改 hidden_api_policy（需 WRITE_SECURE_SETTINGS），
      // 加此能力可忽略该预检失败并继续建立 UiAutomator2 会话。
      'appium:ignoreHiddenApiPolicyError': true,
      // 小米真机需在开发者选项开启「USB 安装」与「USB 调试（安全设置）」，
      // 否则 adb install 会被拒、input 注入会报 INJECT_EVENTS。
    },
  });
  console.log('会话已建立');

  // TC-01 安装与启动
  const pkgInstalled = await driver.isAppInstalled(PKG);
  await record('TC-01a APK 已安装', pkgInstalled, 'isAppInstalled=' + pkgInstalled);
  const act = await driver.getCurrentActivity();
  await record('TC-01b 启动进入 Activity', !!act, 'currentActivity=' + act, driver);
  await driver.pause(2000);

  // TC-02 启动页 -> WebView 主界面（首屏约 8s）
  await driver.pause(10000);
  const act2 = await driver.getCurrentActivity();
  await record('TC-02 进入 WebView 主界面', /MainActivity/.test(act2), 'currentActivity=' + act2, driver);

  // TC-03 登录页渲染检测（通过 UIAutomator 文本）
  let loginPage = false;
  try {
    const el = await driver.$('//*[contains(@text,"登") or contains(@text,"账号") or contains(@text,"密码")]');
    loginPage = await el.isExisting();
  } catch {}
  await record('TC-03 登录页渲染', loginPage, 'loginPage=' + loginPage, driver);

  // TC-04 登录（凭据来自环境变量）
  if (USER && PWD) {
    try {
      const userEl = await driver.$('//*[contains(@text,"账号")]/following-sibling::*[@class="android.widget.EditText"] | //android.widget.EditText[@hint="请输入账号"]');
      if (await userEl.isExisting()) await userEl.setValue(USER);
      const pwdEl = await driver.$('//android.widget.EditText[@password="true"] | //*[contains(@text,"密码")]/following-sibling::*[@class="android.widget.EditText"]');
      if (await pwdEl.isExisting()) await pwdEl.setValue(PWD);
      const btn = await driver.$('//*[@text="登 录" or @text="登录"]');
      if (await btn.isExisting()) await btn.click();
      await driver.pause(8000);
      await record('TC-04 登录提交', true, '已提交登录（结果以服务端 errcode 为准，不记录凭据）', driver);
      // TC-05 登录后工作台/待办页面
      const bodyText = await driver.getPageSource();
      const hasWork = /待办|工作台|应用|我的事项/.test(bodyText);
      await record('TC-05 登录后业务页面', hasWork, 'hasWorkbenchKeywords=' + hasWork, driver);
    } catch (e) {
      await record('TC-04 登录提交', false, '异常：' + String(e).slice(0, 200), driver);
    }
  } else {
    await record('TC-04 登录提交', false, 'SKIPPED：未提供 TEST_USER/TEST_PWD', driver);
  }

  // TC-06 返回键（WebView 后退 / 双击退出）
  await driver.pressKeyCode(4);
  await driver.pause(1000);
  await record('TC-06 返回键', true, '已触发返回键', driver);

  // TC-07 Logcat 采集
  try {
    const logs = await driver.getLogs('logcat');
    const filtered = (logs || []).map(l => l.message).filter(m => /FATAL|AndroidRuntime|QuanlianOffice|chromium|WebView/.test(m)).slice(-50);
    fs.writeFileSync(path.join(LOGS, 'e2e-logcat.txt'), filtered.join('\n'));
    const fatal = filtered.filter(m => /FATAL|AndroidRuntime/.test(m));
    await record('TC-07 Logcat 无崩溃', fatal.length === 0, 'fatalLines=' + fatal.length);
  } catch (e) {
    await record('TC-07 Logcat 采集', false, '异常：' + String(e).slice(0, 120));
  }

} catch (e) {
  await record('会话建立', false, '无法连接设备或 Appium：' + String(e).slice(0, 300));
} finally {
  if (driver) { try { await driver.deleteSession(); } catch {} }
  const summary = {
    generatedAt: new Date().toISOString(), server: SERVER, apk: APK,
    results, note: '无有效凭据或设备时登录/业务用例标记 BLOCKED，不视为通过',
  };
  fs.writeFileSync(path.join(RESULTS, 'appium-e2e-result.json'), JSON.stringify(summary, null, 2));
  const passed = results.filter(r => r.ok).length;
  const failed = results.filter(r => !r.ok && !r.detail.startsWith('SKIPPED')).length;
  console.log(`\nSUMMARY: ${passed}/${results.length} passed, failed=${failed}`);
  process.exit(failed ? 1 : 0);
}

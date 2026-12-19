#!/usr/bin/env node
/**
 * Appium + UiAutomator2 快速能力探测（不重装 APK，仅建立会话并尝试交互）。
 * 用法：node scripts/testing/appium-probe.mjs
 */
import { remote } from 'webdriverio';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '../..');
const SHOTS = path.join(ROOT, 'evidence', 'screenshots');
fs.mkdirSync(SHOTS, { recursive: true });

const log = (...a) => console.log(...a);
let driver;
try {
  driver = await remote({
    hostname: '127.0.0.1',
    port: 4723,
    path: '/',
    logLevel: 'error',
    connectionRetryTimeout: 180000,
    connectionRetryCount: 1,
    capabilities: {
      platformName: 'Android',
      'appium:automationName': 'UiAutomator2',
      'appium:deviceName': '5ac0e127',
      'appium:udid': '5ac0e127',
      'appium:appPackage': 'com.quanlian.office',
      'appium:appActivity': '.SplashActivity',
      'appium:noReset': true,
      'appium:autoGrantPermissions': true,
      'appium:newCommandTimeout': 120,
      'appium:uiautomator2ServerInstallTimeout': 120000,
      'appium:uiautomator2ServerLaunchTimeout': 120000,
      'appium:ignoreHiddenApiPolicyError': true,
    },
  });
  log('SESSION_OK');
  const act = await driver.getCurrentActivity();
  log('currentActivity=' + act);
  // 获取页面源，统计文本节点
  const src = await driver.getPageSource();
  log('pageSourceLen=' + src.length);
  const texts = [...src.matchAll(/text="([^"]{1,40})"/g)].map(m => m[1]).filter(Boolean).slice(0, 40);
  log('texts=' + JSON.stringify(texts));
  await driver.saveScreenshot(path.join(SHOTS, 'appium-probe-01.png'));
  log('screenshot_saved');

  // 尝试点击工具栏「刷新」按钮（resource-id action_refresh）
  try {
    const refresh = await driver.$('id=com.quanlian.office:id/action_refresh');
    const exists = await refresh.isExisting();
    log('refresh_btn_exists=' + exists);
    if (exists) {
      await refresh.click();
      log('CLICK_OK');
      await driver.pause(1500);
      await driver.saveScreenshot(path.join(SHOTS, 'appium-probe-02-after-click.png'));
    }
  } catch (e) {
    log('CLICK_FAIL=' + String(e).slice(0, 300));
  }

  // 尝试按返回键
  try {
    await driver.pressKeyCode(4);
    log('BACK_OK');
    await driver.pause(800);
    await driver.saveScreenshot(path.join(SHOTS, 'appium-probe-03-after-back.png'));
  } catch (e) {
    log('BACK_FAIL=' + String(e).slice(0, 300));
  }
} catch (e) {
  log('SESSION_FAIL=' + String(e).slice(0, 600));
} finally {
  if (driver) { try { await driver.deleteSession(); } catch {} }
  process.exit(0);
}

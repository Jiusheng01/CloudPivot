# 真机测试报告（DEVICE-TEST-REPORT）

> 设备：Xiaomi 15（24129PN74C，`dada`），Android 17（API 37），屏幕 1200×2670（density 520），WebView 158.x，ADB 序列号 `5ac0e127`（USB）。
> 方法：ADB 覆盖安装（`adb install -r`）、`am start`、`input tap`/`keyevent`、`screencap`、`uiautomator dump`、`logcat`/`dumpsys package`；授权会话接口验证通过 debug 验证包的 WebView 调试通道（CDP，只读 GET）。
> 凭据：**未向任何文件/命令写入凭据**；登录由用户本人在手机 APP 内手动完成（正式版与 `com.quanlian.office.debug` 验证包各一次）。
> 报告对象：**v0.2.1**（单 H5 容器）。v0.3.0 真机回归见 `docs/visual-review.md` 与 `docs/test-report.md` 第 14 节；v0.2.0 原生 5 标签测试记录保留在文末历史章节（已被回退）。

## 1. v0.2.1 结果总览

| 用例 | 结果 | 证据 |
|---|---|---|
| N-01 覆盖安装（v0.2.0 → v0.2.1，同证书） | PASS | `adb install -r`；`dumpsys package com.quanlian.office` → versionName=0.2.1 versionCode=6 |
| N-02 用户手动登录（官方 H5 登录页） | PASS（用户确认） | 登录后 `01-home.png`：门户首页，已登录态；凭据未经过开发工具 |
| N-03 单导航：无原生底部导航，仅 H5 底部 4 标签 | PASS | `01-home.png`、`10-r2-home.png`、`ui-home.xml`：仅 H5 底栏（首页/流程中心/应用列表/设置） |
| N-04 登录后门户首页（r2 重装后） | PASS | `10-r2-home.png` |
| N-05 应用列表（H5 `#/apps`） | PASS | `02-apps-tab.png`：默认/众创两分组，应用「机械租赁项目管理」 |
| N-06 顶部工具栏菜单（扫一扫/刷新/设置/关于） | PASS | `11-r2-menu.png`、`ui-menu.xml` |
| N-07 设置页（原生） | PASS | `12-r2-settings.png`、`ui-settings.xml`：版本显示 0.2.1 |
| N-08 返回键回首页 | PASS | `13-r2-back-home.png` |
| N-09 H5 二级页（应用详情）独立打开、无 H5 底部导航 | PARTIAL | `14-r2-app-detail.png`、`15-r2-app-detail-loaded.png`：工具栏标题为应用名、无 H5 底栏；**内容区观察为空，原因未确认** |
| N-10 清除会话 → 回登录页（debug 验证包，同源代码） | PASS | `20-debug-home.png` → `21-debug-settings.png` → `22-debug-confirm.png`（确认弹窗）→ `23-debug-after-logout.png`（官方登录页，显示「当前组织 美霖创服｜切换组织」） |
| N-11 清除会话 → 回登录页（正式版直接验证） | 未执行 | 会清除用户当前已登录会话，需用户重新手动登录；同源代码路径已在 debug 包验证。见「已知问题」 |
| N-12 无崩溃 / 无 ANR | PASS | `logcat -b crash -d` 无记录；测试结束 `dumpsys package` 正常 |
| N-13 登录后业务接口只读验证（经 debug 包 CDP） | PASS（单账号 L4） | 4 波 27 个接口，见 `docs/research/api-validation/API-VALIDATION-REPORT.md` |
| N-14 多账号/多组织隔离（L5） | NOT RUN（BLOCKED） | 需第二普通账号 + 第二组织授权，见 `ORGANIZATION-ISOLATION-REPORT.md` |
| N-15 写操作（在授权隔离实验应用内） | NOT RUN（BLOCKED） | 需授权实验应用 + 测试账号 |

## 2. 关键过程记录

### 2.1 登录与会话（N-02）

- 正式版 v0.2.1 启动显示官方登录页（「欢迎使用奥哲·云枢」「当前组织 美霖创服」），由用户在手机上手动登录成功，进入门户首页（`01-home.png`）。
- 验证原则遵守：**不凭页面标题/URL/Cookie 判断登录成功**；以页面实际进入已登录门户（含 H5 底部 4 标签与业务数据）为页面级证据；接口级证据以 `GET /api/organization/user/info_login` 返回 `errcode=0`、`data.admin=false` 为准（见 `AUTH-SESSION-VALIDATION.md`）。
- 验证包 `com.quanlian.office.debug`（label「云枢·验证」，`applicationIdSuffix .debug`，开启 WebView 调试）由用户再次手动登录，作为 CDP 只读接口验证的会话载体；验证结束后在设置页清除会话并登出（`23-debug-after-logout.png`）。

### 2.2 双导航消除（N-03 ~ N-08）

- v0.2.0 的底部 5 标签（首页/工作台/待办/通讯录/我的）已全部消失；真机截图仅见 H5 自带的底部 4 标签，页面顶部为原生工具栏（标题随 H5 页面标题变化 + 扫一扫/刷新/更多）。
- 应用列表页可见 2 个分组与 1 个应用卡片，说明登录态下 H5 运行正常。
- 设置页（原生 `SettingsActivity`）版本为 0.2.1，与 `dumpsys package` 一致。
- 应用详情（`#/app-item/...`）由 H5 路由打开，页面无 H5 底部导航——满足"业务详情不重复显示一级导航"，但内容区在截图中为空，原因未确认（见已知问题 2）。

### 2.3 清除会话联动（N-10）

1. debug 验证包首页（`20-debug-home.png`，已登录）。
2. 打开设置页（`21-debug-settings.png`）→ 点击「退出登录并清除会话」→ 弹出确认框（`22-debug-confirm.png`）。
3. 确认 → `clearSession()`（`removeAllCookies` + `flush` + `WebStorage.deleteAllData`）→ `setResult(RESULT_SESSION_CLEARED)` → 主界面 `settingsLauncher` 回调：`clearHistory` + `clearCache(false)` + `loadStartPage()`。
4. 结果：回到官方登录页，顶部可见「当前组织 美霖创服｜切换组织」（`23-debug-after-logout.png`）；无崩溃。

### 2.4 接口只读验证（N-13）

- 方式：`adb forward tcp:9223 localabstract:webview_devtools_remote_<pid>` → CDP WebSocket（node `ws`）→ `Runtime.evaluate` 在页面上下文 `fetch`（只读 GET）。
- Token 仅在页面内存读取 `localStorage.getItem('token')` 组 `Authorization: Bearer` 头；不落盘原始响应，只保存 HTTP 状态 / errcode / errmsg / 响应结构摘要（键名、类型、长度、计数）。
- 关键发现：实际业务接口 URL 为 `/api` + 模块路径（`/api/api/runtime/...`）；多个列表接口必须 `isMobile=true`。详见 `AUTH-SESSION-VALIDATION.md` 与 `API-VALIDATION-REPORT.md`。

## 3. 已知问题与限制（v0.2.1）

1. **正式版清除会话联动未直接复测（N-11）**：代码与 debug 包完全同源，debug 包已实测通过；正式版复测会清掉用户当前会话，需用户接受重新登录后再执行。
2. **H5 应用详情页内容区为空（N-09）**：`14-r2-app-detail.png` / `15-r2-app-detail-loaded.png` 中工具栏标题与应用名正确、H5 底部导航已隐藏，但内容区未渲染出可辨识内容。可能原因：H5 应用详情路由依赖会话内数据/异步 chunk 加载较慢/该应用在移动端无可用内容。**未确认，不作为通过项**；后续用 CDP 检查该路由 DOM 与网络请求定位。
3. **多账号/多组织隔离（L5）未验证**：当前仅有单个普通账号（`admin=false`）+ 单组织，无法证明跨部门/跨组织数据隔离；通讯录类功能保持 BLOCKED。
4. **写操作未验证**：未在授权隔离实验应用内执行表单提交/审批等写操作。
5. 首次加载官方 H5 约 8~12s（公网 Cloudflare 链路），25s 超时兜底继承 v0.1.1。
6. 断网/恢复、横竖屏、后台切换、进程重启保持登录未在本轮复测（沿用 v0.1.x 结论，列入后续回归）。

---

## 附录：v0.2.0 真机测试记录（历史，已回退）

被测包 `release/cloudpivot-mobile-v0.2.0.apk`（0.2.0 / 5，SHA256 `10bf50c0…af1fc9d7`）。当时验证：覆盖安装、冷启动至登录页、底部 5 标签渲染与切换、工作台/待办标签加载（未登录跳登录页）、通讯录未开放占位页、原生「我的」、设置、清缓存、退出登录确认→状态刷新→回登录页、返回键回首页、无崩溃；登录后业务 BLOCKED（B-01）。

v0.2.1 方向纠偏后该实现整体回退：双导航（原生 5 标签 + H5 底部 4 标签并存）不符合"唯 一套一级导航"要求；通讯录无已验证能力支撑仅为占位页。原实现保留在分支 `backup/v0.2.0-snapshot`。

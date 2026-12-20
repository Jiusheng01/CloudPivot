# 当前架构（CURRENT_ARCHITECTURE）

> 审计对象：`cloudpivot-mobile-app` master（**v0.3.0**，0.3.0(7)，单 H5 容器）。更新：2026-12-20（P0 工程审计）。
> 方法：只读源码审读 + 交叉核对 `docs/audit/*`（CURRENT-ARCHITECTURE / FEATURE-INVENTORY / SECURITY-AUDIT / APK-*）。
> 历史：v0.2.0 原生 5 标签 + 多标签 WebView 已回退（分支 `backup/v0.2.0-snapshot`，`598228e`）；v0.3.0 为品牌/UI 重构（`b1837d4`），架构不变。

## 1. 架构定位

Kotlin + Android 单 WebView 容器（方案 A）：业务复用官方云枢移动端 H5（`https://zc.quanlianbao.cn/mobile/`，hash 路由），不重写表单/流程引擎。原生壳仅提供品牌工具栏、加载/错误态、文件选择/拍照、下载、扫码、设置与返回键协调。

```
UI 壳层     MainActivity（单 WebView）+ MaterialToolbar + 加载/错误/重试态
              ├─ 工具栏 → 扫一扫 / 刷新 / 设置（SettingsActivity）/ 关于（AboutActivity）
              └─ settingsLauncher ← RESULT_SESSION_CLEARED → 清历史/缓存 + 重载入口
原生能力    FileChooser/相机 · DownloadManager · Blob 桥（CloudPivotDownload.saveBase64）· ZXing 扫码 · URL 白名单 · 严格 TLS · 网络监听 · 返回键
业务层      云枢官方 H5（登录、门户、流程、应用、表单/审批/台账/报表/AI），H5 底部 4 标签为唯一一级导航
安全边界    严格 TLS · 禁明文 · 最小权限 4 项 · 最小 JS 桥 · 外链白名单 · Release 关 WebView 调试
```

## 2. 组件拓扑

| 组件 | 角色 | 关键位置 |
|---|---|---|
| `App` | 进程入口；WebView 调试按 BuildConfig.DEBUG | `App.kt:6-11` |
| `SplashActivity` | 品牌启动页（600ms，无网络） | `SplashActivity.kt:18-47` |
| `MainActivity` | 核心壳（WebView + 全部原生能力 + 状态机） | `MainActivity.kt:64-833` |
| `SettingsActivity` | 服务器(仅 https)/清缓存/退出清会话/关于 | `SettingsActivity.kt:22-106` |
| `AboutActivity` | 版本/服务器/产品与安全声明 | `AboutActivity.kt:9-17` |
| `scan.ScanActivity` | ZXing CaptureActivity 定制 | `ScanActivity.kt:16-46` |
| `scan.ScanViewfinderView` | 自绘取景框/光波动画 | `ScanViewfinderView.kt:30-156` |
| `util.AppPrefs` | 服务器地址存储 + 可信域名判定 | `AppPrefs.kt:10-52` |
| `util.NetworkMonitor` | 网络可达监听 | `NetworkMonitor.kt:12-53` |

依赖关系：全部 Activity 依赖 `AppPrefs`；`MainActivity` 依赖 `NetworkMonitor`、`scan.ScanActivity`、`SettingsActivity`（ActivityResult）、`AboutActivity`；`ScanActivity` 依赖 `ScanViewfinderView`。详见 `docs/audit/PROJECT_AUDIT.md` 第 3 节 mermaid 图。

## 3. 数据流

```
启动 Splash(600ms) → MainActivity.onResume
  → loadStartPage(): AppPrefs.startUrl() = https://{server}/mobile/
  ├─ 未登录 → H5 #/login（官方登录页，RSA 加密；会话存 WebView localStorage+Cookie）
  └─ 已登录 → H5 门户（底部 4 标签：首页/流程中心/应用列表/设置）
工具栏操作：
  ├─ 扫一扫 → ScanActivity(ZXing) → 结果仅可信 https 加载
  ├─ 刷新 → webView.reload() / retryLoad()
  ├─ 设置 → SettingsActivity
  │    ├─ 保存服务器 → onResume 检测变更 → loadStartPage()
  │    └─ 退出登录并清除会话 → RESULT_SESSION_CLEARED → clearHistory+clearCache(false)+loadStartPage()
  └─ 关于 → AboutActivity
错误路径：
  onReceivedError/HttpError/SSL/超时/断网 → 原生错误页 → 重试 / 网络恢复自动重载
  onRenderProcessGone → recreate()
结束：onDestroy → removeJavascriptInterface + stopLoading + destroy
```

## 4. 生命周期与状态机

- **Activity 生命周期**：
  - `onStart/onStop`：`NetworkMonitor.start()/stop()`（`MainActivity.kt:798-806`）；
  - `onPause`：`webView.onPause()` + `CookieManager.flush()`（`808-812`）；
  - `onResume`：`webView.onResume()` + 服务器变更检测重载（`814-822`）；
  - `onDestroy`：取消 watchdog、移除 JS 桥、`stopLoading`、`destroy()`（`824-833`）。
- **不重建**：`configChanges="orientation|screenSize|keyboardHidden|screenLayout|smallestScreenSize|uiMode"`（`AndroidManifest.xml:38`）+ `launchMode=singleTask`（`:40`）。
- **加载状态机**：初始加载（`loadingView`）→ 慢加载提示（4.5s）→ 25s 超时错误页；`onPageFinished` 收起加载态（失败不覆盖错误页，`MainActivity.kt:291-302`）；错误态隐藏 WebView 防自带错误页叠加（`749-775`）。
- **工具栏状态**：按 URL/标题判断登录页/门户首页/业务页/错误态，切换返回箭头/品牌导航与扫一扫可见性（`420-457`）。

## 5. WebView 与原生交互

| 方向 | 机制 | 说明 |
|---|---|---|
| 原生→H5 | `loadUrl` / `reload` / `goBack` / `evaluateJavascript`（幂等兼容 shim） | shim：补 viewport、禁长按菜单、登录 input 补发 change（`MainActivity.kt:652-685`） |
| H5→原生 | `onShowFileChooser`（上传）、`setDownloadListener`（下载）、`@JavascriptInterface CloudPivotDownload.saveBase64`（Blob 下载）、`onPermissionRequest`（相机采集） | 桥面最小化，均有域名/大小/权限限制（`SECURITY_AUDIT.md` §2） |
| URL 导航 | `shouldOverrideUrlLoading` → `handleUri` 白名单（可信 https 内载、http 升 https、危险 scheme 拦截、外链交系统） | `MainActivity.kt:276-279,499-531` |
| 会话 | Cookie/localStorage 由系统 WebView 管理，原生零接触 | `AUTH_RESEARCH.md` §2 |

**已知交互问题（inferred）**：
1. **拍照上传 FileProvider 路径不匹配**（`MainActivity.kt:475` 落盘 `externalCacheDir/camera/`，`file_paths.xml:3-4` 只注册 `external-files-path camera/` 与 `cache-path shared/`）→ `getUriForFile` 抛异常被静默吞掉，相机入口可能不可用。待真机核实。
2. **Android ≤9 Blob 下载不申请存储权限**（`MainActivity.kt:630-634`）→ 未授权时失败。
3. `setSupportMultipleWindows(false)`（`:261`）与 `javaScriptCanOpenWindowsAutomatically=true`（`:260`）并存，`window.open` 实际无效（意图是防弹窗，可简化）。

## 6. 版本与工程配置

- v0.3.0 / versionCode 7；`compileSdk=targetSdk=34`、`minSdk=24`；Java/Kotlin 17；AGP 8.4.2 / Kotlin 1.9.24 / Gradle 8.7；签名 v2 内部测试证书（`release/version-info.json`）。详见 `docs/audit/DEPENDENCY_INVENTORY.md`。
- 依赖 7 项 AndroidX/Material/ZXing；`androidx.webkit:webkit:1.11.0` 为死依赖（无 import）。

## 7. 技术债摘要（详见 docs/audit/TECHNICAL-DEBT.md）

- **P1**：L5 多账号/多组织隔离未验证（TD-01）；写操作未验证（TD-02）；应用详情页内容区为空原因未定位（TD-03）；正式版清会话复测待安排（TD-04）；原生首页聚合数据与当前用户/组织展示未实现（TD-05/06）。
- **P2**：无自动化真机回归（TD-07）；`MainActivity` 职责过重待拆分（TD-08）；无单测/lint 门禁（TD-09）；断网/旋转/后台/进程重启回归覆盖不足（TD-10）；原生登录态判定缺权威来源（TD-11）。
- **本轮新增（2026-12-20）**：拍照上传 FileProvider 路径不匹配；Android ≤9 Blob 下载权限缺口；原生退出不调用服务端 logout；`androidx.webkit` 死依赖；`session_expired` 未用字符串。

## 8. 结论

架构与 v0.2.1 基线一致（单 H5 容器），v0.3.0 仅品牌/UI/登录输入体验变更，安全基线未动。当前最高优先级动作：真机复测「拍照上传」链路确认 FileProvider 缺陷并修复；验证原生退出后的服务端会话行为；清理死依赖与未用资源。

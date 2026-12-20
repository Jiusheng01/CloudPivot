# 工程审计（PROJECT_AUDIT）

> 审计对象：`cloudpivot-mobile-app` 当前 master（**v0.3.0**，`com.quanlian.office` 0.3.0(7)）。
> 审计方式：**只读源码审读**（Kotlin / Manifest / 布局 / Gradle），未构建、未运行、未做 Git 变更。所有「代码推断」项均已标注，需真机核实。
> 证据标签：`observed`（源码直接确认）/ `inferred`（代码推断）/ `unverified`（未验证）/ `待核实`。

## 1. 工程快照

| 项 | 值 | 来源 |
|---|---|---|
| 工程名 | cloudpivot-mobile-app | `settings.gradle:20` |
| 包名 / namespace | `com.quanlian.office` | `app/build.gradle:6,17` |
| 版本 | 0.3.0 (versionCode 7) | `gradle.properties:16-17` |
| 应用名 | 云枢 / 云枢 CloudPivot / CloudPivot | `strings.xml:5-7`；`gradle.properties:15`（`\u4e91\u67a2`） |
| compileSdk / targetSdk / minSdk | 34 / 34 / 24 | `app/build.gradle:18,22-23` |
| 默认服务器 | `https://zc.quanlianbao.cn` | `gradle.properties:18` |
| 默认入口 | `/mobile/` | `gradle.properties:19` |
| 架构定位 | Kotlin + Android 单 WebView 容器；业务复用官方云枢移动端 H5 | `MainActivity.kt:59-63` |
| 自带源码顶层类 | 8 个（App、SplashActivity、MainActivity、SettingsActivity、AboutActivity、scan.ScanActivity、scan.ScanViewfinderView、util.AppPrefs、util.NetworkMonitor，其中 App 与 BuildConfig 为壳） | `app/src/main/java/com/quanlian/office/` |

## 2. 组件职责清单

| 组件 | 职责 | 关键代码位置 |
|---|---|---|
| `App` | Application 壳；按 `BuildConfig.DEBUG` 开启 WebView 调试（Release 关闭） | `App.kt:7-11` |
| `SplashActivity` | 启动页；无网络请求；600ms 后转 MainActivity；处理 Android 12+ 系统启动页衔接 | `SplashActivity.kt:27-41`（`goNext` 20-25） |
| `MainActivity` | 单 H5 容器核心：WebView 配置、加载/错误/超时态、工具栏、URL 白名单、文件选择/拍照、DownloadManager、Blob 下载 JS 桥、扫码/设置/关于入口、返回键协调、网络监听、会话清理联动 | `MainActivity.kt:161-174`（onCreate） |
| `SettingsActivity` | 服务器地址（仅 HTTPS）修改、清缓存、退出登录并清除会话（`RESULT_SESSION_CLEARED=100` 回传主界面）、关于入口、版本展示 | `SettingsActivity.kt:31-61`；`26`（常量） |
| `AboutActivity` | 关于页：版本、当前服务器地址展示 | `AboutActivity.kt:9-17` |
| `scan.ScanActivity` | ZXing `CaptureActivity` 子类；替换内容布局与取景样式；方向跟随设备 | `ScanActivity.kt:16-46` |
| `scan.ScanViewfinderView` | 自定义取景框：遮罩 + 四角框 + 绿色光波动画；隐藏 Possible Result Points | `ScanViewfinderView.kt:30-156` |
| `util.AppPrefs` | 服务器地址存储（SharedPreferences）、入口 URL 拼接、HTTPS 校验/规范化、可信域名判定 | `AppPrefs.kt:10-52` |
| `util.NetworkMonitor` | 网络可达性监听（错误页自动重试用） | `NetworkMonitor.kt:12-53` |

## 3. 依赖关系图

```mermaid
graph TD
    App[App.kt] -->|Application 初始化| DBG[WebContentsDebuggingEnabled per BuildConfig.DEBUG]
    LAUNCHER[系统 Launcher] --> Splash[SplashActivity]
    Splash -->|Intent, 600ms| Main[MainActivity]
    Main -->|菜单/工具栏| Set[SettingsActivity]
    Main -->|菜单/工具栏| About[AboutActivity]
    Main -->|ScanContract| ScanAct[scan.ScanActivity]
    Main -->|配置服务器/域名/入口| Prefs[util.AppPrefs]
    Main -->|网络监听| NW[util.NetworkMonitor]
    Set -->|修改服务器地址| Prefs
    Set -->|RESULT_SESSION_CLEARED| Main
    About --> Prefs
    ScanAct --> ZX[ZXing: DecoratedBarcodeView / CaptureManager]
    ScanAct --> VF[scan.ScanViewfinderView]
    Main --> WV[WebView 单实例]
    WV -->|加载| H5[官方云枢 H5: https://{server}/mobile/]
    WV -->|文件选择回调| FileChooser[ACTION_GET_CONTENT + 相机 FileProvider]
    WV -->|DownloadListener| DM[DownloadManager 携带 UA+Cookie]
    WV -->|JS 桥 CloudPivotDownload| Bridge[saveBase64 Blob 保存]
    WV -->|WebViewClient/ChromeClient| SEC[严格TLS/URL白名单/错误页]
    Main -->|configChanges 不重建| Cfg[orientation/screenSize/uiMode...]
```

## 4. WebView 实现细节

- **单实例**：`MainActivity` 布局中唯一 `WebView`（`activity_main.xml:46-51`），`launchMode=singleTask`（`AndroidManifest.xml:40`），`configChanges` 覆盖旋转/深浅色/键盘等避免重建（`AndroidManifest.xml:38`）。
- **配置**（`MainActivity.kt:245-270`）：`javaScriptEnabled=true`、`domStorageEnabled=true`、`databaseEnabled=true`、`allowFileAccess=false`、`allowContentAccess=true`、`MIXED_CONTENT_NEVER_ALLOW`、`javaScriptCanOpenWindowsAutomatically=true` **但** `setSupportMultipleWindows(false)`（`261`）——两者矛盾，`window.open()` 实际不会弹窗；`mediaPlaybackRequiresUserGesture=true`；UA 追加 `CloudPivot/{version}`（`265`）。
- **Cookie**（`267-270`）：`setAcceptCookie(true)`，**拒绝第三方 Cookie** `setAcceptThirdPartyCookies(webView, false)`。
- **加载/错误态**（`688-775`）：首屏加载态（4.5s 慢提示、25s 超时兜底，`100-110`、`113-117`）、断网/不可达/超时/SSL/5xx 分类错误页、错误态隐藏 WebView 并 `stopLoading()`（`749-775`）、`onRenderProcessGone` 走 `recreate()`（`360-365`）。
- **兼容性注入**（`652-685`）：`onPageFinished` 注入幂等脚本——补 viewport、禁长按菜单、登录输入框补发 `change` 事件、拦截 `a[download]` blob: 下载转 JS 桥。
- **生命周期**：`onPause/onResume` 驱动 WebView 与 `CookieManager.flush()`（`808-822`）；`onDestroy` 移除 JS 接口 + `stopLoading` + `destroy`（`824-833`）。
- **潜在问题**：`destroy()` 前未将 WebView 从父容器 detach（常规防泄漏建议），当前 Activity 整体销毁场景风险低，属惯例问题；`onPageFinished` 每次全量重注入两个 shim 脚本（幂等），开销小但非必要。

## 5. 登录流程（原生壳口径）

- 原生**不实现登录页、不调用任何 `/api` 认证接口、不读写 Token/Cookie**（`MainActivity.kt:59-63` 明确设计约束）。
- 未登录：H5 加载 `/mobile/` 后重定向至 `#/login` 官方登录页（账号密码 RSA 加密，前端 JSEncrypt，见 `AUTH-RESEARCH.md`）。
- 会话载体：WebView `localStorage`（`token/refresh_token/expireTime/corpId`）+ Cookie + `sessionStorage.user`，全部由系统 WebView 私有目录管理。
- 退出：① H5 内退出按钮 → `POST /user/logout`（服务端销会）；② 原生设置「退出登录并清除会话」→ **仅清本地** Cookie/WebStorage（`SettingsActivity.kt:93-104`）→ 主界面清历史/缓存并重载入口（`MainActivity.kt:152-158`）。**②不调用服务端 logout，服务端 Token 是否吊销未验证**（`待核实`）。
- 登录态判定：原生无权威来源，工具栏仅凭 URL/标题推断「登录页」（`MainActivity.kt:429`）；接口验证口径为 `GET /api/api/organization/user/info_login` errcode=0（详见 `AUTH-RESEARCH.md`）。

## 6. Cookie 管理

| 环节 | 实现 | 位置 |
|---|---|---|
| 启用 | `setAcceptCookie(true)`；拒绝第三方 Cookie | `MainActivity.kt:267-270` |
| 落盘 | 系统 WebView 私有目录；`onPause` 时 `flush()` | `MainActivity.kt:810` |
| 下载携带 | DownloadManager 仅取目标 URL 对应 Cookie 加请求头 | `MainActivity.kt:576` |
| 清除 | `removeAllCookies(null)` + `flush()` + `WebStorage.deleteAllData()` | `SettingsActivity.kt:95-97` |
| 影响面 | 仅可信域名页面可读写（URL 白名单 + 仅加载可信 host） | `MainActivity.kt:502-518` |

## 7. 文件上传 / 下载

- **上传（H5 表单）**：`onShowFileChooser`（`MainActivity.kt:378-389`）→ `ACTION_GET_CONTENT`（`*/*`，按 accept 过滤 MIME、多选支持）（`459-495`）；相机拍照经 FileProvider 临时授权（`473-488`）。
  - **发现（代码推断，`待核实`）**：拍照落盘目录为 `File(externalCacheDir ?: cacheDir, "camera")`（`475`），即 **外部缓存目录** `…/Android/data/<pkg>/cache/camera/`；而 `file_paths.xml` 只注册了 `external-files-path camera/`（映射 `getExternalFilesDir`）与 `cache-path shared/`（映射内部缓存）。**两者均不覆盖该路径** → `FileProvider.getUriForFile` 将抛 `IllegalArgumentException`（`477`），被 `try/catch` 静默吞掉（`484-487`）→ 相机拍照入口实际不可用。历史测试仅验证过权限流程、未验证表单内上传，与该推断一致。**建议真机复测拍照上传并修正 `file_paths.xml`（补 `external-cache-path`）或改用 `getExternalFilesDir`。**
- **下载（DownloadListener）**：仅可信 host（`559-568`）→ `DownloadManager` 到公共 Downloads 目录，携带页面 UA 与 Cookie，Android 9 及以下先申请 `WRITE_EXTERNAL_STORAGE`（`588-591`）。
- **Blob 下载（JS 桥）**：`injectBlobDownloadShim` 拦截 `a[download]` 的 blob: 链接 → `fetch` → base64 → `saveBase64`（`671-685`）。桥接校验发起页面可信域名 + ≤20MB + 文件名过滤（`601-642`）。
  - **发现（代码推断，`待核实`）**：Android 9 及以下 `saveBase64` 直接写公共 Downloads 目录（`630-634`），**未先申请 `WRITE_EXTERNAL_STORAGE`**（仅 DownloadManager 路径申请了）→ 未授予存储权限时 Blob 下载会失败。同时 20MB base64 经 JS 桥传参为内存拷贝，中等文件峰值内存偏高。

## 8. 权限

| 权限 | 声明 | 用途 | 评估 |
|---|---|---|---|
| INTERNET | `AndroidManifest.xml:5` | 访问云枢 | 必需 |
| ACCESS_NETWORK_STATE | `:6` | 断网检测/自动重试 | 合理 |
| CAMERA | `:7` | 扫码/拍照上传 | 运行时申请 |
| WRITE_EXTERNAL_STORAGE | `:8-10`（`maxSdkVersion=28`） | Android 9 及以下下载 | 合理；10+ 走 MediaStore/DownloadManager |
| uses-feature camera / autofocus | `:11-12`（required=false） | 无相机设备可安装 | 正确 |

未申请定位/通讯录/短信/存储全盘/安装应用/悬浮窗/日志等。

## 9. 签名与版本配置

- **签名**：`keystore/internal-test.jks`（`.gitignore` 排除）；`internal` signingConfig（`app/build.gradle:34-43`），密码/别名默认 `android`/`internal`，可用环境变量 `KEYSTORE_PASSWORD`/`KEY_ALIAS` 或 `-P` 覆盖（`13-14`）。
  - **发现**：构建脚本内嵌默认密码 `android`（`13`）为弱凭据兜底——keystore 未入库所以静态 APK 不含密码，但属供应链风险项，正式发布前必须换正式证书并去除默认值。
- **签名方案**：v2（`release/version-info.json:16`，apksigner 实测）。Release `debuggable=false`。
- **构建变体**：debug 后缀 `.debug` 包名 +「云枢·验证」label（`app/build.gradle:46-53`），WebView 调试仅 debug 开启。
- **混淆**：release `minifyEnabled=false`、`shrinkResources=false`（`55-56`）→ **发布包无 R8 混淆**（`proguard-rules.pro` 已定义 keep 规则但未生效）。内部包可接受，正式发布需评估。
- **版本覆盖**：`gradle.properties` 中 APP_ID/APP_NAME/版本/服务器/入口均可用 `-P` 或环境变量覆盖（`gradle.properties:11-19`）。

## 10. 资源与配置

- 主题：Material3 Light/Dark 双主题（`themes.xml`、`values-night/themes.xml`），Android 12+ 系统启动页（`values-v31/themes.xml`），扫码页黑底独立主题（`themes.xml:61-69`）。
- 安全配置：`network_security_config.xml`（`cleartextTrafficPermitted=false`、仅系统信任锚）+ Manifest `usesCleartextTraffic=false` 双保险。
- FileProvider：`com.quanlian.office.fileprovider`（`AndroidManifest.xml:71-79`），路径见 `file_paths.xml`（见第 7 节问题）。

## 11. 主要风险清单（P0 级）

1. **[高·代码推断] 拍照上传路径与 FileProvider 声明不匹配**，相机入口可能静默失效（`MainActivity.kt:475` vs `file_paths.xml:3-4`）。
2. **[中] 原生清除会话不调用服务端 logout**，Token 吊销未验证（`SettingsActivity.kt:93-104`）。
3. **[中] Android ≤9 Blob 下载未申请存储权限**，会失败（`MainActivity.kt:630-634`）。
4. **[中] release 无混淆**（`minifyEnabled=false`），且默认签名密码 `android` 兜底（`app/build.gradle:13,55`）。
5. **[低] `androidx.webkit:webkit:1.11.0` 声明但代码未使用**（无任何 import），死依赖。
6. **[低] `window.open` 相关设置矛盾**（`javaScriptCanOpenWindowsAutomatically=true` + `supportMultipleWindows=false`），行为以「不弹窗」为准。
7. **[低] `session_expired` 字符串已定义但原生代码未使用**（`strings.xml:113`）。

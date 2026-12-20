# 安全审计（SECURITY_AUDIT）

> 审计对象：`cloudpivot-mobile-app` master（**v0.3.0**，`com.quanlian.office` 0.3.0(7)）。
> 方式：只读源码 + 已有静态审计（`docs/audit/APK-SECURITY-AUDIT.md`、`APK-STATIC-AUDIT.md`）交叉核对。
> 标签：`observed`（源码/静态确认）｜`inferred`（代码推断）｜`待核实`（需真机/服务端确认）。

## 1. SSL / HTTPS / 明文流量

| 检查项 | 结论 | 依据 |
|---|---|---|
| 证书错误不绕过 | `observed`：`onReceivedSslError` → `handler.cancel()` + 错误页，无自定义 TrustManager | `MainActivity.kt:349-358` |
| 明文流量禁止 | `observed`：`usesCleartextTraffic=false`（`AndroidManifest.xml:23`）+ `network_security_config.xml:3-6`（`cleartextTrafficPermitted=false`）双保险 | |
| 信任锚 | `observed`：仅系统证书（`network_security_config.xml:5`） | |
| 混合内容 | `observed`：`MIXED_CONTENT_NEVER_ALLOW` | `MainActivity.kt:259` |
| http 页面处理 | `observed`：可信域名 http 升级 https 重新加载；非可信 http 拒绝 | `MainActivity.kt:510-518` |
| 危险 scheme | `observed`：`intent/file/content/javascript/data/blob` 一律拦截；`tel/mailto/sms/geo` 交系统 | `MainActivity.kt:520-529` |

## 2. WebView JS 桥与页面权限

- **JS 桥最小化**：仅 1 个桥 `CloudPivotDownload.saveBase64(fileName, mimeType, base64)`（`MainActivity.kt:272,601-642`）；调用前校验当前页面 host 为可信域名（`607`）、单文件 ≤ 20MB（`609`）、文件名过滤非法字符（`613`）。**无读取文件、执行命令、网络请求、获取 Token 能力。**
- **`@JavascriptInterface` 面**：仅 `saveBase64`；Android 4.2+ 默认 `minSdk 24`，历史注入风险不适用。
- **页面权限请求**：`onPermissionRequest`（`MainActivity.kt:391-403`）仅对可信 host 且系统相机已授权时授予 `RESOURCE_VIDEO_CAPTURE`，其余 `deny()`。
- **JS 启用面**：`javaScriptEnabled=true`（`249`）、`domStorageEnabled=true`、`databaseEnabled=true`——均为 H5 业务必需；`setSupportMultipleWindows(false)`（`261`）防弹窗。
- **`allowFileAccess=false`**（`252`）+ `allowContentAccess=true`（`253`，文件选择器 content URI 所需）。
- **WebView 调试**：`App.kt:10` 与 `MainActivity.kt:247` 均按 `BuildConfig.DEBUG` 控制，Release 关闭；debug 验证包（`com.quanlian.office.debug`）独立包名、不发布。

## 3. 文件访问与数据存储

- **共享偏好**：仅存服务器地址（`AppPrefs.kt:16-23`，`MODE_PRIVATE`），无任何凭据。
- **WebView 数据**：Cookie / localStorage / WebStorage 在应用私有目录，仅可信域名页面可写（URL 白名单 `MainActivity.kt:502-518`）。
- **`allowBackup=false`**（`AndroidManifest.xml:16`）：阻止系统备份导出应用数据。
- **FileProvider**：`com.quanlian.office.fileprovider`，`exported=false` + `grantUriPermissions=true`，仅相机拍照临时授权（`AndroidManifest.xml:71-79`）。**路径声明与拍照落盘不匹配（见下）。**

## 4. 权限清单（最小化）

| 权限 | 声明 | 用途 | 评估 |
|---|---|---|---|
| INTERNET | `AndroidManifest.xml:5` | 访问云枢 | 必需 |
| ACCESS_NETWORK_STATE | `:6` | 断网检测/自动重试 | 合理 |
| CAMERA | `:7` | 扫码/拍照 | 运行时申请 |
| WRITE_EXTERNAL_STORAGE | `:8-10`（`maxSdkVersion=28`） | ≤Android 9 下载 | 合理 |

未申请：定位、通讯录、短信、存储全盘、安装应用、悬浮窗、读日志、后台运行。

## 5. 组件导出面

- Activity 6 个，除 `SplashActivity`（LAUNCHER，`exported=true`）外全部 `exported=false`（`AndroidManifest.xml:26-69`）。
- `com.journeyapps.barcodescanner.CaptureActivity` 由 ZXing 库清单引入，项目内用 `tools:replace` 覆盖方向/主题并设 `exported=false`（`:52-58`）。
- Provider 2 个（FileProvider、AndroidX InitializationProvider）、Receiver 1 个（ProfileInstallReceiver，DUMP 保护，AndroidX 默认）——均无自定义 Service/进程。

## 6. Cookie 与会话安全

- 会话载体：WebView `localStorage.token`（Bearer）等 + Cookie + `sessionStorage.user`，**原生不读写**（`MainActivity.kt:59-63` 设计约束）。
- 第三方 Cookie 拒绝：`setAcceptThirdPartyCookies(webView, false)`（`269`）。
- 退出清会话：`removeAllCookies` + `flush` + `WebStorage.deleteAllData()`（`SettingsActivity.kt:95-97`）。
  - **风险（待核实）**：原生退出仅清本地，**不调用服务端 `POST /user/logout`**，服务端 Token 是否吊销未验证（`AUTH-RESEARCH.md:77`）。

## 7. 凭据硬编码排查

- 源码/资源/日志：未发现账号、密码、Token、API Key、Cookie 硬编码（`APK-STATIC-AUDIT.md:52` dex 字符串扫描，应用命名空间零命中）。
- **例外（inferred）**：`app/build.gradle:13` 存在签名密码默认值兜底 `'android'`（keystore 未入库）；正式发布前必须移除默认值并更换正式证书。
- 测试凭据：仅经环境变量 `TEST_USER`/`TEST_PWD` 传入脚本，不落盘（`docs/security.md:10`）。

## 8. 混淆 / 加固

- **发布包未混淆**：release `minifyEnabled=false`、`shrinkResources=false`（`app/build.gradle:55-56`）；`proguard-rules.pro` 定义了 ZXing keep 规则但当前不生效。
- 资源名可读、APK 结构透明；内部测试包阶段可接受，正式发布需开启 R8 并重新验证。

## 9. 残余风险清单

| 风险 | 等级 | 说明 |
|---|---|---|
| 拍照上传 FileProvider 路径不匹配（`MainActivity.kt:475` vs `file_paths.xml:3-4`）→ 拍照入口可能静默失效 | 高（功能） | `inferred`，需真机确认；不影响安全边界 |
| Android ≤9 Blob 下载未先申请存储权限（`MainActivity.kt:630-634`） | 中 | `inferred` |
| 原生退出不吊销服务端会话 | 中 | `待核实` |
| release 无混淆 + 默认签名密码兜底 | 中 | 发布前整改 |
| 设备 root 后 WebView 私有存储可被读取（系统级 WebView 特性） | 低 | 与系统浏览器一致，`docs/security.md:60` |
| H5 侧 XSS/跳转质量依赖官方前端 | 低 | 原生只做域名/URL 边界 |
| 系统 WebView 漏洞依赖厂商更新 | 低 | 应用层 N/A |

## 10. 结论

安全基线整体良好：严格 TLS、禁明文、最小权限、最小 JS 桥、受限导出面、无硬编码凭据、Release 关闭调试。**主要问题集中在「拍照上传」链路的功能性缺陷与「原生退出不通知服务端」的会话吊销缺口，建议优先验证并修复。**

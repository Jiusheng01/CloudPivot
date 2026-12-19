# 安全设计与检查

## 1. 认证安全

| 检查项 | 现状 |
|---|---|
| 明文账号密码 | 不存在于代码/资源/SharedPreferences；登录仅在官方 H5 登录页输入，前端 RSA 加密后提交 |
| 硬编码 Token / Cookie | 无；Token 由 H5 保存在 WebView localStorage，App 代码不读取、不打印 |
| 凭据日志 | 无任何账号/密码/Token 日志；测试脚本对结果中的 `token/code/password` 字段做 `***` 脱敏 |
| 测试凭据 | 仅通过环境变量 `TEST_USER` / `TEST_PWD` 传入测试脚本，不写入文件与 Git |
| 会话清除 | 设置 →「退出登录并清除会话」：`CookieManager.removeAllCookies` + `flush` + `WebStorage.deleteAllData` |
| 未授权身份切换 | 不提供任何账号切换/身份伪造逻辑；多组织切换完全由官方 H5 完成并受服务端权限控制 |
| 备份 | `android:allowBackup="false"`，避免应用数据被系统备份导出 |

## 2. WebView 安全

| 检查项 | 实现 |
|---|---|
| 可信域名限制 | `shouldOverrideUrlLoading` 仅允许 `AppPrefs.getServerUrl()` 的 host 在 WebView 内加载；其他 https 交系统浏览器；不可信 http 拒绝 |
| HTTPS 证书校验 | 不重写 `TrustManager`；`onReceivedSslError` 一律 `handler.cancel()` + 错误页；`usesCleartextTraffic=false` + `network_security_config` 禁止明文 |
| 不安全 JS Bridge | 仅 1 个桥接对象 `CloudPivotDownload`（v0.3.0 起改名，原 `QuanlianDownload`），仅 1 个方法 `saveBase64(fileName, mimeType, base64)`；校验当前页面 host 为可信域名、单文件 ≤ 20MB、文件名过滤非法字符；不提供读取文件/执行命令/获取 Token/网络请求能力 |
| 任意文件访问 | `allowFileAccess=false`；拦截 `file://`、`content://`、`intent://`、`javascript:`、`data:`、`blob:` 导航；`allowContentAccess=true` 仅用于系统文件选择器返回的 content URI |
| 向非业务网站暴露设备能力 | 不会在非可信域名页面加载（因此桥接不会暴露给第三方页面）；`onPermissionRequest` 仅对可信来源且已授权相机时授予视频采集，其余拒绝 |
| WebView 调试 | `App.onCreate` 与 `MainActivity.setupWebView` 均按 `BuildConfig.DEBUG` 开关；Release 关闭 |
| 混合内容 | `MIXED_CONTENT_NEVER_ALLOW` |
| 新窗口 | `setSupportMultipleWindows(false)`，`window.open` 在当前 WebView 内走 `shouldOverrideUrlLoading` 白名单 |
| 权限请求 | 仅 `INTERNET`、`ACCESS_NETWORK_STATE`、`CAMERA`；`WRITE_EXTERNAL_STORAGE` 仅 `maxSdkVersion=28`（zxing 合并入 `READ_EXTERNAL_STORAGE` 同样限 ≤28） |

## 3. 业务安全

- 不绕过云枢认证与权限：客户端不调用任何 `/api` 接口、不持有 Token、不伪造请求头；所有业务请求由官方 H5 同源发出，权限/数据范围完全由云枢服务端判定。
- 不修改生产环境：未对 `192.168.1.141` 或 `zc.quanlianbao.cn` 做任何写操作；仅下载公开静态资源与未认证只读探测（见勘察报告与 `evidence/`）。
- 扫码安全：仅打开受信任域名的链接；其他二维码内容只展示文本，不自动加载。
- 外链安全：`intent://`、`javascript:` 等危险 scheme 一律拦截。

## 4. 稳定性

| 项 | 措施 |
|---|---|
| 启动 | 启动页无网络请求，避免启动阻塞；WebView 首次加载显示加载态与进度条 |
| 加载失败 | 主文档错误/HTTP 5xx/SSL 失败/渲染进程崩溃均有错误页或恢复（`recreate()`）；重试按钮 + 网络恢复自动重试 |
| 前后台切换 | `onPause`/`onResume` 驱动 WebView；`onPause` flush Cookie；`configChanges` 避免旋转重建 |
| 返回键 | WebView 可回退则回退，否则双击退出 |
| 内存 | WebView 在 `onDestroy` 停止加载并销毁，移除 JS 接口 |
| 权限拒绝 | 相机权限被拒绝时仍可文件选择（不崩溃）；存储权限被拒绝提示下载失败 |

## 5. 发布检查清单

- [x] Release 包 `WebView.setWebContentsDebuggingEnabled(false)`（由 `BuildConfig.DEBUG=false` 控制）
- [x] 无测试账号/密码/Token 写入 `app/` 源码或资源（已 grep 检查）
- [x] 无 `android:debuggable="true"`（Release 默认 false）
- [x] 权限最小化（4 项，其中存储限 API ≤ 28）
- [x] `allowBackup=false`、`usesCleartextTraffic=false`
- [x] APK 已签名（v2）且 `apksigner verify` 通过
- [x] 不包含厂商专有前端资源（H5 由服务器提供，APK 仅 ~5 MB）
- [ ] 正式发布签名/应用市场发布：不在本阶段授权范围

## 6. 已知安全边界（如实说明）

- 官方 H5 的登录态存于 WebView `localStorage` 与 Cookie（系统 WebView 私有目录），未做额外加密；这是复用官方 H5 的固有特性，设备被 root 时存在被读取风险（与系统浏览器一致）。
- 若服务端启用钉钉/企微免登，本 App 不伪造容器 UA，故仅支持账号密码/验证码等标准登录方式。

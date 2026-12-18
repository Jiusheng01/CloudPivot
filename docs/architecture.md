# 架构设计

## 1. 选型结论

采用任务书 **方案 A：Kotlin + Android WebView**。理由（来自勘察与实测）：

- 官方 `/mobile` H5 在普通 Android Chrome UA 下可正常加载登录页（实测 8 秒左右首屏完成），不强制依赖钉钉/企微容器；
- 表单引擎（54 个控件类型枚举 / 50 个注册控件）、审批页、待办、台账、报表、AI 助理均由 H5 完整提供，新表单发布后自动适配，无需改 APP；
- 平台无原生移动 SDK；原生重写表单/流程成本高、升级兼容风险大；
- 首期目标是稳定可用、易维护、可重复构建；原生壳聚焦 WebView 能力与安全边界。

## 2. 分层结构

```
全链办公 Android App（com.quanlian.office）
├── 客户端基础层（Kotlin）
│   ├── SplashActivity        启动页（450ms 后进入主界面）
│   ├── MainActivity          主容器：工具栏/进度/WebView/加载态/错误页/返回键/生命周期
│   ├── SettingsActivity      服务器地址、清缓存、退出登录、关于入口
│   ├── AboutActivity         版本、服务器、免责声明、隐私说明
│   └── util/                 AppPrefs（配置/可信域名）、NetworkMonitor（网络监听）
├── WebView 容器（复用官方 H5，不打包其资源）
│   └── https://<server>/mobile/
│       ├── 登录 / 多组织切换
│       ├── 工作台 / 门户 / 应用中心
│       ├── 待办 / 已办 / 待阅 / 我发起的
│       ├── 动态表单 / 流程审批 / 流程跟踪 / 发起流程
│       ├── 业务台账 / 查询 / 移动报表
│       └── AI 助理
├── 原生能力层
│   ├── File Picker + Camera（FileProvider + 运行时权限）
│   ├── Download（DownloadManager + blob 桥接）
│   ├── QR Scanner（ZXing embedded）
│   ├── 外部链接 / tel / mailto 交给系统
│   └── 设置 / 关于（原生页面）
└── API 适配
    └── 首期不引入 BFF；H5 直接同源调用 /user 与 /api
```

## 3. 关键设计

### 3.1 安全边界

| 项 | 实现 |
|---|---|
| 域名白名单 | 仅 `AppPrefs.getServerUrl()` 的 host 在 WebView 内加载；其他 https 链接交系统浏览器 |
| 明文 HTTP | `usesCleartextTraffic=false` + `network_security_config` 禁止明文；可信域名 http 链接自动升级 https |
| 证书 | `onReceivedSslError` 直接 `handler.cancel()`，无 bypass |
| 文件访问 | `allowFileAccess=false`；`allowContentAccess=true` 供文件选择使用；拦截 `file://`、`content://`、`intent://`、`javascript:` |
| JS 桥接 | 仅 `QuanlianDownload.saveBase64`，校验调用页面 host 为可信域名 + 大小 ≤ 20MB；无其他桥接 |
| WebView 调试 | 仅 `BuildConfig.DEBUG` 开启；Release 关闭（`App.onCreate` 与 `setupWebView` 均设置） |
| 权限 | INTERNET、ACCESS_NETWORK_STATE、CAMERA；WRITE_EXTERNAL_STORAGE 仅 API ≤ 28；无存储/定位/通讯录等多余权限 |
| 备份 | `allowBackup=false`，避免登录态被系统备份导出 |

### 3.2 文件选择与相机

`WebChromeClient.onShowFileChooser` → 记录 `ValueCallback` → 如无相机权限先申请 → `Intent.createChooser(ACTION_GET_CONTENT)` 并附加 `EXTRA_INITIAL_INTENTS=ACTION_IMAGE_CAPTURE`（输出到 `externalCacheDir/camera/*.jpg`，经 FileProvider 授权）→ `StartActivityForResult` 回传 URI 数组。取消时回传 `null` 避免 WebView 卡死。

### 3.3 下载

- `DownloadListener`（http/https 可信域名）：DownloadManager + Cookie/UA 头 + 通知栏完成提示；Android 10+ 无需存储权限。
- H5 使用 XHR+Blob 的下载：`onPageFinished` 注入脚本拦截 `a[download][href^=blob:]`，`FileReader` 转 base64 → `QuanlianDownload.saveBase64` → 原生写入 Downloads（API 29+ 用 MediaStore，低版本用公共目录 + 存储权限）。

### 3.4 错误处理与恢复

- 主框架加载失败（`onReceivedError` 主文档）、HTTP 5xx、SSL 失败、渲染进程崩溃 → 错误页（区分断网/一般错误）+ 重试按钮；
- `NetworkMonitor` 在网络恢复且错误页可见时自动重试；
- `onRenderProcessGone` → `recreate()` 恢复；
- 服务器地址修改后 `onResume` 检测并重新加载入口。

### 3.5 返回键

`OnBackPressedDispatcher`：`webView.canGoBack()` → `goBack()`；否则 2 秒内双击退出（Toast 提示）。

## 4. 与云枢的集成关系

- 客户端不保存任何云枢账号密码；登录完全在官方 H5 登录页完成（RSA 加密 → get_code → get_token），Token 由 H5 存于 WebView localStorage，Cookie 由 CookieManager 管理。
- 退出登录 = 清除 Cookie + WebStorage（等价于 H5 侧 `localStorage.token` 清除）。
- 不修改、不代理、不重写云枢接口；后续若需原生页面，按勘察报告 `09` 的 services 分层与 BFF 适配层扩展。

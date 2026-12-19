# 架构设计

## 1. 选型结论

采用任务书 **方案 A：Kotlin + Android WebView**。理由（来自勘察与实测）：

- 官方 `/mobile` H5 在普通 Android Chrome UA 下可正常加载登录页（实测 8 秒左右首屏完成），不强制依赖钉钉/企微容器；
- 表单引擎（54 个控件类型枚举 / 50 个注册控件）、审批页、待办、台账、报表、AI 助理均由 H5 完整提供，新表单发布后自动适配，无需改 APP；
- 平台无原生移动 SDK；原生重写表单/流程成本高、升级兼容风险大；
- 首期目标是稳定可用、易维护、可重复构建；原生壳聚焦 WebView 能力与安全边界。

## 2. 分层结构

```
云枢 CloudPivot Android App（com.quanlian.office，v0.3.0）
├── 客户端基础层（Kotlin）
│   ├── SplashActivity        浅色品牌启动页（600ms 后进入主界面；values-v31 系统启动页）
│   ├── MainActivity          主容器：品牌工具栏/进度/WebView/加载态/分类错误页/返回键/登录输入兼容
│   ├── SettingsActivity      品牌设置页：服务器地址、清缓存、退出登录、关于入口（adjustResize）
│   ├── AboutActivity         关于云枢：版本、产品介绍、隐私与数据、安全特性、服务地址、声明
│   ├── scan/                 ScanActivity + ScanViewfinderView（品牌扫码页、横竖屏取景框与绿色光波）
│   └── util/                 AppPrefs（配置/可信域名）、NetworkMonitor（网络监听）
├── 品牌与设计资源
│   ├── res/values, values-night, values-v31   语义色、浅/深主题、字体层级、系统启动页
│   ├── res/mipmap-*, drawable*                云核自适应/圆形/单色/深色/多密度图标、线性图标与组件
│   └── docs/brand/ + design/*.py              Logo 母版/SVG/导出与可复现生成脚本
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
| JS 桥接 | 仅 `CloudPivotDownload.saveBase64`（JS 接口名 `CloudPivotDownload`），校验调用页面 host 为可信域名 + 大小 ≤ 20MB；无其他桥接 |
| WebView 调试 | 仅 `BuildConfig.DEBUG` 开启；Release 关闭（`App.onCreate` 与 `setupWebView` 均设置） |
| 自动填充 | WebView `importantForAutofill=noExcludeDescendants`；应用自身不保存账号密码 |
| 权限 | INTERNET、ACCESS_NETWORK_STATE、CAMERA；WRITE_EXTERNAL_STORAGE 仅 API ≤ 28；无存储/定位/通讯录等多余权限 |
| 备份 | `allowBackup=false`，避免登录态被系统备份导出 |
| 兼容脚本 | 仅 4 项已记录的最小兼容：缺失 viewport 补齐、长按图片/链接菜单拦截、登录表单 `input` 补发原生 `change`（不改 DOM/样式）、受限 blob 下载；不隐藏/替换 H5 组件 |

### 3.2 文件选择与相机

`WebChromeClient.onShowFileChooser` → 记录 `ValueCallback` → 如无相机权限先申请 → `Intent.createChooser(ACTION_GET_CONTENT)` 并附加 `EXTRA_INITIAL_INTENTS=ACTION_IMAGE_CAPTURE`（输出到 `externalCacheDir/camera/*.jpg`，经 FileProvider 授权）→ `StartActivityForResult` 回传 URI 数组。取消时回传 `null` 避免 WebView 卡死。

### 3.3 下载

- `DownloadListener`（http/https 可信域名）：DownloadManager + Cookie/UA 头 + 通知栏完成提示；Android 10+ 无需存储权限。
- H5 使用 XHR+Blob 的下载：`onPageFinished` 注入脚本拦截 `a[download][href^=blob:]`，`FileReader` 转 base64 → `CloudPivotDownload.saveBase64` → 原生写入 Downloads（API 29+ 用 MediaStore，低版本用公共目录 + 存储权限）。

### 3.4 错误处理与恢复

- 主框架加载失败（`onReceivedError` 主文档）按错误码分类：`ERROR_HOST_LOOKUP/ERROR_CONNECT` 服务器不可达、`ERROR_TIMEOUT` 加载超时、`ERROR_FAILED_SSL_HANDSHAKE` 安全连接失败、其他通用失败；HTTP 5xx 服务暂时不可用；`onReceivedSslError` 强制取消。
- 错误页为原生视图（图标、标题、说明、错误详情、重新加载、品牌页脚），显示时隐藏 WebView 自带错误页并屏蔽其历史回退；`NetworkMonitor` 在网络恢复且错误页可见时自动重试。
- 加载态：品牌加载视图 + 4.5s 慢加载文案 + 25s 超时（`scheduleLoadingWatchdogs`）。
- `onRenderProcessGone` → `recreate()` 恢复；
- 服务器地址修改后 `onResume` 检测并重新加载入口；`loadStartPage` 清空历史避免回到过期服务器页面。

### 3.5 返回键与工具栏

- `OnBackPressedDispatcher`：错误态不返回；门户首页（`isPortalHomeUrl`）不返回，2 秒内双击退出（Toast「再按一次退出云枢」）；其他页面 `canGoBack` 时 `goBack()`；否则 2 秒内双击退出。
- `updateToolbar`：标题去重（首页/登录/错误/URL/域名 → 云枢 + CloudPivot；业务子页 → H5 `document.title` 且无副标题）；首页/登录/错误用品牌图形标，业务子页用返回箭头；登录与错误页隐藏扫一扫。

### 3.6 登录与软键盘兼容

- 主界面窗口 `adjustPan`：软键盘弹出不压缩 WebView 布局视口，官方登录页（`100vh` 布局）底部组织栏不随键盘上移、表单不重排。
- `injectWebViewCompatShim` 在 `.login-account input` 的 `input` 事件后补发原生 `change` 事件，复用官方 H5 既有校验逻辑，使密码输入过程中「登录」按钮即时点亮；不增删/隐藏节点、不改样式。
- `SettingsActivity` 使用 `adjustResize`（ScrollView 内输入框可滚动可见）。

## 4. 与云枢的集成关系

- 客户端不保存任何云枢账号密码；登录完全在官方 H5 登录页完成（RSA 加密 → get_code → get_token），Token 由 H5 存于 WebView localStorage，Cookie 由 CookieManager 管理。
- 退出登录 = 清除 Cookie + WebStorage（等价于 H5 侧 `localStorage.token` 清除）。
- 不修改、不代理、不重写云枢接口；后续若需原生页面，按勘察报告 `09` 的 services 分层与 BFF 适配层扩展。

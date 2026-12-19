# 移动端架构设计（MOBILE-ARCHITECTURE-DESIGN）

> 版本：v0.2.0 ｜ 技术路线：Kotlin + Android WebView（方案 A 延续），原生壳 + 官方 H5 混合。
> 依据：eTeams 架构研究（`docs/research/eteams/`）、云枢移动端研究（`docs/research/cloudpivot/`）、现有工程审计（`docs/audit/`）。

## 1. 架构总览

```
┌──────────────────────────────────────────────────────────────┐
│  MainActivity（单 Activity + 原生多标签壳）                   │
│  ├─ MaterialToolbar：标题 / 返回 / 扫一扫 / 刷新 / 更多        │
│  ├─ tabContent（FrameLayout，按当前标签切换内容）              │
│  │   ├─ HOME      → WebTabPage(WebView) {server}/mobile/      │
│  │   ├─ WORKBENCH → WebTabPage(WebView) …/mobile/#/apps       │
│  │   ├─ TODO      → WebTabPage(WebView) …/mobile/#/my-instances/workitems │
│  │   ├─ CONTACTS  → 原生占位页（明确未开放状态）               │
│  │   └─ PROFILE   → 原生个人中心（服务器/会话/设置/缓存/退出） │
│  └─ BottomNavigationView：首页 / 工作台 / 待办 / 通讯录 / 我的 │
├──────────────────────────────────────────────────────────────┤
│  原生能力层（逐 WebView 配置，统一安全策略）                   │
│  FileChooser/相机 · DownloadManager · Blob Bridge(JS) ·      │
│  ZXing 扫码 · 外链策略 · 严格 TLS · 网络监听 · 返回键调度      │
├──────────────────────────────────────────────────────────────┤
│  云枢官方移动端 H5（/mobile/，hash 路由，官方前端资源不打包）  │
│  登录 · 门户 · 应用 · 待办/已办/待阅/我发起 · 表单 · 审批 ·    │
│  流程跟踪 · 台账 · 报表 · AI 助理                              │
└──────────────────────────────────────────────────────────────┘
```

## 2. 各层职责

### 2.1 原生层（Kotlin）
| 组件 | 职责 |
|---|---|
| `MainActivity` | 生命周期、标签调度、每标签 WebView 配置、loading/error/超时、返回栈、文件/下载/扫码回调、会话清理联动 |
| `MainTab` | 标签枚举（菜单 id、标题资源、H5 路由）；`route == null` 为原生页 |
| `ui/WebTabPage` | 单标签视图与状态（WebView、下拉刷新、进度、加载/错误/重试、超时、`isLoginPage` 标记） |
| `SettingsActivity` | 服务器地址（仅 https）、清缓存、退出登录并清除会话（返回 `RESULT_SESSION_CLEARED`） |
| `AboutActivity` | 版本/服务器/免责声明 |
| `scan/*` | 扫码页（跟随设备方向、自绘取景框/绿色扫描线、隐藏 ZXing 结果点） |
| `util/AppPrefs` | 服务器规范化/可信域名判断/入口 URL |
| `util/NetworkMonitor` | 网络可用性监听 → 错误页自动重试 |

### 2.2 路由层
- 网页标签目标地址 = `AppPrefs.startUrl()`（`{server}/mobile/`）+ 标签 hash 路由：`#/apps`、`#/my-instances/workitems`。
- 标签内导航由 H5 hash 路由自行维护；原生只处理返回键（WebView 后退优先）。
- 返回键优先级：当前网页可后退 → 后退；否则非首页标签 → 切回首页；首页 → 双击退出。
- 外部链接策略：可信域名 https 内加载；可信 http 升级 https；其他 https 交系统浏览器；`tel/mailto/sms/geo` 交系统；`intent/file/content/javascript/data/blob` 一律拦截；其他第三方 scheme 尝试系统处理。

### 2.3 会话与一致性
- 会话完全由官方 H5 管理（`localStorage.token` + Cookie + `X-LowCode-*` 头），原生不读不写 Token。
- 多标签共用同一 `CookieManager`/`WebStorage`（同源）：登录一次，其他标签复用。
- **过期登录页刷新**：若某标签停留在 `/login` 且其他标签已进入业务页，切回该标签时自动重载目标路由。
- **退出联动**：原生「我的」或设置页退出 → 清 Cookie + WebStorage → 所有网页标签重置并重新加载（回登录页）。
- **服务器变更**：`onResume` 检测 `AppPrefs` 变更 → 重置全部标签并重新加载入口。
- 「我的」页会话状态仅为展示性推断（任一已加载标签进入非 login 页面），**不作为任何权限依据**。

### 2.4 安全与性能
| 项 | 设计 |
|---|---|
| TLS | 严格校验，`onReceivedSslError` 一律 `cancel()`；`mixedContentMode=NEVER_ALLOW`；`usesCleartextTraffic=false` |
| WebView | `allowFileAccess=false`；Release 关闭 `WebContentsDebuggingEnabled`；仅一个最小 JS 桥（`QuanlianDownload.saveBase64`，可信域名 + ≤20MB） |
| 权限 | INTERNET、ACCESS_NETWORK_STATE、CAMERA、WRITE_EXTERNAL_STORAGE(maxSdk28) 仅 4 项 |
| 凭据 | 代码/资源/日志/截图/Git 中无账号密码、Token、Cookie |
| 性能 | 标签首次进入才创建 WebView（懒加载）；切走 `onPause`；`onDestroy` 销毁全部 WebView 并移除 JS 接口；首屏 25s 超时兜底 |
| 稳定性 | `onRenderProcessGone` 提示并重建；错误页区分断网/一般错误/SSL/5xx |

## 3. 与 v0.1.3 的差异

| 项 | v0.1.3 | v0.2.0 |
|---|---|---|
| 导航 | 单 WebView + 顶部工具栏 | 原生底部 5 标签 + 顶部工具栏 |
| 首页/工作台/待办 | 无（H5 内导航） | 独立标签（H5 路由） |
| 通讯录 | 无 | 原生占位（明确未开放） |
| 我的 | 无（只有设置/关于入口） | 原生个人中心 |
| 退出登录 | 设置页清 Cookie，不回刷页面 | 设置页或「我的」退出 → 全标签重置回登录页 |
| 多标签 | 无 | 每标签独立 WebView/状态/返回栈 |

## 4. 演进路线（架构层面）

- v0.3.0：原生首页数据层（读取 H5 会话后调用已验证的只读接口；失败自动回退 H5 首页）；路由统一（原生 → H5 参数传递）。
- v0.4.0：附件预览/上传队列；页面参数总线（`schemaCode`/`objectId`）。
- v0.5.0：原生通讯录/消息中心（组织与通知接口验证后）；评估 WebView 独立进程（`:webview`）与推送通道。
- 不在客户端实现任何表单/流程/权限引擎；不做 service worker 式离线业务缓存。

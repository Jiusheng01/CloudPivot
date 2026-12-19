# 移动端架构设计（MOBILE-ARCHITECTURE-DESIGN）

> 版本：v0.2.1（2026-12-19，方向纠偏后）｜技术路线：Kotlin + Android WebView（方案 A 延续），**单 H5 容器**。
> 核心原则：**体验参考 eTeams，功能范围以云枢实际能力为准，是否进入开发以真实接口验证为准。禁止先设计入口再找接口填充。**
> 依据：`docs/research/api-validation/*`（接口验证）、`docs/research/FUNCTION-API-FEASIBILITY.md`（可行性矩阵）、`docs/NAVIGATION-REDESIGN.md`、`docs/audit/*`。
> 历史：v0.2.0 原生底部 5 标签 + 多标签 WebView 已回退，代码保存在分支 `backup/v0.2.0-snapshot`。

## 1. 架构总览（v0.2.1）

```
┌──────────────────────────────────────────────────────────────┐
│  MainActivity（单 Activity + 单 WebView）                      │
│  ├─ MaterialToolbar：标题(H5) / 返回 / 扫一扫 / 刷新 / 更多     │
│  ├─ WebView：{server}/mobile/（官方 H5 SPA，hash 路由）        │
│  ├─ 加载态 / 进度条 / 错误页(断网/SSL/5xx) / 重试 / 25s 超时    │
│  └─ settingsLauncher ← RESULT_SESSION_CLEARED → 重载入口       │
├──────────────────────────────────────────────────────────────┤
│  原生能力层（统一安全策略）                                     │
│  FileChooser/相机 · DownloadManager · Blob Bridge(JS) ·       │
│  ZXing 扫码 · 外链策略 · 严格 TLS · 网络监听 · 返回键调度      │
├──────────────────────────────────────────────────────────────┤
│  云枢官方移动端 H5（/mobile/，不打包任何厂商资源）              │
│  登录 · 门户 · 流程中心(待办/已办/待阅/我发起) · 应用列表 ·      │
│  应用详情 · 表单 · 审批 · 流程跟踪 · 台账 · 报表 · 设置 · AI    │
│  底部导航（H5 自有，唯一一级导航）：首页 / 流程中心 / 应用列表 / 设置 │
└──────────────────────────────────────────────────────────────┘
```

## 2. 各层职责

### 2.1 原生层（Kotlin）
| 组件 | 职责 |
|---|---|
| `MainActivity` | WebView 生命周期与配置、加载/错误/超时、返回键、文件/下载/扫码回调、会话清理回调 |
| `SettingsActivity` | 服务器地址（仅 https）、清缓存、退出登录并清除会话（成功 `setResult(RESULT_SESSION_CLEARED)`）、关于 |
| `AboutActivity` | 版本/服务器/免责声明 |
| `scan/*` | 扫码页（方向跟随、自绘取景框/绿色光波、权限提示） |
| `util/AppPrefs` | 服务器规范化、可信域名判断、入口 URL |
| `util/NetworkMonitor` | 网络可用性监听 → 错误页自动重试 |

### 2.2 导航与会话
- **一级导航只有一套**：云枢 H5 底部 4 标签。原生不设底部导航；工具栏「更多」只放壳级动作（设置/关于）。
- **未登录**：仅显示云枢官方登录页，不展示任何业务导航。
- **已登录**：H5 门户；业务详情由 H5 hash 路由在独立 WebView 页面打开（实测 `/app-item` 页无 H5 底栏）。
- **禁止** CSS 注入/JS 篡改隐藏云枢 H5 的导航或业务组件。
- **会话**：完全由官方 H5 管理（`localStorage.token` + Cookie + `X-LowCode-*` 头），原生不读写 Token。
- **清除会话**：设置页 → 清 Cookie（`removeAllCookies`+`flush`）+ `WebStorage.deleteAllData` → `RESULT_SESSION_CLEARED` → 主界面 `clearHistory` + `clearCache(false)` + 重载入口 → 登录页（debug 包真机验证）。
- **无法可靠与 H5 导航分离时的规则**：回退单 H5 模式（本版即如此）。

### 2.3 接口优先开发机制（新增，写死为流程）

任何新功能必须依次通过：
1. 明确产品需求（不预设入口形态）；
2. 在 H5 模块代码/官方目录中定位候选接口路径；
3. 确认接口性质（官方开放 / 移动 H5 实际使用 / PC / 后台管理 / 静态候选 / 废弃 / 用途未确认）；
4. 无凭据/无效凭据探针（只读、最小）；
5. 有效会话下只读验证（普通账号，`admin=false`）；
6. 记录请求方法/路径/参数/响应结构/错误码/分页/字段敏感性；
7. 权限验证（普通员工可用；不越权、不批量抓取）；
8. 多组织/多账号隔离验证（涉及组织/人员/敏感数据必须）；
9. 写入 `docs/research/api-validation/` 档案（L 等级 + 状态）；
10. 更新 `FUNCTION-API-FEASIBILITY.md` 与 JSON；
11. 仅当状态为 `NATIVE_READY`（且组织类达 L5）才允许进入正式开发；
12. 原型/Mock 允许，但不得作为正式交付；
13. 开发后真机回归 + apk-reverse 审计 + 文档同步。

> 当前未达第 11 步的功能（通讯录、原生首页卡片、全局搜索、消息中心等）不得加入正式 APP 导航。

### 2.4 接口验证口径（摘要）
- 业务接口实际 URL = `{server}/api` + 模块路径（即 `/api/api/runtime/...`、`/api/api/organization/...`）；认证中心 `/user/...`；公开配置 `/api/public/...`。
- 多个列表接口必须 `isMobile=true`（`list_apps`、`list_app_groups`、`list_recent_bizModel`、`favorites/list_favorites_app`）。
- 错误码：`401` 未认证/Token 无效；`40005` 权限不足；`10005` 缺必传参数；`10009` 类型转换异常；`40007` 请求方法不正确；`50000` 服务异常。
- 登录态判定：`GET /api/organization/user/info_login` 返回 `errcode=0` 为已登录；不以标题/URL/Cookie 判定。
- 验证等级 L0~L5，定义见 `docs/research/api-validation/API-VALIDATION-REPORT.md`；普通原生只读至少 L4，通讯录/多组织/敏感信息需 L5。

### 2.5 安全与性能
| 项 | 设计 |
|---|---|
| TLS | 严格校验，`onReceivedSslError` 一律 `cancel()`；`mixedContentMode=NEVER_ALLOW`；`usesCleartextTraffic=false` |
| WebView | `allowFileAccess=false`；Release 关闭 `WebContentsDebuggingEnabled`（仅 debug 验证包开启）；单 JS 桥 `CloudPivotDownload.saveBase64`（v0.3.0 起改名，原 `QuanlianDownload`；可信域名 + ≤20MB） |
| 权限 | INTERNET、ACCESS_NETWORK_STATE、CAMERA、WRITE_EXTERNAL_STORAGE(maxSdk28) 仅 4 项 |
| 凭据 | 代码/资源/日志/截图/Git 中无账号密码、Token、Cookie；接口验证只存结构摘要，不存原始响应 |
| 多组织安全 | 不做原生组织切换；不持久化组织数据；原生若展示组织信息必须来自 `info_login` 且不缓存（见 `ORGANIZATION-ISOLATION-REPORT.md`） |
| 性能 | 首屏 25s 超时兜底；官方 H5 缓存；不做业务数据本地持久化 |

## 3. 相对 v0.2.0 的变化

| 项 | v0.2.0（已回退） | v0.2.1 |
|---|---|---|
| 一级导航 | 原生底部 5 标签 + H5 底部 4 标签（双导航） | 仅 H5 底部 4 标签 |
| 容器 | 3 个 WebView 标签 | 单 WebView |
| 通讯录 | 原生未开放占位页 | 移除（BLOCKED，不设入口） |
| 我的 | 原生个人中心 | 移除（工具栏「更多」→ 设置/关于） |
| 退出登录 | 全标签重置 | 设置页清会话 → 回登录页（修复） |
| 接口验证 | 无 | 385 条档案 + 27 个 L4 + 33 项功能可行性矩阵 |

## 4. 演进原则（后续版本）

- v0.3.x：仅在满足门槛后引入原生能力；首批候选=已验证 L4 的只读数据（`info_login`、`get_work_count`、`list_apps`、`list_favorites_app`、`list_recent_bizModel`），且需先做 Token 内存桥接安全评审。**是否引入原生界面由导航方案与产品决策决定，接口可调用不等于要开发入口。**
- 通讯录：L5 + 字段裁剪 + 层级/分页验证通过前不开发。
- 消息中心/推送：无接口依据，不做。
- 任何版本保持"单 H5 容器"为兜底形态：原生增强失败可完整回退到 H5。

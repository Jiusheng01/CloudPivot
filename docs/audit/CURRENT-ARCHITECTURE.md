# 当前架构（CURRENT-ARCHITECTURE）

> 审计对象：`cloudpivot-mobile-app` 当前 `master`（v0.2.1，单 H5 容器）｜更新：2026-12-19
> 方法：源码审读 + Git 历史 + `apk-reverse` 静态审计（aapt2 / apksigner / dex 字符串与类统计）+ 真机验证。
> 历史：v0.2.0 原生 5 标签 + 多标签 WebView 已回退，实现保留在分支 `backup/v0.2.0-snapshot`（`598228e`）。

## 1. 工程与版本状态

| 项 | v0.1.3（基线） | v0.2.0（已回退） | v0.2.1（历史基线；v0.3.0 未变架构，仅品牌/UI） |
|---|---|---|---|
| versionName / versionCode | 0.1.3 / 4 | 0.2.0 / 5 | 0.2.1 / 6 |
| 签名 | v2，内部测试证书 `d0e0f3c3…775330` | 同左 | 同左（可覆盖） |
| APK 大小 / SHA256 | 4,989,605 B / `8c1bba43…` | 5,010,765 B / `10bf50c0…` | 4,990,105 B / `cdcf930d…` |
| 条目 / 自有顶层类 | 925 / 11 | 936 / 13 | 925 / 11 |
| 源码 | 单 Activity + 设置/关于/扫码 + util | +`MainTab`、`ui.WebTabPage`、多布局 | 回到 v0.1.3 结构 + 会话清理联动修复 |

## 2. 分层架构（v0.2.1）

```
UI 壳层     MainActivity（单 WebView）+ MaterialToolbar（标题/返回/扫一扫/刷新/更多）+ 加载/错误/重试
              ├─ 更多菜单 → 设置（SettingsActivity）/ 关于（AboutActivity）
              └─ settingsLauncher（ActivityResult）← RESULT_SESSION_CLEARED → 清历史/缓存 + 重载入口
原生能力    FileChooser/相机 · DownloadManager · Blob 桥（JS）· ZXing 扫码 · 外链策略 · 严格 TLS · 网络监听 · 返回键
业务层      云枢官方移动端 H5（/mobile/，hash 路由）：登录、门户、流程中心、应用列表、设置、表单/审批/台账/报表/AI
             └─ H5 自带底部 4 标签（首页/流程中心/应用列表/设置）为唯一一级导航
安全边界    严格 TLS · 禁明文 · 最小权限 4 项 · 最小 JS 桥 saveBase64 · 外链白名单 · Release 关 WebView 调试
```

## 3. 关键设计决策（v0.2.1 口径）

| 决策 | 内容 | 依据 |
|---|---|---|
| **接口能力验证优先** | 任何原生功能/入口进入正式 APP 前，必须完成 `docs/research/api-validation/` 的 L0~L4（敏感/组织类 L5）验证；禁止"先设入口再找接口" | 方向纠偏指令；v0.2.0 教训 |
| 单一 H5 容器 | 业务页面与一级导航全部由云枢官方 H5 承担；原生只做壳能力与工具栏动作 | 云枢 H5 已有 4 个一级入口；eTeams 5 标签中通讯录/消息在云枢无 H5 页面也无可用接口 |
| 不做伪造/占位 | 无接口支撑的功能不设入口（通讯录、消息中心已移除/不支持） | 产品红线 |
| 会话归属 | Cookie/`localStorage` 由系统 WebView 管理，原生不读不写 Token；清除会话走 `removeAllCookies` + `WebStorage.deleteAllData` | 安全；H5 自行注入 `Authorization` 与 `X-LowCode-*` |
| 清除会话回登录页 | 设置页清会话成功 → `RESULT_SESSION_CLEARED` → 主界面 `clearHistory` + `clearCache(false)` + 重载入口 | v0.2.0 暴露问题（清 Cookie 页面不刷新）的最小修复 |
| 业务详情独立 WebView | 业务二级页由 H5 hash 路由打开，无 H5 底部导航（实测 `/app-item` 页）；**禁止**用 CSS/JS 注入隐藏 H5 导航 | 导航一致性规则 |
| 导航回退判定 | 若未来原生页面无法与 H5 导航可靠分离，则退回单 H5 模式 | 已按此执行回退 |

## 4. 接口验证体系（新增）

- 档案目录：`docs/research/api-validation/`（`api-validation-results.json` 385 条：370 H5 模块路径 + 13 auth/组织补充 + 其他）。
- 等级：L0 需求 → L1 静态候选（模块代码引用）→ L2 H5 页面使用证据 → L3 可达（业务响应但参数/权限不全或非普通账号）→ L4 普通账号单账号功能与权限验证 → L5 多账号/多组织隔离 + 真机。
- 现状：L1 274、L2 79、L3 5、L4 27；L5 未完成（需第二普通账号 + 第二组织）。
- 可行状态：`NATIVE_READY / H5_READY / HYBRID_READY / SERVER_REQUIRED / BLOCKED / UNVERIFIED / UNSUPPORTED`，见 `docs/research/FUNCTION-API-FEASIBILITY.md`（33 项：H5_READY 12、NATIVE_READY 10、BLOCKED 4、UNVERIFIED 3、UNSUPPORTED 4）。
- 路径口径纠正：业务接口实际为 `{server}/api` + 模块路径（`/api/api/...`）；列表接口多需 `isMobile=true`；未认证统一 401。

## 5. 数据流

```
启动 Splash(450ms) → MainActivity → WebView.loadUrl(https://<server>/mobile/)
  ├─ 未登录：H5 重定向 #/login（官方登录页；唯一入口）
  └─ 已登录：H5 门户（底部 4 标签：首页/流程中心/应用列表/设置）
  → 更多 → 设置 → 退出登录并清除会话 → 确认 → 清 Cookie/WebStorage → RESULT_SESSION_CLEARED
      → MainActivity: clearHistory + clearCache(false) + loadStartPage() → 登录页
  → 结束 onDestroy：移除 JS 接口 → stopLoading → destroy → clear
```

## 6. 外部依赖与网络边界

- 唯一业务域名：`AppPrefs.getServerUrl()`（默认 `https://zc.quanlianbao.cn`，仅 https，设置页可改）。
- 可信域名判定：`Uri.host` 严格等于配置域名（忽略大小写）；外部 https 交系统浏览器；可信 http 升级 https；危险 scheme 拦截。
- 无任何第三方统计/推送/广告/更新 SDK（仅 AndroidX、Material、ZXing）。
- 接口验证期间额外使用 **debug 验证包**（`com.quanlian.office.debug`，独立包名与 label，开启 WebView 调试）经 CDP 只读调用；该包不发布。

## 7. 已知架构限制

1. 多组织/多账号隔离（L5）未验证；通讯录无原生实现（BLOCKED），消息中心不支持。
2. 无推送通道；消息提醒依赖 H5 内刷新。
3. 不缓存业务数据到原生存储（安全优先，离线不可用）。
4. H5 业务详情页在真机出现内容区为空的观察（原因未确认）。

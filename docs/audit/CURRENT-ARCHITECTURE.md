# 当前架构（CURRENT-ARCHITECTURE）

> 审计对象：`cloudpivot-mobile-app`（v0.1.3 基线 → v0.2.0）｜审计时间：2026-12-19
> 方法：源码审读 + Git 历史 + `apk-reverse` 静态审计（aapt2 / apksigner / dex 字符串与类统计）。

## 1. 工程与版本状态（审计时点）

| 项 | v0.1.3（基线） | v0.2.0（本次） |
|---|---|---|
| Git | `master` @ `53c6d71`，工作区干净 | 本次提交（见 `git log`） |
| 包名 / 应用名 | `com.quanlian.office` / 全链办公 | 同左（覆盖升级兼容） |
| versionName / versionCode | 0.1.3 / 4 | 0.2.0 / 5 |
| 签名 | v2，内部测试证书 SHA256 `d0e0f3c3…775330` | 同证书（可覆盖安装） |
| APK 大小 | 4,989,605 B | 见 `release/version-info.json` |
| minSdk / target / compile | 24 / 34 / 34 | 同左 |
| 源码规模 | Kotlin 1,288 行（9 文件） | 约 1,900 行（10 文件 + 3 布局） |

## 2. 分层架构（v0.2.0）

```
UI 壳层     MainActivity（原生多标签）+ MaterialToolbar + BottomNavigationView
              ├─ WebTabPage × 3（HOME / WORKBENCH / TODO）：每标签独立 WebView + 刷新/加载/错误/超时
              ├─ CONTACTS：原生占位（明确未开放）
              └─ PROFILE：原生个人中心（服务器/会话状态/设置/关于/清缓存/退出）
设置/关于   SettingsActivity（服务器/清缓存/退出，返回 RESULT_SESSION_CLEARED）· AboutActivity
扫码        scan/ScanActivity + ScanViewfinderView（跟随设备方向、自绘取景框与绿色扫描线）
工具        util/AppPrefs（服务器校验/可信域名/入口 URL）· util/NetworkMonitor（网络监听）
业务层      云枢官方移动端 H5（/mobile/，hash 路由，不打包任何厂商资源）
安全边界    严格 TLS · 禁明文 · 最小 JS 桥（QuanlianDownload.saveBase64）· 外链白名单 · 最小权限
```

## 3. 关键设计决策与证据

| 决策 | 内容 | 依据 |
|---|---|---|
| 混合架构 | 原生壳 + 官方 H5 承载表单/审批/台账/报表/AI | 云枢 40 路由、370 内部接口、50 控件表单引擎已在前端实现；不重造引擎 |
| 多标签 WebView | 每标签独立 WebView、懒加载、`onPause`、`onDestroy` 销毁 | 保留各标签返回栈与状态；内存可控（最多 3 个网页标签） |
| 会话归属 | Cookie/WebStorage 由系统 WebView 管理，原生不读写 token | H5 的 `localStorage.token` + `X-LowCode-*` 头自行注入 |
| 过期登录页处理 | 标签 `isLoginPage` + 其他标签已登录 → 切回时重载路由 | 修复「标签 A 登录后，标签 B 仍停留登录页」问题 |
| 退出联动 | 我的/设置页退出 → 清 Cookie+WebStorage → 全部标签重置回登录页 | v0.1.3 只清 Cookie，不回刷页面 |
| 会话状态展示 | 仅推断展示，不作权限依据 | 避免客户端伪造权限判断 |
| 未开放页面 | 通讯录显示明确状态说明 | 产品红线：不做假数据/空按钮 |

## 4. 数据流

```
启动 Splash(450ms) → MainActivity
  → HOME WebView.loadUrl(https://<server>/mobile/)
      ├─ 未登录：H5 重定向 #/login（显示登录页）
      └─ 已登录：H5 门户
  → 用户切换工作台/待办：WebView.loadUrl(…/mobile/#/apps | #/my-instances/workitems)
      └─ 若该标签停留在旧登录页且其他标签已登录 → 自动重载目标路由
  → 结束时 onDestroy：移除 JS 接口 → stopLoading → destroy → clear
```

## 5. 外部依赖与网络边界

- 唯一业务域名：`AppPrefs.getServerUrl()`（默认 `https://zc.quanlianbao.cn`，仅允许 https，设置页可改）。
- 可信域名判定：`Uri.host` 严格等于配置域名（忽略大小写）。
- 外部 https 链接交系统浏览器；可信 http 升级 https；危险 scheme 拦截。
- 无任何第三方统计/推送/广告 SDK（仅 AndroidX、Material、ZXing）。

## 6. 已知架构限制

1. 登录后业务链路未验证（B-01），原生首页/消息/通讯录尚未数据化。
2. 多 WebView 内存占用未做 profiling（3 标签上限）。
3. 无推送通道；消息提醒依赖 H5 内刷新。
4. 不缓存业务数据到原生数据库（安全优先，离线不可用）。

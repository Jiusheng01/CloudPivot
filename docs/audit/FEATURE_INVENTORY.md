# 功能清单（FEATURE_INVENTORY）

> 审计对象：`cloudpivot-mobile-app` master（**v0.3.0**，0.3.0(7)）。
> 口径：**必须追踪调用关系**，仅源码确认的实现才标「已实现」；凡依赖外部 H5、真机或服务端行为而未核实的标「待核实」。
> 状态图例：`已实现`（源码确认，含代码路径）｜`部分实现`｜`待核实`（代码推断/未验证）｜`未实现`｜`不支持`。
> 测试状态：真机实测证据见 `docs/audit/DEVICE-TEST-REPORT.md`、`docs/audit/APK-STATIC-AUDIT.md`、`release/version-info.json`。

## 功能矩阵

| 功能 | 实现位置（文件:行） | 实现状态 | 测试状态 | 问题 |
|---|---|---|---|---|
| 启动页（品牌展示→主界面） | `SplashActivity.kt:27-41`（600ms 转场，`goNext` 20-25） | 已实现 | v0.3.0 真机（`evidence/device-v0.3.0/02-splash-release.png`） | 无 |
| 登录（官方 H5） | `MainActivity.kt:704` 加载 `AppPrefs.startUrl()`；登录页由 H5 `#/login` 提供，原生不实现 | 部分实现（原生仅承载 H5） | v0.3.0 真机手动登录成功；接口链 L2/L4 见 `AUTH-RESEARCH.md` | 原生无登录态权威来源；`session_expired` 字符串未使用（`strings.xml:113`） |
| 单 WebView 容器 | `MainActivity.kt:245-270`、`activity_main.xml:46-51` | 已实现 | v0.3.0 真机（首页/登录页渲染） | `destroy()` 未先 detach 父容器（惯例级）；每次 `onPageFinished` 重注入 shim（幂等） |
| WebView 加载态/进度/慢加载/25s 超时 | `MainActivity.kt:100-117,729-747` | 已实现 | v0.3.0 真机（03-loading） | 无 |
| 错误态（断网/不可达/超时/SSL/5xx/通用）+重试 | `MainActivity.kt:304-347,749-775` | 已实现 | v0.3.0 真机（09-error-offline、10-recovered-network） | 无 |
| 网络恢复自动重试 | `NetworkMonitor.kt:15-22` + `MainActivity.kt:168-172` | 已实现 | v0.3.0 真机 | 无 |
| 渲染进程崩溃恢复 | `MainActivity.kt:360-365`（`recreate()`） | 已实现 | 未核实 | 崩溃恢复丢失 WebView 历史（可接受） |
| 严格 TLS（不 bypass） | `MainActivity.kt:349-358`（`handler.cancel()`）；`network_security_config.xml:3-6` | 已实现 | 静态+真机（错误页 SSL 分支未在 v0.3.0 复测） | 无 |
| URL 白名单 / 外链策略 | `MainActivity.kt:499-531`（可信 https 内载、http 升 https、tel/mailto/sms/geo 外置、intent/file/content/javascript/data/blob 拦截） | 已实现 | v0.1.x 真机 + 代码审阅 | `http` 非可信仅 Toast 通用错误，无明确文案 |
| 下拉刷新 | `MainActivity.kt:182-194`（滚动到顶才允许） | 已实现 | v0.1.x 真机 | 1500ms 固定收掉刷新动画，慢页面可能提前收起（体验级） |
| 工具栏（标题/返回/扫一扫/更多） | `MainActivity.kt:207-243,420-457`；`menu_main.xml` | 已实现 | v0.3.0 真机（11-home-light） | 无 |
| 返回键导航（WebView 后退优先，根页双击退出） | `MainActivity.kt:778-795`；`isPortalHomeUrl` 412-418 | 已实现 | v0.2.1/v0.3.0 真机 | 无 |
| 扫码（ZXing + 自绘取景框/绿色光波/方向跟随） | `MainActivity.kt:221-232,541-556`；`ScanActivity.kt:16-46`；`ScanViewfinderView.kt:30-156` | 已实现 | v0.1.3 真机实扫 + v0.3.0 视觉验证 | 无 |
| 扫码结果白名单（仅可信 HTTPS） | `MainActivity.kt:541-556` | 已实现 | v0.1.3 真机 | 非可信内容仅展示前 200 字符提示 |
| 相机权限（扫码/拍照） | `AndroidManifest.xml:7`；`MainActivity.kt:137-139,382-388`；ZXing 库内 | 已实现 | v0.1.x 真机权限流程 | 见「拍照上传」问题 |
| 文件选择上传（相册/文件/多选/MIME 过滤） | `MainActivity.kt:378-389,459-495`（`ACTION_GET_CONTENT` + `EXTRA_MIME_TYPES` + 多选） | 已实现 | 登录后表单上传**未验证**（待核实） | 回调在 Activity 销毁时可能丢失（ActivityResult 机制内） |
| 拍照上传 | `MainActivity.kt:473-488`（相机 Intent + FileProvider）；`file_paths.xml:3-4` | 部分实现 | **待核实** | **疑似缺陷：拍照落盘 `externalCacheDir/camera/` 未被 `file_paths.xml` 覆盖，`getUriForFile` 会抛异常并被静默吞掉，相机入口可能不可用**（`MainActivity.kt:475,477,484-487`） |
| 附件下载（DownloadManager+UA+Cookie） | `MainActivity.kt:559-595` | 已实现 | 登录后附件下载**未验证**（待核实） | Android ≤9 需先授予存储权限（`588-591`，已处理）；下载后无主动刷新通知 |
| Blob 下载（JS 桥 saveBase64） | `MainActivity.kt:601-642`（桥）；`671-685`（注入拦截）；限制：可信域名+≤20MB+文件名过滤 | 已实现 | 待核实 | **Android ≤9 直接写公共目录未先申请存储权限**（`630-634`）；20MB base64 内存拷贝峰值高 |
| 设置页（服务器地址仅 HTTPS） | `SettingsActivity.kt:63-73`；`AppPrefs.normalizeServer:33-45`（非 https 拒绝） | 已实现 | v0.3.0 真机（05-settings-dark） | 保存后主界面 `onResume` 检测变更重载（`MainActivity.kt:814-822`） |
| 清除缓存 | `SettingsActivity.kt:75-86`（临时 WebView `clearCache(true)` + 删除 `cacheDir`） | 已实现 | 真机 | 使用一次性 WebView 实例清缓存，成本小、可接受 |
| 退出登录并清除会话（原生） | `SettingsActivity.kt:88-106` → `MainActivity.kt:152-158` 清历史/缓存+重载入口 | 已实现 | v0.2.1 debug 包真机验证；正式版复测待核实 | **只清本地 Cookie/WebStorage，不调服务端 `/user/logout`，服务端 Token 吊销未验证** |
| 关于页（版本/服务器/安全特性） | `AboutActivity.kt:9-17`；`activity_about.xml` | 已实现 | v0.3.0 真机（06/07-about） | 无 |
| 登录态展示（原生） | 无独立实现；工具栏按 URL/标题推断登录页（`MainActivity.kt:429`） | 未实现（有意） | — | 原生需权威登录态只能靠 `info_login` 接口（未接入） |
| 多组织切换（原生） | 未实现；由 H5 登录页/设置提供（`all_corp_info` 公开接口返回 4 组织） | 未实现（有意） | H5 侧可用 | 原生不做组织切换属设计决策 |
| 会话 Cookie 落盘与 flush | `MainActivity.kt:810`（onPause flush）；系统 WebView 管理 | 已实现 | — | 无 |
| 深色/浅色模式 | `values-night/themes.xml`、`values-night/colors.xml`；`configChanges` 含 uiMode（`AndroidManifest.xml:38`） | 已实现 | v0.3.0 真机（深色设置/关于/扫码） | WebView 内 H5 主题跟随自身媒体查询，未单独验证 |
| Android 12+ 系统启动页 | `values-v31/themes.xml`（windowSplashScreen*） | 已实现 | v0.3.0 真机（Xiaomi 15 / Android 17） | 无 |

## 关键结论

- 原生壳功能中 **扫码、设置、关于、启动页、错误/加载态、返回导航** 均已实现且有多版本真机证据。
- **文件上传/下载链路中「表单内真机验证」为盲区**：文件选择、拍照、DownloadManager、Blob 桥均为代码实现，但登录后表单内完整链路未在 v0.2.1/v0.3.0 复测。
- **拍照上传存在静态分析的疑似缺陷**（FileProvider 路径不匹配），需真机确认后修复。
- 登录态、多组织、服务端注销均不在原生范围内，属设计约束，不应被误判为「缺失功能」。

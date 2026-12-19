# 当前功能矩阵（CURRENT-FEATURE-MATRIX）

> 状态图例：`VERIFIED` 真实验证｜`IMPLEMENTED` 已实现未完整验证｜`PARTIAL` 部分实现｜`MISSING` 未实现｜`BLOCKED` 外部阻塞。
> 基线：v0.2.0（2026-12-19，真机 Xiaomi 15 / Android 17，包 `com.quanlian.office` 0.2.0(5)）。

## 1. 原生壳与导航

| 功能 | 状态 | 证据/说明 |
|---|---|---|
| 启动页（450ms 跳转） | VERIFIED | 真机启动截图 |
| 底部 5 标签导航（首页/工作台/待办/通讯录/我的） | VERIFIED | 真机点击切换 + UI 层级文本 |
| 顶部工具栏（标题/返回/扫码/刷新/更多） | VERIFIED | 真机截图与层级（扫一扫/刷新/更多选项） |
| 首页标签（H5 入口/登录页） | VERIFIED | 真机截图：欢迎使用奥哲·云枢 登录页、当前组织 |
| 工作台标签（`#/apps`） | PARTIAL | 真机加载成功；未登录时 H5 跳登录页，应用列表待 B-01 验证 |
| 待办标签（`#/my-instances/workitems`） | PARTIAL | 同上 |
| 通讯录（原生未开放占位） | VERIFIED | 真机 UI 文案显示未开放与规划版本 |
| 我的（原生个人中心） | VERIFIED | 服务器/会话状态/设置/关于/清缓存/退出/版本 |
| 设置页（服务器/清缓存/退出/关于） | VERIFIED | 真机打开，版本 0.2.0 |
| 关于页 | VERIFIED | v0.1.x 真机通过；v0.2.0 入口保留（我的/更多） |
| 退出登录并清除会话 | VERIFIED | 真机：弹窗确认 → 清 Cookie/WebStorage → 回登录页；Profile 状态刷新（见 DEVICE-TEST-REPORT） |
| 标签返回（WebView 后退优先→非首页回首页→双击退出） | VERIFIED | 真机：工作台按返回键回到首页 |
| 会话失效/过期登录页刷新 | IMPLEMENTED | 代码逻辑（otherLoggedIn + isLoginPage）；需登录态验证 |
| 服务器变更重载 | IMPLEMENTED | `onResume` 比较 `AppPrefs`；真机未改服务器（安全） |
| 网络异常页/重试/自动恢复 | IMPLEMENTED | 代码与 v0.1.x 真机基础验证；v0.2.0 断网复测未做 |
| 25s 加载超时兜底 | IMPLEMENTED | 每标签独立超时 runnable |
| 加载态/进度条/下拉刷新 | VERIFIED | 真机加载时「努力加载中…」；下拉刷新逻辑继承 v0.1.1 |
| 横竖屏/键盘适配 | PARTIAL | configChanges 不重建；v0.1.x 真机验证；v0.2.0 底部导航旋转未单独截图 |
| 多标签内存管理（懒加载/onPause/destroy） | IMPLEMENTED | 代码审阅 |

## 2. 原生能力

| 功能 | 状态 | 说明 |
|---|---|---|
| 扫码（ZXing + 自绘取景框 + 方向跟随） | VERIFIED | v0.1.3 真机多场景验证；v0.2.0 结果写入当前网页标签 |
| 扫码结果白名单（仅可信 HTTPS） | VERIFIED | v0.1.3 真机（普通文本/非可信域名拒绝；可信 URL 加载） |
| 文件选择（相册/文件/多选） | IMPLEMENTED | 代码继承；登录后待验证 |
| 拍照上传（FileProvider + 相机权限） | IMPLEMENTED | v0.1.x 真机权限通过；登录后待验证 |
| 附件下载（DownloadManager 带 Cookie/UA） | IMPLEMENTED | 代码继承；待登录后验证 |
| Blob 下载桥（可信域名 + ≤20MB） | IMPLEMENTED | 代码继承；待验证 |
| 外链策略 / 危险 scheme 拦截 | VERIFIED | v0.1.x 基础验证 + 代码审阅 |
| 严格 TLS（不 bypass） | VERIFIED | 代码 `handler.cancel()`；`network_security_config` 禁明文 |

## 3. 业务能力（由官方 H5 提供）

| 业务 | 状态 | 说明 |
|---|---|---|
| 登录（账号密码/验证码/组织切换） | BLOCKED | 页面正常；测试账号返回 errcode 1000（B-01） |
| 工作台应用列表 | BLOCKED | 依赖登录 |
| 待办/已办/待阅/我发起的 | BLOCKED | 依赖登录 |
| 审批详情/审批动作/流程轨迹 | BLOCKED | 依赖登录 |
| 动态表单/子表/关联/台账/报表 | BLOCKED | 依赖登录 |
| AI 助理 | BLOCKED | 依赖登录 + 服务端启用 |
| 消息中心/通知推送 | MISSING | 规划 v0.5.0 |
| 通讯录（组织架构/搜索） | MISSING | 原生占位；规划 v0.5.0 |
| 全局搜索 | MISSING | 规划 v0.5.0 |
| 多组织切换（原生） | PARTIAL | 由 H5 登录页/设置页提供 |

## 4. 质量与安全

| 项 | 状态 | 说明 |
|---|---|---|
| 签名 v2 / 证书一致 / 覆盖安装 | VERIFIED | apksigner + `adb install -r` 成功 |
| 最小权限（4 项） | VERIFIED | aapt2 badging |
| 无硬编码凭据 | VERIFIED | dex 字符串扫描（仅默认服务器 URL 等） |
| WebView 调试 Release 关闭 | VERIFIED | `BuildConfig.DEBUG` 控制 |
| JS 桥最小化 | VERIFIED | 仅 `saveBase64`，可信域名 + 大小限制 |
| apk-reverse 审计（每版） | VERIFIED | `APK-STATIC-AUDIT.md` / `APK-SECURITY-AUDIT.md` / `APK-VERSION-DIFF.md` |

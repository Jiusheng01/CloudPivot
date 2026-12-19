# 变更记录（CHANGELOG）

## v0.2.1（2026-12-19）

**主题：方向纠偏——接口能力验证优先，回退双导航，回到单 H5 容器**

- **架构回退**：删除原生底部 5 标签（`MainTab`）、多标签 WebView（`ui/WebTabPage`）、5 标签布局/图标/颜色选择器/菜单、通讯录占位页、原生「我的」；`MainActivity`/`activity_main.xml`/`strings.xml` 恢复单 WebView 容器。原 v0.2.0 实现保留在分支 `backup/v0.2.0-snapshot`（`598228e`），`release/cloudpivot-mobile-v0.2.0.apk` 保留作历史。
- **双导航消除**：唯一一级导航为云枢 H5 底部 4 标签（首页/流程中心/应用列表/设置）；原生仅保留工具栏（标题/返回/扫一扫/刷新/更多→设置/关于）。未登录仅显示官方登录页。
- **清除会话联动修复**（r2）：`SettingsActivity` 清除会话成功后 `setResult(RESULT_SESSION_CLEARED)`；`MainActivity` 用 `registerForActivityResult` 接收 → `clearHistory` + `clearCache(false)` + `loadStartPage()` 回登录页（debug 验证包真机通过）。
- **debug 验证包**：debug 构建 `resValue app_name = 全链办公·验证`（`com.quanlian.office.debug`，开启 WebView 调试，仅内部验证，不发布）。
- **接口能力验证**：
  - 无凭据探针（公开接口 200、未认证 401）；
  - 用户真机手动登录（不提供/不写入凭据）→ debug 验证包 CDP 只读 4 波 → **27 个接口 L4**（普通账号 `admin=false`，单账号单组织）；
  - 关键口径纠正：业务接口实际为 `{server}/api` + 模块路径（`/api/api/...`）；列表接口需 `isMobile=true`；`favorites/list_recently_used_app` 实测 404；
  - `docs/research/api-validation/api-validation-results.json` 385 条（L1 274 / L2 79 / L3 5 / L4 27）；L5 未验证。
- **交付报告**：`API-VALIDATION-REPORT.md`、`FUNCTION-API-FEASIBILITY.md` + JSON（33 项：H5_READY 12 / NATIVE_READY 10 / BLOCKED 4 / UNVERIFIED 3 / UNSUPPORTED 4）、`CONTACTS-FEASIBILITY.md`（BLOCKED）、`AUTH-SESSION-VALIDATION.md`、`ORGANIZATION-ISOLATION-REPORT.md`、`NAVIGATION-REDESIGN.md`。
- **文档重写/同步**：架构设计、路线图、需求、eTeams 对照、审计 7 份、README、AGENTS、PROGRESS、开发日志、测试报告、release 元数据。
- **真机（Xiaomi 15 / Android 17）**：覆盖安装、单导航、用户手动登录、门户首页、应用列表（2 分组/1 应用）、工具栏菜单、设置页（0.2.1）、返回键、清除会话回登录页（debug 包）、无崩溃；应用详情二级页无 H5 底栏但内容区为空（原因未确认）。
- 版本：0.2.1（versionCode 6）；APK 4,990,105 bytes；SHA256 `cdcf930daf92e264dd70907c415d2f526362872275ffa9c412000abd18013c71`；同证书 v2 签名，可覆盖 v0.1.x / v0.2.0。

## v0.2.0（2026-12-19，已回退）

**主题：原生多标签框架（底部导航 + 我的 + 通讯录占位 + 会话联动）——方向偏差，已被 v0.2.1 回退，实现保存在 `backup/v0.2.0-snapshot`**

> 回退原因：原生底部 5 标签与云枢 H5 底部 4 标签重复（双导航）；通讯录无已验证能力支撑仅为占位页；未先做接口验证即预设入口。APK 与测试记录保留作历史。

- 原生底部导航 5 标签

**主题：原生多标签框架（底部导航 + 我的 + 通讯录占位 + 会话联动）**

- 原生底部导航 5 标签：首页 / 工作台 / 待办 / 通讯录 / 我的（Material BottomNavigationView + 矢量图标）。
- 多标签 WebView 框架（`Ui/WebTabPage`）：
  - 首页 = `/mobile/`；工作台 = `/mobile/#/apps`；待办 = `/mobile/#/my-instances/workitems`。
  - 每标签独立 WebView、下拉刷新、进度条、加载态、错误/重试、25s 超时、各自返回栈；懒加载 + 切走 `onPause` + `onDestroy` 销毁。
  - 过期登录页标签：其他标签已进入业务页时，切回自动重载目标路由。
- 原生「我的」：服务器地址、会话状态（推断展示，非权限依据）、设置、关于全链办公、清除缓存、退出登录并清除会话、版本号。
- 通讯录：明确未开放占位页（云枢 H5 无独立通讯录路由），不放假数据。
- 退出登录联动：我的/设置页退出 → 清 Cookie + WebStorage → 全部网页标签重置并回到登录页（设置页返回 `RESULT_SESSION_CLEARED`）。
- 返回键：WebView 可后退优先；否则非首页标签回首页；首页双击退出。
- 安全基线不变：严格 TLS、禁明文、最小权限 4 项、最小 JS 桥（`saveBase64`，可信域名 + ≤20MB）、Release 关闭 WebView 调试。
- 研究与审计交付：`docs/research/eteams/*`、`docs/research/cloudpivot/*`、`docs/ETEAMS-CLOUDPIVOT-COMPARISON.md`、`docs/MOBILE-ARCHITECTURE-DESIGN.md`、`docs/PRODUCT-REQUIREMENTS.md`、`docs/DEVELOPMENT-ROADMAP.md`、`docs/audit/*`。
- 版本：0.2.0（versionCode 5）；APK 5,010,765 bytes；SHA256 `10bf50c0d5541f34e91e3c40cc46aa853f8f407754543813172e160caf1fc9d7`；同证书 v2 签名，可覆盖安装。
- 真机（Xiaomi 15 / Android 17）测试：安装、启动、5 标签切换、通讯录占位、我的、设置、清缓存、退出登录→状态刷新→回登录页、返回键回首页；无崩溃。登录后业务 **BLOCKED（B-01）**。

## v0.1.3（2026-12-19）

- 扫码页方向修复：仅扫码页跟随设备方向（覆盖 ZXing 清单 `sensorLandscape` 为 `user`），不改全局方向。
- 隐藏 ZXing Possible Result Points 黄色小点（`ScanViewfinderView` 自绘 + 颜色资源透明兜底）。
- 扫码界面：深色半透明遮罩、居中正方形扫码区（横屏按屏幕高度适配）、四角扫描框、微信风格绿色光波扫描线、顶部标题与返回、中文提示与权限文案。
- 真机实扫验证：普通文本/非可信域名拒绝、可信 HTTPS URL 加载、噪点码不误识别、连续扫码。
- 版本 0.1.3（4）；APK 4,989,605 bytes；SHA256 `8c1bba43411165e4b6185cd33277a014293cf64a2d203e925efca6f79e5f4b57`。

## v0.1.2（2026-12-19）

- 修复应用名乱码（`gradle.properties` 中文转义）。
- 修复设置页 `%1$s` 占位符字面量显示。
- 版本 0.1.2（3）；APK 4,984,933 bytes；SHA256 `5b7a546af7dfa5088994dea504cdad666a9ea0ac4cfb7c612f4e617ea511728a`。

## v0.1.1（2026-12-19）

- 下拉刷新（仅页面顶部启用）、首屏 25s 加载超时兜底、WebView 兼容脚本（viewport/长按菜单）。
- 版本 0.1.1（2）；APK 4,984,801 bytes；SHA256 `b846de2ec09e56c107a68e35fddec45d5fedbfe732b88ac989510ec382df4f15`。

## v0.1.0（2026-12-19）

- 首个可交付版本：Kotlin + WebView 壳；启动页、WebView 容器、工具栏、加载/错误/重试、返回键、网络监听、设置/关于、扫码、文件选择/拍照、下载与 Blob 桥、退出清会话。
- Release APK 构建与 v2 签名；接口/H5 冒烟；真机基础测试（后续版本）。
- 版本 0.1.0（1）；APK 4,983,329 bytes；SHA256 `b85f79e3732dbfbc2dc9034233a82e9ee6ceedb01328dc215c0642c08034277b`。

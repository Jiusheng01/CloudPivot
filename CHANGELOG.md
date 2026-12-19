# 变更记录（CHANGELOG）

## v0.2.0（2026-12-19）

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

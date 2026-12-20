# P2 原生架构设计（Jetpack Compose 渐进演进）

> 日期：2026-12-20｜分支 `feature/cloudpivot-native-evolution`｜基础版本 v0.3.0（versionCode 7）
> 原则：**不推翻现有单 WebView 容器**；原生壳渐进演进；未通过接口验证的功能不进入正式导航、不设置占位入口、不展示虚构数据。

## 1. 现有代码审计结论（改动前）

| 对象 | 现状 | P2 处理 |
|---|---|---|
| `MainActivity` | 单 Activity + 单 WebView（入口 `https://zc.quanlianbao.cn/mobile/`），XML 布局 `activity_main.xml`，品牌工具栏/加载/错误/下拉刷新/文件选择/下载桥/扫码结果/返回双击退出，已于 P1 加固（令牌桥、后台保存、Cookie 异步、子框架拦截、销毁清理） | **保持不动**（仅 `onMenuItem` 增加「原生架构 Demo」菜单入口；`WebViewClient` 增补 F-05 子框架文档拦截，属 P1 修复） |
| `SplashActivity` | 品牌启动页 → `MainActivity` | 保持 |
| `SettingsActivity` / `AboutActivity` | 原生设置/关于页 | 保持；P2 Demo 复用其 Activity 入口 |
| `ScanActivity`（ZXing embedded） | 原生扫码，校验可信云枢地址，`ScanContract()` 可被 Compose `rememberLauncherForActivityResult` 直接启动 | 复用，不另写扫码 |
| `DownloadBridge` / `AppPrefs` / `NetworkMonitor` | 下载桥、SharedPreferences 配置、网络监听 | 保持；Token/Cookie 不进入 Compose 层 |
| `build.gradle` | Kotlin 1.9.24 / AGP 8.4.2 / compileSdk 34 / minSdk 24 / JDK 17 / 仅 View 体系 | 仅新增 Compose 依赖与 `buildFeatures.compose=true`，**未修改任何现有依赖版本** |
| 资源体系 | `Colors/Theme/TextAppearance` 品牌 Token、`ic_*` 线性图标、`ic_brand_nav` 云核图标 | Compose 主题色值与 XML Token 对齐，图标复用/新增 6 个矢量图标 |

## 2. 技术选型

- **语言/UI**：Kotlin + Jetpack Compose + Material 3（`androidx.compose:compose-bom:2024.06.00`，Material3 1.2.1 / UI 1.6.8；Kotlin Compose 编译器扩展 `1.5.14`，与 Kotlin 1.9.24 匹配）。
- **导航**：`androidx.navigation:navigation-compose:2.7.7`，`activity-compose:1.9.0`。
- **状态**：Compose `rememberSaveable` + `mutableStateOf`（首批仅 UI 状态：当前页、深浅色切换）。
- **后续按需引入（本轮不引入，避免未经验证的依赖）**：OkHttp/Retrofit（需先有接口验证）、DataStore、Room、Keystore、Coroutines 业务层、JUnit / Compose UI Test。签名与安全边界仍复用现有 `keystore/internal-test.jks` 与 WebView 策略。
- **兼容性**：minSdk 24 / compileSdk 34 / targetSdk 34 / JDK 17 与现有工程一致；首次解析 Compose 依赖需联网（已通过阿里云 Maven 镜像下载到本机 Gradle 缓存，之后 `--offline` 可构建）。

## 3. 模块边界（当前单 Gradle module，按 package 划分）

```
com.quanlian.office
├── NativeDemoActivity / NativeDemoApp     // P2 受控演示入口（独立于 MainActivity）
├── MainActivity / Splash / Settings / About / Scan / DownloadBridge
├── core/
│   ├── designsystem/   CloudPivotTheme.kt（CpPalette/色板/字体/Theme）、Components.kt（BrandTopBar/CpCard/CpSectionLabel/CpPrimaryButton/CpListRow/CpBanner/CpPlaceholderScreen）
│   └── navigation/     NativeRoutes（路由常量）、NativeTabs（五入口定义）
└── feature/
    ├── workspace/      WorkspaceScreen（原生工作台静态原型）
    ├── message/        MessageScreen（消息中心占位说明）
    ├── todo/           TodoScreen（待办中心占位说明）
    ├── application/    AppsScreen（应用中心占位说明）
    └── profile/        ProfileScreen（原生我的静态原型 + 深浅色开关 + 壳能力入口）
```

> 规划中的 `core/network`、`core/security`、`core/datastore`、`core/logging`、`web` 等模块在对应接口/功能通过验证后再落地，本轮不建空目录。

## 4. 设计系统「云核 Cloud Core」

- 色彩：延续 v0.3.0 品牌 Token（`brandDeep #173B70`、`brandPrimary #2563EB`、`gradientMid #1B4A94`、`brandSoft #EAF1FF`、浅灰底 `#F5F7FA`），深色对应 `#0F131B/#171C26`；材质遵循 Material 3 `lightColorScheme/darkColorScheme` + 自定义 `CpPalette`（`LocalCpPalette`）。
- 字体：`CpTypography`（titleLarge 22 / titleMedium 15 / body 14–15 / label 11–14sp），与 `docs/ui-design-system.md` 层级一致。
- 组件：`BrandTopBar`（60dp 品牌渐变，左 `ic_brand_nav` 云核图形或返回箭头，标题+英文副标题，右侧操作区）；`CpCard`（16dp 圆角 + 1dp 描边 + 无 elevation overlay）；`CpListRow`（40dp 品牌浅底图标块 + 标题/副标题 + 右箭头）；`CpPrimaryButton`；`CpBanner`；`CpPlaceholderScreen`。
- 图标：复用 `ic_brand_nav`（云核 PNG）、`ic_refresh`/`ic_server`/`ic_info`/`ic_scan`/`ic_arrow_back`/`ic_chevron_right`；新增 `ic_nav_home/message/todo/apps/profile`、`ic_theme_toggle`（24dp 线性）。
- 主题：`CloudPivotTheme(darkTheme)` 包裹整个 Demo；顶部切换按钮与「我的」开关均可切换深浅色；`SideEffect` 同步状态栏（品牌深蓝、白色图标）与系统导航栏颜色（浅色白底/深色 `#0F131B`），仅作用于原生演示界面，WebView 保持官方样式。

## 5. 首批页面与导航形态（本轮交付）

- **五入口**：工作台 / 消息 / 待办 / 应用 / 我的（`NativeTabs`）；未来「首页/消息/待办/应用/我的」对应 `NativeRoutes.WORKSPACE/MESSAGE/TODO/APPS/PROFILE`。
- **工作台**：P2 演示横幅 → 渐变 Hero 卡片（「云枢工作台」+「进入云枢 WebView」按钮）→ 能力接入状态卡（工作台/待办/应用=WebView 承载；待办/应用=待接口验证 L4；消息=未接入 L0 占位，无任何虚构数字）→ 原生壳能力列表（扫一扫 / 设置 / 关于云枢）→ 版本页脚（`BuildConfig.VERSION_NAME/VERSION_CODE`）。
- **消息/待办/应用**：统一 `CpPlaceholderScreen` 说明未接入原因 + 「打开 WebView」按钮，不展示虚构消息/待办/应用数据。
- **我的**：账号说明（不读取账号/组织/Token，由官方 H5 会话管理）→ 外观（深色模式开关）→ 原生壳能力（进入 WebView / 设置 / 关于）→ 架构边界说明 → 版本页脚。
- **导航**：`NavigationBar` + `NavHost`；底部切换 `popUpTo(startDestination){saveState=true}`、`launchSingleTop=true`、`restoreState=true`；系统返回在非首层先回工作台，再退出 Demo 返回上一层（MainActivity）。
- **入口**：`MainActivity` 溢出菜单新增「原生架构 Demo」→ `NativeDemoActivity`（`exported=false`，独立主题，`label=@string/native_demo_title`）。原有 WebView 入口、菜单、设置、关于、扫码、返回逻辑均未改动行为。

## 6. 实测结果（模拟器 `emulator-5554`，debug 包 `com.quanlian.office.debug`）

| 用例 | 结果 | 证据 |
|---|---|---|
| Debug 构建（Compose 首次引入） | PASS | `gradle assembleDebug -x lint` BUILD SUCCESSFUL（首次联网解析依赖 2m59s；修正 `isSystemInDarkTheme` 调用位置后 1m17s/50s 增量成功）；日志 `artifacts/p2/build-p2-debug.log` |
| Release 编译校验（未替换基线 APK） | PASS | `gradle --offline assembleRelease -x lint` BUILD SUCCESSFUL（48 任务，2m56s）；产物 `app/build/outputs/apk/release/app-release.apk` 9,653,310 B（较 v0.3.0 基线 5,285,971 B 增大，Compose 依赖纳入，未开启/未调优 R8 裁剪；未替换 `release/cloudpivot-mobile-v0.3.0.apk`）；日志 `artifacts/p2/build-release-check.log` |
| 安装与冷启动 | PASS | `adb install -r` Success；`am start -W NativeDemoActivity` ok（冷启动 14.6s，软件渲染模拟器） |
| 工作台渲染（浅色） | PASS | `artifacts/p2/01-workspace.png`：品牌栏、横幅、Hero、状态卡、能力列表、底部五标签 |
| 底部五入口与占位页 | PASS | `02-message.png`、`03-todo.png`、`04-apps.png`、`05-profile-light.png`；切换无崩溃 |
| 深色模式 | PASS | 点击顶部主题按钮：「我的」与工作台切换为深色（`06-profile-dark.png`、`07-workspace-dark.png`），系统导航栏同步深色；切换无重启、状态保持 |
| 原生 → WebView 跳转 | PASS | 工作台「进入云枢 WebView」→ `MainActivity`（`08-open-webview.png`、`17-webview-regression.png`）；WebView 保持既有加载态/工具栏 |
| WebView 返回逻辑 | PASS | 首页双击返回退出 MainActivity 回到 Demo（10、16）；Demo 内次级页返回回上一 Tab、根页返回上一层 |
| 设置 / 关于跳转与返回 | PASS | 我的→设置（`11-settings.png`，`SettingsActivity`）→返回 Demo；我的→关于（`12-about.png`，`AboutActivity`）→返回 Demo |
| 扫一扫 | PASS | 工作台→扫一扫 → `ScanActivity` 相机预览（`13-scan.png`）→返回 Demo；相机权限此前已授予 |
| 菜单入口 | PASS | MainActivity 溢出菜单显示「原生架构 Demo」（`14-menu-popup.png`），点击进入 `NativeDemoActivity`（`15-native-from-menu.png`） |
| 原 WebView 回归 | PASS（受限） | 原 WebView 仍加载 `https://zc.quanlianbao.cn/mobile/#/login`（`#/login` 登录页、标题 Home、桥令牌 32 位）；P1-F05 回归在登录页通过；登录后深度业务回归因未登录 NOT_RUN |
| 稳定性 | PASS | 全程 logcat 无 `FATAL EXCEPTION` / `ANR in com.quanlian.office` |
| 配置变更重建 | NOT_RUN | `NativeDemoActivity` 默认重建，未单独旋转测试（模拟器 headless；后续补测） |
| 登录后接口接入 | NOT_RUN / BLOCKED | 按规则未验证接口不接入；待用户手动登录与接口 L4 验证后推进 |

## 7. 已知问题与限制

1. **模拟器环境**：headless 软件渲染、网络慢，冷启动 10s+，H5 首次加载 15–30s；不代表真机性能。
2. **深色模式**：仅原生 Demo 界面受控；WebView 仍按官方页面样式显示（浅色）。系统栏颜色通过 `Window` API 设置，未来若启用 edge-to-edge 需改为 Insets 方案。
3. **未接入任何业务数据**：消息/待办/应用为说明性占位（L0），工作台状态文案为静态能力说明，不含虚构统计。
4. **WebView 入口为新建实例**：从 Demo 打开 WebView 通过 `startActivity(MainActivity)`（singleTask），未与 Demo 共享会话状态（WebView Cookie 由系统统一持久化，登录态仍保留在 WebView 内）；后续若需要「原生壳内嵌 WebView 片段」再评估统一 Activity 方案。
5. **Compose 依赖体积**：接入 Compose 后 Release 未混淆产物 9,653,310 B（v0.3.0 基线 5,285,971 B，约 +4.37MB，主因 `ui/foundation/material3/navigation` 及 Kotlin 协程等传递依赖）；本轮未发布、未替换基线 APK，后续需在 R8 下评估裁剪与包体策略；debug 包同样增大且不发布。
6. **Privileged/未验证边界**：测试脚本未纳入正式导航；未新增权限；`NativeDemoActivity` 不导出。

## 8. 下一阶段计划

1. 用户在模拟器手动登录后：补测 P1-F01 登录后调用、P1-F03 列表滚动帧率对比、P1-F08 下载链路、TD-03 `list_functions_by_appcode` 只读实测。
2. 接口验证通过的功能（L4）再按模块原生化：优先只读工作台卡片（`info_login`/`get_work_count`/`list_apps`），业务表单与流程保持 WebView。
3. 模块工程化：按 `core/network`、`core/security`、`core/datastore`、`feature/*` 拆包/子模块，补齐 JUnit + Compose UI Test；评估与 `MainActivity` 的统一导航容器（Native-Web 路由）。
4. 正式包在 R8 下评估 Compose 依赖与包体；更新 P2 设计与截图至 `docs/`。

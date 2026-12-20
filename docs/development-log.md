# 开发日志

## 2026-12-19

### 阶段一：继承勘察成果
- 读取 `mobile-client-research/` 全部报告与解析产物（40 条移动端路由、370 个去重接口、认证/表单/流程机制、`form-mobile-*` 引擎、`/mobile` 入口）。
- 确认关键结论：官方移动端 H5 可独立运行于普通浏览器；表单/审批可复用；登录态在 WebView localStorage + Cookie；`config.js` 中 `apiHost=/api`、`oauthHost=/user`。

### 阶段二：开发与测试环境
- 检查本机：无 Java/Android SDK/ADB/Gradle；无 Android 真机。
- 安装到 `D:/android-dev`：JDK 17（Corretto 17.0.21.1）、Android cmdline-tools（11076708）、platform-tools、platforms;android-34、build-tools;34.0.0、Gradle 8.7。
- 发现 `maven.google.com` 不可直连，`maven.aliyun.com/repository/google` 与 `dl.google.com/dl/android/maven2` 可用 → Gradle 仓库使用阿里云镜像 + google() + mavenCentral()。
- 发现主机 CPU 虚拟化被禁用（`VirtualizationFirmwareEnabled=False`）。

### 阶段三：移动端自动化测试 Skill
- 检查 WorkBuddy 已有技能：未发现可直接用于 Android 设备自动化的现成技能（本地工具链中无 Appium/Maestro）。
- 自建 `skills/cloudpivot-mobile-testing/`：SKILL.md、README、api-smoke/h5-smoke/adb-device-test 脚本、选择器参考、业务用例。
- 未安装第三方 GitHub Skill（避免供应链风险；所需能力用官方工具 adb + playwright-core 实现）。

### 阶段四：验证现有移动端 H5
- 用 playwright-core + 系统 Edge（Android 13 Pixel 6 UA，390×844）打开 `https://zc.quanlianbao.cn/mobile/#/login`：
  - 首次加载约 8 秒（首屏 chunk 较大），页面正常渲染登录页（"欢迎使用奥哲·云枢"、账号/密码输入框、"登 录"按钮、当前组织「主组织」/切换组织）。
  - 控制台无致命错误。
  - 通过官方 H5 组件链路提交测试账号（账号名不在此记录）：`get_code` 返回 `errcode 1000 账号密码错误`（直连接口同样返回 1000）。
  - 组织列表共 4 个（主组织「主组织」+ 3 个关联组织）；主组织报 1000，其余报 10001，说明账号在主组织存在但密码不符。
- 结论：普通 WebView 可用，不强依赖钉钉/企微；业务测试因凭据被拒阻塞。

### 阶段五：技术选型
- 采用 **方案 A：Kotlin + Android WebView**（理由见 `docs/architecture.md`）。

### 阶段六~七：工程与基础框架
- 创建 `cloudpivot-mobile-app`，配置 `gradle.properties` 可配置品牌/包名/版本/服务器/入口。
- 实现：启动页、WebView 容器、加载态/进度条、错误页（断网/一般错误/SSL/HTTP 5xx/渲染进程崩溃）、返回键、网络监听自动重试、设置页（服务器地址/清缓存/退出登录）、关于页、自适应图标与旧版 PNG 图标。

### 阶段八~九：登录认证与 WebView/原生适配
- 登录完全复用官方 H5（不保存账号密码、不注入 Token、不调 `/api`）。
- 实现文件选择（相册/文件/多选 + 相机拍照 FileProvider）、DownloadListener、blob 下载注入脚本 + 受限桥接（可信域名 + 20MB 限制）、ZXing 扫码（仅可信域名链接可打开）、外链白名单与危险 scheme 拦截、禁止明文与证书 bypass。

### 阶段十二：APK 构建
- 修复非 ASCII 路径检查（`android.overridePathCheck=true`）与 `versionCode` 变量冲突后，`assembleRelease` 成功（首次 5m56s）。
- APK：4,983,329 bytes，`com.quanlian.office` v0.1.0（versionCode 1），v2 签名验证通过。
- 输出 `release/cloudpivot-mobile-v0.1.0.apk` 与 `SHA256SUMS.txt`。

### 阶段十三：Android 设备测试（阻塞）
- `adb devices` 无设备。
- 安装 emulator 37.3.10.0 + `system-images;android-30;google_apis;x86_64`，创建 AVD `test30`；修正 SDK 目录布局后启动仍失败：`x86_64 emulation currently requires hardware acceleration! ... Unable to open AEHD device: ERROR_ACCESS_DENIED`。日志存 `evidence/logs/emulator-attempt.log`。
- `adb-device-test.sh` 输出 `NO_DEVICE`，存 `evidence/test-results/device-test.txt`。

### 阶段十四~十七：自动化测试与交付
- `api-smoke.mjs`：6/7 通过（登录失败 1000）。
- `h5-smoke.mjs`：5/6 通过（登录失败 1000），截图存 `evidence/screenshots/`。
- 安全与发布检查：代码/资源无凭据、Release 关闭 WebView 调试、无明文流量、桥接最小化、权限最小化。
- 文档：README、AGENTS、docs/*、release/*、skill 文档。
- 已知阻塞：B-01 测试账号密码被拒；B-07 无 Android 设备。

### 阶段十八：迁移到新电脑 + 环境重建 + v0.1.1（2026-12-19 11:00~12:00 GMT+8）
- 背景：项目从原电脑迁移至 `D:/AndroidProjects`，原 `D:/android-dev` 工具链未随迁；本机仅有 Node 22 / npm 10 / Git 2.55 / Python / Edge。
- 环境重建（全部安装到 `D:/android-dev`，未装 Android Studio/模拟器/系统镜像）：
  - JDK：Amazon Corretto 17.0.21.1 → `D:/android-dev/jdk/jdk17.0.21_1`（java -version 验证通过）
  - Android cmdline-tools 11076708 → `D:/android-dev/sdk/cmdline-tools/latest`
  - SDK 组件：platform-tools（ADB 37.0.3）、platforms;android-34、build-tools;34.0.0（aapt2 2.19）已安装并验证
  - Gradle 8.7（腾讯镜像）→ `D:/android-dev/gradle/gradle-8.7`
  - Appium 2.19.0 + UiAutomator2 驱动 3.0.2 → `D:/android-dev/npm-global`（Chromedriver 因网络 403 下载失败，用 `APPIUM_SKIP_CHROMEDRIVER_INSTALL` 跳过；原生定位不强依赖）
  - webdriverio 9（Appium 客户端）→ 工程 devDependencies
  - 新增 `D:/android-dev/env.sh` 统一环境变量脚本
- 迁移修复：`local.properties` 的 `sdk.dir=D:/android-dev/sdk` 在新环境仍然有效，无需改动；`android.overridePathCheck=true` 继续支持当前非 ASCII 上级路径无关（本路径为纯 ASCII）。
- 签名密钥核验：`keystore/internal-test.jks` 完整，keytool 读取证书 SHA256 `D0:E0:F3:C3:...:77:53:30`，与 v0.1.0 记录一致。
- 可复现构建验证：`gradle clean assembleRelease -x lint` 成功（BUILD SUCCESSFUL，48 任务），新 APK 由同一证书签名（v2，证书指纹一致）。
- v0.1.1 开发（低风险可靠性/体验改进，不触碰云枢业务）：
  1. 下拉刷新：集成 SwipeRefreshLayout（原依赖已引入未用），仅页面滚动到顶部时启用，刷新与错误重试联动。
  2. 首屏加载 25 秒超时兜底提示（新字符串 `error_load_timeout`），避免官方 H5 chunk 较大时用户无限等待。
  3. WebView 兼容脚本：viewport meta 修正、长按图片/链接菜单拦截（幂等注入）。
  4. 版本号 0.1.0(1) → 0.1.1(2)。
- 验证：v0.1.1 `assembleRelease` 成功；APK 版本/签名/元数据校验通过；与原证书一致可覆盖安装。
- 测试环境：Appium Server 可启动；ADB 无设备连接（B-07 仍阻塞）；新增 `scripts/testing/appium-e2e.mjs` 真机自动化脚本（凭据仅环境变量，结果脱敏）。
- 冒烟复测：api-smoke 6/7（入口/配置/公钥/未认证 401 均通过，登录因未提供凭据跳过）；h5-smoke 受沙箱环境 Edge 进程被关闭影响未能启动浏览器（环境限制，非项目缺陷）。

### 阶段十九：Android USB 真机测试与 v0.1.2 修复（2026-12-19 12:00~13:00 GMT+8）
- 设备：Xiaomi 15（24129PN74C，dada），Android 17（API 37），WebView 158.0.8127.92，屏幕 1200×2670，ADB 序列号 5ac0e127。
- 环境初始化（用户手动操作）：USB 调试授权（unauthorized→device）；开发者选项开启「USB 安装」（解决 INSTALL_FAILED_USER_RESTRICTED）；开启「USB 调试（安全设置）」（解决 input 注入 INJECT_EVENTS 被拒）。
- Appium：加 `appium:ignoreHiddenApiPolicyError=true` 绕过 HyperOS 不允许 `settings put hidden_api_policy` 的限制，UiAutomator2 会话可建立；探测脚本 appium-probe.mjs 完成会话/页面源/截图/点击刷新/返回键。
- 安装：手机原未安装 → 安装 v0.1.1(2) 成功 → 修复后覆盖安装 v0.1.2(3) 成功（保留数据）。
- 基础功能（全部 PASS）：冷启动 171ms/137ms、启动页、WebView 加载（首次受手机→Cloudflare 链路差影响较慢，系统浏览器对照同样慢；缓存后快）、登录页显示、滚动、返回键（双击退出 Toast）、下拉刷新（v0.1.1 新增）、切换组织/忘记密码跳转、设置页、关于页、网络异常页（改无效服务器→ERR_NAME_NOT_RESOLVED→重试→恢复默认）、后台切换、重启、相机权限（扫一扫触发权限弹窗→ZXing 扫码页）、退出登录（清除会话 Toast）。全程无崩溃/ANR。
- 发现并修复 2 个客户端缺陷 → v0.1.2：
  - D-01 应用名乱码（启动页/标题栏/关于页/权限弹窗/APK label）：gradle.properties 中文 APP_NAME 被 java.util.Properties 按 ISO-8859-1 读取 → 改用 `\u5168\u94fe\u529e\u516c` 转义。
  - D-02 设置页 server_tip 显示字面量 %1$s：布局未格式化 → 加 id + SettingsActivity 用 getString(R.string.server_tip, AppPrefs.defaultServer())。
- v0.1.2：versionName 0.1.2 / versionCode 3，SHA256 5b7a546a…11728a，同证书 v2 签名；覆盖安装后回归 D-01/D-02 均修复。
- 登录/业务测试：BLOCKED（未提供测试账号凭据；按任务要求不猜测/不反复尝试错误密码）；文件选择依赖登录同样 BLOCKED。
- 证据：evidence/screenshots/real-13..41.png、evidence/logs/logcat-real-device.txt；脚本 scripts/testing/appium-probe.mjs（新增）、appium-e2e.mjs（补 ignoreHiddenApiPolicyError）。

### 阶段二十：v0.1.3 扫码页方向修复、界面优化与真机实扫（2026-12-19 13:00~14:15 GMT+8）
- 背景：扫描是否前往的测试中暴露扫码页竖持横屏、界面为 ZXing 默认样式且带黄色小点；用户随后追加要求：扫描线动效（微信风格绿色光波）、横屏扫码应横屏且扫码框适配屏幕。
- 根因定位：
  - D-03 竖持横屏：`zxing-android-embedded` 的 `CaptureActivity` 清单声明 `sensorLandscape`，且 `ScanOptions` 默认锁定方向。
  - D-04 黄色小点：ZXing `ViewfinderView.onDraw` 绘制的 Possible Result Points（`addPossibleResultPoint` 累积）。
  - D-05 权限提示标题显示「条码扫描器」：库自带 `values-zh-rCN` 文案优先。
- 实现（新增 `scan` 包与布局资源）：
  - `ScanActivity : CaptureActivity()`，重写 `initializeContent()` 使用自定义 `activity_scan.xml`（`DecoratedBarcodeView` + `view_scan_scanner.xml` + 顶部「扫一扫」标题与左上角返回）。
  - `ScanViewfinderView : ViewfinderView`：深色半透明遮罩 `#99000000`、居中正方形扫码区（竖屏 `w*0.78`，横屏 `min(h*0.68, w*0.6)`）、四角 3.5dp 白色圆角描边、微信风格绿色渐变光波（`ValueAnimator` 2200ms 无限循环，`clipRect` 裁剪在扫码框内，带宽随框尺寸自适应）、`addPossibleResultPoint` 空实现不累积黄点；`onFramingRectChanged` 回调供提示文案动态定位（横屏紧贴框下 8dp，竖屏 28dp，带上限防遮挡）。
  - 清单：`ScanActivity` 与库 `CaptureActivity` 均覆盖为 `screenOrientation="user"` + `Theme.QuanlianOffice.Scan`（`tools:replace`），仅扫码页跟随系统方向，不改主界面；`ScanOptions.setOrientationLocked(false)`。
  - 资源：`values` 与 `values-zh-rCN` 覆盖 ZXing 中文文案（`zxing_app_name=扫一扫` 等，满足 lint ExtraTranslation），`colors.xml` 将 `zxing_possible_result_points` 兜底为全透明。
  - `MainActivity`：扫码 Options 增加 `SHOW_MISSING_CAMERA_PERMISSION_DIALOG` 与中文缺失权限提示；`handleScanResult` 记录可信/拒绝分支与 host 日志（不记录二维码内容）。
- 迭代（用户真机反馈后）：
  - 静态扫描线改为循环绿色光波。
  - 扫码页支持横屏（`screenOrientation` 由 `portrait` → `sensor` → 最终 `user`；`sensor` 在系统强制旋转设置下不跟随，`user` 正常）。
  - 横屏扫码框由固定比例改为按屏幕高度适配。
- 构建：`assembleRelease -x lint` 成功；v0.1.3(4) SHA256 `8c1bba43411165e4b6185cd33277a014293cf64a2d203e925efca6f79e5f4b57`，4,989,605 bytes，与 v0.1.0~v0.1.2 同一内部测试证书（v2），可直接覆盖安装。
- 真机测试（Xiaomi 15 / Android 17）：
  - 竖屏两帧截图光波峰位 y=1276→932 证实在动；无黄色小点；预览比例正常（`real-62/63`）。
  - 横屏（`mRotation=1`）扫码页横屏、扫码框适配屏幕（`real-55/56`）；运行中切换方向 Activity 重建，相机客户端仍为 `com.quanlian.office`。
  - 返回：左上角按钮与系统返回键均回主界面，`dumpsys media.camera` 显示 `Device 0 is closed`。
  - 权限：撤销相机权限后打开扫码触发系统弹窗；拒绝后显示中文提示（`real-42/43`），确定回主界面；再次打开并授权后扫码可用、退出释放相机。
  - 实扫（本地展示二维码，真机对准扫描）：普通文本 `HELLO-QUANLIAN-2026` 被拦截提示不可信（`real-57`）；`https://example.com/quanlian-scan-test` 被拦截不跳转（`real-58`）；`https://zc.quanlianbao.cn/mobile/?from=scan-test` 日志 `scan result accepted, loading trusted host=zc.quanlianbao.cn` 并加载登录页（`real-59`）；噪点无效码不误识别、页面保持（`real-60`）；随后切换可信 URL `https://zc.quanlianbao.cn/mobile/` 连续扫码成功（`real-61`）；全程无 FATAL/ANR。
- 文档与交付：README、PROGRESS、开发日志、测试报告（第 12 节）、`release/` 更新说明/安装说明/已知问题/version-info/SHA256SUMS 同步；证据 `evidence/screenshots/real-42/43/55~63-v013-*.png`、`evidence/logs/scan-v013-logcat.txt`、`evidence/qr-test/`（测试二维码与展示页）。
- 遗留：B-01 有效测试账号未提供，登录与业务流程测试仍 BLOCKED；测试后已恢复设备旋转设置并关闭测试浏览器窗口与本地服务。

### 阶段二十一：v0.2.0 原生多标签框架（2026-12-19 14:15~16:40 GMT+8）——后被回退
- 实现：原生底部 5 标签（首页/工作台/待办/通讯录/我的）、多标签 WebView（`MainTab`、`ui/WebTabPage`、`view_tab_*.xml`、5 个导航图标）、通讯录未开放占位页、原生「我的」、退出登录联动全标签重置、过期登录页自动重载、返回栈；会话清理 `RESULT_SESSION_CLEARED`。
- 构建：`release/cloudpivot-mobile-v0.2.0.apk`（5,010,765 B，SHA256 `10bf50c0…af1fc9d7`，0.2.0/5，同证书 v2）。
- 真机：覆盖安装、启动登录页、5 标签、工作台/待办标签加载（未登录跳登录页）、通讯录占位、我的、设置、清缓存、退出登录→状态刷新→回登录页、返回键回首页；无崩溃。
- 研究：eTeams 静态分析（217 MB、11 dex、116 `.so`、RN 1,392 类）与体验采集；云枢移动端研究（40 路由/370 接口）；对照矩阵、架构设计、需求、路线图、审计 7 份。
- 遗留：B-01 未解除；登录后业务 BLOCKED。文档同步与 Git 提交未完成，随后用户要求"暂停"。

### 阶段二十二：方向纠偏（接口能力验证优先）+ v0.2.1 回退与交付（2026-12-19 17:00~23:00 GMT+8）
- 用户指令：停止在 v0.2.0 双导航上继续堆原生页面；原则"eTeams 决定体验参考方向，云枢决定实际功能范围，真实接口验证决定是否进入开发"；先验证接口再决定入口；优先解决真实登录；通讯录专项；建立 L0~L5 档案与功能可行性矩阵；重设计导航；修复登录状态与双导航。
- 保护成果：`git checkout -b backup/v0.2.0-snapshot` 提交 `598228e`（v0.2.0 代码+研究+证据），master 快进合并后保持在 master 工作；不回退历史、不删除研究文档。
- 登录：不尝试历史无效密码；请用户在真机 APP 内手动登录（正式版一次、debug 验证包一次）→ 用户确认为手动登录成功。判定以 `info_login` `errcode=0`、`admin=false` 为准。
- 回退：`git checkout 53c6d71 -- MainActivity.kt SettingsActivity.kt activity_main.xml strings.xml`，删除 v0.2.0 专有文件（`MainTab.kt`、`ui/WebTabPage.kt`、5 个导航图标、`bg_pill.xml`、`nav_item.xml`、`view_tab_*.xml`、`menu_bottom_nav.xml`）；移植最小修复：`SettingsActivity.RESULT_SESSION_CLEARED=100` + `MainActivity.settingsLauncher`（清历史/缓存+重载入口）。
- 版本：`gradle.properties` 0.2.1/6；debug 构建 `resValue app_name="云枢·验证"`（`com.quanlian.office.debug`；v0.3.0 统一品牌后的名称）。
- 构建：r1 `3a31aa19…`（4,989,609 B）→ 补清会话联动后 r2 `release/cloudpivot-mobile-v0.2.1.apk`（4,990,105 B，SHA256 `cdcf930daf92e264dd70907c415d2f526362872275ffa9c412000abd18013c71`）；debug 验证包 `evidence/api-validation/cloudpivot-mobile-v0.2.1-debug-validation.apk`（不发布）。
- 探针：无凭据 HTTP 探针（`http-probes.json`/`http-probes-2.json`）：`/user/public/getKey`、`/user/public/relatedcorp/all_corp_info` 200；`/api/*` 无/无效 token 401；部分 `/mobile/config.js`、`/api/organization/*` 超时（记录为 timeout≠不存在）。
- H5 静态扫描：1110 个 chunk 路径引用与调用名（`mobile_chunk_path_refs.json`、`mobile_call_name_scan.json`）→ L1/L2 证据。
- 实时只读验证（cdp）：`adb forward tcp:9223 localabstract:webview_devtools_remote_<pid>`；`live_validate.mjs` 在页面上下文 `fetch` 只读 GET，token 仅内存读取组头；输出 status/errcode/errmsg/bytes/结构摘要（不落盘原始响应）；4 波 `wave1~4_input.json` → `live-session-wave1~4.json`。
  - 首波大量 404 → 定位实际 URL 为 `/api` + 模块路径（`/api/api/...`）；修正后重跑成功。
  - `list_apps`/`list_app_groups`/`list_recent_bizModel` 缺 `isMobile` 10005；`favorites/list_favorites_app` 缺 `isMobile` 50000；补齐后成功。
  - `get_dept_info` 需 `deptId`、`get_parent_departments` 需 `departmentId`、`departments` 需 `id`（首测参数名错→10005→改正后成功）。
  - `favorites/list_recently_used_app` 始终 404（记录不可用）；`get_corp_root_dept_info` 40005；`search_bizModels` 缺 searchKey 10005；`get_participant_tree` 缺 workItemId 10005；`getSelectorRange` 40007/10009。
  - 结果：27 个接口 L4（普通账号单账号单组织）；L3 5 条。
- 档案：`gen_catalog.py`（370 模块路径 + 13 auth/组织补充，385 条）→ `apply_live.py` 合并实时结果；`gen_feasibility.py` 生成 33 项功能矩阵（H5_READY 12 / NATIVE_READY 10 / BLOCKED 4 / UNVERIFIED 3 / UNSUPPORTED 4）。
- 报告：`API-VALIDATION-REPORT.md`、`CONTACTS-FEASIBILITY.md`（结论：暂不开发原生通讯录、不纳入导航、BLOCKED 等 L5）、`AUTH-SESSION-VALIDATION.md`、`ORGANIZATION-ISOLATION-REPORT.md`、`NAVIGATION-REDESIGN.md`。
- 真机 v0.2.1（Xiaomi 15 / Android 17）：覆盖安装正式版与 debug 验证包；单导航确认（仅 H5 底部 4 标签）；登录后门户首页、应用列表（默认/众创两分组，应用「机械租赁项目管理」）、工具栏菜单、设置页（0.2.1）、返回键；应用详情二级页无 H5 底栏但内容区为空（原因未确认，TD-03）；debug 包设置清除会话→确认→回官方登录页（截图 23）；`logcat -b crash` 无记录。证据 `evidence/device-v0.2.1/`。
- apk-reverse 复审：v0.2.1（4,990,105 B，925 项，11 自有类，权限/组件同 v0.1.3；相对 v0.1.3 仅 5 项变更；相对 v0.2.0 移除 11 项资源与 2 个类）；复核 dex `evidence/audit/v0.2.1/classes.dex`（r2，SHA256 `457809f6…`）。
- 文档：架构设计/路线图/需求/对照矩阵/审计 7 份/README/AGENTS/CHANGELOG/PROGRESS/test-report 同步；release 元数据更新（version-info 0.2.1、SHA256SUMS 追加、更新说明/安装说明/已知问题）。
- 阻塞：L5 多账号/多组织隔离（需第二普通账号+第二组织）；写操作验证（需授权隔离实验应用）；TD-03 二级页空内容；正式版清会话直接复测。

### 阶段二十三：v0.3.0 品牌升级与 UI 全面重构（2026-12-19 23:00~次日 00:30 GMT+8）
- 需求：把功能可用但外观普通的 APP 升级为独立品牌「云枢 CloudPivot」v0.3.0；保持单 H5 容器与官方云枢 `/mobile/` 不变，不修改服务器/前端/数据库；覆盖品牌、图标、启动页、工具栏、登录页外层、加载/错误、设置/关于/扫码；真机回归；发布交付。
- 品牌设计：三方案探索（`design/explore_logos.py`）→ 比较板 `docs/brand/concepts/logo-comparison.png` → 定稿「云核 Cloud Core」（实心云 + 45° 圆角菱形镂空 + 白色核心点；光学偏移 dx=-1.25/dy=3.0）；`design/generate_brand_assets.py` 生成 1024 母版 PNG/SVG、透明标志、组合、导出与 Android 资源（自适应/圆形/单色/深色背景/5 密度/`drawable-xxhdpi/ic_brand_nav.png`）。用户审阅确认以母版 `cloudpivot-logo-master-1024.png`（SHA256 `de76c16b…51c362`，与用户指定图逐像素一致）作为正式 APP 图标。
- 设计规范：`docs/brand-design.md`（定位、Logo 三方案比较、构图安全区、色彩/字体、资产与复现）、`docs/ui-design-system.md`（设计 Token、组件与状态规范、单 H5 容器/双导航防线、深色模式、登录/键盘/返回语义、验收对照）。
- 资源与主题：重写 `values/colors.xml` 品牌语义色、新增 `values-night/colors.xml`；`themes.xml` 浅色/深色 / `SplashBase` / `Toolbar` / `Scan`、8 级 `TextAppearance`；新增 `values-v31/themes.xml`（`windowSplashScreenBackground/AnimatedIcon`）；统一弹窗/菜单中性品牌表面（`colorSurfaceContainer*` + `elevationOverlayEnabled=false`）；16+ 线性图标与卡片/输入/胶囊/遮罩/启动页 drawable；strings 全量重写（`brand_name=云枢` 与 `app_name` 解耦，debug 桌面 label 为「云枢·验证」）。
- 页面重构：`activity_main.xml`/`MainActivity.kt`（60dp 工具栏、品牌加载态、分类错误页、错误详情、重试、页脚、`slowLoad` 4.5s、`timeout` 25s、隐藏 WebView 错误页）；`activity_splash.xml`/`SplashActivity.kt`（浅色渐变 + 轨道环 + 160dp 图标 + 文字块动态定位，600ms）；`activity_settings.*`（Hero + 分组卡片 + IME 完成保存 + 退出确认）；`activity_about.*`（Hero/产品/隐私/安全/服务地址/声明）；`activity_scan.xml`/`ScanViewfinderView.kt`/`ScanActivity.kt`（品牌胶囊、顶部遮罩、横屏取景 0.58 与提示间距 10dp）。
- 工具栏/返回：`updateToolbar` 标题去重（首页/登录/错误 → 云枢/CloudPivot；业务子页显示 H5 真实标题且无副标题）；`isPortalHomeUrl` 使首页与登录页用品牌图形标、业务子页用返回箭头；登录/错误隐藏扫一扫；首页返回「再按一次退出云枢」；错误态不返回过期历史（`loadStartPage` 清历史，Back 屏蔽回退）。
- 登录体验修复（用户反馈）：复现 `adjustResize` 下键盘将 369×698 视口压至 375/359，组织栏由 y=636 跳到 314 与「忘记密码」重叠、登录按钮被裁切；Vue 模型密码态长度 0、按钮 `--disabled`。修复：主界面 `adjustPan`（键盘打开视口保持 698，组织栏 y=636 不变）；`injectWebViewCompatShim` 在 `.login-account input` 的 `input` 事件补发原生 `change`（复用 H5 既有校验，不改 DOM/样式）；WebView `importantForAutofill=noExcludeDescendants`。复测：密码输入后按钮立即移除 disabled 类、高亮，收起键盘单击一次登录成功（用户授权测试账号，凭据未落盘）。系统「保存账号密码」弹窗为 OS 行为，选择取消并记录于已知问题。
- 构建：debug 共 7 轮（日志 `evidence/logs/build-v0.3.0-debug-1~7.log`）；正式版 `gradle --offline assembleRelease -x lint` BUILD SUCCESSFUL（48 任务，2m58s，`build-v0.3.0-release-1.log`）；`release/cloudpivot-mobile-v0.3.0.apk` 5,285,971 B，SHA256 `690a1b57ffafd6b1dff0562402f70890a39a55928396f50073c5892d87e07ec1`，versionCode 7 / 0.3.0；v2 签名证书 SHA256 `d0e0f3c3…775330` 与 v0.2.1 一致；aapt2 校验 label 云枢、roundIcon、adjustPan、allowBackup=false、usesCleartextTraffic=false、权限 4 项。
- 真机（Xiaomi 15 / Android 17）：正式版直接覆盖 v0.2.1 成功并保留登录态；桌面显示「云枢」+ 云核图标（`01-home-icon.png`）；启动页（深色系统下仍浅色 `02`）、加载态（`03`）、首页（`04`/`11`）、H5 标签（`59~61`）、应用详情与返回（`63~65`）、首页返回 Toast（`57/58`）、扫一扫（`08`、`66`）、设置/关于/退出确认（`68~71`、`05~07`）、断网错误页与恢复自动重试（`09/10`）、generic 错误页（`74`）、深浅色切换均通过；冷启动 `TotalTime 145ms`、PSS ≈ 144 MB、1 WebView/60 View（`evidence/logs/release-coldstart.txt`、`release-meminfo.txt`）；Release CDP 不可用；全程无崩溃/ANR。
- 文档与发布：`docs/visual-review.md`、`docs/brand-design.md`、`docs/ui-design-system.md`；更新 README、AGENTS、CHANGELOG、PROGRESS、test-report（第 14 节）、development-log、release 安装说明/更新说明/已知问题/version-info/SHA256SUMS。
- 遗留：TD-03 应用详情二级页内容为空（H5 侧，复现）；L5 多组织隔离与写操作未验证；正式版清会话未直接复测（保留用户会话）。

## 2026-12-20（阶段二十五）

### GitHub 同步与上传前安全审计
- 远程仓库 `https://github.com/Jiusheng01/CloudPivot.git`（Private，推送前为空、无分支/标签）；配置 `origin`（原无 remote）；未 force push。
- 审计：遍历 15 个提交全部对象与 536 个受控文件，未发现账号/密码/Token/Cookie/签名私钥/云密钥/个人敏感数据；`*.jks/*.keystore/*.apk/*.env/local.properties` 从未入库；`live-session-wave*.json` 仅存结构摘要；详见 `docs/audit/GITHUB-PREPUBLISH-AUDIT.md`。
- `.gitignore` 加固：构建缓存（`.kotlin/`、`out/`、`__pycache__/` 等）、凭据/签名（`.env*`、`*.p12/*.pem/*.key`、`**/keystore/*.jks`）、`*.dex`（保留 `evidence/audit/*/classes.dex`）、`release/*.apk|aab`。
- 推送：`master`（`b1837d4`）、`feature/cloudpivot-native-evolution`（`e7d2d67`）、Tag `cloudpivot-v0.3.0-baseline`（→ `b1837d4`）；`backup/v0.2.0-snapshot` 仅本地保留；远端 SHA 与本地一致。
- 后续约定写入 `AGENTS.md` §8：独立任务完成 → 更新 `docs/PROGRESS.md` → Commit → Push；重大功能 PR；正式 APK 走 GitHub Releases。

### P1-F02：blob 下载桥移出主线程 + 解码前大小校验
- 问题（审计 F-02）：`DownloadBridge.saveBase64` 在 `runOnUiThread` 内同步 `Base64.decode`（最大 20MB）并写盘，且先解码后判断大小。
- 改动（`MainActivity.kt`）：新增 `MAX_BRIDGE_BASE64_CHARS=28*1024*1024` 入参字符数预检；`bridgeSaveExecutor` 单线程后台执行解码与写盘（`saveToMediaStore`/`saveToPublicDownloads`，失败清理 `IS_PENDING` 半成品）；结果经 `mainHandler` 提示并跳过已销毁 Activity；`onDestroy` 关闭执行器。
- 验证（debug 包 `com.quanlian.office.debug`，模拟器）：构建 `assembleDebug` 成功；CDP 调用桥接——小文件 16B 内容正确；16M base64（12MB 解码）SHA256 与预期一致；29M 字符超限入参被解码前拒绝且未生成文件；调用后页面 JS 正常。证据 `artifacts/emulator/f02-*.png`。
- 残余：JNI 字符串跨桥拷贝仍随 payload 线性耗时（16M 字符 ≈3.1s、29M ≈5.6s，发生在 WebView 桥接线程，不在 Android 主线程）；如需进一步降低需改分片协议（暂不做）。

### P1-F01：下载桥令牌隔离（iframe 防护）
- 问题（审计 F-01）：`DownloadBridge` 仅校验主框架 URL，页面内不可信 iframe 也能调用 `saveBase64`；且实测即使 WebView 处于网络错误页，`window.CloudPivotDownload` 依旧存在。
- 改动（`MainActivity.kt`）：`onPageFinished` 用 `SecureRandom` 生成 128-bit 十六进制令牌写入 `bridgeToken` 并通过主框架 `evaluateJavascript` 注入 `window.__qlBridgeToken`；`onPageStarted` 立即清空令牌；`saveBase64(fileName,mimeType,base64,token)` 首行常量时间校验令牌（空/错/旧令牌拒绝）；blob 下载 shim 调用时回传 `window.__qlBridgeToken`。
- 验证（debug 包，模拟器 / CDP）：`window.__qlBridgeToken` 长度 32；3 参旧式调用 → `Method not found`；32 位错误令牌 → 静默拒绝无文件；正确令牌 → 生成 `ql_f01_ok.txt`（9B）；错误令牌不产生文件。证据记录于 PROGRESS。

### P1-F04：onDestroy 解绑与回调清理
- 问题（审计 F-04）：`onDestroy` 仅 `cancelLoadingWatchdogs` + `bridgeSaveExecutor.shutdown` + 移除 JS 接口/stoppLoading/destroy，未解除 WebView 的父容器引用、未清空 `mainHandler` 延时任务与文件选择/下载/相机待处理回调，存在退出后回调已销毁 Activity 的风险。
- 改动（`MainActivity.kt`）：`mainHandler.removeCallbacksAndMessages(null)`；`filePathCallback` 回传 null 并将 chooser/download/camera 引用置空；`networkMonitor.stop()`；`bridgeToken=""`；`webChromeClient=null`；替换为空 `WebViewClient`；`(webView.parent as ViewGroup).removeView(webView)`；`removeAllViews()`；`destroy()`。
- 验证：debug 构建成功；模拟器 `-wipe-data` 冷启动后安装运行，两次返回键退出到 Launcher，logcat 无 FATAL/`webview destroy failed`/应用 ANR。期间因宿主内存仅约 100MB 出现 WebView 首次类初始化缓慢的应用 ANR；`adb reboot` 后模拟器 system_server 不稳定，改用 `-wipe-data -no-snapshot-load` 冷启动（225s）恢复，出现 1 次 SystemUI ANR（环境限制，非应用代码）。

### P1-F03：滚动监听去抖
- 问题（审计 F-03）：`setOnScrollChangeListener` 每帧直接写 `swipeRefresh.isEnabled = scrollY <= 0`。
- 改动（`MainActivity.kt`）：计算 `enabled` 后仅在与当前 `swipeRefresh.isEnabled` 不同时赋值。
- 验证：debug 构建成功；模拟器（清数据冷启动）安装启动并执行 3 次上下滑动无崩溃/应用 ANR（页面仍在 H5 Loading，未取得滚动帧率前后对比）。

### P1-F08：Cookie 同步调用移出主线程
- 问题（审计 F-08）：`onPause` 主线程调用会阻塞的 `CookieManager.flush()`；下载回调主线程调用 `CookieManager.getCookie(url)`。
- 改动（`MainActivity.kt`）：新增 `cookieExecutor`（单线程守护线程 `cloudpivot-cookie`）；`onPause` 后台执行 `flush()`；`handleDownload` 的 Cookie 读取 + `DownloadManager.enqueue` 后台执行，结果统一经 `notifyDownloadToast`（原 `notifyBridgeResult` 更名）回主线程；`onDestroy` 调用 `shutdown()`。
- 验证：debug 构建成功；模拟器安装启动，HOME 切后台再经 SplashActivity 回到前台（MainActivity resumed），无崩溃/ANR/`cookie flush failed`。未完成真实下载链路触发（登录页无下载入口，且模拟器网络较慢）。

### P1-F05：子框架导航隔离
- 问题（审计 F-05）：`shouldOverrideUrlLoading` 未区分主/子框架，不可信 iframe 的外链会触发外部浏览器/拨号，可信 http iframe 会调用 `webView.loadUrl` 把主框架顶掉。
- 改动（`MainActivity.kt`）：`handleUri(uri, isMainFrame)`；子框架 `https` 仅可信域名放行（返回 false），其余 scheme/域名一律返回 true 拦截；`tel/mailto/sms/geo` 与未知 scheme 仅主框架 `openExternal`；`http` 仅主框架可信域名升级 HTTPS 重新加载。
- 验证：debug 构建成功；CDP 注入 `https://example.com/`、`http://zc.quanlianbao.cn/mobile/`、`tel:10086` 三个 iframe，页面仍在应用内 SPA（路由正常切到 `#/login`，`__qlBridgeToken` 仍为 32 且未刷新=未整页重载），top activity 仍为 `com.quanlian.office.debug/.MainActivity`，无外部应用打开、无崩溃。证据 `artifacts/emulator/f05-01-iframe-blocked.png`。

## 2026-12-20（阶段二十六）

### GitHub 规范化核实
- `git remote -v` / `git ls-remote origin` / GitHub REST API：`origin=https://github.com/Jiusheng01/CloudPivot.git`（Private）；默认分支已是 `master`（仓库无 `main` 分支，无需切换或删除）；远端 `master=b1837d46725e746649fbc8b447c72b521b63428e`、`feature/cloudpivot-native-evolution=50b7296af6e77f0bb15f75ed748e69de175cf1ea`、Tag `cloudpivot-v0.3.0-baseline=78a6d81→b1837d4` 与本地一致；本地工作分支与 origin 同步；`backup/v0.2.0-snapshot`（598228e）仅本地。未 force push、未改 master。

### P1 专项验证（`docs/testing/P1-VERIFICATION.md`，证据 `artifacts/testing/p1/`）
- F-01（PASS）：`p1-verify.mjs f01`——令牌 32 hex、桥暴露仅 `saveBase64`、缺令牌 3 参 `Method not found`、空/错 32/错 31 令牌无文件、正确令牌文件 SHA256 `3bbad0ba…ef39d`、sandbox 跨域 iframe `SecurityError|parent_keys=1`、同源 srcdoc iframe `token_len=32|call_ok`（可信边界评估）、`Page.reload` 轮换旧拒新收、`force-stop` 重启轮换旧令牌拒绝、logcat 无 FATAL。未测：登录后调用（未登录）。
- F-02（PASS）：`f02`——16B/1MB/12MB SHA 匹配；22,020,096B 解码后超 20MB 拒绝；29,360,129 字符预检拒绝；非法 Base64 后台捕获 `bad base-64` 无文件；非法 MIME 保存 5B（观察项，无白名单）；重名 `dup (1).txt`；234 字符名净化；12MB 保存中退出文件 SHA 完整无崩溃；写入失败注入 NOT_RUN。
- F-03（BLOCKED）：去抖改动已构建并通过滚动冒烟，但无真实列表数据做改前/改后帧率与主线程对比，按严格口径由“构建+冒烟 PASS”调整 BLOCKED。
- F-04（PASS）：`f04-lifecycle.log` / `f04-recreate.log`——前后台、双击返回、加载中退出、chooser/相机权限、`getUserMedia stream_ok:1`、renderer 被杀 `onRenderProcessGone→recreate()`（页面恢复 `#/login`，`f04-renderer-recovered.png`）、`always_finish_activities=1` 后台后重启 `TotalTime 728ms` 恢复登录页；全程无 FATAL/应用 ANR；配置变更重建 NOT_RUN（MainActivity 声明 configChanges）。
- F-05（首轮 FAIL → 修复后 PASS）：首轮 CDP 显示 `shouldOverrideUrlLoading` 不回调 iframe，`https://example.com/` iframe 实际加载出 "Example Domain"（`f05-…06-28-49…json`）；修复：`WebViewClient.shouldInterceptRequest` 对非主框架文档请求（`Sec-Fetch-Dest=iframe/frame/fencedframe` 或 `Accept` 含 `text/html`）中非可信 https/非 https 返回 403 空响应；回归 `f05-…07-00-54…json` + `f05-frame-content-probe.json` + `f05-blocked-subframe.logcat.txt`：可信 favicon iframe 正常（html=299）、不可信 example.com 空文档（html=39）、http/tel/mailto/geo/intent/file/content/blob 均空文档，无外跳，主/令牌不变，无 FATAL。
- F-08（PASS 持久化）：`f08-cookie.log`——测试 Cookie → HOME → `force-stop` → 重启仍在；无 `cookie flush failed`；下载链路与退出清理 NOT_RUN；`getCookie`+`enqueue` 同后台任务顺序执行无提前发送。
- 生成工具：`scripts/testing/p1-verify.mjs`（info/f01/f02/f05）；临时探测脚本已清理。

### TD-03 调查（`docs/bugs/TD-03-APPLICATION-DETAIL-BLANK.md`）
- 静态：`28519` app-item → `53583` AppsItem `loadAppItem()` 调 `getFolder({appCode,isMobile:true})` → `/api/api/runtime/app/list_functions_by_appcode`；仅 `Array.isArray(t.data)` 才 `load(true)` 结束 loading 并写 `appItem`；非数组/异常/空值将永久空白且无空态。`live-session-wave2.json` 中 `list_apps` 应用对象 `appFunctionList:null`。
- 结论：高概率为接口返回非数组/空/权限或移动端功能配置问题（H1/H3）；在线只读实测待用户手动登录（BLOCKED）。未修改生产配置、未注入占位；给出只读 CDP 验证步骤与管理员修复建议。

### P2 原生架构首批 Demo（`docs/architecture/P2-NATIVE-ARCHITECTURE.md`）
- 依赖：Compose BOM 2024.06.00（Material3 1.2.1/UI 1.6.8）、compiler 1.5.14、activity-compose 1.9.0、navigation-compose 2.7.7；`buildFeatures.compose=true`；首次依赖解析需联网（阿里云镜像），之后离线可构建。
- 代码：`core/designsystem/{CloudPivotTheme,Components}.kt`（云核色板/字体/组件）、`core/navigation/NativeRoutes.kt`（五入口）、`feature/{workspace,message,todo,application,profile}/*Screen.kt`、`NativeDemoApp.kt`、`NativeDemoActivity.kt`（exported=false）、6 个矢量图标、`strings.xml` P2 文案；`MainActivity` 菜单新增「原生架构 Demo」；`MainActivity` 行为未变（除 F-05 修复）。
- 构建：首次 `gradle assembleDebug -x lint` 2m59s 失败于 `isSystemInDarkTheme()` 位于 `rememberSaveable` lambda；修复后 1m17s/50s BUILD SUCCESSFUL（日志 `artifacts/p2/build-p2-debug.log`）。
- 模拟器实测（`emulator-5554`，debug 包）：NativeDemoActivity 冷启动 14.6s；五 Tab 切换、浅/深色切换（含系统导航栏配色）、扫一扫、设置、关于、原生↔WebView 跳转与返回、溢出菜单入口全部通过；MainActivity 回归仍到 `#/login`（标题 Home、令牌 32）；无 FATAL/ANR；截图 `artifacts/p2/01~17*.png`。

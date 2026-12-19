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

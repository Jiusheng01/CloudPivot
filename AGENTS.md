# AGENTS.md — 项目接管与续跑说明

> 新会话/上下文不足时，按以下顺序恢复：**本文件 → README.md → docs/PROGRESS.md → docs/development-log.md → docs/test-report.md → docs/research/api-validation/API-VALIDATION-REPORT.md**，从上次完成位置继续，不从头重复。

## 1. 项目定位

- 工程：`D:/AndroidProjects/cloudpivot-mobile-app`（Android 客户端「云枢 CloudPivot」**v0.3.0**，单 H5 容器）
- 勘察依据：`D:/AndroidProjects/mobile-client-research/`（云枢 8.6.51 移动端 H5，40 路由、370 接口）
- 接口验证档案：`docs/research/api-validation/`（385 条）+ `docs/research/FUNCTION-API-FEASIBILITY.md`
- 目标系统：`https://zc.quanlianbao.cn`，移动端入口 `/mobile/`
- 技术方案：**Kotlin + Android WebView（方案 A）**，业务与一级导航复用官方 `/mobile` H5，不重写表单/流程引擎

## 2. 红线（不可突破）

1. 不修改云枢生产环境：不写生产库、不改前端/后端文件、不改 Nginx/Cloudflare、不重启服务、不改组织/权限。
2. 不绕过认证/授权/证书校验；不伪造钉钉/企微 UA 或身份。
3. 账号密码、Token、Cookie 不写入代码、资源、日志、截图、测试结果、Git；不要尝试历史无效密码；登录由用户在真机手动完成。
4. **不能凭页面标题/URL/Cookie 判断登录成功**；以 `GET /api/organization/user/info_login` 返回 `errcode=0` 为会话有效依据。
5. 业务写操作仅限已授权隔离实验应用；正式业务数据只读；不越权、不批量抓取。
6. 不把厂商专有前端资源打包进 APK；不冒充奥哲官方应用；不用 CSS 注入/JS 篡改隐藏云枢 H5 组件（仅允许已记录的最小兼容脚本：缺失 viewport 补齐、长按菜单拦截、登录表单输入时补发原生 `change` 事件、blob 下载桥）。
7. **接口优先**：任何功能进入正式 APP 前须完成 `docs/research/api-validation/` 的 L0~L4（组织/敏感类需 L5）验证并写入档案；不得先设入口再找接口；无能力不设入口、不留空白占位、不做假数据。
8. 测试失败/阻塞如实记录，不伪造通过、不删失败用例；报告区分"已发现/已验证/普通员工可用/已完成权限验收"。
9. 不破坏 `backup/v0.2.0-snapshot` 分支与历史 APK；禁止 `git reset --hard` 丢弃成果。

## 3. 本地工具链（D:/android-dev）

| 工具 | 路径 / 版本 |
|---|---|
| JDK 17 (Corretto 17.0.21.1) | `D:/android-dev/jdk/jdk17.0.21_1` |
| Android SDK（platform android-34、build-tools 34.0.0、platform-tools 37.0.3、cmdline-tools latest） | `D:/android-dev/sdk` |
| Emulator | `D:/android-dev/sdk/emulator/emulator.exe` 37.3.10 |
| API 35 系统镜像 | `system-images;android-35;google_apis;x86_64` rev 9（约 3.5GB） |
| AVD | `CloudPivot_Dev_API35`（API 35 / google_apis / x86_64 / 2 vCPU / 2048M / 720×1600 / 320dpi / 数据分区 8GB / GPU 启用 / Quick Boot / 虚拟摄像头 virtualscene） |
| Gradle 8.7 | `D:/android-dev/gradle/gradle-8.7/bin/gradle` |
| ADB | `D:/android-dev/sdk/platform-tools/adb.exe` |
| Appium 2.19 + UiAutomator2 3.0.2 | `D:/android-dev/npm-global`（Chromedriver 已跳过） |
| 统一环境变量 | `source D:/android-dev/env.sh`（脚本另由 `scripts/android/lib/AndroidEnv.ps1` 解析并注入子进程） |
| apk-reverse Skill | `C:/Users/Ben/.agents/skills/apk-reverse/`（`apk_diff.py`、`dex_strings.py`、`doctor.py`） |

> 坑：Windows 原生 python 解压/路径用 `D:/...` 而非 `/d/...`；Gradle 仓库用阿里云镜像（`settings.gradle`）；未安装 Android Studio，模拟器/构建/调试全部走命令行 SDK 工具（已足够）。
> **硬件加速（2026-12-20 实测）**：BIOS VT-x 已开，但 `HypervisorPlatform` 未启用、AEHD 未安装、当前非管理员 → `emulator -accel-check` 退出码 11，x86_64 API 35 模拟器**无法启动**（BLOCKED）。需管理员启用 WHPX 并重启（`DISM /Online /Enable-Feature /FeatureName:HypervisorPlatform /All /NoRestart`）或管理员安装 AEHD。详见 `docs/ENVIRONMENT-READINESS.md`。
> **自动化脚本入口**：`scripts/android/dev.ps1`（check/start/build/install/launch/screenshot/logs/test/regression/stop/validate）；退出码 `0=PASS｜1=FAIL｜2=BLOCKED`；全部脚本 AST + UTF-8 BOM 校验（`dev.ps1 validate`）。ADB 操作一律显式 `-s <serial>`（默认 `emulator-5554`），拒绝把非 `emulator-*` serial 当模拟器操作。
> 构建/脚本实测（Windows PowerShell 5.1，Git Bash 中调用 powershell 会被安全策略拦截，请直接用 PowerShell 工具或 cmd）。

构建（Git Bash）：
```bash
source D:/android-dev/env.sh
cd /d/AndroidProjects/cloudpivot-mobile-app
/d/android-dev/gradle/gradle-8.7/bin/gradle --no-daemon assembleRelease -x lint
# 真机/验证调试包（包名 com.quanlian.office.debug，label 云枢·验证）
/d/android-dev/gradle/gradle-8.7/bin/gradle --no-daemon assembleDebug
```

## 4. 当前进度与阻塞（v0.3.0）

- **基线（2026-12-20 核实，不再使用 versionCode 6 等旧信息）**：版本 **v0.3.0 / versionCode 7**，commit **`b1837d4`**，`master` 保持原样，基线 Tag **`cloudpivot-v0.3.0-baseline`**，所有修改在开发分支 **`feature/cloudpivot-native-evolution`**；debug 包 applicationId **`com.quanlian.office.debug`**；主控文档 `D:/AndroidProjects/CLOUDPIVOT_MASTER_EXECUTION.md`。
- **阶段进展（2026-12-20）**：模拟器安装/镜像/轻量 AVD 创建 PASS；脚本重写 + AST 校验 + 实测 PASS；P0 只读审计（含 `docs/audit/MAINACTIVITY_DEEP_AUDIT.md` 18 项）PASS（静态）；性能基线脚本与方案就绪（`scripts/testing/perf-baseline.ps1`、`perf-webview.mjs`、`docs/testing/PERFORMANCE-BASELINE.md`）。
- **阻塞（当前关键路径）**：模拟器硬件加速不可用（WHPX 未启用 / AEHD 未安装 / 非管理员）→ 模拟器启动、原始版 18 项功能回归、性能基线均 **BLOCKED/NOT_RUN**；**基线建立前不修改 WebView 核心实现**。解除：管理员启用 `HypervisorPlatform` 并重启（或安装 AEHD）。
- 当前版本：**v0.3.0（versionCode 7）**，`release/cloudpivot-mobile-v0.3.0.apk`（5,285,971 B，SHA256 `690a1b57ffafd6b1dff0562402f70890a39a55928396f50073c5892d87e07ec1`，同证书 v2，可覆盖 v0.2.1 保留登录态）；debug 验证包 `app/build/outputs/apk/debug/app-debug.apk`（6,544,011 B，SHA256 `8d4823a09d3a34486309b5dff799d4112f1f4e354f65b741640c9b83cec907a0`，不发布）。品牌「云枢 CloudPivot」，图标「云核 Cloud Core」（用户确认，母版 `docs/brand/cloudpivot-logo-master-1024.png`）。
- v0.3.0 新增：品牌视觉/设计系统（`docs/brand-design.md`、`docs/ui-design-system.md`、`docs/visual-review.md`）；启动页/加载/错误/设置/关于/扫码视觉统一；深色模式；登录页键盘与按钮修复（`adjustPan` + 登录表单 `input` 补发 `change`，不修改 H5 DOM/样式）；首页返回不再退回登录页。
- 历史：v0.2.1 单 H5 容器稳定基线；v0.2.0 原生 5 标签已回退（分支 `backup/v0.2.0-snapshot`）；v0.1.0~v0.1.3 壳能力与扫码验证保留。
- 当前形态：单 H5 容器，唯一一级导航 = H5 底部 4 标签；无原生底部导航；通讯录/消息不设入口。
- 阻塞：
  - L5 多账号/多组织隔离（需第二普通账号 + 第二组织授权）→ 通讯录仍 BLOCKED；
  - 写操作验证（需授权隔离实验应用）；
  - TD-03 应用详情二级页内容区为空（H5 侧，原因未确认）。
- 本轮真机验证（Xiaomi 15 / Android 17）：正式版覆盖安装保留登录态；桌面图标/启动页/加载/首页/H5 标签/应用详情/返回/扫一扫/设置/关于/退出确认/断网错误页与恢复自动重试/深浅色均通过；登录流程用用户授权测试账号在 debug 验证包验证（凭据不落盘）。证据 `evidence/device-v0.3.0/`。
- 真机环境要点（HyperOS）：需开启「USB 安装」与「USB 调试（安全设置）」；Appium 需 `appium:ignoreHiddenApiPolicyError=true`；`adb exec-out screencap` 在密码框聚焦时因系统隐私保护为黑屏；`adb shell` 路径前设 `MSYS_NO_PATHCONV=1`。

## 5. 接口验证要点（速查）

- 业务接口 URL = `{server}/api` + 模块路径 → 实际 `/api/api/runtime/...`、`/api/api/organization/...`；认证中心 `/user/...`；公开 `/api/public/...`。
- 列表接口需 `isMobile=true`：`list_apps`、`list_app_groups`、`list_recent_bizModel`、`favorites/list_favorites_app`。
- 错误码：`401` 未认证、`40005` 权限不足、`10005` 缺必传参数、`10009` 类型转换异常、`40007` 方法不正确、`50000` 服务异常。
- 实时验证流程：用户手动在 debug 验证包登录 → `adb forward tcp:9223 localabstract:webview_devtools_remote_<pid>` → `node evidence/api-validation/live_validate.mjs <input.json> <output.json>`（CDP 只读 GET，仅存状态/errcode/结构摘要，不落盘原始响应）。
- 结果回填：`api-validation-results.json` 由 `evidence/api-validation/gen_catalog.py` + `apply_live.py` 生成；不要手工改结构。

## 6. 常用命令

```bash
# 接口冒烟（无凭据可跑）
node scripts/testing/api-smoke.mjs
# 真机 ADB 基础测试
ADB=/d/android-dev/sdk/platform-tools/adb.exe bash scripts/testing/adb-device-test.sh
# APK 校验
source D:/android-dev/env.sh
/d/android-dev/sdk/build-tools/34.0.0/aapt2.exe dump badging release/cloudpivot-mobile-v0.3.0.apk
/d/android-dev/sdk/build-tools/34.0.0/apksigner.bat verify --verbose --print-certs release/cloudpivot-mobile-v0.3.0.apk
python /c/Users/Ben/.agents/skills/apk-reverse/scripts/apk_diff.py --summary release/<old>.apk release/<new>.apk
python /c/Users/Ben/.agents/skills/apk-reverse/scripts/dex_strings.py evidence/audit/<ver>/classes.dex --urls
```

## 7. 代码结构速查

- `MainActivity.kt`：单 WebView 容器、URL 白名单、SSL 校验、文件选择/相机、下载、blob 桥接、扫码、返回键、加载/错误态、`settingsLauncher`（接收 `RESULT_SESSION_CLEARED` → 清历史/缓存 + 重载入口）；`updateToolbar` 标题去重与首页/错误态导航语义；`injectWebViewCompatShim` 最小兼容脚本；`MainActivity` 窗口 `adjustPan`（错误页/首页不退回过期历史）。
- `SettingsActivity.kt`：品牌 Hero 卡、服务器（仅 HTTPS，IME 完成保存）、清缓存、退出登录（清 Cookie+WebStorage，成功后 `setResult(RESULT_SESSION_CLEARED)`）、关于；`adjustResize`。
- `AboutActivity.kt`：品牌 Hero、版本、产品介绍、隐私与数据、安全特性、服务地址、声明。
- `SplashActivity.kt`：浅色品牌启动页，600ms 后进入主界面（`values-v31` 系统启动页）。
- `AppPrefs.kt`：服务器地址（默认 `BuildConfig.DEFAULT_SERVER_URL` + `/mobile/`）、HTTPS 校验、可信域名判断。
- `NetworkMonitor.kt`：网络状态监听（错误页自动重试）。
- `scan/ScanActivity.kt` + `ScanViewfinderView.kt`：品牌扫码页、横竖屏自适应取景框与绿色光波。
- `gradle.properties`：品牌（`APP_NAME=\u4e91\u67a2`）/包名/版本/服务器/入口配置（中文必须 `\uXXXX` 转义）。
- 设计资产：`docs/brand/`（Logo 母版/SVG/导出/预览）、`design/explore_logos.py` 与 `design/generate_brand_assets.py` 可复现生成；主题 `res/values{,-night}/themes.xml`、`values/colors.xml`、`values-v31/themes.xml`。

## 8. GitHub 远程同步（2026-12-20 起）

- 仓库：`https://github.com/Jiusheng01/CloudPivot.git`（**Private**，remote 名 `origin`；审计见 `docs/audit/GITHUB-PREPUBLISH-AUDIT.md`）。
- 远程分支：`master`（稳定基线 `b1837d4`）、`feature/cloudpivot-native-evolution`（开发分支，HEAD 随任务推进）；Tag `cloudpivot-v0.3.0-baseline` → `b1837d4`。
- 同步节奏：**每完成一个独立开发任务**（构建 → 安装/回归测试 → 同参数复测通过）→ 更新 `docs/PROGRESS.md` 与相关报告（测试报告/性能基线/已知问题/架构文档）→ 一次 Commit → `git push origin <当前分支>`。
- 重大功能通过 Pull Request 合入；不在本地直接合并 `master`；**禁止 force push、禁止改写已推送历史**。
- 正式 APK 通过 GitHub Releases 管理并附 SHA256，不提交到源码目录（`release/*.apk` 已忽略），`release/` 仅保留安装/更新/已知问题/校验文本。
- 不上传凭据、Token、Cookie、签名文件、原始业务数据与未脱敏的日志/截图；仓库保持 Private。提交前按 `.gitignore` 与敏感信息检查清单自查。
- `backup/v0.2.0-snapshot` 仅保留在本地，不推送远程。

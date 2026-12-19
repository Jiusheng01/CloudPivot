# AGENTS.md — 项目接管与续跑说明

> 新会话/上下文不足时，按以下顺序恢复：**本文件 → README.md → docs/PROGRESS.md → docs/development-log.md → docs/test-report.md → docs/research/api-validation/API-VALIDATION-REPORT.md**，从上次完成位置继续，不从头重复。

## 1. 项目定位

- 工程：`D:/AndroidProjects/cloudpivot-mobile-app`（Android 客户端「全链办公」**v0.2.1**，单 H5 容器）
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
6. 不把厂商专有前端资源打包进 APK；不冒充奥哲官方应用；不用 CSS 注入/JS 篡改隐藏云枢 H5 组件。
7. **接口优先**：任何功能进入正式 APP 前须完成 `docs/research/api-validation/` 的 L0~L4（组织/敏感类需 L5）验证并写入档案；不得先设入口再找接口；无能力不设入口、不留空白占位、不做假数据。
8. 测试失败/阻塞如实记录，不伪造通过、不删失败用例；报告区分"已发现/已验证/普通员工可用/已完成权限验收"。
9. 不破坏 `backup/v0.2.0-snapshot` 分支与历史 APK；禁止 `git reset --hard` 丢弃成果。

## 3. 本地工具链（D:/android-dev）

| 工具 | 路径 |
|---|---|
| JDK 17 (Corretto 17.0.21.1) | `D:/android-dev/jdk/jdk17.0.21_1` |
| Android SDK 34 + build-tools 34.0.0 + platform-tools | `D:/android-dev/sdk` |
| Gradle 8.7 | `D:/android-dev/gradle/gradle-8.7/bin/gradle` |
| ADB | `D:/android-dev/sdk/platform-tools/adb.exe` |
| Appium 2.19 + UiAutomator2 3.0.2 | `D:/android-dev/npm-global`（Chromedriver 已跳过） |
| 统一环境变量 | `source D:/android-dev/env.sh` |
| apk-reverse Skill | `C:/Users/Ben/.agents/skills/apk-reverse/`（`apk_diff.py`、`dex_strings.py`、`doctor.py`） |

> 坑：Windows 原生 python 解压/路径用 `D:/...` 而非 `/d/...`；Gradle 仓库用阿里云镜像（`settings.gradle`）；Android Studio/模拟器未装。

构建（Git Bash）：
```bash
source D:/android-dev/env.sh
cd /d/AndroidProjects/cloudpivot-mobile-app
/d/android-dev/gradle/gradle-8.7/bin/gradle --no-daemon assembleRelease -x lint
# 真机/验证调试包（包名 com.quanlian.office.debug，label 全链办公·验证）
/d/android-dev/gradle/gradle-8.7/bin/gradle --no-daemon assembleDebug
```

## 4. 当前进度与阻塞（v0.2.1）

- 已完成：方向纠偏；v0.2.0 双导航回退（分支 `backup/v0.2.0-snapshot`）；v0.2.1 构建（`release/cloudpivot-mobile-v0.2.1.apk`，4,990,105 B，SHA256 `cdcf930daf92e264dd70907c415d2f526362872275ffa9c412000abd18013c71`，0.2.1/6，同证书 v2）；真机（Xiaomi 15 / Android 17）测试；接口只读验证 4 波（27 个 L4，单账号 `admin=false`）；385 条接口档案；33 项功能可行性矩阵；导航重设计；通讯录/组织隔离/会话报告；apk-reverse 复审；文档同步。
- 当前形态：单 H5 容器，唯一一级导航 = H5 底部 4 标签；无原生底部导航；通讯录/消息不设入口。
- 阻塞：
  - L5 多账号/多组织隔离（需第二普通账号 + 第二组织授权）→ 通讯录仍 BLOCKED；
  - 写操作验证（需授权隔离实验应用）；
  - TD-03 应用详情二级页内容区为空（原因未确认）；
  - 正式版清除会话联动未直接复测（debug 验证包同源代码已通过）。
- 真机环境要点（HyperOS）：需开启「USB 安装」与「USB 调试（安全设置）」；Appium 需 `appium:ignoreHiddenApiPolicyError=true`。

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
/d/android-dev/sdk/build-tools/34.0.0/aapt2.exe dump badging release/cloudpivot-mobile-v0.2.1.apk
/d/android-dev/sdk/build-tools/34.0.0/apksigner.bat verify --verbose --print-certs release/cloudpivot-mobile-v0.2.1.apk
python /c/Users/Ben/.agents/skills/apk-reverse/scripts/apk_diff.py --summary release/<old>.apk release/<new>.apk
python /c/Users/Ben/.agents/skills/apk-reverse/scripts/dex_strings.py evidence/audit/<ver>/classes.dex --urls
```

## 7. 代码结构速查

- `MainActivity.kt`：单 WebView 容器、URL 白名单、SSL 校验、文件选择/相机、下载、blob 桥接、扫码、返回键、网络错误页、`settingsLauncher`（接收 `RESULT_SESSION_CLEARED` → 清历史/缓存 + 重载入口）。
- `SettingsActivity.kt`：服务器、清缓存、退出登录（清 Cookie+WebStorage，成功后 `setResult(RESULT_SESSION_CLEARED)`）。
- `AppPrefs.kt`：服务器地址（默认 `BuildConfig.DEFAULT_SERVER_URL` + `/mobile/`）、HTTPS 校验、可信域名判断。
- `NetworkMonitor.kt`：网络状态监听（错误页自动重试）。
- `scan/ScanActivity.kt` + `ScanViewfinderView.kt`：扫码页与取景框/光波。
- `gradle.properties`：品牌/包名/版本/服务器/入口配置。

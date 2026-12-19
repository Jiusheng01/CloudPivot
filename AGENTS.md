# AGENTS.md — 项目接管与续跑说明

> 新会话/上下文不足时，按以下顺序恢复：**本文件 → README.md → docs/PROGRESS.md → docs/development-log.md → docs/test-report.md**，从上次完成位置继续，不从头重复。

## 1. 项目定位

- 工程：`D:/奥哲迁移/移动端/cloudpivot-mobile-app`（Android 客户端「全链办公」v0.1.0）
- 勘察依据：`D:/奥哲迁移/移动端/mobile-client-research/`（云枢 8.6.51 移动端 H5、40 路由、370 接口等）
- 目标系统：`https://zc.quanlianbao.cn`（源站 `192.168.1.141`），移动端入口 `/mobile/`
- 技术方案：**Kotlin + Android WebView（方案 A）**，业务复用官方 `/mobile` H5，不重写表单/流程引擎

## 2. 红线（不可突破）

1. 不修改云枢生产环境：不写生产库、不改前端/后端文件、不改 Nginx/Cloudflare、不重启服务、不改组织/权限。
2. 不绕过认证/授权/证书校验；不伪造钉钉/企微 UA 或身份。
3. 账号密码、Token、Cookie 不写入代码、资源、日志、截图、测试结果、Git；测试凭据仅用环境变量 `TEST_USER` / `TEST_PWD`。
4. 业务写操作仅限已授权实验应用与本次创建的数据；正式业务应用只读。
5. 不把厂商专有前端资源（`/mobile` 的 JS/CSS）打包进 APK；不冒充奥哲官方应用。
6. 测试失败/阻塞如实记录，不伪造通过、不删失败用例。

## 3. 本地工具链（已安装，位于 D:/android-dev）

| 工具 | 路径 |
|---|---|
| JDK 17 (Corretto 17.0.21.1) | `D:/android-dev/jdk/jdk17.0.21_1` |
| Android SDK | `D:/android-dev/sdk`（platform-tools、platforms/android-34、build-tools/34.0.0、cmdline-tools/latest、emulator、system-images/android-30/google_apis/x86_64） |
| Gradle 8.7 | `D:/android-dev/gradle/gradle-8.7/bin/gradle` |
| ADB | `D:/android-dev/sdk/platform-tools/adb.exe` |
| 下载缓存 | `D:/android-dev/dl` |
| Appium 2.19.0 + UiAutomator2 3.0.2 | `D:/android-dev/npm-global`（入口 `D:/android-dev/npm-global/appium`，APPIUM_HOME=`D:/android-dev/npm-global/appium-home`；Chromedriver 因网络 403 已跳过） |
| webdriverio 9 | 工程 `node_modules`（Appium 客户端，供 `scripts/testing/appium-e2e.mjs` 使用） |
| 统一环境变量 | `source D:/android-dev/env.sh` |
| AVD | `test30`（Android 11 / API 30，x86_64；**本次迁移未安装模拟器/镜像，优先真机**） |

> 2026-12-19 迁移说明：项目已从原电脑迁至 `D:/AndroidProjects`，工具链在 `D:/android-dev` 重建（未装 Android Studio/模拟器/系统镜像）。当前进度推进至 **v0.1.1**，详见 `docs/PROGRESS.md`、`docs/development-log.md`。

构建命令（Git Bash）：

```bash
source D:/android-dev/env.sh
cd "/d/AndroidProjects/cloudpivot-mobile-app"
/d/android-dev/gradle/gradle-8.7/bin/gradle --no-daemon assembleRelease -x lint
# 或 ./scripts/build/build-apk.sh（需 GRADLE_BIN 环境变量）
```

## 4. 当前进度与阻塞

- 当前版本 **v0.1.2**（versionCode 3），真机测试通过后发布（修复 D-01 应用名乱码、D-02 设置页 %1$s）。
- 已完成：工程初始化、原生壳功能、Release APK 构建与签名、接口冒烟、H5 冒烟、测试技能、文档；**Xiaomi 15（Android 17）USB 真机基础功能全量测试通过**（见 `docs/test-report.md` 第 11 节）。
- **阻塞 1（凭据）**：未提供有效测试账号凭据（`TEST_USER`/`TEST_PWD`）。历史：测试账号在官方 H5 与直连接口均返回 `errcode 1000 账号密码错误`。需有效凭据后才能做登录与业务测试。
- **阻塞 2（设备）**：已解除（真机可用）。模拟器因主机 CPU 虚拟化被禁用无法启动，已改用真机。
- 真机环境要点（HyperOS）：需开启「USB 安装」与「USB 调试（安全设置）」；Appium 需 `appium:ignoreHiddenApiPolicyError=true`；UiAutomator2 在 WebView reload 后可能短暂 socket hang up（自动化服务端问题，非 APP 缺陷）。
- 下一步：拿到有效凭据后按 `skills/cloudpivot-mobile-testing/testcases/business-flow.md` 执行登录→业务全流程；登录后补测文件选择、H5 内返回键、登录态保持、登录失效。

## 5. 常用命令

```bash
# 接口冒烟（无凭据也可跑，登录用例会 FAIL 并给出 errcode）
node scripts/testing/api-smoke.mjs
# H5 冒烟（playwright-core + 系统 Edge）
node scripts/testing/h5-smoke.mjs
# 设备测试（需设备）
ADB=/d/android-dev/sdk/platform-tools/adb.exe bash scripts/testing/adb-device-test.sh
# Appium 真机自动化（先启动 server；HyperOS 需 ignoreHiddenApiPolicyError）
source D:/android-dev/env.sh
export APPIUM_HOME="$DEV_ROOT/npm-global/appium-home"
bash /d/android-dev/npm-global/appium server --port 4723 &
node scripts/testing/appium-probe.mjs   # 能力探测
node scripts/testing/appium-e2e.mjs     # 端到端（需 TEST_USER/TEST_PWD）
# 校验 APK
/d/android-dev/sdk/build-tools/34.0.0/aapt2.exe dump badging release/cloudpivot-mobile-v0.1.2.apk
```

## 6. 代码结构速查

- `MainActivity.kt`：WebView 容器、URL 白名单、SSL 校验、文件选择/相机、下载、blob 下载桥接、扫码、返回键、网络错误页。
- `AppPrefs.kt`：服务器地址（默认 `BuildConfig.DEFAULT_SERVER_URL` + `/mobile/`）、HTTPS 校验、可信域名判断。
- `NetworkMonitor.kt`：网络状态监听（错误页自动重试）。
- `SettingsActivity.kt`：服务器、清缓存、退出登录（清 Cookie + WebStorage）。
- `gradle.properties`：品牌/包名/版本/服务器/入口配置。

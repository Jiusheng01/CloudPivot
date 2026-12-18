# 开发说明

## 1. 环境要求

| 组件 | 版本 | 本机路径 |
|---|---|---|
| JDK | 17（Corretto 17.0.21.1） | `D:/android-dev/jdk/jdk17.0.21_1` |
| Android SDK Platform | android-34 | `D:/android-dev/sdk/platforms/android-34` |
| Android Build Tools | 34.0.0 | `D:/android-dev/sdk/build-tools/34.0.0` |
| Android Platform Tools (adb) | 37.0.3 | `D:/android-dev/sdk/platform-tools` |
| Gradle | 8.7 | `D:/android-dev/gradle/gradle-8.7/bin/gradle` |
| Android Gradle Plugin | 8.4.2 | Maven（阿里云 google 镜像 / dl.google.com） |
| Kotlin | 1.9.24 | Maven Central |
| Node.js（仅测试脚本） | 22.x | 系统自带 |
| playwright-core（仅测试） | 1.49.1 | `npm install` |

> 首次准备工具链可参考 `scripts/setup/install-toolchain.sh`（本机已执行完毕）。Maven 仓库在 `settings.gradle` 中配置为阿里云镜像 + google() + mavenCentral()（本网络下 `maven.google.com` 不可直连，阿里云镜像可用）。

## 2. 工程配置

- `gradle.properties`：`APP_ID`、`APP_NAME`、`APP_VERSION_NAME`、`APP_VERSION_CODE`、`DEFAULT_SERVER_URL`、`DEFAULT_ENTRY_PATH`；`android.overridePathCheck=true` 用于支持含中文的工程路径（Windows）。
- `local.properties`（gitignore）：`sdk.dir=D:/android-dev/sdk`。
- 签名：`keystore/internal-test.jks`（gitignore；`scripts/setup/gen-keystore.sh` 可重新生成，默认口令仅用于内部测试，可用 `KEYSTORE_PASSWORD` / `KEY_ALIAS` 覆盖）。
- 构建类型：`release`（默认启用内部测试签名，`minifyEnabled=false` 以降低兼容风险）、`debug`（包名后缀 `.debug`，开启 WebView 调试）。

## 3. 常用命令

```bash
cd "/d/奥哲迁移/移动端/cloudpivot-mobile-app"
export JAVA_HOME='D:\android-dev\jdk\jdk17.0.21_1'
export ANDROID_HOME='D:\android-dev\sdk'
export PATH="/d/android-dev/jdk/jdk17.0.21_1/bin:$PATH"

# 构建 Release
/d/android-dev/gradle/gradle-8.7/bin/gradle --no-daemon assembleRelease -x lint
# 产物：app/build/outputs/apk/release/app-release.apk

# 构建 Debug
/d/android-dev/gradle/gradle-8.7/bin/gradle --no-daemon assembleDebug

# 一键构建并输出到 release/（需设置 GRADLE_BIN）
GRADLE_BIN=/d/android-dev/gradle/gradle-8.7/bin/gradle ./scripts/build/build-apk.sh
```

> 首次构建约 6 分钟（依赖下载 + 编译），后续增量构建约 30~60 秒。

## 4. 代码导读

| 文件 | 职责 |
|---|---|
| `App.kt` | Application；按 `BuildConfig.DEBUG` 开关 WebView 调试 |
| `SplashActivity.kt` | 启动页，450ms 后进入 `MainActivity` |
| `MainActivity.kt` | WebView 初始化、URL 白名单/外链处理、SSL 校验、文件选择/相机、下载/Blob 桥接、扫码、错误页、返回键、网络监听、生命周期 |
| `SettingsActivity.kt` | 服务器地址保存（HTTPS 校验）、清缓存、退出登录（清 Cookie + WebStorage） |
| `AboutActivity.kt` | 版本、服务器、免责声明 |
| `util/AppPrefs.kt` | SharedPreferences、默认地址、`normalizeServer`、`isTrustedHost` |
| `util/NetworkMonitor.kt` | ConnectivityManager 监听，用于错误页自动重试 |
| `res/xml/network_security_config.xml` | 禁止明文流量 |
| `res/xml/file_paths.xml` | FileProvider 路径（相机输出） |

## 5. 修改品牌/服务器

- 应用名/包名/版本/默认服务器/入口：修改 `gradle.properties` 或在构建时 `-PAPP_NAME=... -PAPP_ID=... -PDEFAULT_SERVER_URL=...`。
- 主题色：`app/src/main/res/values/colors.xml` 的 `brand_primary` / `brand_primary_dark` 等。
- 图标：`res/drawable/ic_launcher_foreground.xml`（自适应图标前景）+ `res/mipmap-*/ic_launcher.png`（旧版 PNG）。

## 6. 调试

- Debug 包 WebView 可通过 Chrome `chrome://inspect` 调试（`WebView.setWebContentsDebuggingEnabled(true)` 仅在 debug 生效）。
- 日志标签：`QuanlianOffice`（`adb logcat -s QuanlianOffice`）。
- 服务器地址可在 App 设置页切换（仅 https），便于测试/生产环境切换。

## 7. 测试

见 `docs/test-report.md` 与 `skills/cloudpivot-mobile-testing/`。测试凭据只通过环境变量传入：

```bash
TEST_USER=... TEST_PWD=... node scripts/testing/api-smoke.mjs
TEST_USER=... TEST_PWD=... node scripts/testing/h5-smoke.mjs
```

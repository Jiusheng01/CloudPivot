# Android 开发说明

本页适用于默认分支的 Kotlin + 单 WebView 工程。iOS 见 [独立工程说明](https://github.com/Jiusheng01/CloudPivot/blob/ci/ios-simulator-build/ios/README.md)。

## 1. 环境要求

- JDK 17。
- Android SDK Platform 34、Build Tools 34.0.0、Platform Tools。
- Gradle 8.7。仓库目前没有 Gradle Wrapper，请使用本机 Gradle。
- 接口与 H5 冒烟脚本另需 Node.js，见 [测试目录](../scripts/testing/)。

为 Android SDK 配置 `ANDROID_HOME`，或在仓库根目录的本地 `local.properties` 设置 `sdk.dir`。Windows 既有工具链脚本见 [scripts/setup](../scripts/setup/)，不是每台机器都要沿用原开发机的盘符。

## 2. 工程配置

- [gradle.properties](../gradle.properties)：应用名、包名、版本、默认服务器和移动端入口。
- Debug 使用 `.debug` 包名后缀，可和内测 Release 共存。
- Release 只有找到本地测试 keystore 才使用内部测试签名。没有原签名，自己编译的包不能覆盖已装的内测 APK。不要提交签名文件。详见 [签名说明](../keystore/README.md)。

## 3. 从仓库根目录构建

```bash
gradle --version
gradle --no-daemon :app:assembleDebug
```

产物在 `app/build/outputs/apk/debug/`。需要构建 Release 时，在上述签名条件明确后运行 `gradle --no-daemon :app:assembleRelease`。只安装现成内测包请到 [GitHub Releases](https://github.com/Jiusheng01/CloudPivot/releases/tag/cloudpivot-v0.3.0-baseline)，不用本地编译。

## 4. 代码导读

| 文件 | 职责 |
|---|---|
| `App.kt` | Application；按 `BuildConfig.DEBUG` 开关 WebView 调试 |
| `SplashActivity.kt` | 品牌启动页，随后进入 `MainActivity` |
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

见 [测试报告](test-report.md)。接口和 H5 自动化只在获准的环境运行；账号凭据不得进命令历史、日志或 Git。真实登录、组织隔离和业务写入走授权测试流程。

# 依赖清单（DEPENDENCY_INVENTORY）

> 审计对象：`cloudpivot-mobile-app` master（**v0.3.0**）。数据来自源码 `build.gradle` / `settings.gradle` / `gradle.properties` 与 `release/version-info.json`（构建实况）。

## 1. 构建工具链

| 项 | 版本 | 来源 |
|---|---|---|
| Gradle | 8.7（无 wrapper，使用系统 Gradle；`.gradle/8.7` 缓存） | `version-info.json:36`、`.gradle/8.7/` |
| Android Gradle Plugin（AGP） | 8.4.2 | `build.gradle:3` |
| Kotlin Android 插件 | 1.9.24 | `build.gradle:4` |
| JDK | Amazon Corretto 17.0.21.1 | `version-info.json:34` |
| compileSdk | 34（`android.compileSdk`） | `app/build.gradle:18` |
| targetSdk | 34 | `app/build.gradle:23` |
| minSdk | 24（Android 7.0） | `app/build.gradle:22` |
| Java 兼容性 | source/target 17 | `app/build.gradle:64-67` |
| Kotlin jvmTarget | 17 | `app/build.gradle:68-70` |
| build-tools | 34.0.0（构建时从 SDK 解析） | `version-info.json:38` |
| Android SDK 路径 | `D:/android-dev/sdk` | `local.properties`（未入库） |
| 网络（API 34）/ NDK | 不适用（无 native 代码） | `APK-STATIC-AUDIT.md:33`（lib/ 0 项） |

## 2. 模块与变体

- 单模块工程：`settings.gradle:21` `include ':app'`；`rootProject.name = "cloudpivot-mobile-app"`。
- 变体：`debug`（applicationIdSuffix `.debug`、versionNameSuffix `-debug`、`云枢·验证` label、`debuggable=true`）；`release`（正式包名 `com.quanlian.office`）。`app/build.gradle:45-62`。
- 签名：`keystore/internal-test.jks`（gitignore 排除）；密码/别名默认 `android`/`internal`，可被 `KEYSTORE_PASSWORD`/`KEY_ALIAS` 环境变量或 `-P` 覆盖。`app/build.gradle:12-14,34-43`。

## 3. 运行时依赖（app/build.gradle:82-89）

| 依赖 | 版本 | 代码引用 | 状态 |
|---|---|---|---|
| `androidx.core:core-ktx` | 1.13.1 | `ContextCompat`、`isVisible`（`MainActivity.kt:45,47`） | 使用中 |
| `androidx.appcompat:appcompat` | 1.7.0 | `AppCompatActivity`（所有 Activity） | 使用中 |
| `androidx.activity:activity-ktx` | 1.9.0 | `registerForActivityResult` / `OnBackPressedCallback`（`MainActivity.kt:39-40`） | 使用中 |
| `androidx.webkit:webkit` | 1.11.0 | **代码中无任何 import** | **声明但未使用（死依赖）** |
| `androidx.swiperefreshlayout:swiperefreshlayout` | 1.1.0 | `SwipeRefreshLayout`（`MainActivity.kt:48`） | 使用中 |
| `com.google.android.material:material` | 1.12.0 | `MaterialToolbar`/`MaterialButton`/`MaterialAlertDialogBuilder` | 使用中 |
| `com.journeyapps:zxing-android-embedded` | 4.3.0 | `ScanContract`/`ScanOptions`/`CaptureActivity`/`DecoratedBarcodeView`/`ViewfinderView`；传递依赖 `com.google.zxing:core` | 使用中 |

- 依赖解析仓库：阿里云镜像（google / gradle-plugin / public）+ google() + mavenCentral() + gradlePluginPortal（`settings.gradle:1-19`）；`repositoriesMode=FAIL_ON_PROJECT_REPOS`。
- `proguard-rules.pro`：仅保留 ZXing 类（`-keep class com.journeyapps.barcodescanner.**`、`com.google.zxing.**`）；因 release `minifyEnabled=false`，**当前构建不生效**。

## 4. 编译期配置注入（BuildConfig / resValue）

| 注入项 | 值 | 位置 |
|---|---|---|
| `BuildConfig.DEFAULT_SERVER_URL` | `https://zc.quanlianbao.cn` | `app/build.gradle:27` |
| `BuildConfig.DEFAULT_ENTRY_PATH` | `/mobile/` | `app/build.gradle:28` |
| `BuildConfig.APP_DISPLAY_NAME` | `云枢` | `app/build.gradle:29` |
| `string/app_name` | 变体可覆盖（debug=云枢·验证） | `app/build.gradle:30,52` |
| 应用名编码 | `gradle.properties:15` 用 `\u4e91\u67a2`（Properties ISO-8859-1 转义，防乱码） | `gradle.properties:12-15` |

## 5. 版本体系与产物

| 版本 | versionCode | APK | SHA256 |
|---|---|---|---|
| v0.1.3（基线） | 4 | `release/cloudpivot-mobile-v0.1.3.apk` | 见 `APK-VERSION-DIFF.md` |
| v0.2.0（已回退） | 5 | `release/cloudpivot-mobile-v0.2.0.apk` | `10bf50c0…` |
| v0.2.1（稳定基线） | 6 | `release/cloudpivot-mobile-v0.2.1.apk` | `cdcf930d…` |
| **v0.3.0（当前）** | **7** | `release/cloudpivot-mobile-v0.3.0.apk`（5,285,971 B） | `690a1b57…` |

- 版本/包名/服务器/入口均可在 `gradle.properties:11-19` 用 `-P` 或环境变量覆盖（`app/build.gradle:6-11`）。

## 6. 备注与风险

1. `androidx.webkit:webkit:1.11.0` 死依赖可移除（若未来要用 `WebViewCompat` 等再引入）。
2. 无网络层库（Retrofit/OkHttp）、无数据库（Room）、无 DataStore、无协程依赖——业务全走 WebView H5，符合方案 A 架构。
3. 无测试框架依赖（无 junit/espresso），`-x lint` 跳过（`TECHNICAL-DEBT.md` TD-09）。
4. JDK 17 + AGP 8.4.2 组合与 `org.gradle.jvmargs=-Xmx2048m`（`gradle.properties:3`）为当前实测通过配置。

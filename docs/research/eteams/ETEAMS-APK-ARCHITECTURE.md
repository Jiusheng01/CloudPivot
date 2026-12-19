# 泛微 eTeams APK 架构分析（ETEAMS-APK-ARCHITECTURE）

> 样本：真机 `/data/app/.../com.weaver.teams-.../base.apk`（单 APK，无 split），版本 `4.0.245.20261030`（versionCode 496），大小 217,163,111 bytes（≈207 MiB）。
> 方法：`apk-reverse` 流程（aapt2 解析 Manifest/资源 + dex 字符串/类描述符统计 + zip 结构分析），全部为**非侵入静态分析**，未修改、未重打包、未注入。
> 证据标签：`observed` / `inferred` / `unverified` / `unknown`。完整机器可读清单：`ETEAMS-COMPONENT-INVENTORY.json`。

## 1. 身份与打包形态（G1~G3 结论）

| 项 | 结果 | 证据等级 |
|---|---|---|
| 包名 / versionCode / versionName | `com.weaver.teams` / 496 / `4.0.245.20261030` | observed（aapt2 badging） |
| minSdk / targetSdk / compileSdk | 26 / 35 / 35 | observed |
| ABI | 仅 `arm64-v8a`（116 个 `.so`） | observed（zip 结构） |
| Application 类 | `com.weaver.app.businesskit.application.AppApplication`（应用自有类，非第三方壳） | observed（Manifest） |
| 整包壳/加壳迹象 | Manifest 未见厂商壳 Application；11 个 dex 可直接解析类与字符串；未见加密 assets 大块；**未观察到整包壳** | observed（限制：仅静态，未做运行时内存比对） |
| 原生保护库 | `libbaiduprotect_sdk-*.so`、`libbaidusec.so`（推断归属百度地图/人脸 SDK，未验证） | unverified |
| debug / allowBackup / largeHeap | `debuggable=false`，`allowBackup=false`，`largeHeap=true`，`extractNativeLibs=true`，`requestLegacyExternalStorage=true` | observed |
| 明文流量 | `usesCleartextTraffic=true` + 自定义 `networkSecurityConfig`（对公司/内网 HTTP 服务兼容；我们保持 `false`） | observed |

## 2. 组件与进程模型

| 组件类型 | 数量 | 说明 |
|---|---|---|
| Activity | 193 | 登录 `module.login.StartActivity`（LAUNCHER，exported）、`GuideActivity`、`PickUserActivity`、`ShareActivity`、`SearchChatHistoryActivity`、`EmptyActivity` 等；含支付宝/小米推送/Huawei/Weaver 等第三方 Activity |
| Service | 42 | `CallService`、`CallSoundService`、`CallVoipService`（音视频通话）、推送/下载/保活相关 |
| Receiver | 10 | 厂商推送（Huawei/Xiaomi/Heytap 等）接收器 |
| ContentProvider | 20 | 含 FileProvider、推送/初始化 Provider 等 |
| 自定义进程 | 5 类 | `:pushservice`（4 组件）、`:webview`、`:remote`、`:filedownloader`、`:dexopt` |

- **观察**：`AppApplication` + 5 类独立进程表明其采用「主进程 UI + 独立 WebView 进程 + 下载进程 + 推送进程」的隔离设计。（`:webview` 进程的具体承载逻辑 `unverified`）
- 权限：96 行声明，覆盖定位（含后台）、相机、麦克风、存储（含 `MANAGE_EXTERNAL_STORAGE`）、电话状态/拨号、安装未知应用、`QUERY_ALL_PACKAGES`、NFC、蓝牙、通知、悬浮窗、读日志等（企业超级 App 常见范围，**不建议我们照搬**）。

## 3. 代码规模与自有模块（dex 类描述符统计）

- dex：11 个，未压缩总大小 87,920,140 bytes（≈84 MiB），`classes.dex` ~8.9 MB。
- 自有包前缀（类数量）：

| 前缀 | 类数 | 推断职责 |
|---|---|---|
| `com/weaver/app/businesskit` | 5,093 | 业务主模块（登录、消息、审批、应用、通讯录、设置等） |
| `com/weaver/app/imlib` | 2,941 | IM 协议/数据层 |
| `com/weaver/app/imkit` | 2,300 | IM UI 组件 |
| `com/weaver/app/util` | 964 | 工具库 |
| `com/weaver/app/web` | 495 | **自有 WebView 容器**（`WebViewActivity` / `WebViewFragment` + `addJavascriptInterface`） |
| `com/weaver/app/widget` | 345 | 自定义控件 |
| `com/weaver/app/callkit` | 239 | 音视频通话（配合 Agora） |
| `com/weaver/app/businesslib` | 193 | 业务基础库 |
| `com/weaver/app/imagepreview` | 159 | 图片预览 |
| `com/weaver/app/network` | 120 | 网络层 |
| `com/weaver/app/basekit` | 89 | 基础组件 |
| `com/weaver/app/handwrite` | 45 | 手写签名 |
| `com/weaver/app/iflytek` | 41 | 讯飞语音接入 |
| `com/weaver/app/thirdlogin` | 29 | 第三方登录（微信/钉钉等） |

- 以上合计自有类约 **13,300+**（约占 dex 方法/类型主体）；其余为三方 SDK 与 AndroidX。

## 4. 混合开发架构（核心发现）

| 层 | 技术 | 证据 | 证据等级 |
|---|---|---|---|
| 原生 UI 壳与高频业务页 | Android 原生（Java/Kotlin，5,093 类的 businesskit） | dex 类结构、Manifest 193 Activity | observed |
| IM 模块 | **React Native**（`com/facebook/react` 1,392 类；`ReactRootView`/`ReactActivity`/`DefaultReactActivityDelegate`；`assets/index.android.bundle` 10.57 MB 纯 JS bundle，头部 `__BUNDLE_START_TIME__` 非 Hermes 字节码） | dex 字符串、assets | observed |
| 内嵌 React Web 资源 | `assets/react/`：`index.html`、`main.cc96a788.js`（1.84 MB）、`jem.js`（105 KB）、`em_mark_down` chunk、emoji 媒体；推断为 IM 富文本/表情/公告等 WebView 内嵌页 | zip 结构 | observed（用途 inferred） |
| 自有 WebView 容器 | `com.weaver.app.web.WebViewActivity` / `WebViewFragment`，使用 `android.webkit` + `addJavascriptInterface`，无 Cordova/X5/Weex/uni-app/Flutter 迹象 | dex 类与字符串 | observed |
| OSGi 模块化 | APK 根含 `OSGI-OPT`(579 条目)、`aQute`(84 条目)、`org.osgi` 相关类 | zip + dex 包前缀 | observed（用途 unverified，推断为内嵌 OSGi 容器/插件化基础） |
| Native 能力 | 人脸/活体（`libface_detector_v2_jni`、Baidu face、TFLite 模型）、地图（AMap/TencentMap）、RTC（Agora）、JS 引擎（`libduktape`）、国密（`libEsGmAPI`）、图片（glide-webp/gif） | zip lib + 资源 | observed |

**架构判断（inferred）**：eTeams = 原生主体（壳 + 高频页 + IM 原生能力）+ React Native（IM 业务页）+ 内嵌 WebView（H5 业务/富文本）+ 大量三方垂直 SDK（IM/RTC/地图/推送/人脸/电子签）。这与我们的「原生壳 + 官方 H5 承载业务」方向一致，但 eTeams 的原生化比例与 SDK 体量远高于我们，**不应照搬**。

## 5. 体积与依赖构成（observed）

| 组成 | 规模 | 备注 |
|---|---|---|
| 总 APK | 217 MB | 单文件，无 split，arm64 only |
| dex（未压缩） | 84 MB | 11 个 |
| `lib/arm64-v8a` | 116 个 `.so` | AMap 两版本 36 MB、Agora 全家桶 ~65 MB、Baidu 人脸/保护、`libemcommonsdk*` ~17 MB |
| `assets` | 866 项 | emoji 375、tencentmap 165、map_assets 100、sounds 44、react 18、AI 模型 14+ |
| `res` | 9,460 项 | 大量图片/多语言/主题（obfuscated 资源名 `res/*.xml` 混淆命名，资源混淆） |
| 资源混淆 | 资源文件名被混淆（如 `res/HSl.xml`），类名部分混淆 | observed |

## 6. 对 CloudPivot Mobile 的架构启示

1. **分层一致**：原生壳 + 原生高频页 + WebView 承载复杂业务，是可验证的主流方案；我们保持 Kotlin + WebView，不引入 Flutter/RN。
2. **不要重造业务引擎**：eTeams 的 IM/RTC/地图/人脸/电子签全部外购 SDK + 自研；我们直接复用云枢服务端引擎与 H5，成本更低。
3. **独立 WebView 进程值得借鉴**（`:webview`）：可作为我们后续性能/稳定性优化项（`android:process` 拆分需谨慎评估内存与 Cookie 共享）。
4. **应用内多 Tab 结构**：底部 5 标签 + 每标签独立页面栈；与我们 v0.2.0 设计一致。
5. **反面清单**：`usesCleartextTraffic=true`、`MANAGE_EXTERNAL_STORAGE`、`QUERY_ALL_PACKAGES`、`READ_LOGS`、`SYSTEM_ALERT_WINDOW`、后台定位等高敏权限我们一律不申请。
6. **体积控制**：我们保持 < 5 MB，不引入地图/RTC/人脸等重型 SDK，除非业务明确需要（v0.5+ 扫码已有 ZXing 轻量方案）。

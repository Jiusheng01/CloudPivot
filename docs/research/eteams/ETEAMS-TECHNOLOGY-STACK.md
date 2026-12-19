# 泛微 eTeams 技术栈清单（ETEAMS-TECHNOLOGY-STACK）

> 证据来源：APK 静态分析（dex 类前缀计数、zip 库清单、assets 结构）。标注：`observed`=命令输出直接可见；`inferred`=由包名/库名推断用途；`unverified`=未验证。

## 1. 应用框架与语言

| 类别 | 技术 | 证据 | 等级 |
|---|---|---|---|
| 原生层 | Java/Kotlin + Android 原生 View（AndroidX、Material、CameraX、CoordinatorLayout 等） | `androidx/*`、`com/weaver/app/*` 大量 Activity/Fragment | observed |
| Kotlin 协程/反射 | `kotlinx/coroutines`、`kotlin/reflect` | dex 包前缀计数 | observed |
| RN | React Native（`com/facebook/react` 1,392 类，`assets/index.android.bundle` 10.57 MB 纯 JS） | dex/assets | observed |
| WebView | 系统 `android.webkit` + 自有封装（`com/weaver/app/web`，`addJavascriptInterface`） | dex | observed |
| 内嵌 React Web | `assets/react/*`（React 构建产物，CRA 结构 `static/js`、`static/css`、`asset-manifest.json`） | assets | observed |

> 未发现 Flutter（`io/flutter`）、Cordova、Weex、uni-app、X5（`com/tencent/smtt`）痕迹（`observed` 于 dex 字符串检索；不排除第三方库内部间接使用）。

## 2. 三方 SDK 清单（按类数/库名）

| 领域 | SDK | 证据 | 体积/规模 | 等级 |
|---|---|---|---|---|
| 地图/定位 | 高德 AMap（`com/amap/api` 1,408 类；`libAMapSDK_MAP_v10_0_900.so` 20 MB + `v9_8_3` 14.6 MB） | dex/lib | ~36 MB | observed |
| 地图 | 腾讯地图（`com/tencent/mapsdk` 1,301 类；`assets/tencentmap` 165 项） | dex/assets | — | observed |
| 定位/人脸 | 百度（`libbaiduprotect_sdk`、`libbaidusec`、`libbdface_sdk`、`libbarhopper_v3`、`models_bundled` tflite/emd） | lib/assets | 数十 MB | observed（用途 inferred：定位/人脸活体/扫码） |
| 音视频通话 | Agora RTC（`io/agora` 847 类；`libagora-rtc-sdk` 28 MB + ffmpeg/音质/降噪/美颜/人脸等 20+ 扩展） | dex/lib | ~65 MB | observed |
| 推送 | 华为 HMS Push、小米推送、Vivo、Oppo/Heytap、Honor | dex 类 + Manifest receiver/service | — | observed |
| 支付 | 支付宝 SDK（`com/alipay/sdk` 316 类，`AlipayResultActivity`） | dex/Manifest | — | observed |
| 影像/相机 | CameraX（`androidx/camera` 970 类）、Glide（`com/bumptech/glide` 744 + webp 库）、GIF 库、Lottie（`com/airbnb/lottie` 298） | dex/lib | — | observed |
| 文件/PDF | iTextPDF（`com/itextpdf/text` 801 类）、BouncyCastle（`org/bouncycastle` 1,445，含 PKC/PQC/ASN1） | dex | — | observed |
| 电子签/蓝牙 Ukey | `com/qysbluetoothseal/sdk` 553 类、`com/weaver/app/handwrite`、`libEsGmAPI.so`（国密） | dex/lib | — | observed（用途 inferred：电子签章/蓝牙签章） |
| 富文本 | Markwon（`io/noties/markwon` 424 类）、Giphy（`com/giphy/sdk` 522） | dex | — | observed |
| 网络/解析 | FastJSON（`com/alibaba/fastjson` 281）、Dropbox Core（`com/dropbox/core` 4,856，可能为依赖传递）、Hutool（`cn/hutool/core` 1,371）、iCal4j（`net/fortuna/ical4j` 470） | dex | — | observed |
| 工具 | Blankj UtilCode（`com/blankj/utilcode` 289）、Duktape JS 引擎（`libduktape.so`）、讯飞语音（`com/weaver/app/iflytek` 41） | dex/lib | — | observed |
| Google 服务 | GMS/Firebase/ML Kit（`com/google/android` 9,902、`com/google/firebase` 3,913、`mlkit_barcode_models`） | dex/assets | — | observed |
| 模块化 | OSGi（`OSGI-OPT` 579 文件、`aQute` 84、`org.osgi` 类） | zip/dex | — | observed（用途 unverified） |

## 3. Native 库（arm64-v8a，116 个）摘要

- 地图：`libAMapSDK_MAP_v10_0_900.so`、`libAMapSDK_MAP_v9_8_3.so`
- RTC：`libagora-rtc-sdk.so`、`libagora-ffmpeg.so`、`libagora-fdkaac.so`、`libagora-soundtouch.so` 及 16+ `libagora_*_extension.so`
- 自有/平台：`libemcommonsdkcore.so`（14.5 MB）、`libemcommonsdk.so`、`libEsGmAPI.so`
- 人脸/扫码：`libface_detector_v2_jni.so`、`libbdface_sdk.so`、`libbarhopper_v3.so`
- 基础：`libc++_shared.so`、`libglide-webp.so`、`libgifimage.so`、`libduktape.so`、`libaosl.so`
- 保护：`libbaiduprotect_sdk-02061efba2116a992711eec8d2c8d77af7839bfa.so`、`libbaidusec.so`（归属与作用 unverified）

## 4. 与我们（CloudPivot Mobile）的技术栈对照

| 维度 | eTeams | 我们（v0.2.0） | 结论 |
|---|---|---|---|
| 语言 | Java + Kotlin | Kotlin | 一致 |
| 原生 UI | 原生 View（少量 Lottie 等） | 原生 View + Material3 | 一致，体量更小 |
| 跨端 | React Native（IM） | 无 | 不引入（业务由官方 H5 承载） |
| 业务页 | 原生 + RN + WebView | 官方 H5（WebView） | 复用云枢，零适配新表单 |
| WebView 容器 | 自有 + `:webview` 进程 | 自有（单 Activity、多 WebView tab） | v0.3+ 评估独立进程 |
| 扫码 | ML Kit/Barhopper/相机 | ZXing（已实现） | 保持轻量 |
| 推送 | 厂商通道 + 自研推送服务 | 暂未接入（v0.5+） | 后续：云枢消息 + 推送通道 |
| 包体 | 217 MB | ~5 MB | 显著轻量 |

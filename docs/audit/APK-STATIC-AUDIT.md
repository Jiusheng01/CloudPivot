# APK 静态审计（APK-STATIC-AUDIT）

> 工具：`apk-reverse` 流程（`doctor.py` 能力核对、`apksigner`、`aapt2`、`dex_strings.py`、`apk_diff.py`）+ Android SDK build-tools 34.0.0。
> 环境说明（G2）：`doctor.py` 静态 dex 能力可用（Python 3.13 + 自带脚本）；`jadx/apktool/zipalign` 不在 PATH，`frida` 未安装且设备未 Root（按任务要求不做动态/Root 分析）。本次仅需只读静态审计，无阻塞。
> 证据标签：`observed` / `inferred` / `unverified`。

## 1. v0.2.0 产物身份（observed）

| 项 | 值 |
|---|---|
| 文件 | `release/cloudpivot-mobile-v0.2.0.apk` |
| 大小 | 5,010,765 bytes（≈4.78 MiB） |
| SHA256 | `10bf50c0d5541f34e91e3c40cc46aa853f8f407754543813172e160caf1fc9d7` |
| 包名 | `com.quanlian.office` |
| versionName / versionCode | `0.2.0` / `5` |
| minSdk / targetSdk / compileSdk | 24 / 34 / 34 |
| 应用名（label） | 全链办公 |
| 签名 | APK Signature Scheme v2；证书 SHA256 `d0e0f3c3f8e2eac3005270e0f85ca05b946a0209b1e52bdcdba3f6b523775330`（与 v0.1.0~v0.1.3 一致） |
| 安装 | `adb install -r` 真机覆盖安装成功（v0.1.3 → v0.2.0） |

## 2. 结构分析（observed）

| 项 | v0.1.3 | v0.2.0 | 说明 |
|---|---|---|---|
| 条目总数 | 925 | 936 | +11（新增图标/布局/颜色选择器/字符串等） |
| dex 文件 | 1（classes.dex） | 1 | 无 multidex |
| dex 类条目（扫描计数） | 5,001 | 5,001 | 主要为 AndroidX/Material/ZXing 依赖 |
| 自有类（`com.quanlian.office`，非内部类） | 10 | 12 | 新增 `MainTab`、`ui.WebTabPage` |
| `lib/` native 库 | 0 | 0 | 无 native 代码 |
| `assets/` | baseline.profile(m) | 同左 | 无额外资源包 |
| 资源混淆 | 未开启 | 未开启 | 内部测试包，可读资源名 |

自有类清单（v0.2.0，observed）：`AboutActivity`、`App`、`BuildConfig`、`MainActivity`、`MainTab`、`SettingsActivity`、`SplashActivity`、`scan.ScanActivity`、`scan.ScanViewfinderView`、`ui.WebTabPage`、`util.AppPrefs`、`util.NetworkMonitor`、`R`。

## 3. 组件与权限（observed）

- 权限：`INTERNET`、`ACCESS_NETWORK_STATE`、`CAMERA`、`WRITE_EXTERNAL_STORAGE`（maxSdkVersion=28）+ 自动生成的 `com.quanlian.office.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`。与 v0.1.3 完全一致，无新增权限。
- Activity：`SplashActivity`（exported=true，LAUNCHER）、`MainActivity`、`ScanActivity`、`CaptureActivity`（ZXing 覆盖）、`SettingsActivity`、`AboutActivity`（均 exported=false）。
- Provider：`FileProvider`（`com.quanlian.office.fileprovider`，exported=false，grantUriPermissions=true）、`androidx.startup.InitializationProvider`（exported=false）。
- Receiver：仅 `androidx.profileinstaller.ProfileInstallReceiver`（exported=true，permission=`android.permission.DUMP`，系统签名级保护，AndroidX 默认组件）。
- 无 Service，无自定义进程。

## 4. DEX 字符串审计（observed）

- URL：仅 `https://zc.quanlianbao.cn`（默认服务器）+ 框架/Schema 字符串（`http://schemas.android.com/...` 等）；无第三方统计/广告/推送域名。
- 凭据类关键字（`password/secret/apikey/api_key/token`）在应用命名空间下无非预期命中；唯一命中默认服务器地址。
- 未发现硬编码账号、密码、Token、Cookie。

## 5. 与 v0.1.3 的差异（observed，`apk_diff.py --summary`）

```
A entries=925  B entries=936
only in A (removed): 0
only in B (added)  : 11
content changed    : 163
identical          : 762
```
- 无移除条目（向后兼容）。
- 新增 11 项为 v0.2.0 新资源（底部导航矢量图标 5、菜单、3 个布局、颜色选择器、字符串表等）。
- 变更 163 项为 dex、资源表、AndroidManifest（新菜单/布局引用）等编译产物变化。

## 6. 结论

| 检查项 | 结果 | 等级 |
|---|---|---|
| 包名/版本/大小/哈希 | 符合预期 | observed |
| 签名 v2 + 证书一致 + 覆盖安装 | 通过 | observed |
| 权限无新增、最小化 | 通过 | observed |
| 组件导出面 | 仅 LAUNCHER + DUMP 保护的 AndroidX receiver | observed |
| DEX URL/敏感串 | 无异常 | observed |
| 与上版本结构差异 | 仅新增资源，无删除 | observed |
| 运行时行为（登录后） | 未验证（B-01） | unverified |

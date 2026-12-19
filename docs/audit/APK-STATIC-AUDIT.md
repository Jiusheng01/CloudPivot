# APK 静态审计（APK-STATIC-AUDIT）

> 工具：`apk-reverse` 流程（`apksigner`、`aapt2`、`dex_strings.py`、`apk_diff.py`）+ Android SDK build-tools 34.0.0。
> 环境说明（G2）：`doctor.py` 静态 dex 能力可用（Python 3.13 + 自带脚本）；`jadx/apktool/zipalign` 不在 PATH，`frida` 未安装且设备未 Root（不做动态/Root 分析）。
> 证据标签：`observed` / `inferred` / `unverified`。
> 审计对象：**v0.2.1**（回退 v0.2.0 原生 5 标签后的单 H5 容器）；v0.2.0 快照审计保留在文末历史章节。v0.3.0 的构建/签名/清单/权限校验见 `docs/visual-review.md` 第 4 节与 `release/version-info.json`（品牌升级未改动安全基线）。

## 1. v0.2.1 产物身份（observed）

| 项 | 值 |
|---|---|
| 文件 | `release/cloudpivot-mobile-v0.2.1.apk`（r2 重建，含设置清会话回登录页联动） |
| 大小 | 4,990,105 bytes（≈4.76 MiB） |
| SHA256 | `cdcf930daf92e264dd70907c415d2f526362872275ffa9c412000abd18013c71` |
| 包名 | `com.quanlian.office` |
| versionName / versionCode | `0.2.1` / `6` |
| minSdk / targetSdk / compileSdk | 24 / 34 / 34 |
| 应用名（label） | 早期内部名称（v0.3.0 已统一为「云枢」） |
| 签名 | APK Signature Scheme v2（v1/v3 未启用）；证书 SHA256 `d0e0f3c3f8e2eac3005270e0f85ca05b946a0209b1e52bdcdba3f6b523775330`（与 v0.1.0~v0.2.0 同一内部测试证书，可覆盖安装） |
| 证书 DN | `CN=Quanlian Office Internal Test, OU=Internal, O=Quanlian, L=Beijing, ST=Beijing, C=CN`（RSA 2048） |
| 提取的 dex | `evidence/audit/v0.2.1/classes.dex`，SHA256 `457809f63f13483800820923a6dba11d60e69840a7ac84f1a0192682640dfa3d`（与 APK 内 `classes.dex` 一致） |

> 说明：`release/` 中 v0.2.1 仅保留 r2 最终产物（r1 首次构建 4,989,609 bytes / SHA256 `3a31aa19…` 已被 r2 覆盖，未单独保留）。

## 2. 结构分析（observed）

| 项 | v0.1.3 | v0.2.0（已回退） | v0.2.1 | 说明 |
|---|---|---|---|---|
| 条目总数 | 925 | 936 | 925 | 与 v0.1.3 相同，v0.2.0 新增的 11 项资源已全部移除 |
| dex 文件 | 1 | 1 | 1 | 无 multidex |
| dex 字节数 | 9,195,764 | 9,210,176 | 9,196,880 | 比 v0.1.3 +1,116 B（仅设置/主界面会话联动逻辑） |
| 自有顶层类（`com.quanlian.office`） | 11 | 13 | 11 | 删除 `MainTab`、`ui.WebTabPage` |
| `lib/` native 库 | 0 | 0 | 0 | 无 native 代码 |
| `assets/` | baseline.prof(m) | 同左 | 同左 | 无额外资源包 |
| 资源混淆 | 未开启 | 未开启 | 未开启 | 内部测试包，可读资源名 |

v0.2.1 自有顶层类（`dex_strings.py --classes Lquanlian...`，observed）：
`AboutActivity`、`App`、`BuildConfig`、`MainActivity`、`R`、`SettingsActivity`、`SplashActivity`、`scan.ScanActivity`、`scan.ScanViewfinderView`、`util.AppPrefs`、`util.NetworkMonitor`（共 11 个，与 v0.1.3 完全一致）。

## 3. 组件与权限（observed，aapt2 dump xmltree / badging）

- 权限：`INTERNET`、`ACCESS_NETWORK_STATE`、`CAMERA`、`WRITE_EXTERNAL_STORAGE`（maxSdkVersion=28）+ 自动生成的 `com.quanlian.office.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`。与 v0.1.3/v0.2.0 一致，无新增。
- `allowBackup=false`、`usesCleartextTraffic=false`（observed）。
- Activity（6）：`SplashActivity`（exported=true，LAUNCHER）、`MainActivity`、`scan.ScanActivity`、`com.journeyapps.barcodescanner.CaptureActivity`、`SettingsActivity`、`AboutActivity`（后 5 个 exported=false）。
- Provider（2）：`androidx.core.content.FileProvider`（authorities=`com.quanlian.office.fileprovider`，exported=false，grantUriPermissions）、`androidx.startup.InitializationProvider`（exported=false，含 emoji2/lifecycle/profileinstaller 三个 initializer）。
- Receiver（1）：`androidx.profileinstaller.ProfileInstallReceiver`（exported=true，`android.permission.DUMP` 保护，AndroidX 默认组件）。
- 无 Service，无自定义进程。

## 4. DEX 字符串审计（observed，`dex_strings.py`）

- URL（`--urls`）：仅 `https://zc.quanlianbao.cn`、`https://`、`http://` 及 Android Schema（`http://schemas.android.com/apk/res-auto`、`.../android`）；无第三方统计/广告/推送/更新域名。
- 凭据类关键字（`--find "(?i)(password|passwd|secret|api[_-]?key|token|cookie|bearer)"`）：仅命中 AndroidX（`CookieManagerCompat`、`PasswordTransformationMethod`、Material `PasswordToggleEndIconDelegate`）、ZXing（`Token` 类名）与系统字段，**应用自有命名空间下无命中**；未发现硬编码账号、密码、Token、Cookie、API Key。
- 没有引入新依赖（AndroidX/Material/ZXing/SwipeRefreshLayout 与 v0.1.3 相同）。

## 5. 与上版本的差异（observed，`apk_diff.py --summary`）

### 5.1 v0.2.0 → v0.2.1（回退）

```
A (v0.2.0) entries=936   B (v0.2.1) entries=925
only in A (removed) : 11
only in B (added)   : 0
content changed     : 163
identical           : 762
```

移除的 11 项即 v0.2.0 新增资源：`menu_bottom_nav`、`view_tab_web/view_tab_contacts/view_tab_profile`、`color/nav_item`、`ic_nav_home/apps/todo/contacts/me`、`bg_pill`。

### 5.2 v0.1.3 → v0.2.1（净变更）

```
A (v0.1.3) entries=925   B (v0.2.1) entries=925
only in A (removed) : 0
only in B (added)   : 0
content changed     : 5
identical           : 920
```

| 变更条目 | 变化 |
|---|---|
| `classes.dex` | 9,195,764 → 9,196,880 B（+1,116 B）：`MainActivity` 增加 `settingsLauncher` 返回值回调；`SettingsActivity` 恢复 `RESULT_SESSION_CLEARED` 常量并在清会话成功后 `setResult` |
| `AndroidManifest.xml` | 同大小（9,048 B），versionCode 4→6、versionName 0.1.3→0.2.1 编码差异 |
| `assets/dexopt/baseline.prof(m)` | 编译产物，随 dex 变化 |
| `META-INF/version-control-info.textproto` | 构建元数据 |

结论：**v0.2.1 相对 v0.1.3 在资源层零增删，代码层仅"设置页清会话→主界面回登录页"一处行为修正**，无安全面变化。

## 6. 结论

| 检查项 | 结果 | 等级 |
|---|---|---|
| 包名/版本/大小/哈希 | 符合预期（0.2.1 / 6 / 4,990,105 B / `cdcf930d…`） | observed |
| 签名 v2 + 证书一致（同 v0.1.0~v0.2.0） | 通过 | observed |
| 权限无新增、最小化（4 项） | 通过 | observed |
| 组件导出面（仅 Splash LAUNCHER + DUMP 保护的 AndroidX receiver） | 通过 | observed |
| DEX URL / 敏感串（应用命名空间无命中） | 通过 | observed |
| 相对 v0.2.0 已删除全部双导航代码/资源 | 通过（11 项移除、`MainTab`/`WebTabPage` 类消失） | observed |
| 相对 v0.1.3 净变更 | 仅 5 个条目，无资源增删 | observed |
| 登录后运行时行为 | 已由真机验证（用户手动登录、单账号只读接口 L4）；多账号/多组织 L5 未验证 | observed / unverified |

---

## 附录：历史版本 v0.2.0（已被 v0.2.1 回退，实现保存在分支 `backup/v0.2.0-snapshot`）

| 项 | 值 |
|---|---|
| 文件 | `release/cloudpivot-mobile-v0.2.0.apk`（保留作历史） |
| 大小 / SHA256 | 5,010,765 bytes / `10bf50c0d5541f34e91e3c40cc46aa853f8f407754543813172e160caf1fc9d7` |
| 版本 | 0.2.0 / 5 |
| 条目 / dex | 936 项（+11 资源）；dex 9,210,176 B；自有类 13（含 `MainTab`、`ui.WebTabPage`） |
| 权限/组件/签名 | 与 v0.1.3 相同（4 权限、6 Activity、2 Provider、1 Receiver） |
| 与 v0.1.3 差异 | 新增 11 资源、变更 163 项（`MainActivity` 重写为多标签壳 + 底部导航） |
| 处置 | v0.2.1 回退：双导航与 H5 导航重复、通讯录无能力支撑仅为占位页；已从 master 删除相关代码/资源 |

v0.2.0 静态审计当时结论：静态项（包名/签名/权限/导出面/敏感串）全部通过；运行时仅验证到登录页与未登录 H5 跳转，登录后业务 BLOCKED（B-01）。后经 v0.2.1 方向纠偏确认其架构不成立。

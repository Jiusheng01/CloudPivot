# APK 体积优化（阶段二十七 §12）

> 日期：2026-12-20｜分支 `feature/cloudpivot-native-evolution`｜对照版本 v0.3.0（versionCode 7）

## 1. 结果总览

| 配置 | APK 体积 | 说明 |
|---|---|---|
| v0.3.0 基线（无 Compose） | 5,285,971 B | `release/cloudpivot-mobile-v0.3.0.apk`（保留不动） |
| P2 Compose 引入后，未混淆 | 9,653,310 B | 阶段二十六记录 |
| P2 + P2 网络层（OkHttp/serialization）后，未混淆 | **10,302,161 B** | 本轮起点（assembleRelease，2026-12-20） |
| **R8 minify + 资源收缩后** | **3,111,017 B** | **-69.8%**（较未混淆），较 v0.3.0 基线还小 2.17MB |

## 2. 优化措施

1. **R8（minifyEnabled true）**：代码裁剪 + 混淆 + 优化。
2. **Resource Shrinking（shrinkResources true）**：移除未引用资源。
3. **保留规则（proguard-rules.pro）**：
   - ZXing（journeyapps/zxing 全保留——扫码链路反射较多）；
   - kotlinx.serialization（`$$serializer`/Companion/serializer 方法保留——云枢 errcode/data 包裹解析依赖编译期生成代码）；
   - OkHttp/Okio 官方 dontwarn；
   - **`MainActivity$DownloadBridge` 的 `@JavascriptInterface` 方法显式保留**（H5 侧 `window.CloudPivotDownload.saveBase64(name,mime,base64,token)` 依赖方法名，混淆会导致下载桥静默失效）。

## 3. 功能回归（R8 混淆版，模拟器 `CloudPivot_Dev_API35` 实测）

> 期间模拟器出现网络半瘫（debug 包同样超时、宿主机访问正常），通过飞行模式开关+等待网络注册恢复；恢复后完成回归。**该网络事件与混淆无关**（同网络下 debug/release 表现一致）。

| 用例 | 结果 |
|---|---|
| 安装（与 debug 包并存） | PASS |
| 冷启动（Splash → MainActivity） | PASS |
| H5 登录页完整渲染（欢迎语/表单/登录按钮/组织栏） | PASS（`artifacts/p27/r8-release-login.png` 前身截图；文字 dump 佐证） |
| 工具栏品牌/溢出菜单四项 | PASS |
| 设置页（服务器地址/清缓存/退出登录条目） | PASS |
| 关于页（版本/产品介绍/隐私与数据） | PASS |
| 全程 logcat FATAL/IllegalState | 0 |

## 4. 未替换基线

- `release/cloudpivot-mobile-v0.3.0.apk` 保持原样；R8 产物仅作验证（`app/build/outputs/apk/release/app-release.apk`）。
- 正式 v0.4.0 发布前需完整回归（含真机扫码/下载桥/文件选择），R8 产物 **暂不** 通过 GitHub Releases 发布。

## 5. 残余与建议

1. **blob 下载桥**：R8 规则已保留桥方法，但完整链路需登录后真实下载验证（当前 BLOCKED：无登录态）。
2. mapping.txt 随构建产出（`app/build/outputs/mapping/release/`），正式发布时应归档到 release 工件（用于崩溃堆栈还原）；mapping 不入 Git（.gitignore 已忽略 build/）。
3. 后续如接入 Retrofit/Room 等反射框架，需同步补充保留规则。
4. ABI 拆分（splits/arm64-v8a）可再省约 30–40%，但当前未引入 native 库（zxing 为纯 Java），收益有限，暂不做。

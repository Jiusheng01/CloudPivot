# 开发进度（PROGRESS）

> 最后更新：2026-12-19 14:15（GMT+8）
> 续跑顺序：`AGENTS.md` → `README.md` → 本文件 → `docs/development-log.md` → `docs/test-report.md`

## 当前阶段

**阶段二十完成：v0.1.3 扫码页竖屏/横屏适配与界面优化。修复 ZXing 清单默认横屏与 Possible Result Points 黄色小点；新增深色遮罩、正方形扫码区（横屏按屏幕高度适配）、四角扫描框、微信风格绿色光波扫描线、顶部标题与返回、提示文案、中文权限提示；Xiaomi 15（Android 17）真机完成竖屏/横屏/实时旋转/权限/返回/相机释放与实扫（普通文本、非可信域名、可信 HTTPS URL、无效噪点码、连续扫码）验证并发布 v0.1.3。登录/业务测试仍因无有效测试账号凭据阻塞（B-01）。**

## 已完成任务

- [x] 继承勘察成果（40 路由、370 接口、认证/表单/流程分析）
- [x] 本机工具链安装（JDK 17、Android SDK 34、build-tools 34.0.0、Gradle 8.7）
- [x] 自建测试技能 `skills/cloudpivot-mobile-testing`
- [x] H5 在普通移动 Chromium 下的加载与登录页验证（Edge 移动 UA）
- [x] 技术选型：Kotlin + Android WebView（方案 A）
- [x] 工程初始化与可配置构建（包名/应用名/版本/服务器/入口）
- [x] 原生壳功能（启动页、WebView、工具栏、进度、加载态、错误页与重试、返回键、网络监听、设置、关于、扫码、文件选择/相机、下载/Blob 桥接、退出清会话）
- [x] Release APK 构建、签名、静态校验（`release/cloudpivot-mobile-v0.1.0.apk`）
- [x] 接口冒烟（6/7）、H5 冒烟（5/6）、APK 检查（5/5）
- [x] 文档（README、AGENTS、architecture、development、security、api-contract、compatibility、development-log、test-report、release 说明）
- [x] Git 提交记录
- [x] 迁移新电脑后重建工具链（JDK 17 / SDK 34 / Build Tools 34.0.0 / Gradle 8.7 / ADB / Appium 2 + UiAutomator2 / webdriverio）
- [x] 校验签名 keystore 完整、验证原工程可复现构建（同证书 v2 签名）
- [x] v0.1.1：下拉刷新、加载超时兜底、WebView 兼容脚本、版本升级，构建与签名验证通过
- [x] v0.1.1 USB 真机测试（Xiaomi 15 / Android 17）：基础功能全量验证（启动/启动页/WebView/登录页/滚动/返回键/下拉刷新/跳转/设置/关于/网络异常/后台切换/重启/相机权限/退出登录），全程无崩溃
- [x] 真机缺陷修复（D-01 应用名乱码、D-02 server_tip %1$s）→ v0.1.2，覆盖安装并回归通过
- [x] Appium + UiAutomator2 真机探测（会话/页面源/截图/点击/返回键）
- [x] v0.1.3 扫码页方向修复：仅扫码页跟随系统/设备方向（竖持竖屏、横持横屏），覆盖 ZXing 清单 sensorLandscape，不改全局方向
- [x] v0.1.3 隐藏扫码黄色小点（Possible Result Points）：自定义 `ScanViewfinderView` 不绘制/不累积 + 库颜色资源兜底透明
- [x] v0.1.3 扫码界面优化：深色半透明遮罩、居中正方形扫码区（横屏适配屏幕高度）、四角扫描框、微信风格绿色光波扫描线、顶部「扫一扫」、左上角返回、提示「将二维码放入框内，即可自动识别」
- [x] v0.1.3 真机测试：竖屏/横屏/实时旋转、绿色光波动画、返回按钮与系统返回、权限拒绝→中文提示→返回→重新授权、相机释放；实扫普通文本/非可信域名/可信 HTTPS URL/无效噪点码/连续扫码；保存截图与日志
- [x] v0.1.3 版本交付：0.1.3(4)，同证书 v2 签名，覆盖安装；更新 README/PROGRESS/开发日志/测试报告/发布说明/version-info/SHA256SUMS，提交 APK 与测试证据

## 正在执行 / 阻塞

| 编号 | 事项 | 状态 | 说明 |
|---|---|---|---|
| B-01 | 测试账号登录 | **BLOCKED** | 未提供测试账号凭据（`TEST_USER`/`TEST_PWD` 未设置）；历史：测试账号返回 `1000 账号密码错误`；需提供有效凭据 |
| B-07 | Android 真机测试 | **已解除** | Xiaomi 15（Android 17）已连接并完成基础功能真机测试 |
| B-02~B-06 | 工作台/待办/审批/表单/台账/附件/AI 助理业务测试 | **BLOCKED** | 依赖 B-01 有效凭据 + 授权实验应用 |
| B-08 | 退出登录清除会话实测 | PASS（真机） | 真机确认弹窗 + Toast「已清除登录会话」；「登录后再次验证」仍待 B-01 |

## 已发现问题

1. 测试账号密码被服务端拒绝（`errcode 1000`）——外部凭据问题，非客户端缺陷。
2. 主机无硬件虚拟化，模拟器无法启动——环境限制（已改用真机）。
3. H5 首屏加载约 8 秒（官方 chunk 较大）；真机实测首次加载受手机→Cloudflare 链路质量影响明显（RTT≈254ms、偶发丢包），系统浏览器对照亦慢；缓存命中后很快。
4. 自动化登录需通过 Vue 组件状态触发（自定义密码输入框清空 DOM value、`loginDisabled` 语义反转）——已写入测试脚本与选择器参考。
5. 小米 HyperOS 限制：`adb install` 需开「USB 安装」、`adb shell input` 需开「USB 调试（安全设置）」、`settings put hidden_api_policy` 被拒（Appium 用 `ignoreHiddenApiPolicyError` 绕过）。
6. Appium UiAutomator2 在点击刷新触发 WebView reload 后出现 `socket hang up`（约 70~110s 恢复），APP 无崩溃——自动化服务端不稳定，非 APP 缺陷。

## 已修复问题

1. 非 ASCII 路径导致 AGP 构建失败 → `android.overridePathCheck=true`。
2. Groovy `versionCode versionCode` 命名冲突 → 变量改名。
3. 模拟器 AVD 系统路径错误 → 修正 cmdline-tools 目录布局并重建 AVD。
4. 自动化登录脚本无法触发登录 → 改用 Vue 组件状态 + `login()`。
5. D-01 应用名乱码（启动页/标题栏/关于页/权限弹窗/APK label）→ `gradle.properties` `APP_NAME` 改 `\u5168\u94fe\u529e\u516c` 转义（v0.1.2）。
6. D-02 设置页 `%1$s` 字面量 → 布局加 id + `SettingsActivity` 用 `getString(R.string.server_tip, AppPrefs.defaultServer())`（v0.1.2）。
7. D-03 扫码页竖持横屏（ZXing 库清单 `sensorLandscape`）→ ScanActivity + 覆盖库 CaptureActivity 为 `screenOrientation="user"`，`ScanOptions.setOrientationLocked(false)`；横竖屏均跟随系统方向（v0.1.3）。
8. D-04 扫码界面黄色小点（ZXing `ViewfinderView.onDraw` 绘制 Possible Result Points）→ `ScanViewfinderView` 自绘遮罩/四角/绿色光波并重写 `addPossibleResultPoint` 为空实现，库颜色资源 `zxing_possible_result_points` 覆盖为透明；解码逻辑未改（v0.1.3）。
9. D-05 权限缺失提示标题显示库默认「条码扫描器」→ app `values` 与 `values-zh-rCN` 覆盖 `zxing_app_name` 等文案，并通过 ScanOptions 传入中文缺失权限提示（v0.1.3）。
10. D-06 横屏扫码框偏小/未适配屏幕 → 横屏扫码区按屏幕高度 68% 适配、竖屏按宽度 78%，提示文案自动定位到扫码框下方（v0.1.3，用户实测反馈后调整）。
11. D-07 扫描线静止（原静态线）→ 改为微信风格绿色渐变光波自上而下循环扫过，带宽随扫码框尺寸自适应（v0.1.3，用户实测反馈后调整）。

## 构建结果

- 命令：`gradle --no-daemon assembleRelease -x lint` → BUILD SUCCESSFUL
- v0.1.0 产物：`release/cloudpivot-mobile-v0.1.0.apk`（4,983,329 bytes），SHA256 `b85f79e3732dbfbc2dc9034233a82e9ee6ceedb01328dc215c0642c08034277b`（原版备份 `.apk.orig`）
- v0.1.1 产物：`release/cloudpivot-mobile-v0.1.1.apk`（4,984,801 bytes），SHA256 `b846de2ec09e56c107a68e35fddec45d5fedbfe732b88ac989510ec382df4f15`
- **v0.1.2 产物**：`release/cloudpivot-mobile-v0.1.2.apk`（4,984,933 bytes），SHA256 `5b7a546af7dfa5088994dea504cdad666a9ea0ac4cfb7c612f4e617ea511728a`，versionCode 3
- **v0.1.3 产物**：`release/cloudpivot-mobile-v0.1.3.apk`（4,989,605 bytes），SHA256 `8c1bba43411165e4b6185cd33277a014293cf64a2d203e925efca6f79e5f4b57`，versionCode 4
- 签名：v2 通过，三版本证书 SHA256 均为 `d0e0f3c3f8e2eac3005270e0f85ca05b946a0209b1e52bdcdba3f6b523775330`（同一内部测试证书，可覆盖安装）
- 迁移后工具链：`D:/android-dev`（JDK 17.0.21.1 / SDK 34 / build-tools 34.0.0 / Gradle 8.7 / ADB 37.0.3 / Appium 2.19.0 + UiAutomator2 3.0.2）

## 测试结果摘要

- api-smoke：6/7 通过，API-05 登录失败（1000 账号密码错误）
- h5-smoke：5/6 通过，H5-05 登录失败（1000 账号密码错误）
- APK 检查：包名/版本/权限/签名/大小均符合预期
- 真机基础测试（Xiaomi 15 / Android 17）：PASS（启动、启动页、WebView、登录页、滚动、返回键、下拉刷新、跳转、设置、关于、网络异常、后台切换、重启、相机权限、退出登录；无崩溃）
- 真机扫码专项（v0.1.3）：PASS（竖屏/横屏布局与实时旋转、横屏框适配、绿色光波动画、无黄色小点、左上角返回与系统返回、权限拒绝→中文提示→返回、重新授权、相机释放；实扫普通文本拦截、非可信域名拦截不跳转、可信 HTTPS URL 加载并记录 host 日志、无效噪点码保持扫码页、无效码后连续扫描有效码）
- 真机业务全流程：BLOCKED（凭据）

## 下一步（拿到条件后）

1. **有效测试账号**：提供 `TEST_USER`/`TEST_PWD` → 真机登录测试（登录页/登录请求/Cookie&Session/登录后跳转/登录失效）→ 按 `skills/cloudpivot-mobile-testing/testcases/business-flow.md` 在授权实验应用内做业务流程测试（工作台/应用中心/待办/已办/流程发起审批/表单/关联/子表/附件/台账/报表/AI 助理），补全 B-01~B-06。
2. 登录后补测：文件选择（`<input type=file>`）、H5 内返回键、登录态保持（重启后）、登录失效处理。
3. 如需正式发布：替换正式签名、准备应用市场材料（隐私政策、权限说明、备案）。

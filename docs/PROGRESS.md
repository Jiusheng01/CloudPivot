# 开发进度（PROGRESS）

> 最后更新：2026-12-19 13:00（GMT+8）
> 续跑顺序：`AGENTS.md` → `README.md` → 本文件 → `docs/development-log.md` → `docs/test-report.md`

## 当前阶段

**阶段十九完成：Xiaomi 15（Android 17）USB 真机测试完成基础功能全量验证，发现并修复 2 个客户端缺陷（应用名乱码、设置页 %1$s 占位符），发布 v0.1.2。登录/业务测试因未提供测试账号凭据阻塞（B-01）。**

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

## 构建结果

- 命令：`gradle --no-daemon assembleRelease -x lint` → BUILD SUCCESSFUL
- v0.1.0 产物：`release/cloudpivot-mobile-v0.1.0.apk`（4,983,329 bytes），SHA256 `b85f79e3732dbfbc2dc9034233a82e9ee6ceedb01328dc215c0642c08034277b`（原版备份 `.apk.orig`）
- v0.1.1 产物：`release/cloudpivot-mobile-v0.1.1.apk`（4,984,801 bytes），SHA256 `b846de2ec09e56c107a68e35fddec45d5fedbfe732b88ac989510ec382df4f15`
- **v0.1.2 产物**：`release/cloudpivot-mobile-v0.1.2.apk`（4,984,933 bytes），SHA256 `5b7a546af7dfa5088994dea504cdad666a9ea0ac4cfb7c612f4e617ea511728a`，versionCode 3
- 签名：v2 通过，三版本证书 SHA256 均为 `d0e0f3c3f8e2eac3005270e0f85ca05b946a0209b1e52bdcdba3f6b523775330`（同一内部测试证书，可覆盖安装）
- 迁移后工具链：`D:/android-dev`（JDK 17.0.21.1 / SDK 34 / build-tools 34.0.0 / Gradle 8.7 / ADB 37.0.3 / Appium 2.19.0 + UiAutomator2 3.0.2）

## 测试结果摘要

- api-smoke：6/7 通过，API-05 登录失败（1000 账号密码错误）
- h5-smoke：5/6 通过，H5-05 登录失败（1000 账号密码错误）
- APK 检查：包名/版本/权限/签名/大小均符合预期
- 真机基础测试（Xiaomi 15 / Android 17）：PASS（启动、启动页、WebView、登录页、滚动、返回键、下拉刷新、跳转、设置、关于、网络异常、后台切换、重启、相机权限、退出登录；无崩溃）
- 真机业务全流程：BLOCKED（凭据）

## 下一步（拿到条件后）

1. **有效测试账号**：提供 `TEST_USER`/`TEST_PWD` → 真机登录测试（登录页/登录请求/Cookie&Session/登录后跳转/登录失效）→ 按 `skills/cloudpivot-mobile-testing/testcases/business-flow.md` 在授权实验应用内做业务流程测试（工作台/应用中心/待办/已办/流程发起审批/表单/关联/子表/附件/台账/报表/AI 助理），补全 B-01~B-06。
2. 登录后补测：文件选择（`<input type=file>`）、H5 内返回键、登录态保持（重启后）、登录失效处理。
3. 如需正式发布：替换正式签名、准备应用市场材料（隐私政策、权限说明、备案）。

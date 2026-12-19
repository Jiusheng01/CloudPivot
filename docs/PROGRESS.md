# 开发进度（PROGRESS）

> 最后更新：2026-12-19 11:50（GMT+8）
> 续跑顺序：`AGENTS.md` → `README.md` → 本文件 → `docs/development-log.md` → `docs/test-report.md`

## 当前阶段

**阶段十八完成：项目已迁移至新电脑并在 `D:/android-dev` 重建工具链，验证可复现构建，推进至 v0.1.1（可靠性/体验改进）。业务测试与设备测试仍因外部条件阻塞（B-01 凭据、B-07 设备）。**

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

## 正在执行 / 阻塞

| 编号 | 事项 | 状态 | 说明 |
|---|---|---|---|
| B-01 | 测试账号登录 | **BLOCKED** | 提供的测试账号在官方 H5 与直连接口均返回 `1000 账号密码错误`；需用户确认/重置密码 |
| B-07 | Android 设备/模拟器测试 | **BLOCKED** | 无真机；主机虚拟化被禁用，x86_64 模拟器无法启动（`emulator-attempt.log`） |
| B-02~B-06 | 工作台/待办/审批/表单/台账/附件/AI 助理业务测试 | **BLOCKED** | 依赖 B-01（与 B-07 做端到端） |
| B-08 | 退出登录清除会话实测 | 待验证 | 代码已实现，需 B-01/B-07 |

## 已发现问题

1. 测试账号密码被服务端拒绝（`errcode 1000`）——外部凭据问题，非客户端缺陷。
2. 主机无硬件虚拟化，模拟器无法启动——环境限制。
3. H5 首屏加载约 8 秒（官方 chunk 较大）——已通过加载态/进度条缓解，可后续考虑预加载/缓存优化。
4. 自动化登录需通过 Vue 组件状态触发（自定义密码输入框清空 DOM value、`loginDisabled` 语义反转）——已写入测试脚本与选择器参考。

## 已修复问题

1. 非 ASCII 路径导致 AGP 构建失败 → `android.overridePathCheck=true`。
2. Groovy `versionCode versionCode` 命名冲突 → 变量改名。
3. 模拟器 AVD 系统路径错误 → 修正 cmdline-tools 目录布局并重建 AVD。
4. 自动化登录脚本无法触发登录 → 改用 Vue 组件状态 + `login()`。

## 构建结果

- 命令：`gradle --no-daemon assembleRelease -x lint` → BUILD SUCCESSFUL
- v0.1.0 产物：`release/cloudpivot-mobile-v0.1.0.apk`（4,983,329 bytes），SHA256 `b85f79e3732dbfbc2dc9034233a82e9ee6ceedb01328dc215c0642c08034277b`（原版已备份为 `.apk.orig`，迁移后复现构建通过）
- v0.1.1 产物：`release/cloudpivot-mobile-v0.1.1.apk`（4,984,801 bytes），SHA256 `b846de2ec09e56c107a68e35fddec45d5fedbfe732b88ac989510ec382df4f15`
- 签名：v2 通过，两版本证书 SHA256 均为 `d0e0f3c3f8e2eac3005270e0f85ca05b946a0209b1e52bdcdba3f6b523775330`（同一内部测试证书，可覆盖安装）
- 迁移后工具链：`D:/android-dev`（JDK 17.0.21.1 / SDK 34 / build-tools 34.0.0 / Gradle 8.7 / ADB 37.0.3 / Appium 2.19.0 + UiAutomator2 3.0.2）

## 测试结果摘要

- api-smoke：6/7 通过，API-05 登录失败（1000 账号密码错误）
- h5-smoke：5/6 通过，H5-05 登录失败（1000 账号密码错误）
- APK 检查：包名/版本/权限/签名/大小均符合预期
- 设备测试：NO_DEVICE（模拟器因无硬件加速启动失败）
- 业务全流程：BLOCKED（凭据）

## 下一步（拿到条件后）

1. **有效测试账号**：执行 `TEST_USER=... TEST_PWD=... node scripts/testing/api-smoke.mjs` → 成功后按 `skills/cloudpivot-mobile-testing/testcases/business-flow.md` 在授权实验应用内做业务流程测试（登录→待办→发起→审批→台账→附件→AI 助理→退出），补全 `docs/test-report.md` 中 B-01~B-06、B-08。
2. **真机/可用模拟器**：`ADB=/path/adb bash scripts/testing/adb-device-test.sh`，补全 B-07；重点看首次加载、文件选择/相机、返回键、重启保持登录、退出清会话、Logcat。
3. 视结果修复兼容问题并回归，更新版本号重新构建。
4. 如需正式发布：替换正式签名、准备应用市场材料（隐私政策、权限说明、备案）。

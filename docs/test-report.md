# 测试报告（真实结果）

> 执行时间：2026-12-19 02:00~03:00（GMT+8）
> 测试环境：Windows 10/11 主机，JDK 17，Android SDK 34，Gradle 8.7；无 Android 真机；模拟器因 CPU 虚拟化禁用无法启动（见 4）。
> 原则：只读/测试数据；凭据仅通过环境变量传入，结果文件已脱敏（`token/code/password` → `***`）。

## 1. 测试结果总览

| 测试集 | 通过 | 失败 | 阻塞/跳过 | 结论 |
|---|---|---|---|---|
| 接口连通性与认证行为冒烟（`api-smoke.mjs`） | 6 | 1 | 0 | 入口/配置/公钥/未认证 401 全部通过；**登录失败（1000 账号密码错误）** |
| H5 冒烟（`h5-smoke.mjs`，Edge 移动 UA） | 5 | 1 | 0 | 登录页正常渲染、无致命控制台错误；**登录失败（1000 账号密码错误）** |
| APK 静态检查（aapt2 / apksigner） | 5 | 0 | 0 | 包名/版本/权限/签名/大小/SHA256 均符合预期 |
| Android 设备/模拟器测试（ADB） | 0 | 0 | 1 | **BLOCKED：无设备；模拟器无法启动** |
| 业务全流程（登录→待办→审批→…） | 0 | 0 | 1 | **BLOCKED：测试账号凭据被服务端拒绝** |
| 安全与发布检查 | 8 | 0 | 1 | 代码/配置检查通过；正式发布签名不在范围 |

## 2. 接口冒烟测试明细

命令：`TEST_USER=<测试账号> TEST_PWD=<测试密码> node scripts/testing/api-smoke.mjs`
结果文件：`evidence/test-results/api-smoke-result.json`

| 用例 | 结果 | 详情 |
|---|---|---|
| API-01 `/mobile/` 入口 | PASS | HTTP 200，11663 bytes，含 `id="app"` |
| API-02 `/mobile/config.js` | PASS | HTTP 200，`isMobile=true` |
| API-03 `/user/public/getKey` | PASS | HTTP 200，hasKey=true，indexLen=32 |
| API-04 未认证 `/api/runtime/workflow/get_work_count` | PASS | HTTP 401，errcode=401 |
| API-04 未认证 `/api/organization/user/info_login` | PASS | HTTP 401，errcode=401 |
| API-04 未认证 `/api/runtime/query/list` | PASS | HTTP 401，errcode=401 |
| API-05 测试账号登录 `get_code` | **FAIL** | `errcode=1000, errmsg=账号密码错误, hasCode=false` |
| API-06/07/08（token/用户信息/待办数） | 未执行 | 依赖 API-05 成功 |

补充排查（仅记录结论，不记录凭据）：
- 官方 H5 登录页使用官方 JSEncrypt 流程提交同一账号密码，同样返回 `{"errcode":1000,"errmsg":"账号密码错误"}`；
- 遍历组织列表（主组织「主组织」+ 3 个关联组织）：主组织返回 `1000 账号密码错误`，其余组织返回 `10001 登录失败`；
- 结论：提供的测试账号 在主组织存在，但所给密码不被服务端接受；非 RSA 加密/请求格式/组织参数问题。

## 3. H5 冒烟测试明细

命令：`TEST_USER=<测试账号> TEST_PWD=<测试密码> node scripts/testing/h5-smoke.mjs`
结果文件：`evidence/test-results/h5-smoke-result.json`；截图：`evidence/screenshots/h5-01-login-page.png`、`h5-02-after-login-attempt.png`

| 用例 | 结果 | 详情 |
|---|---|---|
| H5-01 `/mobile/` 可访问 | PASS | HTTP 200 |
| H5-02 登录页渲染 | PASS | 8006 ms 后出现账号/密码输入框；URL `https://zc.quanlianbao.cn/mobile/#/login` |
| H5-03 登录表单字段 | PASS | `["请输入账号","请输入密码"]` |
| H5-04 中文与品牌展示 | PASS | 页面文本："欢迎使用奥哲·云枢 忘记密码 登 录" |
| H5-05 测试账号登录（get_code） | **FAIL** | `errcode=1000, errmsg=账号密码错误, hasToken=false` |
| H5-06 控制台无致命错误 | PASS | 无错误（仅 DOM verbose 提示） |

说明：桌面 Edge（Chromium）+ Android 13 Pixel 6 UA + 390×844 视口模拟普通移动浏览器；**不是**钉钉/企微容器。登录后的工作台/应用/待办/审批/表单/台账/附件/AI 助理等页面因登录被拒**未进入**，状态为 BLOCKED，不得视为通过。

## 4. Android 设备 / 模拟器测试

### 4.1 设备检测

```
adb devices -l  →  List of devices attached（空）
```
`scripts/testing/adb-device-test.sh` 输出：`RESULT: NO_DEVICE`（`evidence/test-results/device-test.txt`）。

### 4.2 模拟器尝试（真实记录）

- 已安装：`emulator` 37.3.10.0、`system-images;android-30;google_apis;x86_64`、AVD `test30`（Pixel 5）。
- 首次启动失败：AVD 系统路径错误（SDK 目录布局不标准），已修正为 `cmdline-tools/latest` 并重建 AVD。
- 第二次启动（`-no-window -gpu swiftshader_indirect -no-accel`）失败，日志见 `evidence/logs/emulator-attempt.log`：

```
ERROR | x86_64 emulation currently requires hardware acceleration!
CPU acceleration status: Unable to open AEHD device: ERROR_ACCESS_DENIED
```

- 主机检查：`Win32_Processor.VirtualizationFirmwareEnabled = False`，`HypervisorPresent = False`，内存 8 GB。
- 结论：**本机无法运行 x86_64 Android 模拟器**；需在开启虚拟化的机器或连接真机后补测。

### 4.3 因此未执行的设备用例（待执行）

安装 APK、启动、启动页截图、H5 加载、登录、页面导航、返回键、重启保持登录、退出清除会话、Logcat 无崩溃/ANR、不同屏幕尺寸。脚本已就绪：`scripts/testing/adb-device-test.sh`。

## 5. APK 静态检查

结果文件：`evidence/test-results/apk-inspect.txt`

| 项 | 结果 |
|---|---|
| 包名 / 版本 | `com.quanlian.office` / versionName `0.1.0` / versionCode `1` |
| minSdk / targetSdk / compileSdk | 24 / 34 / 34 |
| 应用名 | 全链办公 |
| 启动 Activity | `com.quanlian.office.SplashActivity` |
| 权限 | INTERNET、ACCESS_NETWORK_STATE、CAMERA、WRITE_EXTERNAL_STORAGE(maxSdk 28)、READ_EXTERNAL_STORAGE(maxSdk 28，zxing 合并)、DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION（AndroidX 内部） |
| 签名 | `apksigner verify`：Verifies；v2 scheme=true；证书 DN `CN=Quanlian Office Internal Test`（内部测试签名） |
| 大小 | 4,983,329 bytes（约 4.75 MB） |
| SHA256 | `b85f79e3732dbfbc2dc9034233a82e9ee6ceedb01328dc215c0642c08034277b` |
| 构建 | `gradle --no-daemon assembleRelease -x lint`：BUILD SUCCESSFUL（首次 5m56s） |

## 6. 安全与发布检查

| 检查项 | 结果 |
|---|---|
| 代码/资源中无测试账号密码、Token、Cookie | PASS（grep 检查；凭据仅环境变量） |
| Release 关闭 WebView 调试 | PASS（`BuildConfig.DEBUG=false` 控制） |
| 禁止明文流量 / 证书不 bypass | PASS（`usesCleartextTraffic=false`、`network_security_config`、`onReceivedSslError→cancel`） |
| 域名白名单 / 危险 scheme 拦截 | PASS（代码审查） |
| JS 桥接最小化 + 域名/大小校验 | PASS（代码审查） |
| 权限最小化 | PASS（4 项业务权限，存储限 ≤28） |
| `allowBackup=false` | PASS |
| APK 不含厂商专有资源 | PASS（APK 约 4.75 MB，无 H5 JS/CSS 打包） |
| 正式发布签名 / 应用商店上架 | 未执行（不在本阶段授权范围） |

## 7. 未验证 / 阻塞清单（不得勾选通过）

| 编号 | 项目 | 状态 | 原因/前置条件 |
|---|---|---|---|
| B-01 | 测试账号登录 | **BLOCKED** | 服务端返回 `1000 账号密码错误`，需确认/重置密码 |
| B-02 | 工作台、应用列表、待办/已办/待阅/我发起的 | BLOCKED | 依赖 B-01 |
| B-03 | 流程发起、表单填写、审批（同意/驳回/转办/加签/撤回）、流程跟踪 | BLOCKED | 依赖 B-01 + 授权实验应用 |
| B-04 | 业务台账/查询/报表、关联表单、子表、人员选择 | BLOCKED | 依赖 B-01 |
| B-05 | 附件上传/下载/预览（含相机拍照、文档预览插件） | BLOCKED | 依赖 B-01；插件状态待确认 |
| B-06 | AI 助理 | BLOCKED | 依赖 B-01 与服务端已授权启用 |
| B-07 | Android 真机/模拟器安装、启动、返回键、重启保持登录、退出清会话 | BLOCKED | 无真机、本机无法启动模拟器 |
| B-08 | 退出登录清除会话（实际效果） | 未验证（代码已实现） | 需 B-01/B-07 |

## 8. 已修复的问题

| 问题 | 原因 | 修复 |
|---|---|---|
| 首次构建失败：非 ASCII 工程路径 | AGP 默认禁止中文路径 | `gradle.properties` 增加 `android.overridePathCheck=true`（实测构建通过） |
| 首次构建失败：`versionCode` 变量名冲突 | Groovy 闭包内 `versionCode versionCode` 解析为方法调用 | 局部变量改名 `appVersionCode/appVersionName` |
| 模拟器 AVD 系统路径错误 | cmdline-tools 放在 `sdk/latest` 而非 `sdk/cmdline-tools/latest` | 移动目录并重建 AVD（随后因无硬件加速无法启动，属环境限制） |
| 自动化登录脚本无法触发登录 | 登录按钮为 `button.h3think-button`（文本"登 录"含空格）；`loginDisabled` 语义为"可登录"；自定义密码框清空 DOM value | 脚本改为通过 Vue 组件状态设置 `userName/passWord/loginDisabled=true` 并调用 `login()`，与官方 H5 实际链路一致 |

## 9. 测试结论

- **可构建、可签名、静态合规**：APK 真实生成，签名校验通过，权限与安全配置符合要求。
- **H5 在普通移动 Chromium 内核下可加载登录页**（约 8 秒），无致命错误，登录请求可正常发出并得到业务响应。
- **业务验收未完成**：受测试账号密码被拒与无 Android 设备两项外部条件阻塞；获得有效凭据与可用设备后，按 `skills/cloudpivot-mobile-testing/testcases/business-flow.md` 与 `adb-device-test.sh` 继续执行即可。

## 10. 迁移后复测（2026-12-19 11:00~12:00 GMT+8）

> 项目迁移至 `D:/AndroidProjects`，工具链在 `D:/android-dev` 重建后复测。

| 测试集 | 结果 | 说明 |
|---|---|---|
| 工具链安装验证 | PASS | JDK 17.0.21.1 / ADB 37.0.3 / aapt2 2.19 / Gradle 8.7 / Appium 2.19.0 + UiAutomator2 3.0.2 均可用 |
| 签名密钥完整性 | PASS | keytool 读取证书 SHA256 `D0:E0:F3:C3:...:77:53:30`，与记录一致 |
| 原工程可复现构建 | PASS | `clean assembleRelease` BUILD SUCCESSFUL，新 APK 同证书 v2 签名 |
| v0.1.1 构建与签名 | PASS | 版本 0.1.1(2)，v2 签名，证书指纹一致，可覆盖安装 |
| api-smoke（无凭据） | 6/7 PASS | 入口/配置/公钥/未认证 401 全部通过；登录因未提供 TEST_USER/TEST_PWD 跳过（非失败） |
| h5-smoke（无凭据） | BLOCKED（环境） | 沙箱环境中 Edge 进程启动后被关闭（浏览器自动化受限），非项目缺陷；历史记录 5/6（登录 1000） |
| Android 真机测试 | BLOCKED（B-07） | `adb devices` 为空，无设备连接；Appium Server 可启动，环境已就绪 |
| 业务全流程 | BLOCKED（B-01） | 无有效测试账号凭据 |

**新增测试资产**：`scripts/testing/appium-e2e.mjs`（Appium + UiAutomator2 真机端到端脚本，覆盖安装/启动/登录/业务页/返回键/Logcat，凭据仅环境变量、结果脱敏）。设备连接后执行：
```bash
source /d/android-dev/env.sh
export APPIUM_HOME="$DEV_ROOT/npm-global/appium-home"
bash /d/android-dev/npm-global/appium server --port 4723 &
TEST_USER=... TEST_PWD=... APK=/d/AndroidProjects/cloudpivot-mobile-app/release/cloudpivot-mobile-v0.1.1.apk \
  node scripts/testing/appium-e2e.mjs
```

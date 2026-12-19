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

## 11. Android USB 真机测试（2026-12-19 12:00~13:00 GMT+8）

### 11.1 设备与环境

| 项 | 值 |
|---|---|
| 厂商/型号 | Xiaomi 15（`24129PN74C`，代号 `dada`） |
| Android | 17（API 37），安全补丁 2026-11-01，构建号 `CP2A.260605.016` |
| System WebView | 158.0.8127.92 |
| 屏幕 | 1200 × 2670 |
| ADB | 序列号 `5ac0e127`，`adb devices -l` 状态 `device`（已授权） |
| 安装包 | v0.1.1（versionCode 2）→ 修复后 v0.1.2（versionCode 3） |
| 手机网络 | WiFi CMCC-DQTH_5；到云枢（Cloudflare）RTT≈254ms、偶发 80% 丢包；到百度 37ms 0 丢包 |

真机环境初始化（均为用户手动操作，未修改手机系统设置）：
1. 首次 `adb devices` 为 `unauthorized` → 用户在手机允许 USB 调试后变为 `device`。
2. 首次 `adb install` 被拒 `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user` → 用户在开发者选项开启「USB 安装」后安装成功。
3. `adb shell input` 被 HyperOS 拒绝 `SecurityException: Injecting input events requires INJECT_EVENTS` → 用户开启「USB 调试（安全设置）」后恢复。
4. Appium 默认执行 `settings put global hidden_api_policy*` 被拒（`WRITE_SECURE_SETTINGS`）→ 加 `appium:ignoreHiddenApiPolicyError=true` 后 UiAutomator2 会话可正常建立。

### 11.2 安装与版本

| 项 | 结果 |
|---|---|
| 初始安装状态 | 未安装（首次安装） |
| v0.1.1 安装 | PASS，`versionName=0.1.1` |
| v0.1.2 覆盖安装 | PASS（`install -r` 保留数据），`versionName=0.1.2 / versionCode=3` |
| 签名一致性 | 与 v0.1.0/v0.1.1 同一证书 `d0e0f3c3…775330` |

### 11.3 真机基础功能测试（v0.1.1 实测 + v0.1.2 回归）

| 用例 | 结果 | 说明 / 证据截图 |
|---|---|---|
| APP 冷启动 | PASS | `am start -W` TotalTime 171ms（首次）/137ms；SplashActivity→MainActivity 正常 |
| 启动页 | PASS（v0.1.1 品牌名乱码→v0.1.2 修复） | `real-13-splash.png`（乱码）→ `real-38-v012-splash.png`（全链办公） |
| WebView 加载 | PASS | 加载 `https://zc.quanlianbao.cn/mobile/` 显示云枢登录页；首次因手机到 Cloudflare 链路差耗时较长，系统浏览器对照同样慢；重启后缓存命中加载很快（`real-01..07`，`real-12-loaded.png`） |
| 登录页显示 | PASS | 「欢迎使用奥哲·云枢 / 请输入账号 / 请输入密码 / 登录 / 当前组织 美霖创服 / 切换组织」`real-12-loaded.png` |
| 页面滚动 | PASS | 登录页内容未超出视口，上滑后节点位置不变（`[0,686][1200,816]` 前后一致），无异常 |
| 返回键 | PASS | 根页面第 1 次弹「再按一次退出」Toast（`real-17-back-toast.png`），2 秒内再按退出到桌面 |
| 下拉刷新（v0.1.1 新增） | PASS | 顶部下拉出现刷新指示器并重新加载（`real-19-pull-refresh.png`、`real-20-after-pull.png`） |
| 页面跳转 | PASS | 「切换组织」→ 组织选择弹窗（`real-21-switch-org.png`）；「忘记密码」→「请联系系统管理员重置密码」弹窗（`real-22-forgot-pwd.png`） |
| 设置页 | PASS | 服务器地址 / 保存并重新加载 / 清除缓存 / 退出登录并清除会话 / 关于 / 版本（`real-24-settings.png`） |
| 关于页 | PASS（v0.1.1 乱码→v0.1.2 修复） | `real-25-about.png` → `real-41-v012-about.png` |
| 网络异常处理 | PASS | 服务器改 `https://nonexistent.invalid` → 错误页「页面加载失败…net::ERR_NAME_NOT_RESOLVED」+ 重试（`real-26-error-page.png`、`real-27-retry.png`）；恢复默认地址后登录页恢复（`real-28-restored.png`） |
| APP 后台切换 | PASS | Home 后切回，登录页保持不重载（`real-29-background-switch.png`） |
| APP 重启 | PASS | force-stop 后冷启动正常，缓存加载登录页（`real-32-restart.png`） |
| 相机权限 | PASS | 「扫一扫」触发系统相机权限弹窗（`real-36-scan-permission.png`）→ 授权后 ZXing CaptureActivity 打开（`real-37-scan-activity.png`） |
| 退出登录 | PASS | 确认弹窗 → Toast「已清除登录会话」（`real-33-logout-confirm.png`、`real-34-logout-done.png`） |
| 文件选择 | BLOCKED（依赖登录） | 需登录后在表单内 `<input type=file>` 触发，登录页无文件入口 |
| Logcat 崩溃/ANR | PASS（无） | 全程无 FATAL/ANR；`evidence/logs/logcat-real-device.txt` |

### 11.4 缺陷与修复（任务七）

| 编号 | 缺陷 | 根因 | 修复 | 回归 |
|---|---|---|---|---|
| D-01 | 应用名乱码 `å¨é¾å·å`：启动页/标题栏/关于页/系统权限弹窗/APK label | `gradle.properties` 的 `APP_NAME=全链办公` 为 UTF-8，`java.util.Properties` 按 ISO-8859-1 读取，`resValue` 把乱码写入 `string/app_name` | `gradle.properties` 改用 Unicode 转义 `APP_NAME=\u5168\u94fe\u529e\u516c` | v0.1.2：`aapt2` label=全链办公；启动页/标题栏/关于页/权限弹窗均正常（`real-38/39/40/41`） |
| D-02 | 设置页提示显示字面量 `%1$s` | 布局直接 `@string/server_tip`，未做格式化 | 布局加 id `serverTip`，`SettingsActivity` 用 `getString(R.string.server_tip, AppPrefs.defaultServer())` | v0.1.2：显示「…可填写 https://zc.quanlianbao.cn」（`real-40-v012-settings.png`） |

修复后构建 v0.1.2（versionCode 3），SHA256 `5b7a546af7dfa5088994dea504cdad666a9ea0ac4cfb7c612f4e617ea511728a`，覆盖安装并回归通过。

### 11.5 Appium + UiAutomator2 自动化测试

- 环境：Appium 2.19.0 + UiAutomator2 3.0.2 + webdriverio 9；Appium Server 可启动。
- 探测脚本 `scripts/testing/appium-probe.mjs`：会话建立 OK；`getCurrentActivity=.MainActivity`；`getPageSource` 13499 chars 含登录页文本；截图 OK；按 `id=com.quanlian.office:id/action_refresh` 找到并点击刷新按钮 OK；`pressKey(4)` OK。
- 不稳定点：点击刷新触发 WebView reload 后，UiAutomator2 server 出现 `socket hang up`（约 70~110 秒后恢复）；期间 APP 无崩溃，adb input 正常。判断为自动化服务端在 HyperOS/Android 17 + WebView reload 场景下的短暂阻塞，非 APP 缺陷。
- Chromedriver（WebView 上下文自动化）未安装（下载 403，已用 `APPIUM_SKIP_CHROMEDRIVER_INSTALL` 跳过）；Native 层自动化已完成。

### 11.6 登录与业务测试（任务四/五）

| 项 | 状态 | 说明 |
|---|---|---|
| 云枢登录测试 | **BLOCKED（凭据）** | 未提供测试账号凭据（`TEST_USER`/`TEST_PWD` 未设置、无 `local.env`）。按任务要求不猜测/不反复尝试错误密码、不修改账号。历史结论：此前测试账号返回 `errcode 1000 账号密码错误`，属服务端凭据问题，非 APP 缺陷 |
| 登录后业务测试（工作台/应用中心/待办/已办/流程发起审批/表单/关联/子表/附件/台账/报表/AI助理） | **BLOCKED（依赖登录）** | 需有效测试账号 + 授权实验应用 |
| 文件选择 / 登录失效处理 / H5 内返回键 | **BLOCKED（依赖登录）** | 需登录后进入 H5 业务页验证 |

### 11.7 截图与日志位置

- 截图：`evidence/screenshots/real-*.png`（13~41，v0.1.1 实测与 v0.1.2 回归）
- 日志：`evidence/logs/logcat-real-device.txt`
- 脚本：`scripts/testing/appium-probe.mjs`（能力探测）、`scripts/testing/appium-e2e.mjs`（端到端，已补 `ignoreHiddenApiPolicyError`）

## 12. v0.1.3 扫码专项真机测试（2026-12-19 13:00~14:15 GMT+8）

### 12.1 测试对象与范围

- 版本：v0.1.3（versionName 0.1.3 / versionCode 4），APK `release/cloudpivot-mobile-v0.1.3.apk`（4,989,605 bytes，SHA256 `8c1bba43411165e4b6185cd33277a014293cf64a2d203e925efca6f79e5f4b57`），同证书 v2 签名，覆盖安装。
- 设备：Xiaomi 15（Android 17 / API 37），1200×2670。
- 范围：扫码页竖屏/横屏布局与实时旋转、绿色光波动画、黄点隐藏、扫码框横屏适配、返回、权限拒绝与重授权、相机释放、扫码结果处理（普通文本 / 非可信域名 / 可信 HTTPS URL / 无效二维码 / 连续扫码）。

### 12.2 用例与结果

| 编号 | 用例 | 结果 | 证据 / 说明 |
|---|---|---|---|
| S-01 | 竖持打开扫一扫：页面为竖屏 | PASS | `real-62-v013-scan-portrait-final-a.png`、`real-63-…-b.png` |
| S-02 | 扫码界面：深色半透明遮罩、居中正方形扫码区、四角框、绿波、顶部「扫一扫」、左上角返回、提示文案 | PASS | `real-62/63` |
| S-03 | 绿色光波循环自上而下移动 | PASS | 两帧截图波峰 y=1276→932 |
| S-04 | 无黄色 Possible Result Points 小点 | PASS | `real-62/63`；`ScanViewfinderView.addPossibleResultPoint` 空实现 + 库颜色资源透明兜底 |
| S-05 | 横持手机：扫码页横屏且扫码框适配屏幕 | PASS | `real-55-v013-scan-landscape-fit-a.png`、`real-56-…-b.png`；横屏扫码区 `min(h*0.68, w*0.6)`，提示紧贴框下 |
| S-06 | 扫码页运行中横竖屏切换 | PASS | 系统旋转设置切换后 Activity 重建并恢复相机，`dumpsys media.camera` 客户端仍为 `com.quanlian.office`；主界面方向与状态栏不受影响 |
| S-07 | 左上角返回按钮与系统返回键 | PASS | 均返回主界面；`Device 0 is closed` |
| S-08 | 相机权限拒绝：系统弹窗 → 中文提示 → 确定回主界面 | PASS | `real-42-v013-scan-permission.png`、`real-43-v013-permission-denied-dialog.png`；标题与文案均为中文（已覆盖 ZXing 库 zh-rCN 文案） |
| S-09 | 重新授权后再次扫码可用，退出释放相机 | PASS | 授权后扫码页可打开并识别；退出后 `Device 0 is closed` |
| S-10 | 普通文本二维码 `HELLO-QUANLIAN-2026` | PASS（拦截） | 提示不可信、不跳转（`real-57-v013-scan-plaintext-untrusted.png`） |
| S-11 | 非可信 HTTPS 域名 `https://example.com/quanlian-scan-test` | PASS（拦截） | 页面保持主界面（`real-58-v013-scan-untrusted-https.png`），未自动跳转 |
| S-12 | 可信 HTTPS URL `https://zc.quanlianbao.cn/mobile/?from=scan-test` | PASS | 日志 `scan result accepted, loading trusted host=zc.quanlianbao.cn`，加载登录页（`real-59-v013-scan-trusted-https-loaded.png`） |
| S-13 | 无效二维码（噪点图） | PASS | 不误识别、不崩溃，扫码页保持（`real-60-v013-scan-invalid-qr-stays.png`） |
| S-14 | 无效码后连续扫码有效码 | PASS | 6 秒内切换为 `https://zc.quanlianbao.cn/mobile/`，识别并加载（`real-61-v013-scan-trusted-https-noquery.png`） |
| S-15 | 全程崩溃 / ANR | PASS（无） | 无 FATAL/ANR 记录 |

### 12.3 缺陷与修复（v0.1.3）

| 编号 | 缺陷 | 根因 | 修复 | 回归 |
|---|---|---|---|---|
| D-03 | 扫码页竖持为横屏 | `zxing-android-embedded` 的 `CaptureActivity` 清单声明 `sensorLandscape`，`ScanOptions` 默认锁定方向 | 自定义 `ScanActivity` 并覆盖库 `CaptureActivity` 为 `screenOrientation="user"`，`setOrientationLocked(false)`；仅扫码页跟随系统方向 | S-01/S-05/S-06 通过 |
| D-04 | 扫码界面黄色小点 | ZXing `ViewfinderView.onDraw` 绘制 Possible Result Points | 自定义 `ScanViewfinderView` 不绘制/不累积（`addPossibleResultPoint` 空实现），颜色资源 `zxing_possible_result_points` 兜底透明；解码逻辑未改 | S-04 通过 |
| D-05 | 权限提示标题显示「条码扫描器」 | 库自带 `values-zh-rCN` 文案优先 | app `values` 与 `values-zh-rCN` 覆盖 `zxing_app_name` 等文案，传入中文缺失权限提示 | S-08 通过 |
| D-06 | 横屏扫码框偏小/未适配屏幕 | 扫码区仅按宽度比例计算 | 横屏按 `min(屏幕高*0.68, 屏幕宽*0.6)`，竖屏按 `宽*0.78`；提示文案按扫码框底部动态定位 | S-05 通过 |
| D-07 | 扫描线静止 | 原实现为静态线 | `ValueAnimator` 驱动微信风格绿色渐变光波循环扫描，带宽随框尺寸自适应 | S-03 通过 |

### 12.4 证据位置

- 截图：`evidence/screenshots/real-42-v013-scan-permission.png`、`real-43-v013-permission-denied-dialog.png`、`real-55~56-v013-scan-landscape-fit-*.png`、`real-57~61-v013-scan-*.png`、`real-62~63-v013-scan-portrait-final-*.png`
- 日志：`evidence/logs/scan-v013-logcat.txt`（仅记录可信/拒绝分支与 host，不含二维码内容）
- 测试二维码与展示页：`evidence/qr-test/`（普通文本、非可信 HTTPS、可信 HTTPS、带参可信 HTTPS、无效噪点）
- 说明：测试时本地展示页由临时 HTTP 服务提供，测试结束已停止并恢复设备旋转设置（`accelerometer_rotation=1, user_rotation=0`）；`display.html`/`state.json` 保留作复现参考。

### 12.5 遗留

- 登录与业务流程测试仍 **BLOCKED（B-01：未提供有效测试账号凭据）**，与 v0.1.3 扫码改动无关。

---

## 13. v0.2.1 方向纠偏后的真机与接口验证（2026-12-19 17:00~23:00 GMT+8）

> 说明：本节省略取代第 7 节"B-01 阻塞"的旧结论（登录已由用户真机手动完成）。测试对象：`release/cloudpivot-mobile-v0.2.1.apk`（0.2.1/6，SHA256 `cdcf930d…013c71`）与 debug 验证包 `com.quanlian.office.debug`（不发布）。设备：Xiaomi 15（24129PN74C，Android 17 / API 37，1200×2670，USB `5ac0e127`）。证据：`evidence/device-v0.2.1/`、`evidence/api-validation/`。

### 13.1 登录与会话（页面级）

| 用例 | 结果 | 证据 |
|---|---|---|
| T-01 官方登录页渲染 | PASS | 启动后显示「欢迎使用奥哲·云枢」「当前组织 美霖创服｜切换组织」 |
| T-02 用户手动登录（正式版） | PASS（用户确认） | 登录后 `01-home.png` / `10-r2-home.png` 进入 H5 门户；凭据未经任何工具 |
| T-03 登录有效性判定（接口级） | PASS | `GET /api/organization/user/info_login` → HTTP 200、errcode 0、`admin:false` |
| T-04 未认证行为 | PASS | 无/无效 token 调 `/api/api/*` → HTTP 401、errcode 401 |
| T-05 退出/清除会话（debug 验证包） | PASS | `21-debug-settings.png` → `22-debug-confirm.png` → `23-debug-after-logout.png`（回官方登录页） |
| T-06 Token 过期/刷新/吊销 | NOT RUN | 未验证（避免主动制造失效） |

### 13.2 v0.2.1 UI 与导航（真机）

| 用例 | 结果 | 说明 |
|---|---|---|
| U-01 覆盖安装 v0.2.0 → v0.2.1 | PASS | 同证书 v2；`dumpsys package` → 0.2.1 / 6 |
| U-02 无原生底部导航（双导航消除） | PASS | `01-home.png`：仅 H5 底部 4 标签（首页/流程中心/应用列表/设置） |
| U-03 门户首页 | PASS | `10-r2-home.png` |
| U-04 应用列表 | PASS | `02-apps-tab.png`：默认/众创两分组，应用「机械租赁项目管理」 |
| U-05 工具栏菜单（扫一扫/刷新/设置/关于） | PASS | `11-r2-menu.png`、`ui-menu.xml` |
| U-06 设置页 | PASS | `12-r2-settings.png`：版本 0.2.1 |
| U-07 返回键 | PASS | `13-r2-back-home.png` |
| U-08 应用详情二级页无 H5 底栏 | PARTIAL | `14/15-r2-app-detail*.png`：无底栏，但内容区为空（原因未确认，TD-03；不视为通过） |
| U-09 崩溃/ANR | PASS（无） | `logcat -b crash -d` 无记录 |

### 13.3 接口只读验证（授权会话，经 debug 验证包 CDP）

| 项 | 结果 | 证据 |
|---|---|---|
| 方式 | CDP `Runtime.evaluate` 页面上下文 `fetch` 只读 GET；token 仅内存读取，不落盘原始响应 | `evidence/api-validation/live_validate.mjs` |
| 波次 | 4 波（wave1~4） | `live-session-wave1~4.json`、`wave1~4_input.json` |
| 档案 | 385 条（L1 274 / L2 79 / L3 5 / L4 27） | `docs/research/api-validation/api-validation-results.json` |
| L4 清单 | 27 个（当前用户、租户/组织、应用/分组/收藏/最近、待办计数/待办/已办/待阅/我发起、部门树/部门详情/成员/搜索/本人部门/概要） | `API-VALIDATION-REPORT.md` §4 |
| 异常/受限 | 404 1 条（`list_recently_used_app`）；40005 权限不足 1 条（`get_corp_root_dept_info`）；10005/10009/40007/50000 若干 | `API-VALIDATION-REPORT.md` §5 |
| 负向/权限验证 | 仅单账号（`admin=false`）普通员工只读；未越权、未批量抓取、未写操作 | — |
| 多账号/多组织隔离（L5） | NOT RUN（BLOCKED：需第二普通账号 + 第二组织授权） | `ORGANIZATION-ISOLATION-REPORT.md` |
| 写操作验证 | NOT RUN（BLOCKED：需授权隔离实验应用） | `DEVELOPMENT-ROADMAP.md` |

### 13.4 结论

- 通过：安装、单导航、登录（页面级）、门户、应用列表、工具栏、设置、返回键、清会话（debug 包）、27 个接口 L4、无崩溃。
- 部分通过：应用详情二级页（U-08，内容区为空原因未确认）。
- 未执行/阻塞：L5 多账号多组织、写操作、Token 过期/刷新/吊销、正式版清会话直接复测、断网/横竖屏/后台/进程重启复测。
- 任何"已验证"结论仅限单账号单组织只读范围；详见 `docs/research/api-validation/API-VALIDATION-REPORT.md`。

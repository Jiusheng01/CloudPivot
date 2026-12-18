# 开发日志

## 2026-12-19

### 阶段一：继承勘察成果
- 读取 `mobile-client-research/` 全部报告与解析产物（40 条移动端路由、370 个去重接口、认证/表单/流程机制、`form-mobile-*` 引擎、`/mobile` 入口）。
- 确认关键结论：官方移动端 H5 可独立运行于普通浏览器；表单/审批可复用；登录态在 WebView localStorage + Cookie；`config.js` 中 `apiHost=/api`、`oauthHost=/user`。

### 阶段二：开发与测试环境
- 检查本机：无 Java/Android SDK/ADB/Gradle；无 Android 真机。
- 安装到 `D:/android-dev`：JDK 17（Corretto 17.0.21.1）、Android cmdline-tools（11076708）、platform-tools、platforms;android-34、build-tools;34.0.0、Gradle 8.7。
- 发现 `maven.google.com` 不可直连，`maven.aliyun.com/repository/google` 与 `dl.google.com/dl/android/maven2` 可用 → Gradle 仓库使用阿里云镜像 + google() + mavenCentral()。
- 发现主机 CPU 虚拟化被禁用（`VirtualizationFirmwareEnabled=False`）。

### 阶段三：移动端自动化测试 Skill
- 检查 WorkBuddy 已有技能：未发现可直接用于 Android 设备自动化的现成技能（本地工具链中无 Appium/Maestro）。
- 自建 `skills/cloudpivot-mobile-testing/`：SKILL.md、README、api-smoke/h5-smoke/adb-device-test 脚本、选择器参考、业务用例。
- 未安装第三方 GitHub Skill（避免供应链风险；所需能力用官方工具 adb + playwright-core 实现）。

### 阶段四：验证现有移动端 H5
- 用 playwright-core + 系统 Edge（Android 13 Pixel 6 UA，390×844）打开 `https://zc.quanlianbao.cn/mobile/#/login`：
  - 首次加载约 8 秒（首屏 chunk 较大），页面正常渲染登录页（"欢迎使用奥哲·云枢"、账号/密码输入框、"登 录"按钮、当前组织「主组织」/切换组织）。
  - 控制台无致命错误。
  - 通过官方 H5 组件链路提交测试账号（账号名不在此记录）：`get_code` 返回 `errcode 1000 账号密码错误`（直连接口同样返回 1000）。
  - 组织列表共 4 个（主组织「主组织」+ 3 个关联组织）；主组织报 1000，其余报 10001，说明账号在主组织存在但密码不符。
- 结论：普通 WebView 可用，不强依赖钉钉/企微；业务测试因凭据被拒阻塞。

### 阶段五：技术选型
- 采用 **方案 A：Kotlin + Android WebView**（理由见 `docs/architecture.md`）。

### 阶段六~七：工程与基础框架
- 创建 `cloudpivot-mobile-app`，配置 `gradle.properties` 可配置品牌/包名/版本/服务器/入口。
- 实现：启动页、WebView 容器、加载态/进度条、错误页（断网/一般错误/SSL/HTTP 5xx/渲染进程崩溃）、返回键、网络监听自动重试、设置页（服务器地址/清缓存/退出登录）、关于页、自适应图标与旧版 PNG 图标。

### 阶段八~九：登录认证与 WebView/原生适配
- 登录完全复用官方 H5（不保存账号密码、不注入 Token、不调 `/api`）。
- 实现文件选择（相册/文件/多选 + 相机拍照 FileProvider）、DownloadListener、blob 下载注入脚本 + 受限桥接（可信域名 + 20MB 限制）、ZXing 扫码（仅可信域名链接可打开）、外链白名单与危险 scheme 拦截、禁止明文与证书 bypass。

### 阶段十二：APK 构建
- 修复非 ASCII 路径检查（`android.overridePathCheck=true`）与 `versionCode` 变量冲突后，`assembleRelease` 成功（首次 5m56s）。
- APK：4,983,329 bytes，`com.quanlian.office` v0.1.0（versionCode 1），v2 签名验证通过。
- 输出 `release/cloudpivot-mobile-v0.1.0.apk` 与 `SHA256SUMS.txt`。

### 阶段十三：Android 设备测试（阻塞）
- `adb devices` 无设备。
- 安装 emulator 37.3.10.0 + `system-images;android-30;google_apis;x86_64`，创建 AVD `test30`；修正 SDK 目录布局后启动仍失败：`x86_64 emulation currently requires hardware acceleration! ... Unable to open AEHD device: ERROR_ACCESS_DENIED`。日志存 `evidence/logs/emulator-attempt.log`。
- `adb-device-test.sh` 输出 `NO_DEVICE`，存 `evidence/test-results/device-test.txt`。

### 阶段十四~十七：自动化测试与交付
- `api-smoke.mjs`：6/7 通过（登录失败 1000）。
- `h5-smoke.mjs`：5/6 通过（登录失败 1000），截图存 `evidence/screenshots/`。
- 安全与发布检查：代码/资源无凭据、Release 关闭 WebView 调试、无明文流量、桥接最小化、权限最小化。
- 文档：README、AGENTS、docs/*、release/*、skill 文档。
- 已知阻塞：B-01 测试账号密码被拒；B-07 无 Android 设备。

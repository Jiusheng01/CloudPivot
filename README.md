# 全链办公（cloudpivot-mobile-app）

面向公司私有化部署的奥哲云枢 8.6.51 的 Android 移动客户端。首期采用 **Kotlin + Android WebView（方案 A）** 的混合模式：原生壳提供启动页、导航、网络异常处理、文件选择/拍照、下载、扫码、设置等能力，业务页面复用官方云枢移动端 H5（`/mobile/`），不重写表单引擎与流程引擎，不修改云枢任何服务端/前端文件。

> 独立客户端品牌「全链办公」，非奥哲官方 APP，不包含任何厂商专有源码或资源。

## 1. 当前状态（2026-12-19）

| 项 | 状态 |
|---|---|
| 工程与源码 | ✅ 完成（Git 管理，分阶段提交） |
| 环境与迁移 | ✅ 已迁至 `D:/AndroidProjects`，工具链在 `D:/android-dev` 重建，验证可复现构建 |
| Release APK | ✅ 当前版本 `release/cloudpivot-mobile-v0.1.3.apk`（约 4.76 MB）；历史 `v0.1.2.apk`、`v0.1.1.apk`、`v0.1.0.apk` 保留 |
| 接口连通性冒烟 | ✅ 6/7 通过（未认证 401、公钥、入口、配置均通过） |
| H5 冒烟（普通移动 Chrome UA） | ✅ 5/6 通过（登录页正常渲染；**登录失败：errcode 1000 账号密码错误**） |
| 测试账号登录 | ❌ **阻塞**：未提供有效测试账号凭据（历史：测试账号返回 `1000 账号密码错误`），需确认凭据 |
| Android 真机测试 | ✅ 已执行：Xiaomi 15（Android 17）USB 真机基础功能全量验证通过（v0.1.1 实测 + v0.1.2 回归 + v0.1.3 扫码专项与实扫），见 `docs/test-report.md` 第 11、12 节 |
| 依赖登录的业务流程测试 | ⏳ **BLOCKED**（无有效凭据） |

## 2. 功能清单（已实现）

**原生壳能力**
- 启动页（品牌蓝 + 链路标识 + 应用名，450ms 后进入主界面）
- WebView 容器：JavaScript、DOM Storage、Cookie、Database；禁止文件访问、禁止混合内容、禁止明文 HTTP；严格 SSL 证书校验（异常即终止，不做 bypass）
- 顶部工具栏：页面标题、返回箭头（可后退时显示）、菜单（扫一扫 / 刷新 / 设置 / 关于）
- 加载进度条 + 首屏加载态 + 网络异常/加载失败页（区分断网与一般错误，支持重试与网络恢复自动重试）
- Android 返回键：优先 WebView 后退，根页面双击退出
- 文件选择：`<input type=file>` 支持相册/文件选择与多选；支持调用相机拍照（FileProvider + 运行时权限）
- 附件下载：`DownloadListener` 走系统 DownloadManager（携带 Cookie/UA）；注入脚本拦截 `blob:` 链接下载并经受限 JS 桥接保存到「下载」目录（仅可信域名、单文件 ≤ 20MB）
- 扫码：ZXing 扫码页，仅允许打开受信任域名的链接，其他内容仅提示不加载
- 设置页：服务器地址（仅 https，可恢复默认）、清除缓存、退出登录并清除会话（Cookie + WebStorage）、关于
- 关于页：版本、服务器、免责声明与隐私说明
- 外链策略：可信域名内加载；其他 https 交系统浏览器；`tel/mailto/sms/geo` 交系统处理；`intent/file/content/javascript/data/blob` 一律拦截
- 生命周期：`onPause/onResume` 驱动 WebView、`onStop` 注销网络监听、`onDestroy` 清理 WebView 与 JS 接口；`configChanges` 避免旋转重建
- 安全：Release 关闭 WebView 调试；无硬编码账号/Token；日志不打印凭据；`allowBackup=false`；网络配置禁止明文
- v0.1.1 增强：WebView 顶部下拉刷新（仅页面顶部启用）、首屏 25 秒加载超时兜底提示、WebView 兼容脚本（viewport 修正 + 长按菜单拦截）
- v0.1.2 修复：应用名中文乱码（gradle.properties 转义）、设置页提示 %1$s 占位符（真机测试发现）
- v0.1.3 扫码优化：扫码页跟随系统/设备方向（竖持竖屏、横持横屏，横屏扫码框适配屏幕高度）；隐藏 ZXing Possible Result Points 黄色小点；深色半透明遮罩 + 正方形扫码区 + 四角扫描框 + 微信风格绿色光波扫描线；顶部「扫一扫」标题与左上角返回；提示「将二维码放入框内，即可自动识别」；中文权限提示；扫码结果仅记录可信/拒绝与 host 日志

**业务能力（通过官方 H5 自动获得，新表单零开发适配）**
- 登录/多组织切换、工作台/门户、应用中心、待办/已办/待阅/我发起的、发起流程、动态表单（50 控件）、流程审批（同意/不同意/驳回/转办/加签/撤回/传阅/作废）、流程跟踪、业务台账/查询、移动报表、附件上传下载预览、AI 助理（需服务端已授权启用）

## 3. 目录结构

```
cloudpivot-mobile-app/
├── README.md / AGENTS.md
├── app/                         # Android 应用模块（Kotlin）
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/quanlian/office/
│       │   ├── App.kt  SplashActivity.kt  MainActivity.kt
│       │   ├── SettingsActivity.kt  AboutActivity.kt
│       │   └── util/AppPrefs.kt  util/NetworkMonitor.kt
│       └── res/                 # 布局、主题、图标、网络安全配置
├── scripts/
│   ├── setup/                   # install-toolchain.sh / gen-keystore.sh
│   ├── build/build-apk.sh       # 一键构建并输出到 release/
│   └── testing/                 # api-smoke.mjs / h5-smoke.mjs / adb-device-test.sh
├── tests/                       # 测试目录（自动化脚本入口见 scripts/testing）
├── skills/cloudpivot-mobile-testing/   # 自建移动端测试技能
├── docs/                        # 架构、开发、安全、接口契约、兼容性、进度、测试报告
├── evidence/                    # 截图、日志、测试结果
├── release/                     # APK、SHA256SUMS、版本信息、安装/更新说明、已知问题
├── keystore/                    # 内部测试签名（gitignore，脚本可重建）
└── gradle.properties            # 品牌/版本/服务器地址等可配置项
```

## 4. 快速开始

### 4.1 安装 APK

1. 将 `release/cloudpivot-mobile-v0.1.3.apk` 传到 Android 手机（Android 7.0 / API 24 及以上）。
2. 允许「安装未知来源应用」后安装。
3. 打开「全链办公」，首次加载 H5 约需数秒（取决于网络），随后显示云枢登录页。
4. 登录后即可使用工作台、待办、审批、表单、台账、AI 助理等。

### 4.2 重新构建

```bash
# 1) 加载统一环境变量（JDK 17 / SDK 34 / Gradle 8.7 / ADB / Appium）
source D:/android-dev/env.sh
# 2) 配置 SDK 路径（local.properties，已 gitignore）
echo "sdk.dir=D:/android-dev/sdk" > local.properties
# 3) 构建（keystore/internal-test.jks 已保留，无需重建）
./scripts/build/build-apk.sh
# 或：gradle --no-daemon assembleRelease -x lint
```

Windows 下项目路径含中文时，`gradle.properties` 已设置 `android.overridePathCheck=true`（本项目实测可正常构建）。如遇工具链兼容问题，可将工程复制到纯英文路径再构建。

### 4.3 可配置项（`gradle.properties`，均可在构建时用 `-P` 覆盖）

| 属性 | 默认值 | 说明 |
|---|---|---|
| `APP_ID` | `com.quanlian.office` | 包名 |
| `APP_NAME` | `全链办公` | 应用名（资源 `app_name`） |
| `APP_VERSION_NAME` / `APP_VERSION_CODE` | `0.1.0` / `1` | 版本 |
| `DEFAULT_SERVER_URL` | `https://zc.quanlianbao.cn` | 默认服务器（设置页可改） |
| `DEFAULT_ENTRY_PATH` | `/mobile/` | 默认入口路径 |

主题色在 `app/src/main/res/values/colors.xml`（`brand_primary` 等）；图标在 `res/drawable/ic_launcher_foreground.xml` 与 `res/mipmap-*`。

## 5. 测试

```bash
npm install                                  # 安装 playwright-core（仅测试用）
node scripts/testing/api-smoke.mjs           # 接口连通性 + 未认证 401 + 可选登录（只读）
node scripts/testing/h5-smoke.mjs            # 普通移动 Chrome UA 下 H5 登录页渲染与登录行为
# 有测试账号时：通过环境变量传入，勿写入文件
TEST_USER=... TEST_PWD=... node scripts/testing/api-smoke.mjs
ADB=/d/android-dev/sdk/platform-tools/adb.exe bash scripts/testing/adb-device-test.sh   # 需连接设备/模拟器
# Appium 真机端到端（需先启动 appium server + 连接设备 + 有效凭据）
source D:/android-dev/env.sh
export APPIUM_HOME="$DEV_ROOT/npm-global/appium-home"
bash /d/android-dev/npm-global/appium server --port 4723 &
TEST_USER=... TEST_PWD=... APK=/d/AndroidProjects/cloudpivot-mobile-app/release/cloudpivot-mobile-v0.1.3.apk \
  node scripts/testing/appium-e2e.mjs
```

测试结果与截图输出到 `evidence/`；详细结论见 `docs/test-report.md`。

## 6. 安全与合规要点

- 不在代码、资源、日志、Git 中保存任何账号密码、Token、Cookie；测试凭据仅通过环境变量传入。
- 仅加载可信域名（设置页配置的服务器域名）的 HTTPS 页面；其他域名跳转系统浏览器；禁止 HTTP 明文与证书 bypass。
- JS 桥接仅暴露 `saveBase64`（保存用户主动触发的 blob 下载），校验来源域名与大小，不提供读取/认证/执行类能力。
- 不修改云枢生产环境（服务器、数据库、Nginx、Cloudflare、前端/后端文件）；业务写测试仅限授权实验应用。
- 完整说明见 `docs/security.md`。

## 7. 已知限制（详见 `release/已知问题.md`）

1. 测试账号（账号名不在此记录） 登录返回 `1000 账号密码错误`，业务全流程测试待有效凭据。
2. 本机无 Android 真机且 CPU 虚拟化被禁用，设备/模拟器测试结果见测试报告。
3. 依赖钉钉/企业微信容器 JSAPI 的能力（如钉钉免登、钉钉扫码）在普通 WebView 中不可用（不伪造 UA，属预期降级）。
4. 文档预览依赖云枢服务端「文件预览」插件是否启用。
5. 首次加载 H5 需 8~12 秒（官方前端 chunk 较大），已通过加载态与进度条缓解。

## 8. 后续扩展建议

- 以原生页面逐步替换高频页面（待办列表、通讯录、消息中心、AI 对话），保留 H5 承载表单/审批（见勘察报告 `09`、`10`）。
- 增加 BFF 适配层隔离 `/api/runtime/*` 的内部接口变化，并实现推送触发。
- 增加 iOS 工程（Capacitor）或保持 Android 优先。

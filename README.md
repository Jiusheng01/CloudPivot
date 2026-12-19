# 全链办公（cloudpivot-mobile-app）

面向公司私有化部署的奥哲云枢 8.6.51 的 Android 移动客户端。采用 **Kotlin + Android WebView（方案 A）** 的混合模式：原生壳提供启动页、工具栏、网络异常处理、文件选择/拍照、下载、扫码、设置、会话清理等能力，业务页面与一级导航全部复用官方云枢移动端 H5（`/mobile/`），不重写表单引擎与流程引擎，不修改云枢任何服务端/前端文件。

> 独立客户端品牌「全链办公」，非奥哲官方 APP，不包含任何厂商专有源码或资源。

> **方向声明（2026-12-19）**：项目已执行方向纠偏——**接口能力验证优先**。v0.2.0 的原生底部 5 标签与多标签 WebView 已回退（与 H5 导航重复、通讯录无能力支撑），现为 **v0.2.1 单 H5 容器**。任何新功能须先完成 `docs/research/api-validation/` 的接口验证（普通功能 L4，组织/敏感类 L5），再决定是否开发；不设占位页、不做假数据。

## 1. 当前状态（2026-12-19）

| 项 | 状态 |
|---|---|
| 当前版本 | **v0.2.1（versionCode 6）**，`release/cloudpivot-mobile-v0.2.1.apk`（4,990,105 B，SHA256 `cdcf930d…013c71`） |
| 历史版本 | v0.1.0~v0.1.3、v0.2.0（快照保留，APK 保留） |
| 架构 | 单 H5 容器；唯一一级导航为云枢 H5 底部 4 标签（首页/流程中心/应用列表/设置）；原生不设底部导航 |
| 登录 | 用户真机手动登录成功（页面级）；`info_login` 返回 `admin=false`（普通账号） |
| 接口验证 | 385 条档案（`docs/research/api-validation/api-validation-results.json`）；**27 个 L4**（单账号单组织只读）；L3 5；1 条 404 废弃 |
| 功能可行性 | `docs/research/FUNCTION-API-FEASIBILITY.md`（33 项：H5_READY 12 / NATIVE_READY 10 / BLOCKED 4 / UNVERIFIED 3 / UNSUPPORTED 4） |
| 通讯录 | **BLOCKED**（无 H5 页面；组织接口需 L5 + 字段裁剪），不纳入导航 |
| 真机测试 | 见 `docs/audit/DEVICE-TEST-REPORT.md`（v0.2.1 章节，Xiaomi 15 / Android 17） |
| 阻塞 | L5 多账号/多组织隔离（需第二普通账号 + 第二组织）；写操作验证（需授权隔离实验应用） |

## 2. 功能清单

**原生壳能力（v0.2.1）**
- 启动页（品牌蓝 + 链路标识 + 应用名，450ms 后进入主界面）
- 单 WebView 容器：JavaScript、DOM Storage、Cookie、Database；禁止文件访问、禁止混合内容、禁止明文 HTTP；严格 SSL 证书校验
- 顶部工具栏：标题（来自 H5）、返回箭头（可后退时显示）、更多菜单（扫一扫 / 刷新 / 设置 / 关于）
- 加载进度条 + 首屏加载态 + 网络异常/加载失败页（区分断网/SSL/5xx，支持重试与网络恢复自动重试）+ 25s 首屏超时兜底 + 下拉刷新
- 返回键：优先 WebView 后退，根页面双击退出
- 文件选择（相册/文件/多选）+ 拍照（FileProvider + 运行时权限）+ 下载（DownloadManager 带 Cookie/UA）+ Blob 保存（受限 JS 桥，可信域名，≤20MB）
- 扫码：ZXing 扫码页（竖/横屏跟随、自绘取景框与绿色光波、中文权限提示），仅可信 HTTPS 链接加载
- 设置页：服务器地址（仅 https）、清除缓存、退出登录并清除会话（Cookie + WebStorage → 通知主界面清历史/缓存并重载入口回登录页）、关于（版本/声明）
- 外链策略：可信域名内加载；其他 https 交系统浏览器；`tel/mailto/sms/geo` 交系统；`intent/file/content/javascript/data/blob` 拦截
- 安全：Release 关闭 WebView 调试（仅 debug 验证包开启）；无硬编码凭据；`allowBackup=false`；`usesCleartextTraffic=false`；最小权限 4 项

**业务能力（官方 H5 自动提供）**
- 登录/多组织切换、门户首页、流程中心（待办/已办/待阅/我发起）、应用列表与应用详情、发起流程、动态表单（50 控件）、流程审批、流程跟踪、台账/查询、移动报表、附件上传下载预览、AI 助理（若服务端启用）

**v0.2.1 明确不做**
- 原生底部导航/原生多标签（与 H5 重复）
- 原生通讯录（BLOCKED 待 L5；不设占位页）
- 消息中心/推送/IM（无接口依据，UNSUPPORTED）

## 3. 目录结构

```
cloudpivot-mobile-app/
├── README.md / AGENTS.md / CHANGELOG.md
├── app/                         # Android 应用模块（Kotlin）
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/quanlian/office/
│       │   ├── App.kt  SplashActivity.kt  MainActivity.kt
│       │   ├── SettingsActivity.kt  AboutActivity.kt
│       │   ├── scan/ScanActivity.kt  scan/ScanViewfinderView.kt
│       │   └── util/AppPrefs.kt  util/NetworkMonitor.kt
│       └── res/                 # 布局、主题、图标、网络安全配置
├── scripts/                     # setup / build / testing（api-smoke / h5-smoke / adb-device-test / appium-e2e）
├── tests/  skills/              # 测试目录与自建测试技能
├── docs/
│   ├── MOBILE-ARCHITECTURE-DESIGN.md  DEVELOPMENT-ROADMAP.md
│   ├── PRODUCT-REQUIREMENTS.md  ETEAMS-CLOUDPIVOT-COMPARISON.md  NAVIGATION-REDESIGN.md
│   ├── PROGRESS.md  development-log.md  test-report.md  api-contract.md  security.md ...
│   ├── audit/                   # 架构/功能矩阵/技术债/APK 静态/安全/版本差异/真机报告
│   └── research/
│       ├── api-validation/      # 接口验证档案 + 5 份报告（API-VALIDATION-REPORT 等）
│       ├── FUNCTION-API-FEASIBILITY.md + function-api-feasibility.json
│       ├── cloudpivot/          # 云枢移动端研究（40 路由/370 接口）
│       └── eteams/              # eTeams 研究
├── evidence/                    # 截图、日志、验证脚本与结果（device-v0.2.1、api-validation、audit）
├── release/                     # APK、SHA256SUMS、version-info、安装/更新说明、已知问题
├── keystore/                    # 内部测试签名（gitignore）
└── gradle.properties
```

## 4. 快速开始

1. 将 `release/cloudpivot-mobile-v0.2.1.apk` 传到 Android 7.0（API 24）及以上手机安装（允许「安装未知来源应用」）。
2. 打开「全链办公」，等待官方 H5 加载（约 8~12s，取决于网络），显示云枢登录页。
3. 使用云枢账号登录（登录由官方 H5 处理，APP 不接触密码/Token）。
4. 登录后即为云枢门户/流程中心/应用列表；工具栏「更多」可进入原生设置/关于。

重新构建：

```bash
source D:/android-dev/env.sh
cd /d/AndroidProjects/cloudpivot-mobile-app
/d/android-dev/gradle/gradle-8.7/bin/gradle --no-daemon assembleRelease -x lint
# 或 ./scripts/build/build-apk.sh
```

关键属性（`gradle.properties`）：`APP_ID=com.quanlian.office`、`APP_NAME`、`APP_VERSION_NAME=0.2.1`、`APP_VERSION_CODE=6`、`DEFAULT_SERVER_URL=https://zc.quanlianbao.cn`、`DEFAULT_ENTRY_PATH=/mobile/`。

## 5. 测试

```bash
npm install
node scripts/testing/api-smoke.mjs     # 无凭据也可跑（未认证 401、公钥、入口）
node scripts/testing/h5-smoke.mjs      # 移动 UA 下登录页渲染
# 真机 ADB 测试（需连接设备）
ADB=/d/android-dev/sdk/platform-tools/adb.exe bash scripts/testing/adb-device-test.sh
```

接口实时验证（授权会话只读）：`evidence/api-validation/live_validate.mjs` + `wave1~4_input.json`（经 debug 验证包 CDP，输出结构摘要，不落盘原始响应）；结果在 `evidence/api-validation/live-session-wave1~4.json`。

测试与验证结论见：`docs/test-report.md`、`docs/audit/DEVICE-TEST-REPORT.md`、`docs/research/api-validation/API-VALIDATION-REPORT.md`。

## 6. 安全与合规要点

- 不在代码、资源、日志、截图、Git 中保存账号密码、Token、Cookie；本轮登录由用户本人在真机完成，验证只保存结构摘要。
- 仅加载可信域名 HTTPS；禁止明文与证书 bypass；JS 桥仅 `saveBase64`（可信域名 + ≤20MB）。
- 不修改云枢生产环境（服务器/数据库/组织权限/前端文件）；不使用管理员接口做普通员工功能；业务写测试仅限已授权隔离实验应用。
- debug 验证包 `com.quanlian.office.debug` 开启 WebView 调试，仅内部验证用，不发布。
- 详见 `docs/security.md`、`docs/audit/APK-SECURITY-AUDIT.md`。

## 7. 已知限制

1. 应用详情二级页内容区为空（原因未确认，TD-03）。
2. L5 多账号/多组织隔离未验证；通讯录不开发。
3. 写操作、附件表单内上传未验证（需授权实验应用）。
4. 首次加载官方 H5 约 8~12s。
5. 依赖钉钉/企微容器的能力不可用（不伪造 UA，按官方 H5 降级）。
6. 文档预览依赖云枢服务端「文件预览」插件。
7. 内测签名，不可用于正式发布；正式发布需替换公司签名。
8. 详见 `release/已知问题.md`。

# 云枢 CloudPivot（cloudpivot-mobile-app）

面向公司私有化部署的奥哲云枢 8.6.51 的 Android 移动客户端。采用 **Kotlin + Android WebView（方案 A）** 的单 H5 容器架构：原生壳提供品牌启动页、工具栏、加载/错误态、文件选择/拍照、下载、扫一扫、设置、关于、会话清理与安全边界；业务页面与一级导航全部复用官方云枢移动端 H5（`/mobile/`），不重写表单引擎与流程引擎，不修改云枢任何服务端/前端文件。

> 独立客户端品牌 **「云枢 CloudPivot」**；非奥哲官方 APP，不包含任何厂商专有源码或资源。

> **方向声明**：项目坚持「接口能力验证优先」。v0.2.0 的原生底部 5 标签与多标签 WebView 已回退并保留在分支 `backup/v0.2.0-snapshot`。任何新功能须先完成 `docs/research/api-validation/` 的接口验证（普通功能 L4，组织/敏感类 L5），再决定是否开发；不设占位页、不做假数据、不引入与 H5 重复的导航。

## 1. 当前状态（2026-12-19）

| 项 | 状态 |
|---|---|
| 当前版本 | **v0.3.0（versionCode 7）**，`release/cloudpivot-mobile-v0.3.0.apk`（5,285,971 B，SHA256 `690a1b57…e07ec1`） |
| 品牌 | 云枢 / CloudPivot / 云枢 CloudPivot；「云核 Cloud Core」图标（用户确认定稿，母版 `docs/brand/cloudpivot-logo-master-1024.png`） |
| 历史版本 | v0.1.0~v0.1.3、v0.2.0（已回退快照）、v0.2.1（稳定基线）APK 全部保留 |
| 架构 | 单 H5 容器；唯一一级导航为云枢 H5 底部 4 标签（首页 / 流程中心 / 应用列表 / 设置）；原生不设底部导航 |
| 设计规范 | `docs/brand-design.md`（品牌与图标）、`docs/ui-design-system.md`（色彩/字体/组件/交互规范）、`docs/visual-review.md`（视觉走查记录） |
| 登录 | 官方 H5 登录页；v0.3.0 修复键盘导致组织栏上浮与登录按钮延迟点亮/需点击两次；正式版覆盖安装保留既有登录会话 |
| 真机测试 | Xiaomi 15（24129PN74C，Android 17），见 `docs/visual-review.md`、`docs/test-report.md` 第 14 节 |
| 接口验证 | 385 条档案（`docs/research/api-validation/`）；**27 个 L4**（单账号单组织只读）；功能可行性矩阵 33 项 |
| 阻塞 | TD-03 应用详情二级页内容为空（H5 侧，原因未确认）；L5 多账号/多组织隔离（需第二普通账号+第二组织）；写操作验证（需授权隔离实验应用） |
| 签名 | 内部测试签名（v2），证书 SHA256 `d0e0f3c3…775330`，与 v0.1.0~v0.2.1 相同，可直接覆盖安装 |

## 2. 功能清单（v0.3.0）

**品牌与视觉**
- 「云核 Cloud Core」Logo：云朵 + 45° 菱形枢纽 + 核心圆点；完整色彩、字体层级、16+ 自定义线性图标与组件规范。
- 启动页：浅色渐变背景、轨道环、Logo + 云枢 + CloudPivot + 「企业移动办公客户端」+ 「HTTPS 安全连接」；兼容 Android 12+ 系统启动页；固定浅色不随深色模式变黑。
- Android 图标：自适应图标（前景/背景）、圆形图标、Android 13+ 单色主题图标、深色模式背景图标、全密度 PNG；支持小米 HyperOS 等桌面裁切。
- 深色模式：原生页面完整适配（`values-night`），弹窗/菜单中性品牌表面；H5 页面外观由云枢 H5 自身决定。

**原生壳能力**
- 单 WebView 容器：JavaScript、DOM Storage、Cookie、Database；禁止文件访问、禁止混合内容、禁止明文 HTTP；严格 TLS 证书校验。
- 顶部工具栏（60dp 品牌渐变）：品牌图形标 / 返回箭头语义切换；标题与 H5 去重（首页显示「云枢 / CloudPivot」，业务页显示 H5 标题）；扫一扫仅业务页显示；溢出菜单「刷新页面 / 设置 / 关于云枢」。
- 加载态：品牌图标、进度条、加载文案、4.5 s 慢加载提示、25 s 超时兜底。
- 错误态：断网 / 服务器不可达 / 超时 / SSL / 5xx / 通用失败六类图标与文案；「重新加载」+ 错误详情；错误态隐藏 WebView 自带错误页；网络恢复自动重试；下拉刷新。
- 返回键：错误态/首页不返回过期历史；门户首页提示「再按一次退出云枢」；业务子页优先 WebView 后退。
- 文件选择（相册/文件/多选）+ 拍照（FileProvider + 运行时权限）+ 系统下载（带 Cookie/UA）+ Blob 保存（受限 JS 桥，可信域名，≤ 20 MB）。
- 扫一扫：ZXing，竖持竖屏/横持横屏自适应、四角取景框、绿色动态光波、无黄色定位点、品牌胶囊、中文权限提示、相机释放；仅可信 HTTPS 链接加载。
- 设置页：品牌 Hero 卡、服务器地址（仅 HTTPS）、清除缓存、退出登录并清除会话（二次确认）、关于云枢、版本信息。
- 关于页：版本（0.3.0 / Build 7）、产品介绍、隐私与数据、安全特性清单、服务地址、声明。
- 登录输入兼容：主窗口 `adjustPan` 防止键盘压缩 H5 视口；登录表单输入时补发原生 `change` 事件（复用官方校验，不修改 DOM/样式）；登录按钮即时点亮。
- 外链策略：可信域名内加载；其他 https 交系统浏览器；`tel/mailto/sms/geo` 交系统；`intent/file/content/javascript/data/blob` 拦截。
- 安全：Release 关闭 WebView 调试（仅 debug 验证包开启）；无硬编码凭据；`allowBackup=false`；`usesCleartextTraffic=false`；`importantForAutofill=noExcludeDescendants`；最小权限 4 项。

**业务能力（官方 H5 自动提供）**
- 登录/多组织切换、门户首页、流程中心（待办/已办/待阅/我发起）、应用列表、发起流程、动态表单、流程审批、流程跟踪、台账/查询、移动报表、附件上传下载预览、AI 助理（若服务端启用）。

**明确不做**
- 原生底部导航/原生多标签（与 H5 重复，v0.2.0 已回退）。
- 原生通讯录（BLOCKED 待 L5；不设占位页）。
- 消息中心/推送/IM（无接口依据，UNSUPPORTED）。
- 修改云枢服务器/数据库/组织权限/生产前端；不伪造钉钉/企微 UA，不打包厂商资源。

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
│       └── res/                 # 布局、主题（浅色/深色/v31）、图标、动画、安全配置
├── design/                      # 品牌资产生成脚本（Logo 探索、母版、图标导出）
├── scripts/                     # setup / build / testing（api-smoke / h5-smoke / adb-device-test / appium-e2e）
├── skills/                      # 自建测试技能
├── docs/
│   ├── brand-design.md          # 品牌定位、Logo 三方案比较、图标系统
│   ├── ui-design-system.md      # 设计 Token、字体、组件与交互规范
│   ├── visual-review.md         # v0.3.0 视觉走查与真机验证记录
│   ├── PROGRESS.md  development-log.md  test-report.md  api-contract.md  security.md ...
│   ├── audit/                   # 架构/功能矩阵/技术债/APK 审计/真机报告
│   ├── brand/                   # Logo 母版、SVG、导出、比较板、预览
│   └── research/                # 云枢移动端研究、接口验证档案、eTeams 体验参考
├── evidence/                    # 截图、日志、验证脚本与结果（device-v0.3.0、device-v0.2.1…）
├── release/                     # APK、SHA256SUMS、version-info、安装/更新说明、已知问题
├── keystore/                    # 内部测试签名（gitignore）
└── gradle.properties
```

## 4. 快速开始

1. 将 `release/cloudpivot-mobile-v0.3.0.apk` 传到 Android 7.0（API 24）及以上手机安装（允许「安装未知来源应用」）。
2. 桌面出现「云枢」图标，打开后显示浅色品牌启动页 → 加载态 → 官方云枢登录页（首次约 8~15 秒，取决于网络）。
3. 使用云枢账号登录（登录由官方 H5 处理，APP 不接触密码/Token）；输入密码时登录按钮即点亮，收起键盘后单击登录。
4. 登录后即为云枢门户；底部为 H5 原生 4 标签；右上「扫一扫」与溢出菜单可打开扫码、刷新、原生设置与关于云枢。

重新构建：

```bash
source D:/android-dev/env.sh
cd /d/AndroidProjects/cloudpivot-mobile-app
/d/android-dev/gradle/gradle-8.7/bin/gradle --offline assembleRelease -x lint
# 或 ./scripts/build/build-apk.sh
```

关键属性（`gradle.properties`）：`APP_ID=com.quanlian.office`、`APP_NAME=\u4e91\u67a2`（云枢）、`APP_VERSION_NAME=0.3.0`、`APP_VERSION_CODE=7`、`DEFAULT_SERVER_URL=https://zc.quanlianbao.cn`、`DEFAULT_ENTRY_PATH=/mobile/`。

## 5. 测试

```bash
npm install
node scripts/testing/api-smoke.mjs     # 无凭据也可跑（未认证 401、公钥、入口）
node scripts/testing/h5-smoke.mjs      # 移动 UA 下登录页渲染
# 真机 ADB 测试（需连接设备）
ADB=/d/android-dev/sdk/platform-tools/adb.exe bash scripts/testing/adb-device-test.sh
```

v0.3.0 真机证据：`evidence/device-v0.3.0/`（正式版与 debug 验证包截图）、`evidence/logs/build-v0.3.0-*.log`、`evidence/logs/release-coldstart.txt`、`release-meminfo.txt`。

测试与验证结论见：`docs/visual-review.md`、`docs/test-report.md`、`docs/audit/DEVICE-TEST-REPORT.md`、`docs/research/api-validation/API-VALIDATION-REPORT.md`。

## 6. 安全与合规要点

- 不在代码、资源、日志、截图、Git 中保存账号密码、Token、Cookie；本轮登录流程使用用户授权的测试账号，凭据不落盘；验证只保存结构摘要与脱敏截图。
- 仅加载可信域名 HTTPS；禁止明文与证书绕过；JS 桥仅 `saveBase64`（可信域名 + ≤ 20 MB）。
- 不修改云枢生产环境（服务器/数据库/组织权限/前端文件）；不使用管理员接口做普通员工功能；业务写测试仅限已授权隔离实验应用。
- debug 验证包 `com.quanlian.office.debug`（「云枢·验证」）开启 WebView 调试，仅内部验证用，不发布；正式版 Release 关闭 WebView 调试。
- 详见 `docs/security.md`、`docs/audit/APK-SECURITY-AUDIT.md`。

## 7. 已知限制

1. 应用详情二级页内容区为空（TD-03，H5 侧，原因未确认）。
2. L5 多账号/多组织隔离未验证；通讯录不开发。
3. 写操作、附件表单内上传未验证（需授权实验应用）。
4. 首次加载官方 H5 约 8~15 秒（网络相关）。
5. 依赖钉钉/企微容器的能力不可用（不伪造 UA，按官方 H5 降级）。
6. 文档预览依赖云枢服务端「文件预览」插件。
7. 登录后系统可能弹出「保存账号密码」提示，属系统行为，应用不保存。
8. 内测签名，不可用于正式发布；正式发布需替换公司签名。
9. 详见 `release/已知问题.md`。

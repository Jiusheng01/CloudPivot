# 开发进度（PROGRESS）

> 最后更新：2026-12-20（阶段二十七：自主执行——P2 网络基础架构 + P3 原生工作台/应用中心 + R8 体积优化 + 模拟器环境澄清 + P1/TD-03 补充验证）
> 续跑顺序：`AGENTS.md` → `README.md` → 本文件 → `docs/development-log.md` → `docs/test-report.md` → `docs/ENVIRONMENT-READINESS.md` → `docs/audit/MAINACTIVITY_DEEP_AUDIT.md` → `docs/testing/PERFORMANCE-BASELINE.md` → `docs/research/api-validation/API-VALIDATION-REPORT.md` → `docs/audit/GITHUB-PREPUBLISH-AUDIT.md`

## 当前阶段

**阶段二十七：自主测试、原生数据层与正式业务接入（2026-12-20，主体完成；在线登录态用例 BLOCKED）**

- **执行模式**：自主执行（模拟器启动/安装/UI 自动化/CDP 探测/构建/测试/提交全部自主完成）；红线全部遵守（未改生产、未绕过认证、无凭据落盘、无伪造会话）。
- **会话状态（关键约束）**：模拟器 `localStorage.token` 不存在（只读 CDP 探测）；项目内无本地凭据安全配置；系统注入的凭据占位符在执行环境未填充实际值（一次无效表单提交后即停止，未暴力尝试）。**所有需登录态的在线用例如实标 BLOCKED**；未为复测清除任何环境。
- **P2 网络基础架构（PASS，commit `3ceefc2`）**：`core/network`（ApiClient[OkHttp] + ApiResult 九态映射[成功/空/401/403/5xx/errcode/超时/断网/序列化] + NetworkConfig[`/api/api` 口径] + 日志拦截器[仅 DEBUG，不输出头/体]）；`core/model`（仅已验证字段建模，appKey/appSecret 不建模）；`core/session`（SessionManager 状态聚合+clearSession）；`core/navigation`（RouteDispatcher/TrustedOriginPolicy 纯函数）。11 个 MockWebServer 单测全 PASS。
- **P3 原生工作台（PASS，commit `5a3599a`）**：WorkspaceRepository（仅 info_login/list_apps/list_app_groups/get_work_count，isMobile=true 口径）+ ViewModel 六态 + Compose 状态面板 + Debug 数据探针。**端到端实测**：模拟器对生产服务器无凭据请求 → 401 → AuthExpired → Unauthorized 界面正确渲染（`artifacts/p27/data-probe-result2.png`）。修复 1 例真实崩溃（LazyColumn 嵌套 verticalScroll 测量崩溃，`debugFooter` 槽位方案）。
- **P3 原生应用中心（PASS，commit `82974fc`）**：AppsDataScreen 原生列表（已验证 list_apps）+ 详情跳 WebView（TD-03 未解决，不伪造功能列表）+ 六态 UI。实测 Loading/Offline/重试链路渲染正确。
- **APK 体积优化（PASS，commit `fef2207`）**：R8+资源收缩 10,302,161 B → **3,111,017 B（-69.8%）**，比 v0.3.0 基线（5.29MB）还小 2.17MB；保留规则覆盖 ZXing/kotlinx.serialization/**DownloadBridge @JavascriptInterface**；混淆版模拟器冒烟回归 PASS（H5 登录页/菜单/设置/关于全通过，0 FATAL）；**基线 APK 未替换**。文档 `docs/testing/APK-SIZE-OPTIMIZATION.md`。
- **模拟器环境澄清（文档 `docs/testing/EMULATOR-PERFORMANCE-OPTIMIZATION.md`）**：AEHD（CPU 虚拟化）正常；swiftshader_indirect 为**软件渲染**（F-03 合成测试 janky=100% 实证），帧率指标在本环境无区分度——**不得将环境瓶颈认定为 App 缺陷**。期间处理：SystemUI/Messages ANR 弹窗（宿主内存压力）、应用进程被系统回收 1 次（非崩溃）、模拟器网络半瘫 1 次（debug/release 同现、宿主正常，恢复后回归继续）。
- **F-03 合成滚动测试**：合成页（100/500/1000 行）三组各 60 次滚动无崩溃，PSS 平稳（111–114MB）；帧耗时 EMULATOR_LIMITATION。真实列表对比 BLOCKED（需登录态）。
- **性能对比报告（`docs/testing/NATIVE-VS-WEBVIEW-PERFORMANCE.md`）**：模拟器上无法严格回答「原生化是否更快」（软件渲染支配帧指标）；已确认事实：原生页首帧不等 H5 chunk、PSS 同量级、R8 后 APK 更小；**真机 A/B/C 对比列为下阶段任务**。
- **P1 补充验证（P1-VERIFICATION.md §9）**：F-01 WebMessageListener 调研 PASS（技术可行、未替换，列为后续独立任务）；F-05 静态审查补充（重定向/头缺失/blob 边界）；F-03/F-08/F-01 登录后用例 BLOCKED。TD-03：§3.1 记录本轮在线尝试（无会话即停），结论维持「静态高概率根因+在线 BLOCKED」。
- **版本递增**：`0.4.0-dev / versionCode 8`（gradle.properties）；未发布，无正式 Release。
- **GitHub**：`3ceefc2` → `5a3599a` → `fef2207` → `82974fc` 已推送 `feature/cloudpivot-native-evolution`；master 未动；无 force push；凭据/会话数据未入库。
- **下一步**：①用户登录/提供授权凭据配置后补测 BLOCKED 用例（P1 登录后、TD-03 接口实测、工作台/应用中心 Success 态真实数据、WebMessageListener 切换评估）；②真机 A/B/C 性能对比；③v0.4.0 候选版完整验收（含真机下载桥/扫码回归）。

**阶段二十六：GitHub 规范化核实 + P1 专项验证（F-01/02/03/04/05/08）+ TD-03 调查 + P2 原生架构首批 Demo（2026-12-20，历史记录）**

- **GitHub 规范化（PASS）**：`origin` = `https://github.com/Jiusheng01/CloudPivot.git`（Private）；GitHub 仓库默认分支已是 `master`（无 `main` 分支，无需调整/删除）；远端 `master=b1837d4`、`feature/cloudpivot-native-evolution=50b7296`、Tag `cloudpivot-v0.3.0-baseline→b1837d4` 均与本地一致；未 force push、未动 master、`backup/v0.2.0-snapshot` 仅本地。
- **P1 专项验证（详见 `docs/testing/P1-VERIFICATION.md`）**：F-01 PASS（11 项：令牌/错误令牌/跨域沙箱 iframe 拒绝/刷新轮换/重启轮换/桥暴露仅 `saveBase64`；登录后调用与同源边界记录未测/评估）；F-02 PASS（16B/1MB/12MB SHA 一致、22MB 与 29M 字符拒绝、非法 Base64 捕获、重名/长名/退出中断文件完整；非法 MIME 为观察项，写入失败注入 NOT_RUN）；F-03 **BLOCKED（收益未量化）**，此前“PASS（构建+冒烟）”按严格口径调整，需登录后补 gfxinfo/Perfetto；F-04 PASS（前后台/chooser/相机/加载中退出/renderer 被杀 recreate/后台销毁重建；配置变更重建 NOT_RUN）；**F-05 修复并回归 PASS**：给 `WebViewClient.shouldInterceptRequest` 增加子框架文档拦截（首轮证据表明 `shouldOverrideUrlLoading` 不回调 iframe；修复后不可信 https iframe 返回 403 空文档、可信 https 正常、http/tel/mailto/geo/intent/file/content/blob 均空文档且无外跳）；F-08 PASS（Cookie 持久化）/下载与退出清理 NOT_RUN。证据 `artifacts/testing/p1/`。
- **TD-03 调查（BLOCKED：待用户登录实测）**：`docs/bugs/TD-03-APPLICATION-DETAIL-BLANK.md`。静态定位 H5 `/app-item/:appCode` → `AppsItem.loadAppItem()` → `list_functions_by_appcode`，仅当 `Array.isArray(data)` 时结束 `loading`，异常/空值/非数组将永久空白且无空态；`list_apps` 结构中 `appFunctionList:null`。未改生产/未注入内容；已列只读 CDP 验证步骤与管理员修复建议。
- **P2 原生架构首批 Demo（PASS）**：`docs/architecture/P2-NATIVE-ARCHITECTURE.md`。引入 Compose BOM 2024.06.00 + Material3 + Navigation Compose（Kotlin 1.9.24 / compiler 1.5.14）；新增 `core/designsystem`（云核主题/组件）、`core/navigation`、五入口页面（工作台/消息/待办/应用/我的静态原型占位，不接虚构数据）、`NativeDemoActivity`（exported=false）+ 菜单「原生架构 Demo」；MainActivity 行为保持。实测：构建成功、五 Tab/深浅色/扫一扫/设置/关于/原生↔WebView 跳转与返回通过、无 FATAL/ANR；截图 `artifacts/p2/`，日志 `artifacts/p2/build-p2-debug.log`；Release 编译校验通过（`app-release.apk` 9,653,310 B，未替换 `release/` 基线 APK；日志 `artifacts/p2/build-release-check.log`）。
- **下一步**：用户手动登录模拟器后补测 P1 未完成项与 TD-03 接口；提交并 Push 本阶段成果到 `feature/cloudpivot-native-evolution`（不碰 master）。

**阶段二十五：P1 优化与 GitHub 同步（历史记录）**

- **后续同步约定**：独立任务完成并回归通过 → 更新本文件 → Commit → Push 当前分支；重大功能走 PR；正式 APK 走 GitHub Releases。
- **P1-F02（PASS，2026-12-20）**：`DownloadBridge.saveBase64` 移出主线程——Base64 字符数预检（28M，解码前）→ 主线程可信域名校验 → 单线程后台解码/写盘（MediaStore/公共 Downloads，失败清理 `IS_PENDING` 半成品）→ 主线程 Handler 提示；`onDestroy` 关闭执行器。验证：debug 构建成功；模拟器 CDP 实测小文件 16B、16M base64→12MB 文件 SHA256 一致、29M 字符超限拒绝且不落盘。残余：JNI 字符串跨桥拷贝仍随 payload 线性耗时（桥接线程，非主线程）。
- **P1-F05（PASS，2026-12-20）**：`handleUri(uri, isForMainFrame)` 区分主/子框架——子框架仅允许可信 https 框内加载，非可信域名/明文 http/`tel/mailto/geo/intent` 等外部 scheme 一律拦截，不触发顶层 `loadUrl` 也不启动外部应用。验证：debug 构建成功；CDP 在登录前页面注入 3 个 iframe（`https://example.com/`、`http://zc.quanlianbao.cn/mobile/`、`tel:10086`），主框架保持原 SPA 页面（仅 H5 正常路由到 `#/login`，桥令牌未刷新=未发生整页重载），顶部 Activity 仍为本应用、无外部浏览器/拨号、无崩溃。
- **P1-F08（PASS，构建+冒烟）**：新增 `cookieExecutor` 单线程后台执行 Cookie 同步调用——`onPause` 的 `CookieManager.flush()` 与下载路径的 `getCookie()`+`DownloadManager.enqueue` 均移出主线程（单例仍在主线程获取，Toast 统一回主线程并跳过已销毁 Activity）；`onDestroy` 优雅关闭。验证：debug 构建成功；模拟器安装启动后 HOME 切后台再回到前台，页面正常恢复、无崩溃/ANR/`cookie flush failed` 日志。未触发真实文件下载（登录页无下载入口、模拟器网络慢）。
- **P1-F03（PASS，构建+冒烟）**：滚动监听仅当 `scrollY <= 0` 结果变化时才更新 `swipeRefresh.isEnabled`，消除每个滚动帧的 `SwipeRefreshLayout` 状态写入与重绘。验证：debug 构建成功；模拟器安装启动并连续上下滑动 3 次无崩溃/无应用 ANR（模拟器网络慢，页面处于 H5 Loading，未能验证真实列表滚动帧率收益，仅静态+冒烟）。
- **P1-F04（PASS，2026-12-20）**：`onDestroy` 完整解绑——`mainHandler.removeCallbacksAndMessages(null)`；`filePathCallback` 回传 null 并清空 chooser/download/camera 等待处理字段；`networkMonitor.stop()`、清空 `bridgeToken`、关闭 `bridgeSaveExecutor`；移除 JS 桥、`webChromeClient=null`、替换空 `WebViewClient`、从父容器 `removeView`、`removeAllViews()`、`destroy()`。验证：debug 构建成功；模拟器清数据冷启动后安装运行，双击返回退出到桌面、无应用崩溃/ANR/`webview destroy failed` 日志。环境记录：宿主可用内存一度仅约 100MB 时 WebView 首次类初始化被拖慢触发过应用 ANR（非代码回归）；`adb reboot` 后模拟器 system_server 不稳定，最终 `-wipe-data` 冷启动恢复（225s），期间出现 1 次 SystemUI ANR（环境限制）。
- **P1 构建校验**：P1 全部改动（F-01/F-02/F-03/F-04/F-05/F-08）debug 构建通过；`gradle --offline assembleRelease -x lint` BUILD SUCCESSFUL（48 任务，产物 `app/build/outputs/apk/release/app-release.apk` 5,288,455 B，未替换 `release/` 基线 APK，版本仍 0.3.0/7）。
- **P1-F01（PASS，2026-12-20）**：下载桥来源隔离——主框架 `onPageFinished` 轮换 128-bit 随机令牌并注入 `window.__qlBridgeToken`（仅主框架），`onPageStarted` 吊销；`saveBase64(name,mime,base64,token)` 需常量时间令牌匹配 + 可信域名；blob shim 自动回传令牌。验证：debug 构建成功；CDP 实测无令牌（3 参）报 Method not found、错误令牌被静默拒绝（仅合法调用生成 9B 文件）；即使 WebView 停在错误页桥对象仍可见，证明令牌门禁必要。残余：未在真实登录页的跨域 iframe 场景复测（模拟器当前停在错误页，页面容器缺失无法注入 iframe）。

**阶段二十四完成：模拟器环境就绪 / 自动化脚本重写 / P0 审计 / 原始 v0.3.0 模拟器回归（18 项）+ 性能基线建立（2026-12-20）。**

- **基线核实**：v0.3.0 / versionCode 7 / commit `b1837d4`；`master` 原样；基线 Tag `cloudpivot-v0.3.0-baseline`；开发分支 `feature/cloudpivot-native-evolution`；debug applicationId `com.quanlian.office.debug`；主控文档 `D:/AndroidProjects/CLOUDPIVOT_MASTER_EXECUTION.md`。
- **环境（PASS）**：SDK `D:/android-dev/sdk`（platform 34、build-tools 34.0.0、platform-tools 37.0.3、cmdline-tools latest、emulator 37.3.10）、API 35 镜像 `google_apis/x86_64` rev 9（3.5GB）、JDK 17、Gradle 8.7；轻量 AVD `CloudPivot_Dev_API35` 已创建（2 vCPU / 2048M / 720×1600 / 320dpi / 8GB 数据分区 / GPU 启用 / Quick Boot / 虚拟摄像头）。
- **硬件加速（PASS，2026-12-20）**：用户已以管理员运行 AEHD v2.2 `silent_install.bat`；`emulator -accel-check` → accel 0（AEHD 2.2 installed and usable）。无窗口启动约 136s；窗口模式因宿主机可用内存约 0.2GB 启动约 16 分钟（分页交换）。
- **原始 v0.3.0 模拟器回归（已完成）**：用户手动登录后全部执行——01~08、10、11、12、15、16、17、18 PASS（含 H5 返回、扫码页、退出登录后无残留登录态）；09 应用详情内容为空 FAIL（TD-03 复现，Workflow Center 正常）；13/14 文件选择/下载 BLOCKED（无入口）；扫码 S-01 PASS（仅扫码页+虚拟预览）、S-02 NOT_RUN、S-03 EMULATOR_LIMITATION。详见 `docs/testing/EMULATOR-REGRESSION-CASES.md`。
- **性能基线（已建立，追加登录后数据）**：ADB 冷/热启动与内存/帧 ×10、登录页 CDP 热/冷缓存 ×10（§5）；登录后冷启动→Home 可交互（uiautomator 轮询：8/10 检出，中位 105s；am TotalTime 中位 4124ms）、标签切换/进入返回 ×10（Apps 6.8s、详情打开 4.4s、详情返回 8.3s、WF 5.3s、回 Home 4.0s）（§6）。登录后 CDP 指标 NOT_RUN（release 不可调试）。
- **（历史）原阻塞记录**：硬件加速不可用——`emulator -accel-check` 退出码 11（AEHD 驱动不存在、`HypervisorPlatform` 未启用、`HypervisorPresent=False`、当前非管理员）；TCG 软件模拟被官方拒绝（`x86_64 emulation currently requires hardware acceleration`）。已下载暂存官方 **AEHD v2.2** 至 `D:/android-dev/dl/aehd-v2.2`（zip SHA256 `d3468deb…d8a19`）：管理员运行 `silent_install.bat` 即可（通常无需重启）；或管理员启用 WHPX 并重启（二选一）。因此：模拟器启动验收、原始 v0.3.0 的 18 项功能回归、真实性能基线均 **BLOCKED/NOT_RUN**。
- **回归用例（就绪，BLOCKED）**：`docs/testing/EMULATOR-REGRESSION-CASES.md`（18 项 + 扫码专项 S-01~S-03，全部标 BLOCKED；真实摄像头能力预留 EMULATOR_LIMITATION 标注）。
- **脚本（PASS）**：新增 `scripts/android/lib/AndroidEnv.ps1`（统一 SDK/JDK/Gradle/AVD 解析、进程捕获、超时、serial 校验）；重写 11 个脚本 + 统一入口 `scripts/android/dev.ps1`（check/start/build/install/launch/screenshot/logs/test/regression/stop/validate）+ `validate-scripts.ps1`（AST + UTF-8 BOM + 严格 UTF-8）。15 个 ps1 全部 PASS；实测：`check` PASS(0)、`build -Flavor debug` BUILD SUCCESSFUL(0)、`start/install/launch/screenshot/logs/run-tests` 正确 BLOCKED(2)、`stop` WARN(0)。
- **审计（PASS，静态）**：`docs/audit/PROJECT_AUDIT.md`、`SECURITY_AUDIT.md`、`DEPENDENCY_INVENTORY.md`、`FEATURE_INVENTORY.md`、`AUTH_RESEARCH.md`、`MAINACTIVITY_DEEP_AUDIT.md`（18 项逐条结论 + F-01~F-14）。最高优先：F-01 JS 桥来源校验依赖主框架 URL（不可信 iframe 可调用）、F-02 `saveBase64` 主线程解码/写盘；其余见报告。
- **性能基线（准备完成，执行 BLOCKED）**：`scripts/testing/perf-baseline.ps1`（am start -W / meminfo / gfxinfo / cpuinfo ×10，min/median/P90/max）、`scripts/testing/perf-webview.mjs`（CDP + Web Performance API：DNS/TCP/TLS/TTFB/资源/长任务/重复请求）、方案 `docs/testing/PERFORMANCE-BASELINE.md`。
- **门禁**：性能基线建立前不修改 WebView 核心实现；不进入 Compose 大规模开发；静态审计不等于性能结论。

**阶段二十三完成：v0.3.0 品牌升级与 UI 全面重构（云枢 CloudPivot）。**

- **品牌**：应用名/桌面名/工具栏/启动页/设置/关于/错误/扫码/权限弹窗统一「云枢 / CloudPivot」；包名 `com.quanlian.office` 不变；debug 验证包 label「云枢·验证」。
- **图标**：定稿「云核 Cloud Core」（用户确认，母版 `docs/brand/cloudpivot-logo-master-1024.png`），自适应/圆形/单色/深色/多密度资源齐备。
- **设计系统**：`docs/brand-design.md`、`docs/ui-design-system.md`、`docs/visual-review.md`；浅色/深色语义 Token、字体层级、线性图标、卡片/输入/胶囊/遮罩组件。
- **期间完成的修复**：启动页与系统启动页对齐；错误态隐藏 WebView 错误页并修正工具栏/返回历史；登录页 `adjustPan` 解决组织栏上浮；登录表单输入补发 `change` 使登录按钮即时点亮、单击登录；弹窗/菜单中性表面；门户首页返回不再退回登录页；横屏扫码提示不重叠。
- **真机**（Xiaomi 15 / Android 17）：正式版覆盖安装 v0.2.1 保留登录会话；桌面图标/启动页/加载/首页/H5 标签/应用详情/返回/扫码/设置/关于/退出确认/断网错误页与恢复自动重试/深浅色通过；登录流程用授权测试账号在 debug 验证包通过（凭据不落盘）；冷启动 `TotalTime 145ms`，PSS ≈ 144 MB；无崩溃/ANR。
- **发布**：`release/cloudpivot-mobile-v0.3.0.apk` 5,285,971 B，SHA256 `690a1b57ffafd6b1dff0562402f70890a39a55928396f50073c5892d87e07ec1`，0.3.0/7，同证书 v2。
- **阻塞/遗留**：TD-03 应用详情二级页内容为空（H5 侧）；L5 多组织隔离；写操作验证。

## 已完成任务

- [x] 阶段二十四：基线同步（v0.3.0/7/b1837d4/debug 包名）；主控文档 `CLOUDPIVOT_MASTER_EXECUTION.md`、环境就绪报告 `docs/ENVIRONMENT-READINESS.md`
- [x] 阶段二十四：SDK/emulator 37.3.10/API 35 镜像安装核对 + 轻量 AVD `CloudPivot_Dev_API35` 创建
- [x] 阶段二十四：自动化脚本重写（共享 `lib/AndroidEnv.ps1`、统一入口 `dev.ps1`、AST/编码校验 `validate-scripts.ps1`）+ 实测
- [x] 阶段二十四：P0 审计（工程/安全/依赖/功能/认证/MainActivity 18 项深度审计）
- [x] 阶段二十四：性能基线脚本与方案（ADB + CDP，≥10 次，min/median/P90/max）
- [x] 阶段二十四：模拟器功能回归用例（`docs/testing/EMULATOR-REGRESSION-CASES.md`，18 项 + 扫码专项）+ 官方 AEHD v2.2 离线暂存（`D:/android-dev/dl/aehd-v2.2`）
- [x] 阶段二十四：硬件加速解除（AEHD 2.2，accel 0）+ 模拟器启动验收（PASS）+ 原始 v0.3.0 安装/启动/登录页/设置/关于/原生返回（PASS）
- [x] 阶段二十四：首批性能基线（冷/热启动 ×10、登录页 CDP 热/冷缓存 ×10）
- [x] 阶段二十四：用户手动登录后的 06~10、13~18 回归 + 扫码专项 + 登录后性能基线（§6）+ 18 退出登录（无残留登录态）
- [x] 阶段二十五（P1）：F-02 / F-01 / F-04 / F-03 / F-08 / F-05 实施与构建验证；GitHub 同步与上传前审计（GitHub 同步、P1-F02/F01/F04/F03/F08/F05 记录见阶段二十五）
- [x] 阶段二十六：GitHub 规范化核实（默认分支 master、远端 SHA 一致、无 main）
- [x] 阶段二十六：P1 专项验证报告 `docs/testing/P1-VERIFICATION.md`（F-01/02/04/05/08 PASS 口径，F-03 BLOCKED；F-05 `shouldInterceptRequest` 子框架文档拦截修复并回归）
- [x] 阶段二十六：TD-03 调查报告 `docs/bugs/TD-03-APPLICATION-DETAIL-BLANK.md`（静态定位 `list_functions_by_appcode` + 只读验证步骤；在线实测 BLOCKED 待用户登录）
- [x] 阶段二十六：P2 原生架构设计 `docs/architecture/P2-NATIVE-ARCHITECTURE.md` + Compose 首批 Demo（设计系统/五 Tab 静态原型/NativeDemoActivity/菜单入口）+ 模拟器测试与截图 `artifacts/p2/`
- [ ] 登录后补测：P1-F01 登录后调用、F-03 滚动帧率对比、F-08 下载链路、F-04 进程被杀恢复、TD-03 接口实测
- [x] 继承勘察成果（40 路由、370 接口、认证/表单/流程分析）
- [x] 工具链（JDK 17、SDK 34、build-tools 34.0.0、Gradle 8.7、ADB 37.0.3、Appium 2.19 + UiAutomator2）
- [x] v0.1.0~v0.1.3：原生壳、扫码专项、真机测试与发布
- [x] v0.2.0 原生 5 标签（已完成并测试，后判定方向偏差 → 已回退，快照保留）
- [x] eTeams 研究（11 dex、116 `.so`、RN 1,392 类）+ 云枢移动端研究（40 路由/370 接口）+ 对照矩阵
- [x] 方向纠偏：备份分支 `backup/v0.2.0-snapshot`；master 回退 v0.1.3 代码基线
- [x] v0.2.1 代码：`MainActivity` 单 WebView + `settingsLauncher`；`SettingsActivity` `RESULT_SESSION_CLEARED`；debug 构建独立 label
- [x] v0.2.1 构建：`release/cloudpivot-mobile-v0.2.1.apk`（r2，4,990,105 B，SHA256 `cdcf930daf92e264dd70907c415d2f526362872275ffa9c412000abd18013c71`，0.2.1/6，同证书 v2）
- [x] 无凭据探针（`evidence/api-validation/http-probes*.json`）；H5 chunk 扫描（`mobile_chunk_path_refs.json`、`mobile_call_name_scan.json`）
- [x] 真实会话 4 波只读验证（`live-session-wave1~4.json`）→ 路径口径纠正 `/api/api/...`、`isMobile=true`
- [x] 接口档案 385 条（L1 274 / L2 79 / L3 5 / L4 27）+ 功能可行性矩阵 33 项（H5_READY 12 / NATIVE_READY 10 / BLOCKED 4 / UNVERIFIED 3 / UNSUPPORTED 4）
- [x] 报告：`API-VALIDATION-REPORT.md`、`CONTACTS-FEASIBILITY.md`、`AUTH-SESSION-VALIDATION.md`、`ORGANIZATION-ISOLATION-REPORT.md`、`NAVIGATION-REDESIGN.md`
- [x] 产品文档更新：`MOBILE-ARCHITECTURE-DESIGN.md`、`DEVELOPMENT-ROADMAP.md`、`PRODUCT-REQUIREMENTS.md`、`ETEAMS-CLOUDPIVOT-COMPARISON.md`
- [x] 审计更新：`APK-STATIC-AUDIT.md`、`APK-SECURITY-AUDIT.md`、`APK-VERSION-DIFF.md`、`DEVICE-TEST-REPORT.md`、`CURRENT-ARCHITECTURE.md`、`CURRENT-FEATURE-MATRIX.md`、`TECHNICAL-DEBT.md`（v0.2.1 全量重审）
- [x] v0.3.0 品牌视觉与 Logo 三方案（「云核 Cloud Core」定稿）、图标全套（自适应/单色/深色/密度）、启动页重设计
- [x] v0.3.0 UI 重构：工具栏/加载/错误/设置/关于/扫码/弹窗/深色模式；`docs/brand-design.md`、`docs/ui-design-system.md`、`docs/visual-review.md`
- [x] v0.3.0 登录体验修复：`adjustPan` 防视口压缩；登录表单 `input` 补发 `change` 即时点亮；首页返回不退回登录页；弹窗中性表面
- [x] v0.3.0 正式版构建、签名校验、覆盖安装 v0.2.1 保留会话、真机全项回归、性能/内存测量
- [x] v0.3.0 文档/发布：README、AGENTS、CHANGELOG、PROGRESS、development-log、test-report（第 14 节）、release 安装/更新/已知问题/version-info/SHA256SUMS
- [x] 真机 v0.2.1：正式版 + debug 验证包；证据 `evidence/device-v0.2.1/`
- [x] 发布元数据：`release/SHA256SUMS.txt`、`release/version-info.json`、`CHANGELOG.md`、`release/更新说明.md`、`release/已知问题.md`

## 阻塞与待验证

| 编号 | 事项 | 状态 | 说明 |
|---|---|---|---|
| B-01 | 有效登录 | **已解除（单账号）** | 用户真机手动登录成功；`info_login` 返回 `admin=false` 普通账号；非专用测试账号 |
| B-02~B-06 | 登录后业务全链路 | 部分解除 | 只读接口 27 个 L4；H5 页面：门户/应用列表通过；应用详情内容空待查；审批/表单/附件/写操作未验证 |
| B-07 | Android 真机 | 已解除 | Xiaomi 15（Android 17） |
| B-09 | **L5 多账号/多组织隔离** | **BLOCKED** | 需第二普通账号 + 第二组织（或测试组织）授权范围 |
| B-10 | 写操作验证 | **BLOCKED** | 需已授权隔离实验应用 + 测试账号 |
| B-11 | 正式版清除会话联动复测 | debug 包已实测（v0.3.0） | 正式版复测会清掉用户当前登录会话，保留会话优先；同源代码在 debug 验证包通过 |
| B-12 | 应用详情二级页内容为空 | 待调查 | TD-03；v0.3.0 正式版/验证包仍复现；H5 侧，原生不注入占位 |

## 关键发现（v0.2.1）

1. 业务接口实际 URL = `{server}/api` + 模块路径（`/api/api/runtime/...`）；`/api/runtime/...` 直连 404。
2. `list_apps`、`list_app_groups`、`list_recent_bizModel`、`favorites/list_favorites_app` 必须 `isMobile=true`。
3. 错误码：`401` 未认证、`40005` 权限不足、`10005` 缺必传参数、`10009` 类型转换异常、`40007` 方法不正确、`50000` 服务异常。
4. `favorites/list_recently_used_app` 实测 404（不可用，以 `list_recent_bizModel` 替代）。
5. 响应敏感度：`list_apps` 含 `appKey/appSecret`；`list_user` 含 mobile/email/identityNo/birthday 等；`list_user` 的 `page/size` 未生效（size=1 返回 2 条）。
6. 云枢移动端无通讯录/消息中心路由；`get_corp_root_dept_info` 对普通账号 40005。
7. 会话：`localStorage.token`（753 字符）+ `refresh_token`；`get_code`/`get_token` 登录流程存在；`/user/logout` 接口用 `Authentication` 头。
8. `info_login.data.admin=false` 表明当前会话为普通员工账号（非管理员）。

## 构建结果（v0.3.0）

- 命令：`gradle --offline assembleRelease -x lint` → BUILD SUCCESSFUL（48 任务）
- 产物：`release/cloudpivot-mobile-v0.3.0.apk`（5,285,971 B），SHA256 `690a1b57ffafd6b1dff0562402f70890a39a55928396f50073c5892d87e07ec1`，versionCode 7，versionName 0.3.0
- 签名：v2 通过，证书 SHA256 `d0e0f3c3f8e2eac3005270e0f85ca05b946a0209b1e52bdcdba3f6b523775330`（与 v0.2.1 一致）
- debug 验证包：`app/build/outputs/apk/debug/app-debug.apk`（`com.quanlian.office.debug`，「云枢·验证」；**不发布**）
- v0.2.1 基线：`release/cloudpivot-mobile-v0.2.1.apk`（4,990,105 B，SHA256 `cdcf930d…013c71`，0.2.1/6）

## 下一步（按顺序）

1. **定位应用详情二级页空内容**（TD-03）→ 由云枢管理员确认应用移动端页面/权限配置；原生侧不做注入。
2. **L5 验收**：用户提供第二普通账号 + 第二组织 → 按 `ORGANIZATION-ISOLATION-REPORT.md` 执行 → 更新通讯录结论。
3. **写操作验证**：授权隔离实验应用 + 测试账号 → 单步写 → 清理。
4. **正式版清会话复测**（需用户同意后在非关键时段执行，会清除当前登录态）。
5. **导航/产品决策**：是否引入原生只读卡片（`info_login`/`get_work_count`/`list_apps` 等 L4）；默认保持单 H5 容器。
6. P1/P2 接口继续验证并回填档案；多机型/系统版本视觉回归。

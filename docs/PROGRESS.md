# 开发进度（PROGRESS）

> 最后更新：2026-12-19 16:40（GMT+8）
> 续跑顺序：`AGENTS.md` → `README.md` → 本文件 → `docs/development-log.md` → `docs/test-report.md` → `docs/audit/*`

## 当前阶段

**阶段二十一完成：v0.2.0 原生多标签框架。实现底部 5 标签导航（首页/工作台/待办/通讯录/我的）、多标签 WebView（各自加载/错误/超时/返回栈/惰性创建）、原生「我的」个人中心、通讯录未开放占位页、退出登录/设置清会话联动全标签重置、过期登录页自动重载规则。完成 apk-reverse 对现有 APK 与 eTeams APK 的静态审计，输出 eTeams/云枢研究文档、对照矩阵、架构设计、需求、路线图与审计报告。Xiaomi 15（Android 17）真机覆盖安装、启动、5 标签切换、设置、清缓存、退出登录→状态刷新→回登录页、返回键回首页验证通过，无崩溃；登录后业务流程仍因无有效测试账号阻塞（B-01）。**

## 已完成任务

- [x] 继承勘察成果（40 路由、370 接口、认证/表单/流程分析）
- [x] 工具链（JDK 17、SDK 34、build-tools 34.0.0、Gradle 8.7、ADB 37.0.3、Appium 2.19 + UiAutomator2）
- [x] v0.1.0~v0.1.3：原生壳、扫码专项（方向/取景框/光学扫描线/实扫）、真机测试与发布
- [x] apk-reverse Skill 读取与 doctor 能力核对（静态 dex 可用；jadx/apktool/zipalign 未在 PATH；frida 未装、不做 Root）
- [x] 现有 APK（v0.1.3）反向审计：包名/版本/权限/组件/导出面/DEX 类与字符串/签名/体积/差异
- [x] 真机已安装 eTeams（`com.weaver.teams` 4.0.245.20261030，217 MB）拉取与静态分析：Manifest 193 Activity/42 Service/10 Receiver/20 Provider、11 dex、116 `.so`、RN 1,392 类、自有类 13,300+、三方 SDK 清单
- [x] eTeams 真机产品体验采集：底部 5 标签（消息/应用/新建/通讯录/我）、首页任务聚合、应用列表、通讯录、我的、新建宫格；截图脱敏
- [x] 研究交付：
  - `docs/research/eteams/ETEAMS-PRODUCT-RESEARCH.md`、`ETEAMS-APK-ARCHITECTURE.md`、`ETEAMS-TECHNOLOGY-STACK.md`、`ETEAMS-FEATURE-MATRIX.md`、`ETEAMS-PAGE-INVENTORY.md`、`ETEAMS-INTERACTION-FLOWS.md`、`ETEAMS-COMPONENT-INVENTORY.json`、`screenshots/*.png`
  - `docs/research/cloudpivot/CLOUDPIVOT-MOBILE-RESEARCH.md`、`API-CATALOG.md`、`API-CATALOG.json`（370 路径）、`MOBILE-ROUTE-MAP.md`（40 路由）、`CLOUDPIVOT-CAPABILITY-MATRIX.md`
  - `docs/ETEAMS-CLOUDPIVOT-COMPARISON.md`、`docs/MOBILE-ARCHITECTURE-DESIGN.md`、`docs/PRODUCT-REQUIREMENTS.md`、`docs/DEVELOPMENT-ROADMAP.md`
- [x] 审计交付：`docs/audit/CURRENT-ARCHITECTURE.md`、`CURRENT-FEATURE-MATRIX.md`、`TECHNICAL-DEBT.md`、`APK-STATIC-AUDIT.md`、`APK-SECURITY-AUDIT.md`、`APK-VERSION-DIFF.md`、`DEVICE-TEST-REPORT.md`
- [x] v0.2.0 开发：`MainTab.kt`、`ui/WebTabPage.kt`、重写 `MainActivity.kt`（多标签壳）、`SettingsActivity` 返回清会话结果、`activity_main.xml` 重构 + `view_tab_web/profile/contacts.xml`、5 个导航矢量图标、`menu_bottom_nav.xml`、`color/nav_item.xml`、`bg_pill.xml`、中文字符串
- [x] v0.2.0 构建：`assembleRelease -x lint` BUILD SUCCESSFUL（52s~3m）；`release/cloudpivot-mobile-v0.2.0.apk` 5,010,765 bytes，SHA256 `10bf50c0d5541f34e91e3c40cc46aa853f8f407754543813172e160caf1fc9d7`
- [x] v0.2.0 签名：v2 通过，证书 SHA256 `d0e0f3c3...775330`（与 v0.1.0~v0.1.3 一致）
- [x] v0.2.0 真机测试（Xiaomi 15 / Android 17）：覆盖安装、启动登录页、5 标签、工作台/待办标签加载、通讯录占位、我的、设置、清缓存、退出登录确认→状态→回登录页、返回键回首页、无崩溃

## 正在执行 / 阻塞

| 编号 | 事项 | 状态 | 说明 |
|---|---|---|---|
| B-01 | 测试账号登录 | **BLOCKED** | 未提供有效凭据（`TEST_USER`/`TEST_PWD` 未设置）；历史测试账号返回 `1000 账号密码错误` |
| B-02~B-06 | 工作台应用列表/待办/审批/表单/台账/附件/AI 助理业务测试 | **BLOCKED** | 依赖 B-01 + 授权实验应用；工作台/待办标签已能加载 H5（未登录自动跳登录页） |
| B-07 | Android 真机 | 已解除 | Xiaomi 15（Android 17） |
| B-08 | 退出登录清除会话 | PASS（真机） | 退出确认→个人中心「未登录」→首页回登录页 |

## 已发现问题 / 待验证

1. B-01 凭据被拒（errcode 1000）——外部凭据问题（未变）。
2. 首次加载官方 H5 约 8~12s（网络与 chunk 体积），保留加载态与 25s 超时。
3. 未登录时工作台/待办标签由 H5 重定向到登录页（正常行为）；登录后跨标签同步需凭有效凭据复验（TD-02）。
4. 退出清 Cookie 为 WebView 异步操作；真机复测正常（个别机型 unverified）。
5. 断网/恢复、横竖屏、后台切换、进程重启本轮未复测（TD-09，列入 v0.3.0 回归）。

## v0.2.0 修复记录

- 过期登录页导致跨标签不同步：标签级 `isLoginPage` + 其他标签已登录规则，切回时重载目标路由。
- 退出后「我的」显示「检测中…」：`inferSessionState` 在无已加载页面时按重置标记返回未登录。
- `setupBackHandler` 误放入 `onStart` 导致重复回调 → 移回 `onCreate` 单次注册。
- 移除未使用参数（`handleDownload` 的 page）。

## 构建结果

- 命令：`gradle --no-daemon assembleRelease -x lint` → BUILD SUCCESSFUL
- v0.2.0 产物：`release/cloudpivot-mobile-v0.2.0.apk`（5,010,765 bytes），SHA256 `10bf50c0d5541f34e91e3c40cc46aa853f8f407754543813172e160caf1fc9d7`，versionCode 5
- 历史版本保留：v0.1.0（.apk/.apk.orig）、v0.1.1、v0.1.2、v0.1.3
- 签名：v2 通过，同证书 `d0e0f3c3f8e2eac3005270e0f85ca05b946a0209b1e52bdcdba3f6b523775330`
- 工具链：`D:/android-dev`（JDK 17.0.21.1 / SDK 34 / build-tools 34.0.0 / Gradle 8.7 / ADB 37.0.3）

## 下一步

1. **有效测试账号（B-01）**：提供 `TEST_USER`/`TEST_PWD` → 真机登录 → 工作台应用列表动态显示 → 待办 → 审批详情/流程轨迹 → 授权实验应用内表单/附件 → 跨标签登录态复验（TD-02）。
2. v0.3.0：原生首页数据卡片（已验证只读接口：待办数/常用应用/最近使用，失败回退 H5）；断网/横竖屏/后台/重启回归。
3. v0.4.0：附件预览/上传队列；v0.5.0：消息中心、原生通讯录、全局搜索、多组织入口。
4. 补自动化真机回归脚本与 lint 门禁（TD-06/TD-08）。

# 开发进度（PROGRESS）

> 最后更新：2026-12-19（v0.2.1 收尾）
> 续跑顺序：`AGENTS.md` → `README.md` → 本文件 → `docs/development-log.md` → `docs/test-report.md` → `docs/audit/*` → `docs/research/api-validation/API-VALIDATION-REPORT.md`

## 当前阶段

**阶段二十二完成：方向纠偏（接口能力验证优先）+ v0.2.1 单 H5 回退与交付。**

- **回退**：v0.2.0 原生底部 5 标签与多标签 WebView（与 H5 底部 4 标签双导航重复、通讯录无能力支撑仅为占位）已从 `master` 删除；实现保留在分支 `backup/v0.2.0-snapshot`（`598228e`），`release/cloudpivot-mobile-v0.2.0.apk` 保留作历史。
- **v0.2.1**：单 H5 容器（唯一一级导航 = H5 底部 4 标签）；设置页清除会话成功返回 `RESULT_SESSION_CLEARED` → 主界面 `clearHistory` + `clearCache(false)` + 重载入口回登录页（v0.2.1 r2 修复）。
- **接口验证**：用户本人在真机手动登录（未提供/未写入任何凭据）→ debug 验证包（`com.quanlian.office.debug`，「全链办公·验证」）经 CDP 只读验证 4 波 → 27 个接口达 L4（普通账号 `admin=false`，单账号单组织）；`api-validation-results.json` 385 条；L3 5 条；1 条 404 废弃路径。
- **交付文档**：`API-VALIDATION-REPORT.md`、`FUNCTION-API-FEASIBILITY.md` + JSON（33 项）、`CONTACTS-FEASIBILITY.md`（BLOCKED）、`AUTH-SESSION-VALIDATION.md`、`ORGANIZATION-ISOLATION-REPORT.md`、`NAVIGATION-REDESIGN.md`，并同步架构设计/路线图/需求/对照矩阵/审计/README/AGENTS/CHANGELOG/PROGRESS/日志/测试报告。
- **真机**（Xiaomi 15 / Android 17）：覆盖安装、单导航、用户手动登录、门户首页、应用列表（2 分组/1 应用）、工具栏菜单、设置页（0.2.1）、返回键、清除会话回登录页（debug 包，截图 23）通过；应用详情二级页无 H5 底栏但内容区为空（原因未确认，TD-03）；无崩溃。
- **阻塞**：L5 多账号/多组织隔离（需第二普通账号 + 第二组织授权）；写操作验证（需授权隔离实验应用）。

## 已完成任务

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
| B-11 | 正式版清除会话联动复测 | 待定 | 会清掉当前已登录会话；debug 包已实测同源代码 |
| B-12 | 应用详情二级页内容为空 | 待调查 | TD-03；用 CDP 查 DOM/网络 |

## 关键发现（v0.2.1）

1. 业务接口实际 URL = `{server}/api` + 模块路径（`/api/api/runtime/...`）；`/api/runtime/...` 直连 404。
2. `list_apps`、`list_app_groups`、`list_recent_bizModel`、`favorites/list_favorites_app` 必须 `isMobile=true`。
3. 错误码：`401` 未认证、`40005` 权限不足、`10005` 缺必传参数、`10009` 类型转换异常、`40007` 方法不正确、`50000` 服务异常。
4. `favorites/list_recently_used_app` 实测 404（不可用，以 `list_recent_bizModel` 替代）。
5. 响应敏感度：`list_apps` 含 `appKey/appSecret`；`list_user` 含 mobile/email/identityNo/birthday 等；`list_user` 的 `page/size` 未生效（size=1 返回 2 条）。
6. 云枢移动端无通讯录/消息中心路由；`get_corp_root_dept_info` 对普通账号 40005。
7. 会话：`localStorage.token`（753 字符）+ `refresh_token`；`get_code`/`get_token` 登录流程存在；`/user/logout` 接口用 `Authentication` 头。
8. `info_login.data.admin=false` 表明当前会话为普通员工账号（非管理员）。

## 构建结果

- 命令：`source D:/android-dev/env.sh && gradle --no-daemon assembleRelease -x lint` → BUILD SUCCESSFUL
- 产物：`release/cloudpivot-mobile-v0.2.1.apk`（4,990,105 B），SHA256 `cdcf930daf92e264dd70907c415d2f526362872275ffa9c412000abd18013c71`，versionCode 6，versionName 0.2.1
- 签名：v2 通过，证书 SHA256 `d0e0f3c3f8e2eac3005270e0f85ca05b946a0209b1e52bdcdba3f6b523775330`
- debug 验证包：`evidence/api-validation/cloudpivot-mobile-v0.2.1-debug-validation.apk`（`com.quanlian.office.debug`，「全链办公·验证」；**不发布**）

## 下一步（按顺序）

1. **定位应用详情二级页空内容**（TD-03）→ 用 debug 包 CDP 检查 DOM/网络/控制台，确认是否 H5 行为或壳问题。
2. **正式版清会话复测**（需用户同意后重新登录）。
3. **L5 验收**：用户提供第二普通账号 + 第二组织 → 按 `ORGANIZATION-ISOLATION-REPORT.md` 执行 → 更新通讯录结论。
4. **写操作验证**：授权隔离实验应用 + 测试账号 → 单步写 → 清理。
5. **导航/产品决策**：是否引入原生只读卡片（`info_login`/`get_work_count`/`list_apps` 等 L4）；默认保持单 H5 容器。
6. P1/P2 接口（`search_bizModels` 有参、`list_functions_by_appcode`、`form/load` 等）继续验证并回填档案。

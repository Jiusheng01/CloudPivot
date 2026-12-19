# 当前功能矩阵（CURRENT-FEATURE-MATRIX）

> 状态图例：`VERIFIED` 真机已验证｜`IMPLEMENTED` 已实现未完整验证｜`PARTIAL` 部分验证｜`MISSING` 未实现｜`BLOCKED` 外部阻塞/未达验证门槛｜`UNSUPPORTED` 无接口依据不支持。
> 基线：**v0.2.1**（2026-12-19，Xiaomi 15 / Android 17，`com.quanlian.office` 0.2.1(6)）。
> 验证证据分级：页面级（真机截图/UI dump）≠ 接口级（L4 单账号）。**所有接口验证均为单账号 `admin=false` 单组织，未达 L5。**

## 1. 原生壳与导航

| 功能 | 状态 | 证据/说明 |
|---|---|---|
| 启动页（450ms 跳转） | VERIFIED | 真机启动 |
| 单 H5 容器（无原生底部导航） | VERIFIED | `01-home.png`/`10-r2-home.png`；仅 H5 底部 4 标签，无双导航 |
| 顶部工具栏（标题/返回/扫一扫/刷新/更多） | VERIFIED | `11-r2-menu.png`/`ui-menu.xml` |
| 设置页（服务器/清缓存/退出并清会话/关于/版本） | VERIFIED | `12-r2-settings.png`/`ui-settings.xml`：版本 0.2.1 |
| 关于页 | VERIFIED | v0.1.x 真机通过；v0.2.1 入口保留 |
| 退出登录并清除会话 → 回登录页 | VERIFIED（debug 验证包） | `21~23-debug-*.png`：确认→清 Cookie/WebStorage→回官方登录页；正式版同源代码未直接复测（N-11） |
| 返回键（WebView 后退优先，根页面双击退出） | VERIFIED | `13-r2-back-home.png` |
| 服务器变更重载 | IMPLEMENTED | `onResume` 比较 `AppPrefs`；未改服务器（安全） |
| 网络异常页/重试/自动恢复/25s 超时 | IMPLEMENTED | v0.1.x 真机验证；v0.2.1 未复测 |
| 加载态/进度条/下拉刷新 | VERIFIED | 继承 v0.1.1 |
| 横竖屏/键盘适配 | PARTIAL | `configChanges` 不重建；v0.1.x 真机验证 |

## 2. 原生能力

| 功能 | 状态 | 说明 |
|---|---|---|
| 扫码（ZXing + 自绘取景框/绿色光波/方向跟随） | VERIFIED | v0.1.3 真机多场景（含实扫）；v0.2.1 代码未变 |
| 扫码结果白名单（仅可信 HTTPS） | VERIFIED | v0.1.3 真机 |
| 文件选择（相册/文件/多选） | IMPLEMENTED | 继承；登录后上传未验证（非登录受阻，未在实验应用内操作） |
| 拍照上传（FileProvider + 相机权限） | IMPLEMENTED | v0.1.x 权限流程通过；表单内上传未验证 |
| 附件下载（DownloadManager 带 Cookie/UA） | IMPLEMENTED | 继承；待验证 |
| Blob 下载桥（可信域名 + ≤20MB） | IMPLEMENTED | 继承；待验证 |
| 外链策略 / 危险 scheme 拦截 | VERIFIED | v0.1.x + 代码审阅 |
| 严格 TLS（不 bypass） | VERIFIED | `handler.cancel()`；`network_security_config` 禁明文 |

## 3. 业务能力（官方 H5 承载，v0.2.1 真机已登录观测）

| 业务 | 状态 | 说明 |
|---|---|---|
| 账号密码登录（官方 H5） | VERIFIED（页面级） | 用户手动登录成功进入门户；接口直调成功后端响应未独立记录（L2） |
| 门户首页 | VERIFIED（页面级） | `01-home.png`/`10-r2-home.png` |
| 应用列表 | VERIFIED（页面级） | `02-apps-tab.png`：2 分组 / 1 应用 |
| 应用详情二级页 | PARTIAL | `14/15-r2-app-detail*.png`：无 H5 底栏，但内容区观察为空，原因未确认 |
| 待办/已办/待阅/我发起 | VERIFIED（接口只读 L4，空列表） | 接口 200、分页结构确认；本账号列表为空，非空渲染未观测 |
| 待办计数 | VERIFIED（接口 L4） | `get_work_count` 6 个计数字段；本账号全 0 |
| 组织树/部门详情/成员/搜索 | VERIFIED（接口 L4，单账号） | 仅接口验证；**L5 未完成 → 通讯录功能 BLOCKED** |
| 审批详情/审批动作/流程轨迹/动态表单/台账/报表 | IMPLEMENTED（H5） | 未做接口级验证；由 H5 承载 |
| AI 助理/知识库 | UNVERIFIED | 部署是否启用未确认 |
| 消息中心/公告/推送/IM | UNSUPPORTED | 无 H5 页面也无接口依据（L0），不设入口 |
| 全局搜索 | UNVERIFIED | `search_bizModels` L3（缺 `searchKey` 10005）；H5 应用页搜索可用 |
| 多组织切换（原生） | MISSING | 由 H5 登录页/设置页提供；`all_corp_info` 公开接口返回 4 个组织（L4 页面无关） |

## 4. 质量与安全

| 项 | 状态 | 说明 |
|---|---|---|
| 签名 v2 / 证书一致 / 覆盖安装 | VERIFIED | `apksigner` + `adb install -r`（v0.2.0 → v0.2.1） |
| 最小权限（4 项 + 动态权限） | VERIFIED | aapt2 badging |
| 无硬编码凭据 | VERIFIED | `dex_strings.py` 扫描 |
| WebView 调试 Release 关闭 | VERIFIED | `BuildConfig.DEBUG`；debug 验证包独立包名 |
| JS 桥最小化 | VERIFIED | 仅 `saveBase64` |
| apk-reverse 审计（每版） | VERIFIED | `APK-STATIC-AUDIT.md` / `APK-SECURITY-AUDIT.md` / `APK-VERSION-DIFF.md` |
| 多账号/多组织隔离（L5） | NOT RUN | 需第二普通账号 + 第二组织授权 |
| 写操作验证（授权实验应用） | NOT RUN | 未执行 |

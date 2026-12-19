# 云枢移动端能力矩阵（CLOUDPIVOT-CAPABILITY-MATRIX）

> 状态：`VERIFIED`（真机/真接口已验证）｜`IMPLEMENTED`（代码已实现，未完整验证）｜`PARTIAL`｜`MISSING`｜`BLOCKED`（外部条件缺失）。
> 数据口径：H5 已内置能力为 `static_verified`（来自官方 JS 代码）或 `IMPLEMENTED`（由本 APP 承载）。认证后接口一律未验证（B-01）。

## 1. 平台能力（云枢 H5 提供）

| 能力 | H5 路由/接口证据 | 本 APP 状态 | 说明 |
|---|---|---|---|
| 账号密码登录（RSA） | `/login`、`getKey`、`get_code`、`get_token` | IMPLEMENTED（页面可达，登录未验证） | 真机已渲染登录页；凭据被拒（errcode 1000） |
| 验证码登录 | `get_verification_code` | IMPLEMENTED（页面） | 未验证发送/校验 |
| 多租户/组织选择 | `listtenant`、`all_corp_info` | IMPLEMENTED（页面显示当前组织+切换组织） | 真机登录页可见「当前组织 美霖创服｜切换组织」 |
| 会话保持 | `localStorage.token` + Bearer | IMPLEMENTED | 由 H5 管理；原生不清除（除显式退出） |
| 首页/门户 | `/`、`/portal-page` | IMPLEMENTED（首页标签） | 未登录时 H5 自动跳登录页 |
| 应用/工作台 | `/apps`（`#/apps`）、应用列表 API | IMPLEMENTED（工作台标签） | 未登录时展示登录页；登录后路由到应用列表（待验证） |
| 应用内功能/发起 | `/app-item/:appCode`、`/initial-item/:appCode` | IMPLEMENTED（H5 内） | 自动适配新表单/流程 |
| 待办 | `/my-instances/workitems`、`searchWorkitems` | IMPLEMENTED（待办标签） | 同上 |
| 待阅/传阅 | `/my-instances/circulates` | IMPLEMENTED（H5 内） | — |
| 我发起的 | `/my-instances/my-workflow` | IMPLEMENTED（H5 内） | — |
| 已办 | `/my-instances/finished-workitems` | IMPLEMENTED（H5 内） | — |
| 动态表单（50 控件/子表/关联） | `/form/detail`、`form-mobile-*` | IMPLEMENTED（H5 内） | — |
| 审批详情/动作 | `/form/approval/:id`、`form-mobile-approval-action` | IMPLEMENTED（H5 内） | — |
| 流程跟踪/轨迹 | `/form/workflow-track/...`、`form-mobile-workflow-track` | IMPLEMENTED（H5 内） | — |
| 业务台账/查询 | `/apps/apps-form-list/:schemaCode` | IMPLEMENTED（H5 内） | — |
| 移动报表 | `/apps/:appCode/report/:reportCode` | IMPLEMENTED（H5 内） | — |
| AI 助理 | `/agent-app/:agentCode` | IMPLEMENTED（H5 内，需服务端启用） | — |
| 附件上传（相册/文件/拍照） | `<input type=file>`、`onShowFileChooser` | IMPLEMENTED | 原生文件选择/拍照已实现 |
| 附件下载（普通/Blob） | `DownloadListener`、`DownloadBridge` | IMPLEMENTED | 仅可信域名、≤20MB |
| 文档预览 | `pluginApi.getDocumentProcess` | IMPLEMENTED（依赖服务端插件） | 未验证插件启用 |
| 手写签名 | `form-mobile-approval-action` | IMPLEMENTED（H5 内） | — |
| 扫码 | —（H5 无原生扫码） | IMPLEMENTED | ZXing 扫码页，仅可信 HTTPS URL 可打开 |
| 通讯录（组织架构/人员搜索） | H5 无独立路由；组织 API 齐全 | MISSING | 原生未开放占位（v0.5.0） |
| 消息中心 | H5 无独立路由 | MISSING | 规划 v0.5.0 |
| 系统通知/推送 | 无 | MISSING | 规划 v0.5.0+ |
| 多组织切换 UI | 登录页/设置页组织切换 + `X-LowCode-Corpid` 头 | IMPLEMENTED（H5 内） | 原生不重复实现 |

## 2. 接口验证状态汇总（详见 API-CATALOG.json）

| 状态 | 数量 | 说明 |
|---|---|---|
| 真机/真接口带认证验证通过 | 0 | 需有效凭据（B-01） |
| 未认证 401 行为已实测 | 3 | `workflow/get_work_count`、`organization/user/info_login`、`runtime/query/list` |
| 仅静态提取（未验证） | 370 | `/mobile` H5 打包代码提取 |

## 3. 阻塞与依赖

- **B-01**：测试账号密码被服务端拒绝（errcode 1000）→ 登录与全部业务验证阻塞。
- **B-02~B-06**：工作台/待办/审批/表单/台账/附件/AI 助理 → 依赖 B-01 + 授权实验应用。
- **B-07**：真机连接 → 已解除（Xiaomi 15 / Android 17）。

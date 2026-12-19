# 云枢移动端研究（CLOUDPIVOT-MOBILE-RESEARCH）

> 目标：奥哲云枢 8.6.51（`https://zc.quanlianbao.cn`，移动端入口 `/mobile/`）。
> 证据来源：既有勘察 `mobile-client-research/`（1111 个 JS 分块、40 条路由、370 个接口，`static_verified`）；本项目实测（未认证 401、登录页渲染、`errcode 1000` 凭据被拒）。
> 本文为项目内可续跑的汇总口径；详细原始分析见 `mobile-client-research/01~10`。

## 1. 移动端 H5 形态（static_verified）

| 项 | 结论 |
|---|---|
| 入口 | `https://<host>/mobile/`（`index.html` + `config.js` 声明 `isMobile=true`、`redirectHost`） |
| 技术栈 | 独立 SPA（Vue 技术栈 + webpack，`cloudpivot_mobile` 运行时），hash 路由 |
| 规模 | 11 个主资源 + 1111 个可下载 JS 分块（约 69 MB）；11 个 chunk 404（未发布懒加载块，不影响主体） |
| 路由 | 40 条（见 `MOBILE-ROUTE-MAP.md` / `mobile-client-research/evidence/raw/mobile_routes.json`） |
| 移动表单引擎 | `form-mobile-base` / `form-mobile-aacc2dbb` / `form-mobile-9bb16555` / `form-mobile-approval-action` / `form-mobile-relevance-selector` / `form-mobile-address` / `form-mobile-location` / `form-mobile-workflow-track` / `form-mobile-front-event-result` 等 |
| 登录态 | `localStorage.token`（Bearer）+ `corpId`/`tenantId` + `sessionStorage.user`；Cookie 同时存在；`oauthHost=/user`、`apiHost=/api` |
| 容器 | 优先适配钉钉/企微容器（检测 UA 加载对应 JSAPI），但**可在普通浏览器/WebView 独立运行**（已实测：Edge 移动 UA 与真机 WebView 均正常渲染登录页） |

## 2. 核心页面与路由（详见 MOBILE-ROUTE-MAP.md）

| 业务 | 路由 | 说明 |
|---|---|---|
| 登录 | `/login` | 账号密码（RSA 加密）、验证码、多租户、组织切换（`/user/public/relatedcorp/all_corp_info`） |
| 首页/门户 | `/`（重定向）、`/home`、`/portal-page`、`:portalCode/:pageCode` | 门户页 |
| 应用/工作台 | `/apps`、`/app-item/:appCode`、`/initial-item/:appCode`、`/singleApp` | 应用列表/应用内功能/发起入口 |
| 待办/已办/待阅/我发起 | `/my-instances`、`/my-instances/workitems`、`/circulates`、`/my-workflow`、`/finished-workitems`、`/initial-instance` | `my-instances` 容器含底部导航 |
| 表单/审批/流程跟踪 | `/form/detail`、`/form/approval/:workflowInstanceId`、`/form/workflow-track/:id/:itemId/`、`/form/approval-details`、`/form/read-details` | 动态表单、审批动作、流程轨迹 |
| 台账/查询 | `/apps/apps-form-list/:schemaCode` | 业务列表/台账 |
| 报表 | `/apps/:appCode/report/:reportCode`、`/report-share/...` | 移动报表（@h3/report-mobile） |
| AI 助理 | `/agent-app/:agentCode`、`/agent-app/:agentCode/:appCode` | AI 助理对话 |
| 设置 | `/setting` | 当前部门切换等 |
| 无权限/不可用 | `/permission`、`/no-portal-permission`、`/service-unavaliable`、`/form-unpublished` | 权限/购买/未发布提示 |

## 3. 认证与会话（详见 `mobile-client-research/04-登录认证机制.md`）

- 登录链路：`GET /user/public/getKey`（RSA 公钥）→ `POST /user/login/Authentication/get_code`（账号 + RSA 密码 + index）→ `GET /user/login/Authentication/get_token`（code 换 token）。
- 后续请求：`Authorization: Bearer <localStorage.token>`；组织头 `X-LowCode-Corpid`、`X-LowCode-Enginecode`。
- 未认证访问业务 API：HTTP 401 `{"errcode":401,...}`（已实测 3 个端点）。
- 无权限：`errcode 40005`（前端判断）。
- **历史阻塞**：测试账号在 `get_code` 返回 `errcode 1000 账号密码错误`（直连与 H5 均一致，主组织/关联组织遍历亦失败）→ 需有效测试账号（B-01）。
- 现状：登录完全复用官方 H5，APP 不接触账号密码、不调登录接口、不保存 Token。

## 4. 审批能力（H5 已内置，APP 复用即得）

| 能力 | 证据（static） |
|---|---|
| 待办列表/批量操作 | `searchWorkitems`、`batchOperate`、`batchForwardWorkItem` |
| 快捷审批 | `fastApproveSubmit`、`getReplayToken`、`getLatestHandSign`（复用上次手写签名） |
| 审批动作字典 | Submit/Agree/DisAgree/Reject/Forward/AdjustParticipant/Assist/Revoke/Cancel/Circulate/FinishInstance 等 20+ |
| 流程跟踪 | `/form/workflow-track/...`、`form-mobile-workflow-track` |
| 表单控件 | 50 种控件（子表、关联字段、地址、定位、附件、手写签名等） |
| 附件 | `/api/aliyun/download`、`download_multi`、`pluginApi.getDocumentProcess`（PREVIEW 文档预览） |

## 5. 云枢移动端的缺口（我们原生要补的）

| 缺口 | 证据 | 我们的策略 |
|---|---|---|
| 无独立通讯录路由 | 40 条路由无 contacts；组织接口齐全（`getOrgTree`/`getUsersTree`/`search` 等） | v0.5.0 原生通讯录（组织树/搜索/详情） |
| 无独立消息中心 | 移动端无消息路由；待阅在 `/my-instances/circulates` | v0.5.0 消息中心（基于通知/待阅 API） |
| 无原生导航壳 | H5 自有底部导航（`mobile-bottom-menu`） | v0.2.0 原生底部导航 + 多标签 WebView（已实现） |
| 无原生个人中心 | 仅 `/setting` | v0.2.0 原生「我的」（会话/服务器/设置/缓存/退出，已实现） |
| 无原生首页 | `/portal-page` 为 H5 门户 | v0.3.0 起逐步原生化首页（依赖有效凭据验证接口） |

## 6. 兼容性与已知限制

- 钉钉/企业微信容器 JSAPI（免登、扫码、分享）在普通 WebView 不可用 → 不伪造 UA，走账号密码/验证码登录。
- 首屏加载 8~12 秒（chunk 体积大，跨公网 Cloudflare 链路 RTT≈254ms）；已用加载态、进度条、25s 超时兜底。
- 文档预览依赖服务端 `DOCUMENT_PROCESS` 插件是否启用（unverified）。
- 所有权限判断以服务端为准；客户端只做路由/展示。

## 7. 多组织适配（CLOUDPIVOT-CAPABILITY-MATRIX 有详表）

- 登录页支持「当前组织 + 切换组织」（`all_corp_info` 返回主组织 + 关联组织；此前实测 4 个组织）。
- 请求头 `X-LowCode-Corpid`/`X-LowCode-Enginecode` 由 H5 从 `localStorage` 注入 → 原生层不得自行改写，避免与 H5 会话不一致。
- 兼职/多组织数据隔离、角色/数据权限均由服务端控制（`static` 证据）；客户端切换组织 = 复用 H5 的切换入口（登录页/设置页）。
- v0.2.0 原生「我的」展示服务器与版本；组织切换保留在 H5 内（不重复实现）。

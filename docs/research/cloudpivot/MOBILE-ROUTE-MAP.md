# 云枢移动端路由地图（MOBILE-ROUTE-MAP）

> 来源：`mobile-client-research/evidence/raw/mobile_routes.json`（从 `/mobile` 打包路由表解析）；入口 `https://zc.quanlianbao.cn/mobile/`，hash 路由模式。
> 证据等级：`static_verified`（路由路径与名称来自官方 H5 代码）；带认证的页面可达性 **未验证**（B-01 凭据阻塞）。

| # | 路由 path | name | 页面标题 | chunk | v0.2.0 标签映射 |
|---|---|---|---|---|---|
| 1 | `/` | portalPage | — | — | 首页（HOME 入口） |
| 2 | `/login` | login | — | 32257, 33423 | 登录页（会话失效时自动出现） |
| 3 | `/signature` | signature | — | 3399 | H5 内可达 |
| 4 | `/apps` | apps | 应用列表 | 18119 | 工作台（WORKBENCH → `#/apps`） |
| 5 | `/app-item/:appCode` | app-item | 应用详情 | 28519 | H5 内可达 |
| 6 | `/initial-item/:appCode` | initial-item | 应用详情 | 21103 | H5 内可达 |
| 7 | `/my-instances` | my-instances | — | 60989 | 待办容器 |
| 8 | `/my-instances/workitems` | workitems | 待办 | 6992 | 待办（TODO → `#/my-instances/workitems`） |
| 9 | `/my-instances/circulates` | circulates | 待阅 | 26043 | H5 内可达 |
| 10 | `/my-instances/my-workflow` | my-workflow | 我发起的 | 93258 | H5 内可达 |
| 11 | `/my-instances/finished-workitems` | finished-workitems | 已办 | 98534 | H5 内可达 |
| 12 | `/form/detail` | form-detail | — | 87354, 502, 20935, 26820 | H5 内可达 |
| 13 | `/form/empty` | form-empty | — | 5883 | H5 内可达 |
| 14 | `/custom-page` | custom-page | — | 91332 | H5 内可达 |
| 15 | `/form-unpublished` | formUnpublished | — | 35659 | H5 内可达 |
| 16 | `/permission` | permission | 无权限 | 43937 | H5 内可达 |
| 17 | `/form/workflow-track/:workflowInstanceId/:workItemId/` | flowTrack | 流程跟踪 | 1428 | H5 内可达 |
| 18 | `/form/approval/:workflowInstanceId` | FormApproval | 流程跟踪 | 1428 | H5 内可达 |
| 19 | `/form/workflowUpdateTenedor/:workflowInstanceId` | WorkflowUpdateTenedor | 修改拥有者 | 97323 | H5 内可达 |
| 20 | `/form/WorkflowAdjustment/:workflowInstanceId` | WorkflowAdjustment |   | 13737 | H5 内可达 |
| 21 | `/form/devOps/:workflowInstanceId` | devOps |   | 74146, 52105, 96916 | H5 内可达 |
| 22 | `/form/approval-details` | FormApprovalDetails | 流程跟踪 | 253 | H5 内可达 |
| 23 | `/form/read-details` | FormReadDetails | 流程跟踪 | 55212 | H5 内可达 |
| 24 | `/form/approval-info` | approvalInfo | 运维调整 | 52526 | H5 内可达 |
| 25 | `/my-instances/initial-instance` | initial-instance | 发起流程 | 78912 | H5 内可达 |
| 26 | `/apps/apps-form-list/:schemaCode` | apps-form-list | 应用列表 | 4162 | H5 内可达 |
| 27 | `/apps/:appCode/report/:reportCode` | apps-report | 应用报表 | 53465, 3461, 51195, 70618, 67015, 26387, 58442, 2746, 48797, 79618, 69860, 34628 | H5 内可达 |
| 28 | `/apps/custom` | custom | test | 77034 | H5 内可达 |
| 29 | `/apps/apps-page` | apps-page | 自定义页面 | 11329 | H5 内可达 |
| 30 | `:appCode/:pageCode` | apps-custom-page | 自定义页面 | 41100 | H5 内可达 |
| 31 | `/singleApp` | singleApp | 应用列表 | 83601 | H5 内可达 |
| 32 | `/home` | home | 首页 | — | 首页 |
| 33 | `/setting` | setting | 设置 | 1752 | H5 内可达 |
| 34 | `/report-share/:appCode/:reportCode` | report-share | 分享报表 | 53465, 3461, 51195, 70618, 67015, 26387, 58442, 2746, 48797, 79618, 69860, 9805 | H5 内可达 |
| 35 | `/portal-page` | portalPage | 首页 | 62145 | 门户首页 |
| 36 | `:portalCode/:pageCode` | portal-page | 首页 | 95719 | H5 内可达 |
| 37 | `/no-portal-permission` | no-portal-permission | 无权限 | 39319 | H5 内可达 |
| 38 | `/service-unavaliable` | service-unavaliable | 云枢-未购买功能 | 27103 | H5 内可达 |
| 39 | `/agent-app/:agentCode` | agentApp | 助理应用 | 6050 | H5 内可达 |
| 40 | `/agent-app/:agentCode/:appCode` | applicationAgentApp | 助理应用 | 6050 | H5 内可达 |

## 说明

- 云枢移动端未提供独立「通讯录」「消息中心」「个人中心」路由（另有 `/setting` 设置页与 `/my-instances/circulates` 待阅、`/my-instances/finished-workitems` 已办、`/my-instances/my-workflow` 我发起的）。
- 因此 v0.2.0 的「通讯录」为原生未开放占位页，「我的」为原生个人中心（设置/关于/缓存/退出登录），其余业务页面由 H5 承载。
- 40 条路由中 `:appCode/:pageCode`、`:portalCode/:pageCode` 为动态参数路由。
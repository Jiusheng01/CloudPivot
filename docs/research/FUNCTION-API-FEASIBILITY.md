# 功能-接口可行性矩阵（FUNCTION-API-FEASIBILITY）

> 生成时间：2026-12-19 ｜ 数据源：`docs/research/api-validation/api-validation-results.json`（385 条接口记录）、真实会话只读验证（4 波）、eTeams 研究与云枢移动端研究。
> 状态定义：NATIVE_READY 已具备原生开发条件（接口 ≥L4 且非敏感/多组织依赖）；H5_READY 可通过官方 H5 页面实现；HYBRID_READY 混合；SERVER_REQUIRED 需服务端支持；BLOCKED 存在外部阻塞；UNVERIFIED 尚未验证；UNSUPPORTED 当前不支持。
> 说明：所有"已验证"均为**单账号（admin=false）单组织**范围；L5（多账号/多组织隔离）尚未完成。

## 1. 状态统计

| 状态 | 数量 |
|---|---|
| H5_READY | 12 |
| NATIVE_READY | 10 |
| BLOCKED | 4 |
| UNVERIFIED | 3 |
| UNSUPPORTED | 4 |

## 2. 矩阵

| # | 功能 | eTeams | 云枢H5 | 数据接口 | 验证等级 | 普通员工可用 | 多组织隔离 | 原生可行 | H5复用 | 需服务端 | 当前阻塞 | 推荐方式 | 正式导航 | 目标版本 | 状态 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | 账号密码登录（官方 H5 登录页） | 是 | 是（/login） | /user/public/getKey<br>/user/login/Authentication/get_code<br>/user/login/Authentication/get_token | L2（H5 页面登录已在真机手动成功；接口成功响应未直调） | 是（登录页，登录前） | 否 | 不建议原生自建登录（RSA/验证码/SSO/多租户复杂且无必要） | 是 | 否 | — | H5 登录页（唯一入口） | 登录入口（非导航） | 已具备（v0.1.x~0.2.1） | **H5_READY** |
| 2 | 登录态保持（localStorage token + Cookie） | 是 | 是 | localStorage.token<br>localStorage.corpId<br>localStorage.refresh_token | L2（实测：会话存在时页面加载门户与业务数据） | 是 | 否 | 原生不读写 Token（当前架构） | 是 | 否 | — | 官方 H5 管理会话 | 否 | 已具备 | **H5_READY** |
| 3 | 退出登录/清除会话 | 是 | 是（顶栏退出） | POST /user/logout | L2（H5 退出流程静态+真机验证；接口直调未验证） | 是 | 否 | 壳设置页可清 Cookie/WebStorage 并回登录页（v0.2.1 已实现并复测） | 是 | 否 | — | H5 顶栏退出 + 壳设置页清会话（回登录页） | 否 | 已具备（v0.2.1） | **H5_READY** |
| 4 | 当前用户信息 | 是 | 是（登录后写入 sessionStorage.user） | /api/organization/user/info_login | L4（单账号；admin=false） | 是（已验证） | 否 | 可行（只读）；需设计从 WebView 会话读取 Token 的内存桥接（不落盘） | 是 | 否 | 原生读取需 Token 桥接方案与安全评审 | H5 展示为主；原生仅做“当前用户/组织”标题栏时再引入 | 否 | v0.3.0 评估 | **NATIVE_READY** |
| 5 | 当前组织/所属组织列表（只读） | 是 | 是（登录页/设置页/顶栏） | /user/public/relatedcorp/all_corp_info<br>/user/account/get_tenant_list<br>/api/organization/user/info_login | L4（all_corp_info 公开 200 返回 4 个组织；tenant 列表 1 租户 1 组织；info_login 含当前 corpId） | 是 | 否 | 可行（只读） | 是 | 否 | 仅单账号单组织；多组织归属/权限范围未验证（L5） | H5 承载；原生只做只读展示 | 否 | v0.3.0 评估 | **NATIVE_READY** |
| 6 | 组织/部门切换（写入当前部门） | 是 | 是（H5 顶栏/设置） | /api/organization/user/update_current_dept | L2（写操作，未验证） | 未验证 | 否 | 不必要（H5 已有） | 是 | 否 | 写操作需在授权测试账号上验证（不得用生产账号随意切换） | H5 承载（不重复实现） | 否 | 保持 H5 | **H5_READY** |
| 7 | 工作台-应用列表 | 是 | 是（/apps） | /api/runtime/app/list_apps?isMobile=true<br>/api/runtime/app/list_page_apps_group<br>/api/runtime/app/list_app_groups?isMobile=true<br>… | L4（普通账号返回 2 个应用/2 个分组；需 isMobile=true） | 是（已验证） | 否 | 可行（只读）；响应含 appKey/appSecret 等字段，原生不得持久化 | 是 | 否 | 多组织下应用可见范围未验证（L5）；原生 UI 需等待导航方案定稿 | H5 应用页为主；原生工作台卡片在 v0.3.0+ 仅做只读聚合 | 否 | v0.3.0 评估 | **NATIVE_READY** |
| 8 | 应用内功能/发起入口 | 是 | 是（/app-item/:appCode、/initial-item/:appCode） | /api/runtime/app/list_functions_by_appcode<br>/api/runtime/app/list_functions_by_appcode_find<br>/api/runtime/app/list_functions_by_id | L1 | 未验证 | 否 | 待验证 | 是 | 否 | — | H5 承载 | 否 | 保持 H5 | **H5_READY** |
| 9 | 常用应用/收藏应用 | 是 | 是（门户“我的常用”） | /api/runtime/favorites/list_favorites_app?isMobile=true<br>/api/runtime/favorites/create_favorites_app<br>/api/runtime/favorites/delete_favorites_app | L4（列表：isMobile=true 返回空数组；缺 isMobile 返回 50000）；写操作 L1 | 是（列表已验证） | 否 | 只读可行；写操作待验证（授权实验范围） | 是 | 否 | — | H5 承载 | 否 | v0.3.0 只读评估 | **H5_READY** |
| 10 | 最近使用应用 | 是 | 是（门户） | /api/runtime/app/list_recent_bizModel?isMobile=true<br>/api/runtime/favorites/list_recently_used_app | L4（list_recent_bizModel 返回空数组）；list_recently_used_app 实测 404 | 是（list_recent_bizModel） | 否 | 只读可行 | 是 | 否 | — | H5 承载；原生不使用 404 路径 | 否 | v0.3.0 只读评估 | **H5_READY** |
| 11 | 待办数量 | 是 | 是（门户/底部导航角标） | /api/runtime/workflow/get_work_count | L4（返回 workItemCount/finishWorkItemCount/circulateItemCount/finishCirculateItemCount/toAdminItemCount/workflowCount） | 是（已验证） | 否 | 可行（只读、无敏感字段；可作为首批原生只读数据卡片） | 是 | 否 | 本账号计数为 0，非零态仅结构验证；Token 桥接设计 | 首批原生只读试点候选（v0.3.0），但仅当新增原生首页入口方案成立时 | 否 | v0.3.0 | **NATIVE_READY** |
| 12 | 待办列表 | 是 | 是（/my-instances/workitems） | /api/runtime/workflow/search_workitems | L4（200，分页包 {totalElements,content[]}；本账号空） | 是（已验证） | 否 | 可行（只读）；非空数据渲染未实测 | 是 | 否 | 本账号无待办（非空列表未观察） | H5 承载；原生只读列表待导航方案 | 否 | v0.3.0 评估 | **NATIVE_READY** |
| 13 | 已办列表 | 是 | 是（/my-instances/finished-workitems） | /api/runtime/workflow/list_finished_workitems | L4（200，空） | 是（已验证） | 否 | 可行（只读） | 是 | 否 | — | H5 承载 | 否 | v0.3.0 评估 | **NATIVE_READY** |
| 14 | 待阅/传阅列表 | 是 | 是（/my-instances/circulates） | /api/runtime/workflow/search_circulates | L4（200，空） | 是（已验证） | 否 | 可行（只读） | 是 | 否 | — | H5 承载 | 否 | v0.3.0 评估 | **NATIVE_READY** |
| 15 | 我发起的/我的流程定义 | 是 | 是（/my-instances/my-workflow） | /api/runtime/workflow/list_my_workflow | L4（返回 3 组流程定义，含 dataList） | 是（已验证） | 否 | 可行（只读） | 是 | 否 | — | H5 承载 | 否 | v0.3.0 评估 | **NATIVE_READY** |
| 16 | 审批详情/流程轨迹/动态表单（50 控件、子表、关联） | 是 | 是（/form/detail、/form/approval/:id、/form/workflow-track/...） | /api/runtime/form/load<br>/api/runtime/form/load_child<br>/api/runtime/workflow/get_instance_baseinfo<br>… | L1（表单/流程接口未带会话验证；H5 页面已实机加载） | 未验证（接口） | 否 | 不建议原生重写表单引擎（50 控件、规则、权限） | 是 | 依赖服务端插件（文档预览） | — | H5 承载（在独立 WebView 打开业务详情） | 否 | 保持 H5 | **H5_READY** |
| 17 | 审批操作（同意/驳回/转办/加签/撤回/传阅） | 是 | 是 | POST /api/runtime/form/submit<br>/api/runtime/workflow/reject_workItem<br>/forward_workItem<br>… | L1（写操作；未验证） | 未验证 | 否 | 不在原生实现（写操作与规则由 H5/服务端执行） | 是 | 否 | 写操作仅可在授权隔离实验应用+测试账号验证 | H5 承载 | 否 | 保持 H5 | **H5_READY** |
| 18 | 通讯录-组织架构树 | 是 | 否（40 条路由无通讯录页；仅选人控件使用组织接口） | /api/organization/department/tree<br>/api/runtime/organization/department/tree | L4（单账号：返回 3 个根级部门；children 为 null，展开方式待确认） | 是（单账号已验证） | 否（仅单账号单组织） | 技术上可行（只读），但需 L5 验收与字段裁剪 | 否（云枢移动端无通讯录 H5 页面，无法复用） | 否 | L5 多账号/多组织隔离未验证；需第二普通账号+第二组织；部门树 children/分页需补验 | 暂不开发原生页面；完成 L5 与产品评审后再以原生只读实现 | 否（L5 前不纳入正式导航） | 最早 v0.4.0+ | **BLOCKED** |
| 19 | 通讯录-部门成员列表 | 是 | 否（仅选人控件/审批参与者选择使用） | /api/organization/department/list_user<br>/api/runtime/organization/department/list_user | L4（单账号：根部门返回 2 人；size 参数未生效，分页待确认） | 是（单账号已验证） | 否 | 可行但敏感：响应含 mobile/email/identityNo/birthday 等完整字段，客户端必须按授权字段裁剪且不缓存 | 否 | 否 | L5 未完成；字段级授权范围未确认；隐私合规评审 | 暂不开发；如开发须仅展示云枢已授权字段并明示来源 | 否 | 最早 v0.4.0+ | **BLOCKED** |
| 20 | 通讯录-人员搜索 | 是 | 否（仅选人控件） | /api/organization/user/tree/search<br>/api/runtime/organization/user/tree/search | L4（不存在关键字返回空结果，结构已确认）；非空结果与可见范围未验证 | 是（空结果已验证） | 否 | 可行（需 L5 与可见范围验证） | 否 | 否 | 非空检索与可见范围未验证；未做真实姓名抓取（隐私最小化） | 暂不开发 | 否 | 最早 v0.4.0+ | **BLOCKED** |
| 21 | 通讯录-员工详情/头像 | 是 | 部分（审批/表单内展示人员信息） | /api/runtime/organization/user/simple_info<br>/api/public/image/person/{refId} | L4（simple_info 本人已验证）；头像 L2 | 是（本人） | 否 | 可行（需 L5 与字段裁剪） | 否（独立详情页不存在） | 否 | L5；他人详情未验证 | 暂不开发 | 否 | 最早 v0.4.0+ | **BLOCKED** |
| 22 | 组织根信息（get_corp_root_dept_info） | 是 | 部分（选人控件） | /api/organization/department/get_corp_root_dept_info | L3（无参调用返回 40005 权限不足） | 否/未验证 | 否 | 不必要（department/tree 已足够） | 否 | 否 | 参数或权限未知 | 不使用 | 否 | — | **UNVERIFIED** |
| 23 | 消息中心（独立消息列表/已读未读） | 是 | 否（40 条路由无消息中心；待阅在 /my-instances/circulates） | — | L0 | 不适用 | 否 | 无接口依据，不做 | 否 | 是（如需要独立消息中心需服务端/新接口支持） | — | 不开发；待办/待阅通过 H5 承载 | 否（不设虚假入口） | — | **UNSUPPORTED** |
| 24 | 未读消息数/公告通知 | 是 | 否 | — | L0（未发现独立接口；H5 仅有 notice 文案键） | 不适用 | 否 | 不做 | 否 | 否 | — | 不开发 | 否 | — | **UNSUPPORTED** |
| 25 | 全局搜索 | 是 | 部分（应用页搜索框；search_bizModels 需 searchKey） | /api/runtime/app/search_bizModels | L3（缺 searchKey 返回 10005；有参结果未验证） | 未验证 | 否 | 待验证（仅应用搜索可用性确认） | 是（H5 应用搜索） | 否 | — | 保持 H5 | 否 | — | **UNVERIFIED** |
| 26 | 附件上传 | 是 | 是（表单/审批附件控件） | /api/aliyun/upload<br>/api/runtime/query/upload_file | L2 | 未验证（接口） | 否 | 壳已实现文件选择/拍照；上传由 H5 发起 | 是 | 否 | — | H5 承载 + 壳文件选择 | 否 | 保持 H5 | **H5_READY** |
| 27 | 附件下载/预览 | 是 | 是（/api/aliyun/download、download_multi、文档预览） | /api/aliyun/download<br>/api/aliyun/download_multi<br>/api/runtime/plugin/documentProcess | L2（文档预览依赖服务端插件，未验证） | 未验证 | 否 | 壳已实现下载/Blob 桥接；预览由 H5 承载 | 是 | 否 | — | H5 承载 + 壳下载 | 否 | — | **H5_READY** |
| 28 | 扫码（壳能力：扫一扫打开受信地址） | 是 | 无原生扫码 | — | 不适用（壳能力） | 是 | 否 | 已实现并在真机验证（v0.1.3） | 不适用 | 否 | — | 保持现状 | 工具栏（现有） | 已具备 | **NATIVE_READY** |
| 29 | 报表/图表 | 是 | 是（/apps/:appCode/report/:reportCode 等） | /api/report/frontget | L1（H5 已实机可进入应用页；报表未单独验证） | 未验证 | 否 | 不必要 | 是 | 否 | — | H5 承载 | 否 | — | **H5_READY** |
| 30 | AI 助理/知识库 | 是 | 是（/agent-app/:agentCode，AI 接口 80+） | /api/runtime/ai/*<br>/api/ai/* | L1（部署是否启用未验证） | 未验证 | 否 | 不必要 | 是 | 是（依赖部署启用 AI 平台/知识库） | 部署未确认启用；权限 40005/无权限页 | H5 承载（若已启用） | 否 | — | **UNVERIFIED** |
| 31 | 消息推送/即时通信 | 是 | 否 | — | L0 | 不适用 | 否 | 不做（无通道、无接口） | 否 | 是（需推送服务与账号绑定） | — | 不开发 | 否 | — | **UNSUPPORTED** |
| 32 | 在线版本更新 | 是 | 不适用 | — | L0 | 不适用 | 否 | 当前阶段不做 | 不适用 | 否 | — | 不开发 | 否 | — | **UNSUPPORTED** |
| 33 | 壳设置（服务器/缓存/清会话/关于/版本） | 是 | 不适用（壳能力） | — | 不适用 | 是 | 否 | 已实现（v0.2.1） | 不适用 | 否 | — | 保持 | 工具栏菜单（现有） | 已具备 | **NATIVE_READY** |

## 3. 结论

1. **当前唯一可直接交付的形态是"单 H5 容器"**：v0.2.1 已回退 v0.2.0 的原生 5 标签与空白通讯录占位，保留壳能力（扫码/下载/文件/设置/清会话回登录页）。
2. **有 27 个只读接口达到 L4（单账号、admin=false）**，集中在：当前用户、待办计数、待办/已办/待阅/我的流程（空数据）、应用/分组/收藏列表、组织树/部门详情/部门成员/人员搜索（空结果）、本人部门与概要信息。它们具备**原生只读**的技术条件，但**不等于现在就应开发原生界面**。
3. **通讯录**：移动端无通讯录 H5 页面（无法 H5 复用）；组织接口对普通账号可达（L4 单账号），但需 L5 多账号/多组织隔离验收、部门树层级展开（children 为 null）与字段裁剪后才可进入正式开发；当前**不纳入导航**。
4. **消息中心/公告/推送/即时通信**：云枢移动端无独立页面与接口依据（L0），**不支持**，不设虚假入口。
5. **审批/表单/台账/报表/AI**：由官方 H5 承载（H5_READY/UNVERIFIED），不在原生重写。

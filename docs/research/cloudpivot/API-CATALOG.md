# 云枢移动端 API 目录（API-CATALOG）

> 来源：`mobile-client-research/evidence/raw/`（云枢 8.6.51 `/mobile` H5 实际打包 JS 静态提取）+ 既有未认证探针结果。
> 生成时间：2026-12-19。机器可读版本：`API-CATALOG.json`。

## 1. 统计与口径

| 项 | 数量 | 说明 |
|---|---|---|
| 去重 API 路径 | 370 | `/api/...` 路径集合 |
| 带方法名的路径 | 277 | 前端 API 模块中 `方法名 → 路径` 映射 |
| 方法名（含重复） | 465 | `mobile_api_methods.json` |
| 带认证实测通过 | 0 | B-01：测试账号凭据被拒（errcode 1000） |
| 未认证 401 行为已实测 | 3 | `/workflow/get_work_count`、`/organization/user/info_login`、`/runtime/query/list` |

**证据等级**：所有路径为 `static_verified`（来自官方 H5 打包代码）；请求方法为 `static_verified`（部分缺失）；
参数与响应结构属于 `inferred`（从调用点反推），**未做带认证调用验证**，不得当作已可用接口。

## 2. 调用通用约定（静态提取）

- 基址：`https://<host>/api`；认证服务：`https://<host>/user`。
- 认证头：`Authorization: Bearer <token>`（token 存 `localStorage.token`）；组织头：`X-LowCode-Corpid`、`X-LowCode-Enginecode`。
- 响应包络：`{errcode, errmsg, data}`，`errcode===0` 成功；未认证实测 HTTP 401 / `errcode 401`；无权限 `40005`（前端判断）。
- 移动端使用的均为平台内部运行时接口（`/api/runtime/*` 等），无官方兼容承诺。

## 3. 按分组统计

| 分组 | 接口数 |
|---|---|
| `ai` | 80 |
| `runtime/workflow` | 66 |
| `app` | 47 |
| `runtime/query` | 33 |
| `runtime/form` | 22 |
| `organization` | 18 |
| `system` | 15 |
| `runtime/app` | 14 |
| `runtime/favorites` | 14 |
| `runtime/plugin` | 13 |
| `runtime/ai` | 10 |
| `runtime/organization` | 10 |
| `runtime/workflowTrust` | 5 |
| `runtime/common_comment` | 4 |
| `bizdata_track` | 3 |
| `workflow` | 3 |
| `aliyun` | 2 |
| `export_task` | 2 |
| `runtime/convert` | 2 |
| `runtime/urge` | 2 |
| `log` | 1 |
| `qrcode` | 1 |
| `report` | 1 |
| `runtime/business_rule` | 1 |
| `runtime/permission` | 1 |

## 4. 重点分组明细（节选）

### 4.1 `runtime/workflow` — 审批/待办/流程（66）

| 方法 | 路径 | 方法名 | 验证状态 |
|---|---|---|---|
| POST | `/api/runtime/workflow/abort_instance` | abortInstance | unverified_authenticated |
| - | `/api/runtime/workflow/abort_instance_by_post` | abortInstanceByPost | unverified_authenticated |
| GET | `/api/runtime/workflow/activate_activity` | activateActivity | unverified_authenticated |
| POST | `/api/runtime/workflow/adjust_participantors` | adjustParticipantors | unverified_authenticated |
| - | `/api/runtime/workflow/adjust_workItem_participators` | adjustWorkitemParticipators | unverified_authenticated |
| - | `/api/runtime/workflow/archive/get_work_count` | getWorkCount | unverified_authenticated |
| - | `/api/runtime/workflow/archive/list_finished_circulates` | listFinishedCirculates | unverified_authenticated |
| - | `/api/runtime/workflow/archive/list_finished_workitems` | listFinishedWorkitems | unverified_authenticated |
| - | `/api/runtime/workflow/archive/list_instances` | listInstances | unverified_authenticated |
| - | `/api/runtime/workflow/archive/list_my_instances` | listMyInstances | unverified_authenticated |
| - | `/api/runtime/workflow/archive/list_participation_instances` | listParticipationInstances | unverified_authenticated |
| - | `/api/runtime/workflow/archive/list_workitems` | listWorkitems | unverified_authenticated |
| - | `/api/runtime/workflow/archive/query_favorites_instance` | queryFavoritesInstance | unverified_authenticated |
| - | `/api/runtime/workflow/archive/search_circulates` | searchCirculates | unverified_authenticated |
| - | `/api/runtime/workflow/archive/update_circulate_readed` | updateCirculateReaded | unverified_authenticated |
| - | `/api/runtime/workflow/assist_workItem` | assistWorkitem | unverified_authenticated |
| GET | `/api/runtime/workflow/cancel_activity` | cancelActivity | unverified_authenticated |
| - | `/api/runtime/workflow/circulate_workItem` | circulateWorkitem | unverified_authenticated |
| POST | `/api/runtime/workflow/deleteCanceledWorkflowInstances` | deleteCanceledWorkflowInstances | unverified_authenticated |
| POST | `/api/runtime/workflow/delete_instance` | deleteInstance | unverified_authenticated |
| POST | `/api/runtime/workflow/finish_instance` | finishInstance | unverified_authenticated |
| - | `/api/runtime/workflow/finish_instance_by_post` | finishInstanceByPost | unverified_authenticated |
| - | `/api/runtime/workflow/forward_workItem` | forwardWorkitem | unverified_authenticated |
| GET | `/api/runtime/workflow/get_activity_preprocessors` | getActivityPreprocessors | unverified_authenticated |
| GET | `/api/runtime/workflow/get_comment` | getComment | unverified_authenticated |
| - | `/api/runtime/workflow/get_departments_by_workflow_permisson` | workflowFormDepartments | unverified_authenticated |
| - | `/api/runtime/workflow/get_instance_baseinfo` | getInstanceBaseInfo | unverified_authenticated |
| - | `/api/runtime/workflow/get_instance_count` | myInstanceCount | unverified_authenticated |
| GET | `/api/runtime/workflow/get_participants` | getParticipants | unverified_authenticated |
| GET | `/api/runtime/workflow/get_template_tree_by_app` | getWorkflowListByAppCode | unverified_authenticated |
| - | `/api/runtime/workflow/get_wfActivity_bySchemaCode` | getActivitiesBySchemaCode | unverified_authenticated |
| GET | `/api/runtime/workflow/get_work_count` | getWorkCount | probed_401_unauthenticated |
| - | `/api/runtime/workflow/get_workflowtemplate_chart` | getWorkflowtemplateChart | unverified_authenticated |
| GET | `/api/runtime/workflow/get_workitem_by_instanceid` | getWorkitemByInstanceid | unverified_authenticated |
| GET | `/api/runtime/workflow/is_retrieve` | isRetrieve | unverified_authenticated |
| - | `/api/runtime/workflow/list_app_groups` | listMyWorkflowGroup | unverified_authenticated |
| GET | `/api/runtime/workflow/list_apps_by_group` | listMyWorkflowPage | unverified_authenticated |
| - | `/api/runtime/workflow/list_finished_circulates` | listFinishedCirculates | unverified_authenticated |
| GET | `/api/runtime/workflow/list_finished_workitems` | listFinishedWorkitems | unverified_authenticated |
| - | `/api/runtime/workflow/list_instance_logs` | listInstanceLogs | unverified_authenticated |
| … | 其余 26 条见 API-CATALOG.json | | |

### 4.2 `runtime/form` — 动态表单/审批提交（22）

| 方法 | 路径 | 方法名 | 验证状态 |
|---|---|---|---|
| - | `/api/runtime/form/add` | add | unverified_authenticated |
| POST | `/api/runtime/form/ai/check/execute` | getFormAiCheckResult | unverified_authenticated |
| POST | `/api/runtime/form/ai/check/preview` | getAiCheckPreview | unverified_authenticated |
| - | `/api/runtime/form/batchSubmit` | batchUnfinishWorkItem | unverified_authenticated |
| - | `/api/runtime/form/checkAttachRelation` | checkAttachRelation | unverified_authenticated |
| - | `/api/runtime/form/delete` | delete | unverified_authenticated |
| - | `/api/runtime/form/export_data` | exportData | unverified_authenticated |
| - | `/api/runtime/form/export_template` | exportTemplate | unverified_authenticated |
| - | `/api/runtime/form/getActivitiesInfo` | getActivitiesInfo | unverified_authenticated |
| GET | `/api/runtime/form/getConfigRelevanceFormColumn` | getConfigRelevanceFormColumn | unverified_authenticated |
| - | `/api/runtime/form/getReplayToken` | getReplayToken | unverified_authenticated |
| - | `/api/runtime/form/getWorkItems` | getWorkFlowNode | unverified_authenticated |
| GET | `/api/runtime/form/get_form_url` | getFormUrl | unverified_authenticated |
| - | `/api/runtime/form/get_message_form_url` | getMessageFormUrl | unverified_authenticated |
| - | `/api/runtime/form/import_data` | importData | unverified_authenticated |
| - | `/api/runtime/form/import_limit` | importDataLimit | unverified_authenticated |
| - | `/api/runtime/form/load` | load | unverified_authenticated |
| - | `/api/runtime/form/loadPrintDatas` | batchLoad | unverified_authenticated |
| - | `/api/runtime/form/load_child` | loadChild | unverified_authenticated |
| - | `/api/runtime/form/save` | save | unverified_authenticated |
| - | `/api/runtime/form/submit` | submit | unverified_authenticated |
| - | `/api/runtime/form/workitem_exist` | workItemExist | unverified_authenticated |

### 4.3 `runtime/app` — 应用/工作台（14）

| 方法 | 路径 | 方法名 | 验证状态 |
|---|---|---|---|
| - | `/api/runtime/app/get` | appPackageGetInfo | unverified_authenticated |
| GET | `/api/runtime/app/list_app_by_group` | getPagedAppsInGroup | unverified_authenticated |
| - | `/api/runtime/app/list_app_groups` | listAppGroups | unverified_authenticated |
| - | `/api/runtime/app/list_apps` | appListApps | unverified_authenticated |
| - | `/api/runtime/app/list_apps_for_trust` | appListAppsForTrust | unverified_authenticated |
| - | `/api/runtime/app/list_apps_group` | appListAppsByGroup | unverified_authenticated |
| - | `/api/runtime/app/list_apps_group_find` | appListAppsByGroupFind | unverified_authenticated |
| - | `/api/runtime/app/list_functions_by_appcode` | appListFunctionsByCode | unverified_authenticated |
| - | `/api/runtime/app/list_functions_by_appcode_find` | appListFunctionsByCodeFind | unverified_authenticated |
| - | `/api/runtime/app/list_functions_by_id` | appListFunctionsById | unverified_authenticated |
| - | `/api/runtime/app/list_page_apps_group` | appListAppsByGroupPage | unverified_authenticated |
| - | `/api/runtime/app/list_page_apps_group_v2` | appListAppsByGroupPageV2 | unverified_authenticated |
| - | `/api/runtime/app/list_recent_bizModel` | appListRecentBizModels | unverified_authenticated |
| - | `/api/runtime/app/search_bizModels` | appSearchBizModels | unverified_authenticated |

### 4.4 `runtime/query` — 台账/查询（33）

| 方法 | 路径 | 方法名 | 验证状态 |
|---|---|---|---|
| POST | `/api/runtime/query/batchUpdate` | batchUpdate | unverified_authenticated |
| - | `/api/runtime/query/batchUpdate/record` | batchUpdateLog | unverified_authenticated |
| - | `/api/runtime/query/bizobjects` | bizobjects | unverified_authenticated |
| - | `/api/runtime/query/check/objectIds` | objectIds | unverified_authenticated |
| - | `/api/runtime/query/checkForRemoveBizObject` | checkDeleteItem | unverified_authenticated |
| - | `/api/runtime/query/check_data` | queryImportField | unverified_authenticated |
| GET | `/api/runtime/query/check_progress/attachment` | queryCheckProgressAttachment | unverified_authenticated |
| POST | `/api/runtime/query/data_exist` | getExistItem | unverified_authenticated |
| POST | `/api/runtime/query/delete_data` | deleteListData | unverified_authenticated |
| POST | `/api/runtime/query/delete_temporary_file` | deleteTemporaryFile | unverified_authenticated |
| - | `/api/runtime/query/download_import_error_info` | downloadResult | unverified_authenticated |
| - | `/api/runtime/query/download_result` | queryDownloadResult | unverified_authenticated |
| - | `/api/runtime/query/export_data` | queryExportData | unverified_authenticated |
| - | `/api/runtime/query/export_data/async` | queryAsyncExportData | unverified_authenticated |
| - | `/api/runtime/query/export_data/async/export_file` | getExportData | unverified_authenticated |
| - | `/api/runtime/query/export_data/async/process` | queryExportProgress | unverified_authenticated |
| - | `/api/runtime/query/export_data/attachment/async` | queryAsyncExportDataAttachment | unverified_authenticated |
| - | `/api/runtime/query/export_template` | queryExportTemplate | unverified_authenticated |
| POST | `/api/runtime/query/form/second_import_data` | sheetSecondImportData | unverified_authenticated |
| - | `/api/runtime/query/gantt/list` | queryGanttList | unverified_authenticated |
| POST | `/api/runtime/query/genShortCodes` | genShortCodes | unverified_authenticated |
| - | `/api/runtime/query/getBizFormPrint` | getBizFormPrint | unverified_authenticated |
| - | `/api/runtime/query/getHeaders` | queryHeaders | unverified_authenticated |
| - | `/api/runtime/query/import_data` | queryImportData | unverified_authenticated |
| POST | `/api/runtime/query/import_data/attachment` | queryImportAttachment | unverified_authenticated |
| POST | `/api/runtime/query/import_data/attachment/check` | queryImportAttachmentCheck | unverified_authenticated |
| - | `/api/runtime/query/import_progress` | queryImportProgress | unverified_authenticated |
| - | `/api/runtime/query/list` | queryList | probed_401_unauthenticated |
| - | `/api/runtime/query/listSkipQueryList` | listSkipQueryList | unverified_authenticated |
| - | `/api/runtime/query/listSkipQueryListV2` | listSkipQueryListV2 | unverified_authenticated |
| - | `/api/runtime/query/list_reverse_sheet` | queryListReverseSheet | unverified_authenticated |
| POST | `/api/runtime/query/second_import_data` | secondImportData | unverified_authenticated |
| - | `/api/runtime/query/user_import_progress` | queryUserImportProgress | unverified_authenticated |

### 4.5 `organization` — 组织/用户/通讯录（18）

| 方法 | 路径 | 方法名 | 验证状态 |
|---|---|---|---|
| GET | `/api/organization/department/get_corp_root_dept_info` | getUserCorpName | unverified_authenticated |
| - | `/api/organization/department/get_dept_info` | getDepartmentInfo | unverified_authenticated |
| - | `/api/organization/department/get_parent_departments` | orgLevel | unverified_authenticated |
| - | `/api/organization/department/get_user_parent_depts` | orgLevel | unverified_authenticated |
| - | `/api/organization/department/list_user` | departmentListUser | unverified_authenticated |
| - | `/api/organization/department/orgRelationCheck` | verifyPersonIsMapping | unverified_authenticated |
| - | `/api/organization/department/tree` | departmentTree | unverified_authenticated |
| - | `/api/organization/role/childs` | roleUsersByGroupid | unverified_authenticated |
| - | `/api/organization/role/get` | roleGroupById | unverified_authenticated |
| - | `/api/organization/role/get_role_by_name` | searchRoleByName | unverified_authenticated |
| - | `/api/organization/role/get_rolegroup_by_code` | roleGroupByCode | unverified_authenticated |
| - | `/api/organization/role/import_progress` | roleImportProgress | unverified_authenticated |
| - | `/api/organization/role/list` | roleTree | unverified_authenticated |
| GET | `/api/organization/role/page/childs` | getRolesByGroupParams | unverified_authenticated |
| - | `/api/organization/user/departments` | departments | unverified_authenticated |
| - | `/api/organization/user/getDeptLeaderInfoByUserId` | getDeptLeader | unverified_authenticated |
| - | `/api/organization/user/info` | getInfo | unverified_authenticated |
| - | `/api/organization/user/tree/search` | userTreeSearch | unverified_authenticated |

### 4.6 `runtime/favorites` — 常用/收藏（14）

| 方法 | 路径 | 方法名 | 验证状态 |
|---|---|---|---|
| - | `/api/runtime/favorites/create_favorites_app` | appListCreateFavorite | unverified_authenticated |
| POST | `/api/runtime/favorites/create_favorites_instance` | createFavoritesInstance | unverified_authenticated |
| - | `/api/runtime/favorites/create_favorites_workflow` | createFavoriteWorkflow | unverified_authenticated |
| - | `/api/runtime/favorites/delete_favorites_app` | appListDeleteFavorite | unverified_authenticated |
| POST | `/api/runtime/favorites/delete_favorites_workflow` | deleteFavoriteWorkflow | unverified_authenticated |
| POST | `/api/runtime/favorites/enabled_instance_notify` | enabledInstanceNotify | unverified_authenticated |
| GET | `/api/runtime/favorites/latest_hand_sign` | getLatestHandSign | unverified_authenticated |
| - | `/api/runtime/favorites/list_favorites_app` | appListFavorite | unverified_authenticated |
| - | `/api/runtime/favorites/list_favorites_workflow` | listFavoritesWorkflow | unverified_authenticated |
| - | `/api/runtime/favorites/list_favorites_workflow_recently_used` | getWorkflowHistory | unverified_authenticated |
| - | `/api/runtime/favorites/list_recently_used_app` | appListRecentlyUsedApp | unverified_authenticated |
| POST | `/api/runtime/favorites/query_favorites_instance` | queryFavoritesInstance | unverified_authenticated |
| POST | `/api/runtime/favorites/remove_favorites_instance` | removeFavoritesInstance | unverified_authenticated |
| - | `/api/runtime/favorites/search_favorite` | appListSearchFavorite | unverified_authenticated |

### 4.7 `runtime/organization` — 运行期组织（10）

| 方法 | 路径 | 方法名 | 验证状态 |
|---|---|---|---|
| - | `/api/runtime/organization/department/get_dept_info` | runtimeGetDepartmentInfo | unverified_authenticated |
| - | `/api/runtime/organization/department/get_participant_tree` | getParticipantTree | unverified_authenticated |
| - | `/api/runtime/organization/department/list_display_dept` | runtimeDepartmentDisplayList | unverified_authenticated |
| - | `/api/runtime/organization/department/list_user` | runtimeDepartmentListUser | unverified_authenticated |
| - | `/api/runtime/organization/department/tree` | runtimeDepartmentTree | unverified_authenticated |
| - | `/api/runtime/organization/user/getSelectorRange` | getSelectorRange | unverified_authenticated |
| - | `/api/runtime/organization/user/list_display_user` | runtimeUserDisplayList | unverified_authenticated |
| POST | `/api/runtime/organization/user/modifyUserInfo` | modifyUserInfo | unverified_authenticated |
| - | `/api/runtime/organization/user/simple_info` | getSimpleInfo | unverified_authenticated |
| - | `/api/runtime/organization/user/tree/search` | runtimeUserTreeSearch | unverified_authenticated |

### 4.9 `runtime/ai` — AI 助理（10）

| 方法 | 路径 | 方法名 | 验证状态 |
|---|---|---|---|
| GET | `/api/runtime/ai/agent/list_app_agents` | listAppAgents | unverified_authenticated |
| - | `/api/runtime/ai/bot/get` | getPublishedYunshuBotSetting | unverified_authenticated |
| POST | `/api/runtime/ai/call_function` | revokeSkill | unverified_authenticated |
| POST | `/api/runtime/ai/cancel_favorite` | cancelFavoriteAgent | unverified_authenticated |
| POST | `/api/runtime/ai/enrich_biz_object` | enrichBizObject | unverified_authenticated |
| POST | `/api/runtime/ai/favorite` | favoriteAgent | unverified_authenticated |
| GET | `/api/runtime/ai/favorites` | getFavoriteAgentList | unverified_authenticated |
| GET | `/api/runtime/ai/get_agent` | getRuntimeAgent | unverified_authenticated |
| POST | `/api/runtime/ai/list` | listRuntimeAgent | unverified_authenticated |
| POST | `/api/runtime/ai/read_file` | readFile | unverified_authenticated |

## 5. 全部接口（分组完整列表）

### `ai`（80）

- `POST` `/api/ai/agent/add` — addAgent — unverified_authenticated
- `GET` `/api/ai/agent/delete` — deleteAgent — unverified_authenticated
- `GET` `/api/ai/agent/disable` — disableAgent — unverified_authenticated
- `GET` `/api/ai/agent/enable` — enableAgent — unverified_authenticated
- `GET` `/api/ai/agent/get` — getAgentDetail — unverified_authenticated
- `POST` `/api/ai/agent/list` — listAgent — unverified_authenticated
- `POST` `/api/ai/agent/publish` — publishAgent — unverified_authenticated
- `?` `/api/ai/agent/save_permission` — savePermission — unverified_authenticated
- `POST` `/api/ai/agent/update` — saveAgent — unverified_authenticated
- `GET` `/api/ai/bot/delete_agent` — deleteAgentInBot — unverified_authenticated
- `GET` `/api/ai/bot/get` — getYunshuBotSetting — unverified_authenticated
- `GET` `/api/ai/bot/list_agent` — listAgentPublishToBot — unverified_authenticated
- `POST` `/api/ai/bot/publish` — publishYunshuBotSetting — unverified_authenticated
- `POST` `/api/ai/bot/save` — saveYunshuBotSetting — unverified_authenticated
- `POST` `/api/ai/bot/update_agent` — updateAgentInBot — unverified_authenticated
- `GET` `/api/ai/get_ai_plugin` — getAiPlugin — unverified_authenticated
- `GET` `/api/ai/get_asr_config` — getAsrConfig — unverified_authenticated
- `GET` `/api/ai/get_db_info` — getDbInfo — unverified_authenticated
- `POST` `/api/ai/knowledge/add` — addKnowledge — unverified_authenticated
- `GET` `/api/ai/knowledge/delete` — deleteKnowledge — unverified_authenticated
- `POST` `/api/ai/knowledge/directory/add` — addKnowledgeDirectory — unverified_authenticated
- `GET` `/api/ai/knowledge/directory/delete` — deleteKnowledgeDirectory — unverified_authenticated
- `GET` `/api/ai/knowledge/directory/list` — listKnowledgeDirectory — unverified_authenticated
- `POST` `/api/ai/knowledge/directory/sort` — sortKnowledgeDirectory — unverified_authenticated
- `POST` `/api/ai/knowledge/directory/update` — updateKnowledgeDirectory — unverified_authenticated
- `GET` `/api/ai/knowledge/disable` — disableKnowledgeBase — unverified_authenticated
- `POST` `/api/ai/knowledge/document/add` — addKnowledgeDocument — unverified_authenticated
- `?` `/api/ai/knowledge/document/read_table` — readTableFile — unverified_authenticated
- `POST` `/api/ai/knowledge/document/rename` — renameDocument — unverified_authenticated
- `GET` `/api/ai/knowledge/enable` — enableKnowledgeBase — unverified_authenticated
- `GET` `/api/ai/knowledge/get` — getKnowledgeDetail — unverified_authenticated
- `GET` `/api/ai/knowledge/get_scheduler` — getKnowledgeScheduler — unverified_authenticated
- `POST` `/api/ai/knowledge/list` — listKnowledgeBase — unverified_authenticated
- `POST` `/api/ai/knowledge/set_scheduler` — setKnowledgeScheduler — unverified_authenticated
- `POST` `/api/ai/knowledge/slice/add` — addSlice — unverified_authenticated
- `GET` `/api/ai/knowledge/slice/delete` — deleteSlice — unverified_authenticated
- `POST` `/api/ai/knowledge/slice/edit` — updateSlice — unverified_authenticated
- `POST` `/api/ai/knowledge/slice/list` — listKnowledgeSlice — unverified_authenticated
- `POST` `/api/ai/knowledge/slice/merge` — mergeSlice — unverified_authenticated
- `POST` `/api/ai/knowledge/slice/preview` — previewKnowledgeSlice — unverified_authenticated
- `POST` `/api/ai/knowledge/slice/redo` — redoSlice — unverified_authenticated
- `POST` `/api/ai/knowledge/update` — updateKnowledge — unverified_authenticated
- `GET` `/api/ai/list_ai_plugin` — listAiPlugin — unverified_authenticated
- `POST` `/api/ai/mcp/add_server` — addMcpServer — unverified_authenticated
- `POST` `/api/ai/mcp/delete_server` — deleteMcpServer — unverified_authenticated
- `GET` `/api/ai/mcp/get_server` — getMcpServerConfig — unverified_authenticated
- `POST` `/api/ai/mcp/list_servers` — getMcpServerList — unverified_authenticated
- `POST` `/api/ai/mcp/list_tools` — mcpListTools — unverified_authenticated
- `?` `/api/ai/mcp/market/get` — getMcpTemplateDetail — unverified_authenticated
- `POST` `/api/ai/mcp/market/list` — listMcpMarket — unverified_authenticated
- `POST` `/api/ai/mcp/test_connection` — testMcpConnection — unverified_authenticated
- `POST` `/api/ai/mcp/update_server` — updateMcpServer — unverified_authenticated
- `?` `/api/ai/model/add` — addAiModel — unverified_authenticated
- `GET` `/api/ai/model/delete` — deleteAiModel — unverified_authenticated
- `GET` `/api/ai/model/disable` — disableAiModel — unverified_authenticated
- `GET` `/api/ai/model/enable` — enableAiModel — unverified_authenticated
- `POST` `/api/ai/model/list` — listAiModel — unverified_authenticated
- `POST` `/api/ai/model/model_types` — getAiModelSetting — unverified_authenticated
- `GET` `/api/ai/model/setDefault` — setDefaultModel — unverified_authenticated
- `POST` `/api/ai/model/test_connection` — testModel — unverified_authenticated
- `POST` `/api/ai/model/update` — updateAiModel — unverified_authenticated
- `POST` `/api/ai/save_ai_plugin` — saveAiPlugin — unverified_authenticated
- `POST` `/api/ai/save_asr_config` — saveAsrConfig — unverified_authenticated
- `POST` `/api/ai/save_db_info` — saveDbInfo — unverified_authenticated
- `POST` `/api/ai/skill/add` — addSkill — unverified_authenticated
- `GET` `/api/ai/skill/delete` — deleteSkill — unverified_authenticated
- `GET` `/api/ai/skill/disable` — disableSkill — unverified_authenticated
- `GET` `/api/ai/skill/enable` — enableSkill — unverified_authenticated
- `GET` `/api/ai/skill/get` — getSkillDetail — unverified_authenticated
- `POST` `/api/ai/skill/list` — listSkill — unverified_authenticated
- `POST` `/api/ai/skill/list_biz_method_skill` — listBizMethodSkill — unverified_authenticated
- `POST` `/api/ai/skill/list_biz_object_skill` — listBizObjectSkill — unverified_authenticated
- `POST` `/api/ai/skill/list_mcp_skills` — getMcpSkillList — unverified_authenticated
- `POST` `/api/ai/skill/list_universal_skills` — listUniversalSkill — unverified_authenticated
- `POST` `/api/ai/skill/update` — updateSkill — unverified_authenticated
- `POST` `/api/ai/skill/update_call_config` — updateCallConfig — unverified_authenticated
- `GET` `/api/ai/workflow/get` — getAIWorkflow — unverified_authenticated
- `GET` `/api/ai/workflow/publish` — publishAIWorkflow — unverified_authenticated
- `POST` `/api/ai/workflow/update` — updateAIWorkflow — unverified_authenticated
- `GET` `/api/ai/workflow/validate` — validateAIWorkflow — unverified_authenticated

### `aliyun`（2）

- `GET` `/api/aliyun/exist` — exist — unverified_authenticated
- `?` `/api/aliyun/uploadImageForDingtalk` — upload — unverified_authenticated

### `app`（47）

- `GET` `/api/app/apppackage/appPackage` — getAppPackage — unverified_authenticated
- `?` `/api/app/apppackage/get` — appPackageGetSingleInfo — unverified_authenticated
- `?` `/api/app/apppackage/langPack/export` — exportApplicationLanguage — unverified_authenticated
- `?` `/api/app/apppackage/langPack/import` — importApplicationLanguage — unverified_authenticated
- `GET` `/api/app/apppackage/metadata/get_parents` — getModelAncestors — unverified_authenticated
- `?` `/api/app/apppackage/search` — appPackageSearch — unverified_authenticated
- `GET` `/api/app/apppackage/search2` — appAndFolderSearch — unverified_authenticated
- `?` `/api/app/apppackage/trees` — appPackageTree — unverified_authenticated
- `?` `/api/app/bizmodels/getBusinessRuleEnable` — getBusinessRuleEnable — unverified_authenticated
- `?` `/api/app/bizmodels/search` — searchBizModels — unverified_authenticated
- `?` `/api/app/bizmodels/setBusinessRuleEnable` — setBusinessRuleEnable — unverified_authenticated
- `?` `/api/app/bizproperty/list` — getBizpropertyList — unverified_authenticated
- `POST` `/api/app/bizproperty/sortkeys` — sortkeys — unverified_authenticated
- `?` `/api/app/bizsheet/get` — get — unverified_authenticated
- `?` `/api/app/bizsheet/getShortCode` — getShortCode — unverified_authenticated
- `?` `/api/app/bizsheet/list` — list — unverified_authenticated
- `?` `/api/app/bizsheet/updateSortkey` — updateSortkey — unverified_authenticated
- `?` `/api/app/bizsheet/verifyPersonSelectMapping` — verifyPersonSelectMapping — unverified_authenticated
- `?` `/api/app/businessrule/change_development_mode` — changeDevelopmentMode — unverified_authenticated
- `?` `/api/app/businessrule/create` — create — unverified_authenticated
- `?` `/api/app/businessrule/decision/download/error_file` — downloadErrorFile — unverified_authenticated
- `?` `/api/app/businessrule/decision/export` — exportDecision — unverified_authenticated
- `?` `/api/app/businessrule/decision/export_template` — downloadDecisionTemplate — unverified_authenticated
- `?` `/api/app/businessrule/decision/import` — importDecision — unverified_authenticated
- `?` `/api/app/businessrule/decision/list` — listDecision — unverified_authenticated
- `?` `/api/app/businessrule/decision/publish` — publishDecision — unverified_authenticated
- `?` `/api/app/businessrule/decision/simulate` — simulateDecision — unverified_authenticated
- `?` `/api/app/businessrule/delete` — delete — unverified_authenticated
- `?` `/api/app/businessrule/disable` — disable — unverified_authenticated
- `?` `/api/app/businessrule/enable` — enable — unverified_authenticated
- `?` `/api/app/businessrule/get` — get — unverified_authenticated
- `?` `/api/app/businessrule/getNodeRunMaps` — getNodeRunMaps — unverified_authenticated
- `?` `/api/app/businessrule/getRuleByCode` — getRuleByCode — unverified_authenticated
- `?` `/api/app/businessrule/get_draft` — getBusinessRuleDraft — unverified_authenticated
- `?` `/api/app/businessrule/list_by_schemacode` — listBySchemacode — unverified_authenticated
- `?` `/api/app/businessrule/list_history_exclude_content` — historyList — unverified_authenticated
- `?` `/api/app/businessrule/list_quote` — quote — unverified_authenticated
- `?` `/api/app/businessrule/log/clean/config` — getCleanConfig — unverified_authenticated
- `?` `/api/app/businessrule/log/node/query` — bizRuleLogDetail — unverified_authenticated
- `?` `/api/app/businessrule/log/query` — bizRuleLogs — unverified_authenticated
- `?` `/api/app/businessrule/node_run_map` — postNodeRunMaps — unverified_authenticated
- `?` `/api/app/businessrule/publish` — publish — unverified_authenticated
- `?` `/api/app/businessrule/update` — updata — unverified_authenticated
- `GET` `/api/app/folders/getByCode` — getAppCodeByModelCode — unverified_authenticated
- `?` `/api/app/query/get` — appQueryGet — unverified_authenticated
- `?` `/api/app/query/getBizModelName` — getBizModelName — unverified_authenticated
- `?` `/api/app/query/list` — appQueryList — unverified_authenticated

### `bizdata_track`（3）

- `GET` `/api/bizdata_track/getBizDataTrackByBizId` — getFormMarkingDetail — unverified_authenticated
- `POST` `/api/bizdata_track/searchBizDataTrack` — getFormMarkingList — unverified_authenticated
- `POST` `/api/bizdata_track/searchBizDataTrackChild` — getFormMarkingSheet — unverified_authenticated

### `export_task`（2）

- `GET` `/api/export_task/query/delete` — deleteExportTaskList — unverified_authenticated
- `POST` `/api/export_task/query/list` — getExportTaskList — unverified_authenticated

### `log`（1）

- `?` `/api/log/detail_exception_by_wfInstId` — workflowInstanceErr — unverified_authenticated

### `organization`（18）

- `GET` `/api/organization/department/get_corp_root_dept_info` — getUserCorpName — unverified_authenticated
- `?` `/api/organization/department/get_dept_info` — getDepartmentInfo — unverified_authenticated
- `?` `/api/organization/department/get_parent_departments` — orgLevel — unverified_authenticated
- `?` `/api/organization/department/get_user_parent_depts` — orgLevel — unverified_authenticated
- `?` `/api/organization/department/list_user` — departmentListUser — unverified_authenticated
- `?` `/api/organization/department/orgRelationCheck` — verifyPersonIsMapping — unverified_authenticated
- `?` `/api/organization/department/tree` — departmentTree — unverified_authenticated
- `?` `/api/organization/role/childs` — roleUsersByGroupid — unverified_authenticated
- `?` `/api/organization/role/get` — roleGroupById — unverified_authenticated
- `?` `/api/organization/role/get_role_by_name` — searchRoleByName — unverified_authenticated
- `?` `/api/organization/role/get_rolegroup_by_code` — roleGroupByCode — unverified_authenticated
- `?` `/api/organization/role/import_progress` — roleImportProgress — unverified_authenticated
- `?` `/api/organization/role/list` — roleTree — unverified_authenticated
- `GET` `/api/organization/role/page/childs` — getRolesByGroupParams — unverified_authenticated
- `?` `/api/organization/user/departments` — departments — unverified_authenticated
- `?` `/api/organization/user/getDeptLeaderInfoByUserId` — getDeptLeader — unverified_authenticated
- `?` `/api/organization/user/info` — getInfo — unverified_authenticated
- `?` `/api/organization/user/tree/search` — userTreeSearch — unverified_authenticated

### `qrcode`（1）

- `GET` `/api/qrcode/generate_qrcode` — generateQrcode — unverified_authenticated

### `report`（1）

- `GET` `/api/report/frontget` — getReport — unverified_authenticated

### `runtime/ai`（10）

- `GET` `/api/runtime/ai/agent/list_app_agents` — listAppAgents — unverified_authenticated
- `?` `/api/runtime/ai/bot/get` — getPublishedYunshuBotSetting — unverified_authenticated
- `POST` `/api/runtime/ai/call_function` — revokeSkill — unverified_authenticated
- `POST` `/api/runtime/ai/cancel_favorite` — cancelFavoriteAgent — unverified_authenticated
- `POST` `/api/runtime/ai/enrich_biz_object` — enrichBizObject — unverified_authenticated
- `POST` `/api/runtime/ai/favorite` — favoriteAgent — unverified_authenticated
- `GET` `/api/runtime/ai/favorites` — getFavoriteAgentList — unverified_authenticated
- `GET` `/api/runtime/ai/get_agent` — getRuntimeAgent — unverified_authenticated
- `POST` `/api/runtime/ai/list` — listRuntimeAgent — unverified_authenticated
- `POST` `/api/runtime/ai/read_file` — readFile — unverified_authenticated

### `runtime/app`（14）

- `?` `/api/runtime/app/get` — appPackageGetInfo — unverified_authenticated
- `GET` `/api/runtime/app/list_app_by_group` — getPagedAppsInGroup — unverified_authenticated
- `?` `/api/runtime/app/list_app_groups` — listAppGroups — unverified_authenticated
- `?` `/api/runtime/app/list_apps` — appListApps — unverified_authenticated
- `?` `/api/runtime/app/list_apps_for_trust` — appListAppsForTrust — unverified_authenticated
- `?` `/api/runtime/app/list_apps_group` — appListAppsByGroup — unverified_authenticated
- `?` `/api/runtime/app/list_apps_group_find` — appListAppsByGroupFind — unverified_authenticated
- `?` `/api/runtime/app/list_functions_by_appcode` — appListFunctionsByCode — unverified_authenticated
- `?` `/api/runtime/app/list_functions_by_appcode_find` — appListFunctionsByCodeFind — unverified_authenticated
- `?` `/api/runtime/app/list_functions_by_id` — appListFunctionsById — unverified_authenticated
- `?` `/api/runtime/app/list_page_apps_group` — appListAppsByGroupPage — unverified_authenticated
- `?` `/api/runtime/app/list_page_apps_group_v2` — appListAppsByGroupPageV2 — unverified_authenticated
- `?` `/api/runtime/app/list_recent_bizModel` — appListRecentBizModels — unverified_authenticated
- `?` `/api/runtime/app/search_bizModels` — appSearchBizModels — unverified_authenticated

### `runtime/business_rule`（1）

- `GET` `/api/runtime/business_rule/list_by_schemacode` — getListBySchemacode — unverified_authenticated

### `runtime/common_comment`（4）

- `POST` `/api/runtime/common_comment/deleteCommonComment` — deleteCommonComment — unverified_authenticated
- `GET` `/api/runtime/common_comment/getCommonCommentList` — getCommonCommentList — unverified_authenticated
- `POST` `/api/runtime/common_comment/save` — saveCommonComment — unverified_authenticated
- `POST` `/api/runtime/common_comment/updateSort` — updateCommonComment — unverified_authenticated

### `runtime/convert`（2）

- `?` `/api/runtime/convert/pdf` — pdf — unverified_authenticated
- `?` `/api/runtime/convert/tohtml` — toHtml — unverified_authenticated

### `runtime/favorites`（14）

- `?` `/api/runtime/favorites/create_favorites_app` — appListCreateFavorite — unverified_authenticated
- `POST` `/api/runtime/favorites/create_favorites_instance` — createFavoritesInstance — unverified_authenticated
- `?` `/api/runtime/favorites/create_favorites_workflow` — createFavoriteWorkflow — unverified_authenticated
- `?` `/api/runtime/favorites/delete_favorites_app` — appListDeleteFavorite — unverified_authenticated
- `POST` `/api/runtime/favorites/delete_favorites_workflow` — deleteFavoriteWorkflow — unverified_authenticated
- `POST` `/api/runtime/favorites/enabled_instance_notify` — enabledInstanceNotify — unverified_authenticated
- `GET` `/api/runtime/favorites/latest_hand_sign` — getLatestHandSign — unverified_authenticated
- `?` `/api/runtime/favorites/list_favorites_app` — appListFavorite — unverified_authenticated
- `?` `/api/runtime/favorites/list_favorites_workflow` — listFavoritesWorkflow — unverified_authenticated
- `?` `/api/runtime/favorites/list_favorites_workflow_recently_used` — getWorkflowHistory — unverified_authenticated
- `?` `/api/runtime/favorites/list_recently_used_app` — appListRecentlyUsedApp — unverified_authenticated
- `POST` `/api/runtime/favorites/query_favorites_instance` — queryFavoritesInstance — unverified_authenticated
- `POST` `/api/runtime/favorites/remove_favorites_instance` — removeFavoritesInstance — unverified_authenticated
- `?` `/api/runtime/favorites/search_favorite` — appListSearchFavorite — unverified_authenticated

### `runtime/form`（22）

- `?` `/api/runtime/form/add` — add — unverified_authenticated
- `POST` `/api/runtime/form/ai/check/execute` — getFormAiCheckResult — unverified_authenticated
- `POST` `/api/runtime/form/ai/check/preview` — getAiCheckPreview — unverified_authenticated
- `?` `/api/runtime/form/batchSubmit` — batchUnfinishWorkItem — unverified_authenticated
- `?` `/api/runtime/form/checkAttachRelation` — checkAttachRelation — unverified_authenticated
- `?` `/api/runtime/form/delete` — delete — unverified_authenticated
- `?` `/api/runtime/form/export_data` — exportData — unverified_authenticated
- `?` `/api/runtime/form/export_template` — exportTemplate — unverified_authenticated
- `?` `/api/runtime/form/getActivitiesInfo` — getActivitiesInfo — unverified_authenticated
- `GET` `/api/runtime/form/getConfigRelevanceFormColumn` — getConfigRelevanceFormColumn — unverified_authenticated
- `?` `/api/runtime/form/getReplayToken` — getReplayToken — unverified_authenticated
- `?` `/api/runtime/form/getWorkItems` — getWorkFlowNode — unverified_authenticated
- `GET` `/api/runtime/form/get_form_url` — getFormUrl — unverified_authenticated
- `?` `/api/runtime/form/get_message_form_url` — getMessageFormUrl — unverified_authenticated
- `?` `/api/runtime/form/import_data` — importData — unverified_authenticated
- `?` `/api/runtime/form/import_limit` — importDataLimit — unverified_authenticated
- `?` `/api/runtime/form/load` — load — unverified_authenticated
- `?` `/api/runtime/form/loadPrintDatas` — batchLoad — unverified_authenticated
- `?` `/api/runtime/form/load_child` — loadChild — unverified_authenticated
- `?` `/api/runtime/form/save` — save — unverified_authenticated
- `?` `/api/runtime/form/submit` — submit — unverified_authenticated
- `?` `/api/runtime/form/workitem_exist` — workItemExist — unverified_authenticated

### `runtime/organization`（10）

- `?` `/api/runtime/organization/department/get_dept_info` — runtimeGetDepartmentInfo — unverified_authenticated
- `?` `/api/runtime/organization/department/get_participant_tree` — getParticipantTree — unverified_authenticated
- `?` `/api/runtime/organization/department/list_display_dept` — runtimeDepartmentDisplayList — unverified_authenticated
- `?` `/api/runtime/organization/department/list_user` — runtimeDepartmentListUser — unverified_authenticated
- `?` `/api/runtime/organization/department/tree` — runtimeDepartmentTree — unverified_authenticated
- `?` `/api/runtime/organization/user/getSelectorRange` — getSelectorRange — unverified_authenticated
- `?` `/api/runtime/organization/user/list_display_user` — runtimeUserDisplayList — unverified_authenticated
- `POST` `/api/runtime/organization/user/modifyUserInfo` — modifyUserInfo — unverified_authenticated
- `?` `/api/runtime/organization/user/simple_info` — getSimpleInfo — unverified_authenticated
- `?` `/api/runtime/organization/user/tree/search` — runtimeUserTreeSearch — unverified_authenticated

### `runtime/permission`（1）

- `GET` `/api/runtime/permission/validateInvokePermission` — validateInvokePermission — unverified_authenticated

### `runtime/plugin`（13）

- `?` `/api/runtime/plugin/contractSign` — contractSign — unverified_authenticated
- `?` `/api/runtime/plugin/documentProcess` — getDocumentProcess — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/createStandardModel` — createStandardModel — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/deleteSingleSyncRule` — deleteSingleSyncRule — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/getDataSyncRules` — getDataSyncRules — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/getExternalSystemAndTableCategories` — getExternalSystemAndTableCategories — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/getFieldDetail` — getFieldDetail — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/getModelLists` — getKingdeeInfo — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/loadRule` — loadRule — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/manualSyncData` — manualSyncData — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/saveDataSyncRule` — saveDataSyncRule — unverified_authenticated
- `?` `/api/runtime/plugin/kingDee/temporarySaveSyncRule` — temporarySaveSyncRule — unverified_authenticated
- `?` `/api/runtime/plugin/sign/getSignInfo` — getSignInfo — unverified_authenticated

### `runtime/query`（33）

- `POST` `/api/runtime/query/batchUpdate` — batchUpdate — unverified_authenticated
- `?` `/api/runtime/query/batchUpdate/record` — batchUpdateLog — unverified_authenticated
- `?` `/api/runtime/query/bizobjects` — bizobjects — unverified_authenticated
- `?` `/api/runtime/query/check/objectIds` — objectIds — unverified_authenticated
- `?` `/api/runtime/query/checkForRemoveBizObject` — checkDeleteItem — unverified_authenticated
- `?` `/api/runtime/query/check_data` — queryImportField — unverified_authenticated
- `GET` `/api/runtime/query/check_progress/attachment` — queryCheckProgressAttachment — unverified_authenticated
- `POST` `/api/runtime/query/data_exist` — getExistItem — unverified_authenticated
- `POST` `/api/runtime/query/delete_data` — deleteListData — unverified_authenticated
- `POST` `/api/runtime/query/delete_temporary_file` — deleteTemporaryFile — unverified_authenticated
- `?` `/api/runtime/query/download_import_error_info` — downloadResult — unverified_authenticated
- `?` `/api/runtime/query/download_result` — queryDownloadResult — unverified_authenticated
- `?` `/api/runtime/query/export_data` — queryExportData — unverified_authenticated
- `?` `/api/runtime/query/export_data/async` — queryAsyncExportData — unverified_authenticated
- `?` `/api/runtime/query/export_data/async/export_file` — getExportData — unverified_authenticated
- `?` `/api/runtime/query/export_data/async/process` — queryExportProgress — unverified_authenticated
- `?` `/api/runtime/query/export_data/attachment/async` — queryAsyncExportDataAttachment — unverified_authenticated
- `?` `/api/runtime/query/export_template` — queryExportTemplate — unverified_authenticated
- `POST` `/api/runtime/query/form/second_import_data` — sheetSecondImportData — unverified_authenticated
- `?` `/api/runtime/query/gantt/list` — queryGanttList — unverified_authenticated
- `POST` `/api/runtime/query/genShortCodes` — genShortCodes — unverified_authenticated
- `?` `/api/runtime/query/getBizFormPrint` — getBizFormPrint — unverified_authenticated
- `?` `/api/runtime/query/getHeaders` — queryHeaders — unverified_authenticated
- `?` `/api/runtime/query/import_data` — queryImportData — unverified_authenticated
- `POST` `/api/runtime/query/import_data/attachment` — queryImportAttachment — unverified_authenticated
- `POST` `/api/runtime/query/import_data/attachment/check` — queryImportAttachmentCheck — unverified_authenticated
- `?` `/api/runtime/query/import_progress` — queryImportProgress — unverified_authenticated
- `?` `/api/runtime/query/list` — queryList — probed_401_unauthenticated
- `?` `/api/runtime/query/listSkipQueryList` — listSkipQueryList — unverified_authenticated
- `?` `/api/runtime/query/listSkipQueryListV2` — listSkipQueryListV2 — unverified_authenticated
- `?` `/api/runtime/query/list_reverse_sheet` — queryListReverseSheet — unverified_authenticated
- `POST` `/api/runtime/query/second_import_data` — secondImportData — unverified_authenticated
- `?` `/api/runtime/query/user_import_progress` — queryUserImportProgress — unverified_authenticated

### `runtime/urge`（2）

- `?` `/api/runtime/urge/saveDing` — saveDing — unverified_authenticated
- `?` `/api/runtime/urge/todoUser` — getTodoUsers — unverified_authenticated

### `runtime/workflow`（66）

- `POST` `/api/runtime/workflow/abort_instance` — abortInstance — unverified_authenticated
- `?` `/api/runtime/workflow/abort_instance_by_post` — abortInstanceByPost — unverified_authenticated
- `GET` `/api/runtime/workflow/activate_activity` — activateActivity — unverified_authenticated
- `POST` `/api/runtime/workflow/adjust_participantors` — adjustParticipantors — unverified_authenticated
- `?` `/api/runtime/workflow/adjust_workItem_participators` — adjustWorkitemParticipators — unverified_authenticated
- `?` `/api/runtime/workflow/archive/get_work_count` — getWorkCount — unverified_authenticated
- `?` `/api/runtime/workflow/archive/list_finished_circulates` — listFinishedCirculates — unverified_authenticated
- `?` `/api/runtime/workflow/archive/list_finished_workitems` — listFinishedWorkitems — unverified_authenticated
- `?` `/api/runtime/workflow/archive/list_instances` — listInstances — unverified_authenticated
- `?` `/api/runtime/workflow/archive/list_my_instances` — listMyInstances — unverified_authenticated
- `?` `/api/runtime/workflow/archive/list_participation_instances` — listParticipationInstances — unverified_authenticated
- `?` `/api/runtime/workflow/archive/list_workitems` — listWorkitems — unverified_authenticated
- `?` `/api/runtime/workflow/archive/query_favorites_instance` — queryFavoritesInstance — unverified_authenticated
- `?` `/api/runtime/workflow/archive/search_circulates` — searchCirculates — unverified_authenticated
- `?` `/api/runtime/workflow/archive/update_circulate_readed` — updateCirculateReaded — unverified_authenticated
- `?` `/api/runtime/workflow/assist_workItem` — assistWorkitem — unverified_authenticated
- `GET` `/api/runtime/workflow/cancel_activity` — cancelActivity — unverified_authenticated
- `?` `/api/runtime/workflow/circulate_workItem` — circulateWorkitem — unverified_authenticated
- `POST` `/api/runtime/workflow/deleteCanceledWorkflowInstances` — deleteCanceledWorkflowInstances — unverified_authenticated
- `POST` `/api/runtime/workflow/delete_instance` — deleteInstance — unverified_authenticated
- `POST` `/api/runtime/workflow/finish_instance` — finishInstance — unverified_authenticated
- `?` `/api/runtime/workflow/finish_instance_by_post` — finishInstanceByPost — unverified_authenticated
- `?` `/api/runtime/workflow/forward_workItem` — forwardWorkitem — unverified_authenticated
- `GET` `/api/runtime/workflow/get_activity_preprocessors` — getActivityPreprocessors — unverified_authenticated
- `GET` `/api/runtime/workflow/get_comment` — getComment — unverified_authenticated
- `?` `/api/runtime/workflow/get_departments_by_workflow_permisson` — workflowFormDepartments — unverified_authenticated
- `?` `/api/runtime/workflow/get_instance_baseinfo` — getInstanceBaseInfo — unverified_authenticated
- `?` `/api/runtime/workflow/get_instance_count` — myInstanceCount — unverified_authenticated
- `GET` `/api/runtime/workflow/get_participants` — getParticipants — unverified_authenticated
- `GET` `/api/runtime/workflow/get_template_tree_by_app` — getWorkflowListByAppCode — unverified_authenticated
- `?` `/api/runtime/workflow/get_wfActivity_bySchemaCode` — getActivitiesBySchemaCode — unverified_authenticated
- `GET` `/api/runtime/workflow/get_work_count` — getWorkCount — probed_401_unauthenticated
- `?` `/api/runtime/workflow/get_workflowtemplate_chart` — getWorkflowtemplateChart — unverified_authenticated
- `GET` `/api/runtime/workflow/get_workitem_by_instanceid` — getWorkitemByInstanceid — unverified_authenticated
- `GET` `/api/runtime/workflow/is_retrieve` — isRetrieve — unverified_authenticated
- `?` `/api/runtime/workflow/list_app_groups` — listMyWorkflowGroup — unverified_authenticated
- `GET` `/api/runtime/workflow/list_apps_by_group` — listMyWorkflowPage — unverified_authenticated
- `?` `/api/runtime/workflow/list_finished_circulates` — listFinishedCirculates — unverified_authenticated
- `GET` `/api/runtime/workflow/list_finished_workitems` — listFinishedWorkitems — unverified_authenticated
- `?` `/api/runtime/workflow/list_instance_logs` — listInstanceLogs — unverified_authenticated
- `GET` `/api/runtime/workflow/list_instances` — listInstances — unverified_authenticated
- `?` `/api/runtime/workflow/list_my_instances` — listMyInstances — unverified_authenticated
- `?` `/api/runtime/workflow/list_my_workflow` — listMyWorkflow — unverified_authenticated
- `?` `/api/runtime/workflow/list_my_workflow_by_folder_id` — listMyWorkflowByFolderId — unverified_authenticated
- `?` `/api/runtime/workflow/list_my_workflow_by_name` — listMyWorkflowByName — unverified_authenticated
- `?` `/api/runtime/workflow/list_operation` — listOperation — unverified_authenticated
- `GET` `/api/runtime/workflow/list_participation_instances` — listParticipationInstances — unverified_authenticated
- `?` `/api/runtime/workflow/list_permission_app_groups` — getPermissionAppGroupList — unverified_authenticated
- `?` `/api/runtime/workflow/list_reject_activities` — listRejectActivities — unverified_authenticated
- `GET` `/api/runtime/workflow/list_template_tree` — getPermissionAppList — unverified_authenticated
- `?` `/api/runtime/workflow/list_trust_originator` — listTrustOriginator — unverified_authenticated
- `?` `/api/runtime/workflow/list_workflow_by_name` — listWorkflowByName — unverified_authenticated
- `?` `/api/runtime/workflow/list_workflow_instance_activity` — listWorkflowInstanceActivity — unverified_authenticated
- `?` `/api/runtime/workflow/list_workitem_approvals` — listWorkitemApprovals — unverified_authenticated
- `GET` `/api/runtime/workflow/list_workitems` — listWorkitems — unverified_authenticated
- `POST` `/api/runtime/workflow/pause_instance` — pauseInstance — unverified_authenticated
- `POST` `/api/runtime/workflow/predict` — workflowPredict — unverified_authenticated
- `?` `/api/runtime/workflow/reject_workItem` — rejectWorkitem — unverified_authenticated
- `POST` `/api/runtime/workflow/resume_instance` — resumeInstance — unverified_authenticated
- `?` `/api/runtime/workflow/revoke_workitem` — revokeWorkitem — unverified_authenticated
- `GET` `/api/runtime/workflow/search_circulates` — searchCirculates — unverified_authenticated
- `GET` `/api/runtime/workflow/search_workflow_by_name` — searchWorkflowByName — unverified_authenticated
- `GET` `/api/runtime/workflow/search_workitems` — searchWorkitems — unverified_authenticated
- `POST` `/api/runtime/workflow/update_circulate_readed` — updateCirculateReaded — unverified_authenticated
- `?` `/api/runtime/workflow/workitem/get_consult_detail` — consultComment — unverified_authenticated
- `POST` `/api/runtime/workflow/workitem_action` — customOperation — unverified_authenticated

### `runtime/workflowTrust`（5）

- `POST` `/api/runtime/workflowTrust/createWorkflowTrust` — createWorkflowTrust — unverified_authenticated
- `POST` `/api/runtime/workflowTrust/deleteWorkflowTrust` — deleteWorkflowTrust — unverified_authenticated
- `GET` `/api/runtime/workflowTrust/getWorkflowTrust` — getWorkflowTrust — unverified_authenticated
- `?` `/api/runtime/workflowTrust/queryWorkflowTrust` — queryWorkflowTrust — unverified_authenticated
- `POST` `/api/runtime/workflowTrust/updateWorkflowTrust` — updateWorkflowTrust — unverified_authenticated

### `system`（15）

- `?` `/api/system/editLocaleConfig` — editLocaleConfig — unverified_authenticated
- `?` `/api/system/getLocaleConfig` — getLocaleConfig — unverified_authenticated
- `?` `/api/system/langPack/export` — downloadLangPack — unverified_authenticated
- `?` `/api/system/langPack/import` — importLanguage — unverified_authenticated
- `?` `/api/system/plugin/checkPluginPermission` — checkPluginPermission — unverified_authenticated
- `?` `/api/system/plugin/getSignTemplateDetail` — getSignTemplateDetail — unverified_authenticated
- `?` `/api/system/plugin/getSignTemplates` — getSignTemplates — unverified_authenticated
- `?` `/api/system/plugin/getSystemPlugin` — getSystemPlugin — unverified_authenticated
- `?` `/api/system/style/add_biz_form_style` — addTemplate — unverified_authenticated
- `?` `/api/system/style/check_in_use` — checkTemplate — unverified_authenticated
- `?` `/api/system/style/delete_biz_form_style` — deleteTemplate — unverified_authenticated
- `?` `/api/system/style/get` — getTemplateList — unverified_authenticated
- `?` `/api/system/style/get_biz_form_style` — getTemplate — unverified_authenticated
- `?` `/api/system/style/get_default_style_by_client` — getDefaultStyleByClient — unverified_authenticated
- `?` `/api/system/style/update_biz_form_style` — updateTemplate — unverified_authenticated

### `workflow`（3）

- `GET` `/api/workflow/get_header` — getWorkflowTemplate — unverified_authenticated
- `?` `/api/workflow/list` — workflowList — unverified_authenticated
- `?` `/api/workflow/list_trust` — workflowListTrust — unverified_authenticated

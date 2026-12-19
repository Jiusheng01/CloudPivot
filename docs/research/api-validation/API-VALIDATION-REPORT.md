# 接口验证报告（API-VALIDATION-REPORT）

> 时间：2026-12-19 ｜ 对象：奥哲云枢 8.6.51（https://zc.quanlianbao.cn，移动端 `/mobile/`）
> 机器可读档案：`docs/research/api-validation/api-validation-results.json`（385 条）
> 真实会话证据：`evidence/api-validation/live-session-wave1~4.json`（脱敏，仅结构摘要）
> 方法：静态重分类（370 条 H5 模块接口路径 + 12 条认证/组织补充）+ 无凭据 HTTP 探针 + 普通账号（admin=false）授权会话只读验证

## 1. 统计与口径

| 验证等级 | 数量 | 说明 |
|---|---|---|
| L0 仅有需求 | — | 未发现接口的功能见可行性矩阵（如消息中心、推送） |
| L1 静态候选 | 274 | 仅在 H5 打包代码的 API 定义模块（`19079.a96a18f1.js`）出现，未确认页面调用 |
| L2 页面调用证据（静态） | 79 | 页面/组件 chunk 存在调用名匹配或路径字面量（启发式 + 既有研究） |
| L3 接口可达/业务响应 | 5 | 带真实会话访问到接口，但参数不全 / 权限不足 / 仅公开接口，未完成成功响应验证 |
| **L4 普通账号功能与权限（单账号）** | **27** | 普通账号（`admin=false`）返回 `errcode=0`，响应结构已记录 |
| L5 多账号/多组织隔离 + 真机 | 0 | **尚未完成**（需第二个普通账号与第二个组织） |

**重要：接口发现数量（370 条路径）≠ 开发完成数量。** 按交付规则，只有达到 L4 的普通原生只读功能才允许进入正式开发；涉及通讯录、多组织数据及敏感业务信息的功能需 L5 验收后才能标记正式可用。

按来源重分类（`source` 字段）：

| 来源 | 数量 | 说明 |
|---|---|---|
| `mobile_h5_runtime_code` | 222 | 移动端 H5 运行期接口（员工业务候选；原生使用仍需 L4/L5 与产品评审） |
| `design_time_or_admin_candidate` | 107 | 设计期/后台管理（应用包、业务规则、样式、角色管理、导入导出模板、日志等）——**不得用于普通员工客户端** |
| `platform_org_candidate` | 23 | 组织/人员接口（通讯录候选，权限范围需 L5 验证） |
| `mobile_shared_uncertain` | 21 | 共享/用途未确认（如部分 `app/*` 元数据、报表、导出任务） |
| `auth_center` | 10 | 认证中心 `/user` 接口 |

## 2. 本轮关键发现（会直接影响后续开发）

1. **实际请求 URL = `/api` + 模块路径**：H5 `config.js` 中 `apiHost = https://<host>/api`，而模块路径常量以 `/api/...` 开头，实际请求为 `/api/api/...`（如 `/api/api/runtime/workflow/get_work_count`）。直接请求 `/api/runtime/...` 会得到 HTTP 404（本轮实测）。认证中心仍为 `/user/...`，公开配置为 `/api/public/...`。
2. **多个列表接口必须带 `isMobile=true`**：`/api/runtime/app/list_apps`、`list_app_groups`、`list_recent_bizModel`、`/api/runtime/favorites/list_favorites_app` 缺失该参数时分别返回 `10005 缺少必传参数：isMobile` 或 `50000 服务异常`；带上后 200 `errcode=0`。
3. **错误码语义（实测）**：`401` 未认证（无 Token / 无效 Token）；`40005` 无权限（如 `get_corp_root_dept_info` 对普通账号）；`10005` 缺少必传参数（如 `deptId`、`departmentId`、`id`、`searchKey`、`workItemId`）；`10009` 类型转换异常（`getSelectorRange` 空体 POST）；`40007` 请求方法不正确（`getSelectorRange` 用 GET）；`50000` 服务异常（缺 `isMobile` 的收藏列表）。
4. **候选路径失效**：`/api/runtime/favorites/list_recently_used_app` 带会话仍返回 404（**当前部署不可用**），最近使用应使用 `/api/runtime/app/list_recent_bizModel?isMobile=true`。
5. **响应中的敏感字段（安全注意）**：
   - `list_apps` 返回的应用对象含 `appKey`、`appSecret`、`agentId` 等字段；
   - `organization/department/list_user` 返回的组织用户对象字段非常完整，包含 `mobile`、`email`、`officePhone`、`identityNo`、`birthday`、`entryDate` 等。
   原生客户端若使用这些接口，**不得持久化或记录这些字段**，界面仅展示云枢授权展示的字段（通讯录需 L5 后再做）。
6. **组织接口对普通账号可用，但返回范围待确认**：`department/tree` 返回 3 个根级部门节点（`children` 均为 `null`），`list_user`（根部门，`page=0&size=1` 未生效）返回 2 名成员；`get_corp_root_dept_info` 无参返回 40005。
7. **L4 的账号口径**：`/api/organization/user/info_login` 返回 `admin: false`，本次会话为**非管理员普通员工账号**（用户本人授权、手动登录），因此 L4 成立；但它**不是专用测试账号**，且只有单账号单组织，不构成 L5。

## 3. L4 接口清单（27 个，均为 GET 只读，普通账号单账号验证）

| 模块 | 模块路径（实际 URL 需前置 `/api`） | 验证要点 / 结构 |
|---|---|---|
| 认证与会话 | `/api/organization/user/info_login` | 当前用户对象；`admin=false`；含部门/姓名/联系方式等字段（不落盘） |
| 认证与会话 | `/user/account/get_tenant_list` | `{tenantId, tenantName, corpList[{corpId,name}]}`，1 租户 1 组织 |
| 认证与会话 | `/user/public/relatedcorp/all_corp_info` | 公开接口，4 个组织；**非权限范围依据** |
| 工作台与应用 | `/api/runtime/app/list_apps?isMobile=true` | 2 个应用；含 appKey/appSecret（禁止持久化） |
| 工作台与应用 | `/api/runtime/app/list_app_groups?isMobile=true` | 2 个应用分组 |
| 工作台与应用 | `/api/runtime/app/list_apps_group?isMobile=true` | 按分组的应用数组 |
| 工作台与应用 | `/api/runtime/app/list_page_apps_group?isMobile=true&page=0&size=1` | 分页 `{totalPages,totalElements,content[{children[应用]}]}`；totalElements=2 |
| 工作台与应用 | `/api/runtime/app/list_recent_bizModel?isMobile=true` | 最近使用（空数组） |
| 常用/收藏 | `/api/runtime/favorites/list_favorites_app?isMobile=true` | 收藏应用（空数组） |
| 常用/收藏 | `/api/runtime/favorites/list_favorites_workflow` | 收藏流程（空数组） |
| 审批与待办 | `/api/runtime/workflow/get_work_count` | `{workItemCount, finishWorkItemCount, circulateItemCount, finishCirculateItemCount, toAdminItemCount, workflowCount}` |
| 审批与待办 | `/api/runtime/workflow/search_workitems?page=0&size=1` | 分页包 `{view,parentData,totalPages,sumLine,sumMap,totalElements,content[]}`（空） |
| 审批与待办 | `/api/runtime/workflow/list_finished_workitems?page=0&size=1` | 分页包（空） |
| 审批与待办 | `/api/runtime/workflow/search_circulates?page=0&size=1` | 分页包（空） |
| 审批与待办 | `/api/runtime/workflow/list_my_workflow?page=0&size=1` | 3 组流程定义（含 `dataList[{id,appCode,schemaCode,code,name,fullPath,icon,…}]`） |
| 组织与通讯录 | `/api/organization/department/tree` | `{departmentList[], myDepartment[]}`，3 个根级部门，`children=null` |
| 组织与通讯录 | `/api/runtime/organization/department/tree?sourceType=portal` | 同结构精简节点 `{children,name,id,unitType,sortKey,leaf,code,parentDepartmentName,deptLevel,queryCode}` |
| 组织与通讯录 | `/api/organization/department/list_user?deptId=…` | 根部门 2 名成员；**含完整个人信息字段，禁止落盘**；`size` 未生效 |
| 组织与通讯录 | `/api/runtime/organization/department/list_user?deptId=…&sourceType=portal` | 精简用户节点 `{children,imgUrl,imgUrlId,departments[],name,id,unitType,status,departmentId,currentDeptId}` |
| 组织与通讯录 | `/api/organization/department/get_dept_info?deptId=…` | 部门对象（同 departmentList 元素） |
| 组织与通讯录 | `/api/runtime/organization/department/get_dept_info?deptId=…&sourceType=portal` | 精简部门节点 + `managerInfo` |
| 组织与通讯录 | `/api/organization/department/get_parent_departments?departmentId=…` | 父级部门链（1 条）；注意参数名是 `departmentId` |
| 组织与通讯录 | `/api/organization/department/get_user_parent_depts?userId=…` | 用户上级部门（1 条） |
| 组织与通讯录 | `/api/organization/user/departments?id=…` | `[{deptName,isMain,deptId}]` |
| 组织与通讯录 | `/api/organization/user/tree/search?name=__no_such_person__` | `{departments[],departmentsTotal,users[],usersTotal,sortType}`；仅空结果验证 |
| 组织与通讯录 | `/api/runtime/organization/user/tree/search?name=…&sourceType=portal` | 同上（运行期变体） |
| 组织与通讯录 | `/api/runtime/organization/user/simple_info?id=…` | 本人概要 `{mobile,email,employeeNo,position,roleName,mainDepartmentName,departmentNames,relatedType,officePhone,username,entryDate,imgUrl,…}` |

## 4. L3 及异常实测（5 条 + 1 条 404）

| 路径 | 实测 | 说明 |
|---|---|---|
| `/api/runtime/app/search_bizModels` | 10005 缺少必传参数：searchKey | 需 `searchKey` 才能验证结果 |
| `/api/organization/department/get_corp_root_dept_info` | 40005 权限不足 | 普通账号无参调用被拒；可能需参数或确无权限 |
| `/api/runtime/organization/department/get_participant_tree` | 10005 缺少必传参数：workItemId | 流程上下文接口，需待办实例 |
| `/api/runtime/organization/user/getSelectorRange` | GET→40007 请求方法不正确；POST 空体→10009 类型转换异常 | 确认应 POST，但参数未验证 |
| `/api/public/getKey` | 200 `{index,key}` | 公开 RSA 公钥（H5 `getRsaKey` 使用） |
| `/api/runtime/favorites/list_recently_used_app` | **404** | 当前部署不可用（候选路径失效） |
| `/api/runtime/favorites/list_favorites_app`（无 isMobile） | 50000 服务异常 | 需 `isMobile=true` |
| `/api/organization/department/get_dept_info`（用 `id`） | 10005 缺少必传参数：deptId | 参数名为 `deptId` |
| `/api/organization/department/get_parent_departments`（用 `deptId`） | 10005 缺少必传参数：departmentId | 参数名为 `departmentId` |
| `/api/organization/user/departments`（无 id） | 10005 缺少必传参数：id | 需 `id` |

## 5. 写操作与未验证范围（如实声明）

- **未做任何写操作**：提交、审批、收藏创建/删除、切换部门、修改资料、上传均未验证（仅静态 L1/L2）。
- **未做多账号/多组织**：只有 1 个普通账号、1 个当前组织；`all_corp_info` 公开返回 4 个组织，但用户是否有权进入/切换、切换后数据是否隔离，均未验证（见 `ORGANIZATION-ISOLATION-REPORT.md`）。
- **未验证接口**：剩余 274 条 L1 + 79 条 L2 中除上述验证项外均未带会话调用；其中 107 条为设计期/后台接口，不再纳入员工端验证范围。
- 本报告不包含任何原始响应、Token、Cookie 或个人信息值。

## 6. 下一步（按优先级）

1. 用**专用测试账号**（第二普通账号）+ 第二组织补 **L5**：组织切换、人员可见范围、应用可见性、跨组织隔离（需授权后再做）。
2. 在授权的隔离实验应用中验证 P0 写链路：发起申请 → 审批 → 附件（见 `DEVELOPMENT-ROADMAP.md`）。
3. 产品评审通过后才引入任何新的原生界面；当前版本继续保持单 H5 容器。
4. 将全部接口调用的 URL 口径统一为 `apiHost + path`，避免文档/脚本继续使用错误前缀。

## 7. 证据文件

| 文件 | 内容 |
|---|---|
| `docs/research/api-validation/api-validation-results.json` | 385 条接口记录（来源分类/验证等级/证据/实时验证摘要） |
| `evidence/api-validation/http-probes.json`、`http-probes-2.json` | 无凭据探测结果（公开 200 / 未认证 401 / 超时） |
| `evidence/api-validation/live-session-wave1~4.json` | 授权会话只读验证（HTTP 状态、errcode、结构摘要，无原始响应） |
| `evidence/api-validation/mobile_call_name_scan.json` | 1110 个移动端 chunk 的调用名启发式扫描（L2 证据） |
| `evidence/api-validation/mobile_chunk_path_refs.json` | chunk 中接口路径字面量引用 |
| `evidence/api-validation/live_validate.mjs` | 只读验证脚本（经本机调试通道，在页面上下文发起请求；不落盘原始响应） |
| `evidence/api-validation/cloudpivot-mobile-v0.2.1-debug-validation.apk` | 仅本地验证用调试包（`com.quanlian.office.debug`，可调试 WebView，不发布） |

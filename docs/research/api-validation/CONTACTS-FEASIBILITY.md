# 通讯录可行性研究（CONTACTS-FEASIBILITY）

> 时间：2026-12-19 ｜ 结论：**暂不开发原生通讯录；不纳入正式导航**（状态 BLOCKED：L5 多账号/多组织隔离未完成）
> 依据：`docs/research/api-validation/API-VALIDATION-REPORT.md`（L4 单账号验证）、云枢 40 条移动端路由（无通讯录页）、eTeams 产品研究（有独立通讯录 tab）

## 1. 研究问题与结论速览

| 问题 | 结论 | 证据/等级 |
|---|---|---|
| 云枢移动端 H5 是否有通讯录页面可复用？ | **没有**。40 条路由中无通讯录/联系人页面；人员相关只有表单/审批里的"选人控件" | `MOBILE-ROUTE-MAP.md`（static） |
| 是否存在普通员工可调用的组织/人员接口？ | **存在候选且普通账号单账号可达**（12 个组织/人员接口达 L4，见 §3） | 真实会话验证（admin=false 账号） |
| 这些接口能否直接等同"完整通讯录接口"？ | **不能**。它们来自选人控件 API 层（`organizationApi`），查询参数含 `workflowInstanceId/activityCode/formRootDeptIds/limitType/userRanges` 等表单范围参数；不带范围参数时虽可返回组织树/成员，但**可见范围是否等价于"企业通讯录"未验证** | 静态调用点 + L4 |
| 通讯录是否可标记正式可用？ | **不可以**。涉及通讯录与敏感个人信息，必须完成 L5（多账号、多组织隔离）验收 | 规则要求 |
| 是否做 H5 复用？ | **不可行**（没有既有通讯录 H5 页面） | — |
| 是否用选人接口自建通讯录？ | **当前不做**。需 L5 + 字段裁剪 + 隐私评审通过后才评估 | — |

## 2. 云枢组织/人员能力地图（静态 + 实测）

**接口前缀**：`https://zc.quanlianbao.cn/api` + 模块路径（模块路径以 `/api/...` 开头 → 实际 `/api/api/...`）。

| 业务能力 | 模块路径 | 方法 | 参数（验证来源） | 本次验证 | 等级 |
|---|---|---|---|---|---|
| 组织架构树（通用） | `/api/organization/department/tree` | GET | 无必填；`deptId` 等可选。实测无参返回 3 个根级部门（`children=null`）+ `myDepartment` | 普通账号 200 `errcode=0`，`data.departmentList` 3 条 | **L4（单账号）** |
| 组织架构树（运行期/门户） | `/api/runtime/organization/department/tree` | GET | `sourceType=portal`；精简节点 | 200 `errcode=0`，3 条 | **L4（单账号）** |
| 部门详情 | `/api/organization/department/get_dept_info` | GET | `deptId`（用 `id` 会 10005） | 200 `errcode=0` | **L4（单账号）** |
| 部门详情（运行期） | `/api/runtime/organization/department/get_dept_info` | GET | `deptId` + `sourceType=portal` | 200 `errcode=0`，含 `managerInfo` | **L4（单账号）** |
| 父级部门链 | `/api/organization/department/get_parent_departments` | GET | `departmentId` | 200，1 条 | **L4（单账号）** |
| 用户上级部门 | `/api/organization/department/get_user_parent_depts` | GET | `userId` | 200，1 条 | **L4（单账号）** |
| 部门成员 | `/api/organization/department/list_user` | GET | `deptId`；`page/size` **未生效**（size=1 仍返回 2 条） | 200 `errcode=0`，根部门 2 人；**返回完整个人信息字段** | **L4（单账号）** |
| 部门成员（运行期） | `/api/runtime/organization/department/list_user` | GET | `deptId` + `sourceType=portal` | 200，精简节点 | **L4（单账号）** |
| 人员/部门搜索 | `/api/organization/user/tree/search` | GET | `name`（必填）；可选 `deptIds/roleIds/sourceType/corpId/startLevel/endLevel/limitType/userRanges` | 不存在的关键字 → 200 空结果；**未做真实姓名检索** | **L4（空结果）** |
| 人员/部门搜索（运行期） | `/api/runtime/organization/user/tree/search` | GET | 同上 + `sourceType=portal` | 同上 | **L4（空结果）** |
| 用户所属部门 | `/api/organization/user/departments` | GET | `id`（必填） | 200，`[{deptName,isMain,deptId}]` 1 条 | **L4（单账号）** |
| 用户概要 | `/api/runtime/organization/user/simple_info` | GET | `id`（必填） | 200（本人） | **L4（本人）** |
| 头像 | `/api/public/image/person/{refId}` | GET | `refId` | H5 多处使用 | L2 |
| 公司根部门信息 | `/api/organization/department/get_corp_root_dept_info` | GET | 无参 → **40005 权限不足** | 200 + errcode 40005 | L3 |
| 选人可见部门/人员范围 | `/api/runtime/organization/department/list_display_dept`、`/user/list_display_user` | POST | 选人范围参数（未解析） | 未验证 | L1/L2 |
| 选人范围参数 | `/api/runtime/organization/user/getSelectorRange` | POST（GET 返回 40007） | 空体 → 10009 类型转换异常 | 仅确认方法 | L3 |
| 流程参与者树 | `/api/runtime/organization/department/get_participant_tree` | GET | `workItemId`（必填） | 缺参 10005 | L3 |
| 部门切换（当前部门） | `/api/organization/user/update_current_dept` | POST | `currentDeptId,currentDeptName` | 未测（写操作） | L2 |
| 组织列表（公开） | `/user/public/relatedcorp/all_corp_info` | GET | 无 | 200，4 个组织 | L4（公开） |

## 3. 权限与适配要点（必须知道）

1. **不是专用通讯录 API**：这些端点由移动端 `organizationApi`（选人控件）使用（`mobile_js/19079.a96a18f1.js`、`74146.362cbc16.js` 等），普通不带表单范围参数时可访问，但返回范围是否受"通讯录可见范围"控制，**未验证**。
2. **字段过度暴露**：`/api/organization/department/list_user` 的成员对象含 `id, username, name, departmentId, admin, active, mobile, email, officePhone, identityNo, birthday, entryDate, imgUrl, …`。**原生端不得整包落盘或展示未授权字段**；如未来实现，只允许使用云枢在界面上本就展示的字段（头像、姓名、部门、职位等），联系方式等按授权展示。
3. **分页语义不明**：`page/size` 对 `list_user` 未生效（实测返回 2/2）；大部门场景可能一次返回全量 → 存在性能与隐私风险，需要 L5 时确认分页参数（`limitType` 等）。
4. **组织树展开**：`department/tree` 返回 3 个根节点且 `children=null`（`deptId` 传入未改变结果）；层级展开方式（`queryCode`/`deptLevel`/按 `deptId` 递归）需要在 L5 用有层级的数据确认。
5. **普通账号被拒的接口**：`get_corp_root_dept_info` 返回 40005 —— 说明并非所有组织接口对普通员工开放，不能假设"能调 = 有权限取全量"。
6. **多组织**：本次仅当前组织；`all_corp_info` 公开列出 4 个组织不代表当前账号可访问 4 个组织（见 `ORGANIZATION-ISOLATION-REPORT.md`）。

## 4. 实现方式判断（按 8.5 规则逐条回答）

| 判断路径 | 结论 |
|---|---|
| 存在经过验证的接口 → 开发原生通讯录 | 有 L4 单账号候选，但**不满足**"通讯录需 L5"的正式可用条件 → **暂不开发** |
| 无独立通讯录接口但有完整通讯录 H5 → 独立 WebView 复用 | 云枢移动端**无通讯录 H5 页面** → 不可行 |
| 只有表单中的人员选择接口 → 进一步确认用途/授权范围 | 属于此类：选人 API 层可返回组织树/成员，但授权范围未确认，**不得当通讯录直接使用** |
| 只有管理员组织管理接口 | 否（存在普通账号可达的读写候选），但角色/管理类接口（`/api/organization/role/*`）已归类为后台接口，不使用 |
| 以上都不可行 → 标记暂不支持并移除导航 | 当前做法：**BLOCKED（待 L5）**，不纳入导航、不保留空白占位页（v0.2.1 已移除 v0.2.0 的通讯录占位） |

## 5. 状态与门槛

| 项 | 值 |
|---|---|
| 功能状态 | **BLOCKED**（外部阻塞：L5 需要第二个普通账号 + 第二个组织；且需产品/隐私评审） |
| 是否纳入正式导航 | **否** |
| 目标版本 | 最早 v0.4.0+（前提：L5 通过） |
| 推荐实现方式（若 L5 通过） | 原生只读：`department/tree` + `list_user`/`tree/search` + `simple_info`；仅展示授权字段；不缓存、不落盘；不实现任何管理/写操作 |

## 6. 解除 BLOCKED 所需验证清单（L5）

1. 在第二个普通账号（非管理员、不同部门）上复测 §2 接口，确认：是否返回同一组织树；可见部门/人员是否受范围限制；是否返回未授权人员。
2. 在第二组织/关联组织下复测：组织树、成员、搜索是否隔离；切换组织后是否串数据。
3. 真实姓名关键字搜索（由授权测试账号在其可见范围内发起），统计结果集是否符合"可见范围"，不做批量抓取。
4. 确认 `list_user` 的分页参数与最大返回量；确认部门树层级展开方式。
5. 隐私评审：字段清单、展示范围、缓存策略；确认不持久化 `mobile/email/identityNo` 等字段。

> 未完成以上验证前，任何"通讯录已可用"的表述都不成立。

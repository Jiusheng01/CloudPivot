package com.quanlian.office.core.model

import kotlinx.serialization.Serializable

/**
 * 工作台已验证数据模型（仅收录已在真实会话验证的接口字段；字段名与实测 JSON 一致）。
 * 来源：docs/research/api-validation/API-VALIDATION-REPORT.md §2 与 live-session-wave1/2 结构摘要。
 */

/** GET /api/api/organization/user/info_login 的 data（已验证 L4）。字段按需精简，不落盘。 */
@Serializable
data class UserInfo(
    val id: String? = null,
    val username: String? = null,
    val name: String? = null,
    val admin: Boolean? = null,
    val departmentId: String? = null,
    val departmentName: String? = null,
    val imgUrl: String? = null,
    val imgUrlId: String? = null,
    val employeeNo: String? = null,
    val mobile: String? = null,
    val email: String? = null,
    val status: Int? = null,
)

/** GET /api/api/runtime/app/list_apps?isMobile=true 的 data 元素（已验证 L4；2 个应用）。 */
@Serializable
data class AppItem(
    val id: String? = null,
    val code: String? = null,
    val name: String? = null,
    val name_i18n: String? = null,
    val groupId: String? = null,
    val logoUrl: String? = null,
    val enabled: Boolean? = null,
    val favorites: Boolean? = null,
    val sortKey: Int? = null,
    // appKey/appSecret/agentId 等敏感字段实测存在，但**不建模**：解析层直接丢弃（ignoreUnknownKeys），杜绝进入内存/日志/UI。
)

/** GET /api/api/runtime/app/list_app_groups?isMobile=true 的 data 元素（已验证 L4；2 个分组）。 */
@Serializable
data class AppGroup(
    val id: String? = null,
    val code: String? = null,
    val name: String? = null,
    val name_i18n: String? = null,
    val sortKey: Int? = null,
)

/** GET /api/api/runtime/workflow/get_work_count 的 data（已验证 L4）。 */
@Serializable
data class WorkCount(
    val workItemCount: Int? = null,
    val finishWorkItemCount: Int? = null,
    val circulateItemCount: Int? = null,
    val finishCirculateItemCount: Int? = null,
    val toAdminItemCount: Int? = null,
    val workflowCount: Int? = null,
)

/** GET /api/api/runtime/workflow/search_workitems 的 data 分页包（已验证 L4，本账号空）。 */
@Serializable
data class WorkItemPage(
    val totalElements: Int? = null,
    val totalPages: Int? = null,
    val content: List<kotlinx.serialization.json.JsonElement> = emptyList(),
)

package com.quanlian.office.feature.workspace

import com.quanlian.office.core.model.AppGroup
import com.quanlian.office.core.model.AppItem
import com.quanlian.office.core.model.UserInfo
import com.quanlian.office.core.model.WorkCount
import com.quanlian.office.core.network.ApiClient
import com.quanlian.office.core.network.ApiResult
import com.quanlian.office.core.network.NetworkConfig
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * 工作台数据仓库（P3 9.2）：单向数据流。
 * 只接入**已验证 L4 接口**（见 docs/research/api-validation/API-VALIDATION-REPORT.md）：
 * - info_login（当前用户）
 * - list_apps?isMobile=true（应用列表）
 * - list_app_groups?isMobile=true（应用分组）
 * - get_work_count（待办/待阅计数）
 * 不猜测 API 路径与字段；不含 isMobile 的列表接口不调用（实测 10005/50000）。
 */
class WorkspaceRepository(
    private val api: ApiClient,
    private val config: NetworkConfig,
) {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    /** 当前登录用户（只读）。 */
    fun fetchUserInfo(): ApiResult<UserInfo> = api.getEnvelope(
        config.apiPath("/api/organization/user/info_login"),
        UserInfo.serializer(),
    )

    /** 移动端应用列表（必须 isMobile=true）。 */
    fun fetchApps(): ApiResult<List<AppItem>> = api.getEnvelope(
        config.apiPath("/api/runtime/app/list_apps") + "?isMobile=true",
        ListSerializer(AppItem.serializer()),
    )

    /** 移动端应用分组（必须 isMobile=true）。 */
    fun fetchAppGroups(): ApiResult<List<AppGroup>> = api.getEnvelope(
        config.apiPath("/api/runtime/app/list_app_groups") + "?isMobile=true",
        ListSerializer(AppGroup.serializer()),
    )

    /** 待办/已办/传阅/流程计数。 */
    fun fetchWorkCount(): ApiResult<WorkCount> = api.getEnvelope(
        config.apiPath("/api/runtime/workflow/get_work_count"),
        WorkCount.serializer(),
    )
}

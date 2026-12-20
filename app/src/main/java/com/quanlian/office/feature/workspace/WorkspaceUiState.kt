package com.quanlian.office.feature.workspace

import com.quanlian.office.core.model.AppGroup
import com.quanlian.office.core.model.AppItem
import com.quanlian.office.core.model.UserInfo
import com.quanlian.office.core.model.WorkCount

/**
 * 工作台 UI 状态（P3 9.2）：Loading / Success / Empty / Error / Offline / Unauthorized 六态缺一不可。
 * 不含任何虚构业务数据；字段全部来自真实接口返回或为空。
 */
sealed class WorkspaceUiState {
    data object Loading : WorkspaceUiState()

    data class Success(
        val user: UserInfo? = null,
        val workCount: WorkCount? = null,
        val apps: List<AppItem> = emptyList(),
        val groups: List<AppGroup> = emptyList(),
    ) : WorkspaceUiState()

    /** 全部接口成功但无任何可展示数据。 */
    data object Empty : WorkspaceUiState()

    data class Error(val message: String? = null) : WorkspaceUiState()

    data object Offline : WorkspaceUiState()

    /** 会话失效（401）：统一引导回官方 WebView 登录，不伪造登录态。 */
    data object Unauthorized : WorkspaceUiState()
}

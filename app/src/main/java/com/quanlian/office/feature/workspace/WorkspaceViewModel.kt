package com.quanlian.office.feature.workspace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quanlian.office.core.model.AppGroup
import com.quanlian.office.core.model.AppItem
import com.quanlian.office.core.model.UserInfo
import com.quanlian.office.core.model.WorkCount
import com.quanlian.office.core.network.ApiResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 工作台 ViewModel（P3 9.2）：单向数据流 UiState。
 * 并发拉取四个已验证接口；任一 AuthExpired → Unauthorized；全部失败且断网 → Offline；部分失败 → Error（保留成功部分）。
 * 不重试写操作、不缓存凭据。
 */
class WorkspaceViewModel(
    private val repository: WorkspaceRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow<WorkspaceUiState>(WorkspaceUiState.Loading)
    val uiState: StateFlow<WorkspaceUiState> = _uiState

    fun load() {
        _uiState.value = WorkspaceUiState.Loading
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { fetchAll() }
            _uiState.value = reduce(result)
        }
    }

    private suspend fun fetchAll(): WorkspaceFetch = coroutineScope {
        val user = async { repository.fetchUserInfo() }
        val count = async { repository.fetchWorkCount() }
        val apps = async { repository.fetchApps() }
        val groups = async { repository.fetchAppGroups() }
        WorkspaceFetch(user.await(), count.await(), apps.await(), groups.await())
    }

    private fun reduce(f: WorkspaceFetch): WorkspaceUiState = when {
        // 任一接口 401 → 会话失效统一态
        listOf(f.user, f.count, f.apps, f.groups).any { it is ApiResult.AuthExpired } -> WorkspaceUiState.Unauthorized
        // 全部离线/超时 → Offline
        listOf(f.user, f.count, f.apps, f.groups).all { it is ApiResult.Offline || it is ApiResult.Timeout } -> WorkspaceUiState.Offline
        // 全部成功（或 Empty）→ Success / Empty
        else -> {
            val user: UserInfo? = (f.user as? ApiResult.Success<UserInfo>)?.data
            val count: WorkCount? = (f.count as? ApiResult.Success<WorkCount>)?.data
            val apps: List<AppItem> = (f.apps as? ApiResult.Success<List<AppItem>>)?.data ?: emptyList()
            val groups: List<AppGroup> = (f.groups as? ApiResult.Success<List<AppGroup>>)?.data ?: emptyList()
            val allEmpty = user == null && count == null && apps.isEmpty() && groups.isEmpty() &&
                f.user is ApiResult.Empty && f.apps is ApiResult.Empty
            val anyError = listOf(f.user, f.count, f.apps, f.groups).any { it is ApiResult.ClientError || it is ApiResult.ServerError || it is ApiResult.SerializationError }
            when {
                allEmpty -> WorkspaceUiState.Empty
                anyError && apps.isEmpty() && user == null -> WorkspaceUiState.Error(firstMessage(f))
                else -> WorkspaceUiState.Success(user, count, apps, groups)
            }
        }
    }

    private fun firstMessage(f: WorkspaceFetch): String? =
        listOf(f.user, f.count, f.apps, f.groups)
            .filterIsInstance<ApiResult.ClientError>()
            .firstOrNull()?.message
            ?: listOf(f.user, f.count, f.apps, f.groups)
                .filterIsInstance<ApiResult.ServerError>()
                .firstOrNull()?.message

    private data class WorkspaceFetch(
        val user: ApiResult<*>,
        val count: ApiResult<*>,
        val apps: ApiResult<*>,
        val groups: ApiResult<*>,
    )
}

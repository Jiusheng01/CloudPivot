package com.quanlian.office.feature.application

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quanlian.office.R
import com.quanlian.office.core.designsystem.CpListRow
import com.quanlian.office.core.designsystem.CpPrimaryButton
import com.quanlian.office.core.model.AppItem
import com.quanlian.office.core.network.ApiClient
import com.quanlian.office.core.network.ApiResult
import com.quanlian.office.core.network.NetworkConfig
import com.quanlian.office.feature.workspace.WorkspaceRepository
import com.quanlian.office.util.AppPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 原生应用中心（P3 第二阶段，阶段二十七 §10）：
 * 应用列表接口 list_apps?isMobile=true 已验证（L4），可原生承载列表；
 * **应用详情（TD-03 未解决）仍跳转官方 WebView，不伪造功能列表**。
 * UI 状态与工作台一致：Loading/Success/Empty/Error/Offline/Unauthorized。
 */
sealed class AppsUiState {
    data object Loading : AppsUiState()
    data class Success(val apps: List<AppItem>) : AppsUiState()
    data object Empty : AppsUiState()
    data class Error(val message: String? = null) : AppsUiState()
    data object Offline : AppsUiState()
    data object Unauthorized : AppsUiState()
}

class AppsViewModel(private val repository: WorkspaceRepository) : ViewModel() {
    private val _state = MutableStateFlow<AppsUiState>(AppsUiState.Loading)
    val state: StateFlow<AppsUiState> = _state

    fun load() {
        _state.value = AppsUiState.Loading
        viewModelScope.launch {
            val r = withContext(Dispatchers.IO) { repository.fetchApps() }
            _state.value = when (r) {
                is ApiResult.Success -> if (r.data.isEmpty()) AppsUiState.Empty else AppsUiState.Success(r.data)
                is ApiResult.Empty -> AppsUiState.Empty
                is ApiResult.AuthExpired -> AppsUiState.Unauthorized
                is ApiResult.Offline, is ApiResult.Timeout -> AppsUiState.Offline
                is ApiResult.ClientError -> AppsUiState.Error(r.message)
                is ApiResult.ServerError -> AppsUiState.Error(r.message)
                is ApiResult.SerializationError -> AppsUiState.Error(r.detail)
                is ApiResult.Forbidden -> AppsUiState.Error(r.message)
            }
        }
    }
}

@Composable
fun AppsDataScreen(onOpenWebView: () -> Unit) {
    val context = LocalContext.current
    val vm = remember {
        val config = NetworkConfig.default(AppPrefs.getServerUrl(context))
        val api = ApiClient(config, object : ApiClient.SessionProvider {
            override fun bearerToken(): String? = null
            override fun corpId(): String? = null
        })
        AppsViewModel(WorkspaceRepository(api, config))
    }
    var state by remember { mutableStateOf<AppsUiState>(AppsUiState.Loading) }

    LaunchedEffect(Unit) { vm.load() }
    LaunchedEffect(vm.state) { vm.state.collect { state = it } }

    when (val s = state) {
        AppsUiState.Loading -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        AppsUiState.Empty -> AppsHint(
            title = stringResource(R.string.apps_empty_title),
            body = stringResource(R.string.apps_empty_body),
            actionText = stringResource(R.string.ws_open_web),
            onAction = onOpenWebView,
        )
        AppsUiState.Offline -> AppsHint(
            title = stringResource(R.string.ws_offline_title),
            body = stringResource(R.string.ws_offline_body),
            actionText = stringResource(R.string.ws_retry),
            onAction = { vm.load() },
        )
        AppsUiState.Unauthorized -> AppsHint(
            title = stringResource(R.string.ws_unauth_title),
            body = stringResource(R.string.ws_unauth_body),
            actionText = stringResource(R.string.ws_open_web),
            onAction = onOpenWebView,
        )
        is AppsUiState.Error -> AppsHint(
            title = stringResource(R.string.ws_error_title),
            body = s.message?.take(120) ?: stringResource(R.string.ws_error_body),
            actionText = stringResource(R.string.ws_retry),
            onAction = { vm.load() },
        )
        is AppsUiState.Success -> LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(s.apps, key = { it.id ?: it.code ?: it.name ?: "" }) { app ->
                CpListRow(
                    iconRes = R.drawable.ic_nav_apps,
                    title = app.name ?: app.name_i18n ?: app.code ?: "",
                    subtitle = null,
                    // 详情页仍由官方 WebView 承载（TD-03 未解决；不伪造功能列表）
                    onClick = onOpenWebView,
                )
            }
        }
    }
}

@Composable
private fun AppsHint(title: String, body: String, actionText: String, onAction: () -> Unit) {
    androidx.compose.foundation.layout.Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        CpPrimaryButton(text = actionText, onClick = onAction, modifier = Modifier.padding(top = 20.dp))
    }
}

package com.quanlian.office.feature.workspace

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quanlian.office.BuildConfig
import com.quanlian.office.R
import com.quanlian.office.core.designsystem.CpCard
import com.quanlian.office.core.designsystem.CpPrimaryButton
import com.quanlian.office.core.network.ApiClient
import com.quanlian.office.core.network.NetworkConfig
import com.quanlian.office.util.AppPrefs
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * 工作台数据链路自检（阶段二十七，Debug/内部验证用）：
 * 用真实已验证接口发起无凭据请求，验证 ApiClient → Repository → ViewModel → UiState 全链路。
 * 无登录态时预期结果为 401 → Unauthorized（「登录状态已失效」）；断网时为 Offline。
 * 不注入任何凭据；不展示虚构数据；正式 Release 不含本入口（调用方按 BuildConfig.DEBUG 控制）。
 */
@Composable
fun WorkspaceDataProbe(modifier: Modifier = Modifier) {
    if (!BuildConfig.DEBUG) return
    val context = LocalContext.current
    var probeState by remember { mutableStateOf<WorkspaceUiState?>(null) }
    var ran by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        CpPrimaryButton(
            text = if (ran) stringResource(R.string.ws_probe_rerun) else stringResource(R.string.ws_probe_run),
            onClick = {
                ran = true
                val config = NetworkConfig.default(AppPrefs.getServerUrl(context))
                // 无凭据会话提供者：仅验证链路与状态映射，不读取/不注入任何 Token
                val api = ApiClient(config, object : ApiClient.SessionProvider {
                    override fun bearerToken(): String? = null
                    override fun corpId(): String? = null
                })
                val vm = WorkspaceViewModel(WorkspaceRepository(api, config))
                vm.load()
                // 探针生命周期与组合一致：一次性取最新状态（不长期持有 scope）
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).let { scope ->
                    scope.launch {
                        vm.uiState.collect { onEach ->
                            probeState = onEach
                            // 终态后停止收集（Loading 之后的六个终态均视为终态）
                            if (onEach !is WorkspaceUiState.Loading) scope.cancel()
                        }
                    }
                }
            },
        )
        probeState?.let { state ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            ) {
                CpCard { WorkspaceStatePanel(state = state, onRetry = {}, onOpenWeb = {}) }
            }
        }
    }
}

package com.quanlian.office.feature.workspace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quanlian.office.R
import com.quanlian.office.core.designsystem.CpCard
import com.quanlian.office.core.designsystem.CpListRow
import com.quanlian.office.core.designsystem.CpSectionLabel

/**
 * 工作台状态面板（P3 9.3）：仅渲染真实接口数据或明确的状态提示，不含虚构业务数据。
 * 与 NativeDemoApp 现有占位页解耦：本组件按 UiState 六态渲染。
 */
@Composable
fun WorkspaceStatePanel(state: WorkspaceUiState, onRetry: () -> Unit, onOpenWeb: () -> Unit) {
    when (state) {
        WorkspaceUiState.Loading -> Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        WorkspaceUiState.Empty -> WorkspaceHint(
            title = stringResource(R.string.ws_empty_title),
            body = stringResource(R.string.ws_empty_body),
            actionText = stringResource(R.string.ws_open_web),
            onAction = onOpenWeb,
        )
        WorkspaceUiState.Offline -> WorkspaceHint(
            title = stringResource(R.string.ws_offline_title),
            body = stringResource(R.string.ws_offline_body),
            actionText = stringResource(R.string.ws_retry),
            onAction = onRetry,
        )
        is WorkspaceUiState.Unauthorized -> WorkspaceHint(
            title = stringResource(R.string.ws_unauth_title),
            body = stringResource(R.string.ws_unauth_body),
            actionText = stringResource(R.string.ws_open_web),
            onAction = onOpenWeb,
        )
        is WorkspaceUiState.Error -> WorkspaceHint(
            title = stringResource(R.string.ws_error_title),
            body = state.message?.take(120) ?: stringResource(R.string.ws_error_body),
            actionText = stringResource(R.string.ws_retry),
            onAction = onRetry,
        )
        is WorkspaceUiState.Success -> SuccessPanel(state, onOpenWeb)
    }
}

@Composable
private fun SuccessPanel(state: WorkspaceUiState.Success, onOpenWeb: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 用户与组织（接口可用时）
        state.user?.let { user ->
            item {
                CpCard {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        CpSectionLabel(stringResource(R.string.ws_section_me))
                        Text(user.name ?: user.username ?: "", style = MaterialTheme.typography.titleMedium)
                        user.departmentName?.let {
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        // 待办计数（真实接口 get_work_count）
        state.workCount?.let { wc ->
            item {
                CpCard {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        CpSectionLabel(stringResource(R.string.ws_section_todo))
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            CountCell(stringResource(R.string.ws_todo_pending), wc.workItemCount)
                            CountCell(stringResource(R.string.ws_todo_done), wc.finishWorkItemCount)
                            CountCell(stringResource(R.string.ws_todo_circulate), wc.circulateItemCount)
                        }
                    }
                }
            }
        }
        // 应用列表（真实接口 list_apps）
        if (state.apps.isNotEmpty()) {
            item { CpSectionLabel(stringResource(R.string.ws_section_apps), Modifier.padding(horizontal = 4.dp)) }
            items(state.apps, key = { it.id ?: it.code ?: it.name ?: "" }) { app ->
                com.quanlian.office.core.designsystem.CpListRow(
                    iconRes = com.quanlian.office.R.drawable.ic_nav_apps,
                    title = app.name ?: app.name_i18n ?: app.code ?: "",
                    subtitle = null,
                    onClick = onOpenWeb, // TD-03 未解决前：应用详情仍由官方 WebView 承载（阶段二十七 §10）
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun CountCell(label: String, value: Int?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value?.toString() ?: "-", style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WorkspaceHint(title: String, body: String, actionText: String, onAction: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        com.quanlian.office.core.designsystem.CpPrimaryButton(text = actionText, onClick = onAction)
    }
}

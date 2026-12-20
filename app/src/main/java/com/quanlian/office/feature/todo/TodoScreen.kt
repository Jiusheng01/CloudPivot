package com.quanlian.office.feature.todo

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quanlian.office.R
import com.quanlian.office.core.designsystem.CpPlaceholderScreen

/** 待办原生页：接口为只读 L4 单账号验证，尚未接入原生列表；不展示虚构数据。 */
@Composable
fun TodoScreen(onOpenWebView: () -> Unit) {
    CpPlaceholderScreen(
        iconRes = R.drawable.ic_nav_todo,
        title = stringResource(R.string.p2_todo_title),
        message = stringResource(R.string.p2_todo_body),
        actionText = stringResource(R.string.p2_back_webview),
        onAction = onOpenWebView,
    )
}

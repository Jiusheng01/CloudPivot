package com.quanlian.office.feature.message

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quanlian.office.R
import com.quanlian.office.core.designsystem.CpPlaceholderScreen

/** 消息中心：云枢移动端无独立消息接口（L0），按「无能力不设入口」仅保留导航占位。 */
@Composable
fun MessageScreen(onOpenWebView: () -> Unit) {
    CpPlaceholderScreen(
        iconRes = R.drawable.ic_nav_message,
        title = stringResource(R.string.p2_message_title),
        message = stringResource(R.string.p2_message_body),
        actionText = stringResource(R.string.p2_back_webview),
        onAction = onOpenWebView,
    )
}

package com.quanlian.office.feature.application

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.quanlian.office.R
import com.quanlian.office.core.designsystem.CpPlaceholderScreen

/** 应用中心：应用列表接口已验证（只读 L4），原生列表待后续迭代接入；不展示虚构应用。 */
@Composable
fun AppsScreen(onOpenWebView: () -> Unit) {
    CpPlaceholderScreen(
        iconRes = R.drawable.ic_nav_apps,
        title = stringResource(R.string.p2_apps_title),
        message = stringResource(R.string.p2_apps_body),
        actionText = stringResource(R.string.p2_back_webview),
        onAction = onOpenWebView,
    )
}

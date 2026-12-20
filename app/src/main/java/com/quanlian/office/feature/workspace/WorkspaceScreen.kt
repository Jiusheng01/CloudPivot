package com.quanlian.office.feature.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quanlian.office.BuildConfig
import com.quanlian.office.R
import com.quanlian.office.core.designsystem.CpBanner
import com.quanlian.office.core.designsystem.CpCard
import com.quanlian.office.core.designsystem.CpListRow
import com.quanlian.office.core.designsystem.CpSectionLabel
import com.quanlian.office.core.designsystem.cp

/**
 * 原生工作台静态原型（P2）：
 * 仅展示设计系统、页面骨架与 WebView/壳能力跳转；不接入任何业务数据，不展示虚构指标。
 * debugFooter：Debug 构建专用的尾部附加内容槽（如数据链路自检），Release 恒为 null。
 */
@Composable
fun WorkspaceScreen(
    onOpenWebView: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onScan: () -> Unit,
    debugFooter: (@Composable () -> Unit)? = null,
) {
    val palette = MaterialTheme.cp
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { CpBanner(text = stringResource(R.string.p2_banner)) }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.Transparent,
            ) {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(palette.brandDeep, palette.gradientMid, palette.brandPrimary)
                            )
                        )
                        .padding(18.dp),
                ) {
                    Text(
                        text = stringResource(R.string.p2_hero_title),
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(R.string.p2_hero_subtitle),
                        modifier = Modifier.padding(top = 6.dp),
                        color = palette.brandLinkOnDeep,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(
                        onClick = onOpenWebView,
                        modifier = Modifier
                            .padding(top = 14.dp)
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = palette.brandDeep,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.p2_open_webview),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        item { CpSectionLabel(stringResource(R.string.p2_section_status)) }
        item {
            CpCard {
                StatusRow(
                    title = stringResource(R.string.p2_status_workspace_title),
                    value = stringResource(R.string.p2_status_workspace_value),
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
                StatusRow(
                    title = stringResource(R.string.p2_status_todo_title),
                    value = stringResource(R.string.p2_status_todo_value),
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
                StatusRow(
                    title = stringResource(R.string.p2_status_apps_title),
                    value = stringResource(R.string.p2_status_apps_value),
                )
                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(vertical = 8.dp))
                StatusRow(
                    title = stringResource(R.string.p2_status_message_title),
                    value = stringResource(R.string.p2_status_message_value),
                )
            }
        }

        item { CpSectionLabel(stringResource(R.string.p2_section_native_capabilities)) }
        item {
            CpListRow(
                iconRes = R.drawable.ic_scan,
                title = stringResource(R.string.p2_scan_title),
                subtitle = stringResource(R.string.p2_scan_subtitle),
                onClick = onScan,
            )
        }
        item {
            CpListRow(
                iconRes = R.drawable.ic_server,
                title = stringResource(R.string.p2_settings_title),
                subtitle = stringResource(R.string.p2_settings_subtitle),
                onClick = onOpenSettings,
            )
        }
        item {
            CpListRow(
                iconRes = R.drawable.ic_info,
                title = stringResource(R.string.p2_about_title),
                subtitle = stringResource(R.string.p2_about_subtitle),
                onClick = onOpenAbout,
            )
        }

        item {
            Text(
                text = stringResource(
                    R.string.p2_footer_version,
                    BuildConfig.VERSION_NAME,
                    BuildConfig.VERSION_CODE,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = palette.textTertiary,
                textAlign = TextAlign.Center,
            )
        }

        // Debug 附加内容（数据链路自检等）；Release 不注入
        if (debugFooter != null) {
            item { debugFooter() }
        }
    }
}

@Composable
private fun StatusRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.cp.textSecondary,
            textAlign = TextAlign.End,
        )
    }
}

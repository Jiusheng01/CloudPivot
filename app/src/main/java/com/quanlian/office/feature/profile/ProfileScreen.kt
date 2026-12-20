package com.quanlian.office.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quanlian.office.BuildConfig
import com.quanlian.office.R
import com.quanlian.office.core.designsystem.CpCard
import com.quanlian.office.core.designsystem.CpListRow
import com.quanlian.office.core.designsystem.CpSectionLabel
import com.quanlian.office.core.designsystem.cp

/**
 * 原生个人中心静态原型（P2）：
 * 不读取、不展示账号/组织/Token（由官方 H5 会话管理）；提供壳能力入口与 Demo 深浅色切换。
 */
@Composable
fun ProfileScreen(
    darkMode: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onOpenWebView: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val palette = MaterialTheme.cp
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            CpCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.brandSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_nav_profile),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Column(modifier = Modifier.padding(start = 14.dp)) {
                        Text(
                            text = stringResource(R.string.p2_profile_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.p2_profile_subtitle),
                            modifier = Modifier.padding(top = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
            }
        }

        item { CpSectionLabel(stringResource(R.string.p2_section_appearance)) }
        item {
            CpCard(contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.p2_dark_mode),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.p2_dark_mode_subtitle),
                            modifier = Modifier.padding(top = 2.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                    Switch(
                        checked = darkMode,
                        onCheckedChange = onToggleDarkMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }
        }

        item { CpSectionLabel(stringResource(R.string.p2_section_native_capabilities)) }
        item {
            CpListRow(
                iconRes = R.drawable.ic_refresh,
                title = stringResource(R.string.p2_open_webview),
                subtitle = stringResource(R.string.app_tagline),
                onClick = onOpenWebView,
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

        item { CpSectionLabel(stringResource(R.string.p2_section_architecture)) }
        item {
            CpCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArchitectureLine(stringResource(R.string.p2_arch_1))
                    ArchitectureLine(stringResource(R.string.p2_arch_2))
                    ArchitectureLine(stringResource(R.string.p2_arch_3))
                }
            }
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
    }
}

@Composable
private fun ArchitectureLine(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = text,
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

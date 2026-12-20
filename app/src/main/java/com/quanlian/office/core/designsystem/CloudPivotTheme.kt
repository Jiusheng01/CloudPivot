package com.quanlian.office.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * 云枢 CloudPivot Compose 设计系统。
 * 色值与现有 XML Token（res/values/colors.xml、values-night/colors.xml）保持一致，
 * 延续「云核 Cloud Core」品牌：深蓝渐变工具栏、品牌蓝 #2563EB、浅灰底 #F5F7FA。
 * 仅用于 P2 渐进式原生页面；现有 WebView 主链路继续使用原有 XML 主题与布局。
 */
@Immutable
data class CpPalette(
    val brandDeep: Color,
    val brandPrimary: Color,
    val gradientMid: Color,
    val brandSoft: Color,
    val brandOnSurface: Color,
    val brandLinkOnDeep: Color,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val error: Color,
    val errorSoft: Color,
)

private val LightPalette = CpPalette(
    brandDeep = Color(0xFF173B70),
    brandPrimary = Color(0xFF2563EB),
    gradientMid = Color(0xFF1B4A94),
    brandSoft = Color(0xFFEAF1FF),
    brandOnSurface = Color(0xFF173B70),
    brandLinkOnDeep = Color(0xFFBBD1FF),
    background = Color(0xFFF5F7FA),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF8FAFC),
    textPrimary = Color(0xFF1F2937),
    textSecondary = Color(0xFF6B7280),
    textTertiary = Color(0xFF9CA3AF),
    divider = Color(0xFFE5E7EB),
    success = Color(0xFF16A34A),
    successSoft = Color(0xFFECFDF5),
    warning = Color(0xFFF59E0B),
    warningSoft = Color(0xFFFFFBEB),
    error = Color(0xFFDC2626),
    errorSoft = Color(0xFFFEF2F2),
)

private val DarkPalette = CpPalette(
    brandDeep = Color(0xFF173B70),
    brandPrimary = Color(0xFF60A5FA),
    gradientMid = Color(0xFF1B4A94),
    brandSoft = Color(0xFF1B2A4A),
    brandOnSurface = Color(0xFFDBEAFE),
    brandLinkOnDeep = Color(0xFFBBD1FF),
    background = Color(0xFF0F131B),
    surface = Color(0xFF171C26),
    surfaceAlt = Color(0xFF1E2430),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFF9CA3AF),
    textTertiary = Color(0xFF6B7280),
    divider = Color(0xFF2A3140),
    success = Color(0xFF4ADE80),
    successSoft = Color(0xFF12301F),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF3A2C12),
    error = Color(0xFFF87171),
    errorSoft = Color(0xFF3B1D1D),
)

val LocalCpPalette = staticCompositionLocalOf { LightPalette }

val MaterialTheme.cp: CpPalette
    @Composable
    get() = LocalCpPalette.current

private val LightColors = lightColorScheme(
    primary = LightPalette.brandPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPalette.brandSoft,
    onPrimaryContainer = LightPalette.brandOnSurface,
    secondary = LightPalette.brandPrimary,
    onSecondary = Color.White,
    secondaryContainer = LightPalette.brandSoft,
    onSecondaryContainer = LightPalette.brandOnSurface,
    background = LightPalette.background,
    onBackground = LightPalette.textPrimary,
    surface = LightPalette.surface,
    onSurface = LightPalette.textPrimary,
    surfaceVariant = LightPalette.surfaceAlt,
    onSurfaceVariant = LightPalette.textSecondary,
    outline = LightPalette.divider,
    outlineVariant = LightPalette.divider,
    error = LightPalette.error,
    onError = Color.White,
    errorContainer = LightPalette.errorSoft,
    onErrorContainer = LightPalette.error,
)

private val DarkColors = darkColorScheme(
    primary = DarkPalette.brandPrimary,
    onPrimary = DarkPalette.brandDeep,
    primaryContainer = DarkPalette.brandSoft,
    onPrimaryContainer = DarkPalette.brandOnSurface,
    secondary = DarkPalette.brandPrimary,
    onSecondary = DarkPalette.brandDeep,
    secondaryContainer = DarkPalette.brandSoft,
    onSecondaryContainer = DarkPalette.brandOnSurface,
    background = DarkPalette.background,
    onBackground = DarkPalette.textPrimary,
    surface = DarkPalette.surface,
    onSurface = DarkPalette.textPrimary,
    surfaceVariant = DarkPalette.surfaceAlt,
    onSurfaceVariant = DarkPalette.textSecondary,
    outline = DarkPalette.divider,
    outlineVariant = DarkPalette.divider,
    error = DarkPalette.error,
    onError = DarkPalette.background,
    errorContainer = DarkPalette.errorSoft,
    onErrorContainer = DarkPalette.error,
)

private val CpTypography = Typography(
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 15.sp),
)

@Composable
fun CloudPivotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalCpPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = CpTypography,
            content = content,
        )
    }
}

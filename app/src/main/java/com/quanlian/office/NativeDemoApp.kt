package com.quanlian.office

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.quanlian.office.core.designsystem.BrandTopBar
import com.quanlian.office.core.designsystem.CloudPivotTheme
import com.quanlian.office.core.designsystem.cp
import com.quanlian.office.core.navigation.NativeRoutes
import com.quanlian.office.core.navigation.NativeTabs
import com.quanlian.office.feature.application.AppsDataScreen
import com.quanlian.office.feature.application.AppsScreen
import com.quanlian.office.feature.message.MessageScreen
import com.quanlian.office.feature.profile.ProfileScreen
import com.quanlian.office.feature.todo.TodoScreen
import com.quanlian.office.feature.workspace.WorkspaceDataProbe
import com.quanlian.office.feature.workspace.WorkspaceScreen
import com.quanlian.office.BuildConfig

/**
 * P2 原生架构演示壳（独立于 MainActivity）：
 * 品牌工具栏 + 底部五入口导航（Navigation Compose）+ 工作台/我的静态原型 + 未接入页占位。
 * 不接入业务接口、不展示虚构数据；WebView 主链路保持不变。
 */
@Composable
fun NativeDemoApp(
    onOpenWebView: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    var darkMode by rememberSaveable { mutableStateOf(systemDark) }
    CloudPivotTheme(darkTheme = darkMode) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: NativeRoutes.WORKSPACE
        val context = LocalContext.current
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = Color(0xFF173B70).toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = if (darkMode) Color(0xFF0F131B).toArgb() else Color(0xFFFFFFFF).toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = !darkMode
            }
        }

        val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
            if (!result.contents.isNullOrBlank()) {
                Toast.makeText(context, R.string.p2_scan_result_toast, Toast.LENGTH_SHORT).show()
            }
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                val currentTab = NativeTabs.firstOrNull { it.route == currentRoute }
                BrandTopBar(
                    title = stringResource(currentTab?.titleRes ?: R.string.native_demo_title),
                    subtitle = stringResource(R.string.native_demo_subtitle),
                    actions = {
                        IconButton(onClick = { darkMode = !darkMode }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_theme_toggle),
                                contentDescription = stringResource(R.string.p2_dark_mode),
                                tint = Color.White,
                            )
                        }
                    },
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    NativeTabs.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(tab.iconRes),
                                    contentDescription = null,
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.labelRes),
                                    fontSize = 11.sp,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.cp.brandSoft,
                                unselectedIconColor = MaterialTheme.cp.textSecondary,
                                unselectedTextColor = MaterialTheme.cp.textSecondary,
                            ),
                        )
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = NativeRoutes.WORKSPACE,
                modifier = Modifier.padding(innerPadding),
            ) {
                composable(NativeRoutes.WORKSPACE) {
                    WorkspaceScreen(
                        onOpenWebView = onOpenWebView,
                        onOpenSettings = onOpenSettings,
                        onOpenAbout = onOpenAbout,
                        onScan = {
                            val options = ScanOptions()
                                .setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                                .setCaptureActivity(com.quanlian.office.scan.ScanActivity::class.java)
                                .setPrompt(context.getString(R.string.scan_hint))
                                .setBeepEnabled(false)
                                .setOrientationLocked(false)
                                .addExtra("SHOW_MISSING_CAMERA_PERMISSION_DIALOG", true)
                                .addExtra(
                                    "MISSING_CAMERA_PERMISSION_DIALOG_MESSAGE",
                                    context.getString(R.string.scan_camera_permission_message),
                                )
                            scanLauncher.launch(options)
                        },
                        // 阶段二十七：Debug 专用数据链路自检（无凭据请求，预期 401 → Unauthorized 或 Offline）
                        // 作为 LazyColumn 尾部 item 注入，避免嵌套滚动容器（LazyColumn 不得放入 verticalScroll Column）
                        debugFooter = if (BuildConfig.DEBUG) {
                            { WorkspaceDataProbe(Modifier.padding(top = 12.dp)) }
                        } else {
                            null
                        },
                    )
                }
                composable(NativeRoutes.MESSAGE) {
                    MessageScreen(onOpenWebView = onOpenWebView)
                }
                composable(NativeRoutes.TODO) {
                    TodoScreen(onOpenWebView = onOpenWebView)
                }
                composable(NativeRoutes.APPS) {
                    // P3 第二阶段：原生应用列表（已验证接口）；详情跳 WebView（TD-03 未解决）
                    if (BuildConfig.DEBUG) {
                        AppsDataScreen(onOpenWebView = onOpenWebView)
                    } else {
                        AppsScreen(onOpenWebView = onOpenWebView)
                    }
                }
                composable(NativeRoutes.PROFILE) {
                    ProfileScreen(
                        darkMode = darkMode,
                        onToggleDarkMode = { darkMode = it },
                        onOpenWebView = onOpenWebView,
                        onOpenSettings = onOpenSettings,
                        onOpenAbout = onOpenAbout,
                    )
                }
            }
        }
    }
}

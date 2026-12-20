package com.quanlian.office

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

/**
 * P2 原生架构演示入口：独立 Activity 承载 Jetpack Compose 页面，
 * 不替换、不修改现有 MainActivity 的 WebView 容器实现。
 * 入口：MainActivity 工具栏菜单「原生架构 Demo」（不对外导出）。
 */
class NativeDemoActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NativeDemoApp(
                onOpenWebView = {
                    // MainActivity 为 singleTask：从 Demo 返回已存在的 WebView 容器，不重建会话
                    startActivity(Intent(this, MainActivity::class.java))
                },
                onOpenSettings = {
                    startActivity(Intent(this, SettingsActivity::class.java))
                },
                onOpenAbout = {
                    startActivity(Intent(this, AboutActivity::class.java))
                },
            )
        }
    }
}

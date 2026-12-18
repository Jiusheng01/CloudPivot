package com.quanlian.office

import android.app.Application
import android.webkit.WebView

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        // WebView 调试仅允许在 debug 构建中开启，发布包默认关闭。
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
    }
}

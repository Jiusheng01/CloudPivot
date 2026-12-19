package com.quanlian.office.ui

import android.view.LayoutInflater
import android.view.View
import android.webkit.WebView
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.button.MaterialButton
import com.quanlian.office.MainTab
import com.quanlian.office.R

/**
 * 单个 Web 标签页的视图与状态容器（每标签独立 WebView、独立加载/错误态与超时兜底）。
 */
class WebTabPage(activity: AppCompatActivity, val tab: MainTab) {
    val root: View = LayoutInflater.from(activity).inflate(R.layout.view_tab_web, null, false)
    val swipeRefresh: SwipeRefreshLayout = root.findViewById(R.id.swipeRefresh)
    val webView: WebView = root.findViewById(R.id.webView)
    val progress: ProgressBar = root.findViewById(R.id.progress)
    val loadingView: View = root.findViewById(R.id.loadingView)
    val loadingText: TextView = root.findViewById(R.id.loadingText)
    val errorView: View = root.findViewById(R.id.errorView)
    val errorIcon: ImageView = root.findViewById(R.id.errorIcon)
    val errorTitle: TextView = root.findViewById(R.id.errorTitle)
    val errorMessage: TextView = root.findViewById(R.id.errorMessage)
    val retryButton: MaterialButton = root.findViewById(R.id.retryButton)

    var firstPageFinished: Boolean = false
    var loadStarted: Boolean = false
    /** 该标签最近一次停留的地址是否为登录页（用于识别切换标签时的过期登录态）。 */
    var isLoginPage: Boolean = false
    var lastErrorTime: Long = 0L
    var timeoutRunnable: Runnable? = null
}

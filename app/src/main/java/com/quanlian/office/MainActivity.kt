package com.quanlian.office

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.quanlian.office.scan.ScanActivity
import com.quanlian.office.ui.WebTabPage
import com.quanlian.office.util.AppPrefs
import com.quanlian.office.util.NetworkMonitor
import java.io.File
import java.io.FileOutputStream

/**
 * 主界面（v0.2.0 原生多标签框架）：
 * - 底部导航：首页 / 工作台 / 待办（承载云枢官方移动端 H5 对应路由）+ 通讯录（明确未开放状态）+ 我的（原生个人中心）。
 * - 每个网页标签拥有独立 WebView、加载/错误/重试状态与返回栈；共享同一套 Cookie/WebStorage 会话。
 * - 原生壳能力（文件选择、拍照、下载、blob 桥接、扫码、外链策略、严格 TLS）延续 v0.1.3，不降低安全基线。
 * - 不保存、不伪造任何账号密码或业务数据；所有业务页面与权限均由云枢服务端提供。
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "QuanlianOffice"
        private const val MAX_BRIDGE_DOWNLOAD_BYTES = 20 * 1024 * 1024
        private const val LOAD_TIMEOUT_MS = 25_000L
    }

    private lateinit var toolbar: MaterialToolbar
    private lateinit var tabContent: FrameLayout
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var networkMonitor: NetworkMonitor

    private val webPages = mutableMapOf<MainTab, WebTabPage>()
    private val nativeViews = mutableMapOf<MainTab, View>()
    private var currentTab: MainTab = MainTab.HOME
    private var lastLoadedBase: String = ""
    private var lastBackPressTime = 0L

    private val mainHandler = Handler(Looper.getMainLooper())

    private var chooserPage: WebTabPage? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var pendingChooserParams: WebChromeClient.FileChooserParams? = null
    private var pendingCameraUri: Uri? = null
    private var pendingDownload: (() -> Unit)? = null

    // ---------- ActivityResult 启动器（必须在 onCreate 前/中注册） ----------
    private val fileChooserLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val callback = filePathCallback
        filePathCallback = null
        chooserPage = null
        val uris: Array<Uri>? = when {
            result.resultCode != RESULT_OK -> null
            result.data?.clipData != null -> {
                val clip = result.data!!.clipData!!
                Array(clip.itemCount) { i -> clip.getItemAt(i).uri }
            }
            result.data?.data != null -> arrayOf(result.data!!.data!!)
            pendingCameraUri != null -> arrayOf(pendingCameraUri!!)
            else -> null
        }
        pendingCameraUri = null
        callback?.onReceiveValue(uris)
    }

    private val cameraPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        launchFileChooser(granted)
    }

    private val storagePermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) pendingDownload?.invoke() else Toast.makeText(this, R.string.download_failed, Toast.LENGTH_SHORT).show()
        pendingDownload = null
    }

    private val scanLauncher = registerForActivityResult(ScanContract()) { result ->
        val content = result.contents
        if (!content.isNullOrBlank()) handleScanResult(content)
    }

    private val settingsLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == SettingsActivity.RESULT_SESSION_CLEARED) {
            resetAndReloadWebPages()
            updateProfileView()
        }
    }

    // ---------- 生命周期 ----------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        bindViews()
        setupToolbar()
        setupBottomNav()
        setupBackHandler()
        networkMonitor = NetworkMonitor(this, onAvailable = {
            runOnUiThread {
                val page = activeWebPage()
                if (page != null && page.errorView.isVisible) retryPage(page)
            }
        }, onLost = {})
        lastLoadedBase = AppPrefs.getServerUrl(this)
        switchTab(MainTab.HOME, forceReload = true)
    }

    private fun bindViews() {
        toolbar = findViewById(R.id.toolbar)
        tabContent = findViewById(R.id.tabContent)
        bottomNav = findViewById(R.id.bottomNav)
    }

    private fun setupToolbar() {
        toolbar.setOnMenuItemClickListener { item: MenuItem -> onMenuItem(item) }
        toolbar.setNavigationOnClickListener {
            activeWebPage()?.let { page -> if (page.webView.canGoBack()) page.webView.goBack() }
        }
    }

    private fun setupBottomNav() {
        bottomNav.setOnItemSelectedListener { item ->
            val tab = MainTab.fromMenuId(item.itemId) ?: return@setOnItemSelectedListener false
            if (tab != currentTab) switchTab(tab)
            true
        }
    }

    // ---------- 标签切换与页面管理 ----------
    private fun activeWebPage(): WebTabPage? = webPages[currentTab]

    private fun routeUrl(tab: MainTab): String {
        val base = AppPrefs.startUrl(this)
        val route = tab.route ?: return base
        return if (route.isEmpty()) base else base + route
    }

    private fun switchTab(tab: MainTab, forceReload: Boolean = false) {
        val previous = currentTab
        currentTab = tab
        if (bottomNav.selectedItemId != tab.menuId) bottomNav.selectedItemId = tab.menuId
        toolbar.title = getString(tab.titleRes)
        if (previous != tab) webPages[previous]?.webView?.onPause()
        tabContent.removeAllViews()
        val view: View = if (tab.isWeb) {
            val page = ensureWebPage(tab)
            // 其他标签已进入云枢业务页（说明会话有效），而本标签仍停留在过期登录页时，重新加载目标路由
            val otherLoggedIn = webPages.any { (key, p) ->
                key != tab && p.loadStarted && !p.isLoginPage && !p.webView.url.isNullOrBlank()
            }
            val staleLogin = page.loadStarted && page.isLoginPage && otherLoggedIn
            if (!page.loadStarted || forceReload || staleLogin) loadRoute(page)
            page.webView.onResume()
            page.root
        } else {
            val native = ensureNativeView(tab)
            if (tab == MainTab.PROFILE) updateProfileView()
            native
        }
        tabContent.addView(
            view,
            FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        )
        updateNavigationIcon()
    }

    private fun ensureWebPage(tab: MainTab): WebTabPage {
        webPages[tab]?.let { return it }
        val page = WebTabPage(this, tab)
        configureWebView(page)
        webPages[tab] = page
        return page
    }

    private fun ensureNativeView(tab: MainTab): View {
        nativeViews[tab]?.let { return it }
        val view = when (tab) {
            MainTab.PROFILE -> layoutInflater.inflate(R.layout.view_tab_profile, null, false).also { bindProfileView(it) }
            else -> layoutInflater.inflate(R.layout.view_tab_contacts, null, false)
        }
        nativeViews[tab] = view
        return view
    }

    private fun loadRoute(page: WebTabPage) {
        page.loadStarted = true
        page.firstPageFinished = false
        hideError(page)
        if (!networkMonitor.isOnline()) {
            showError(page, getString(R.string.error_network))
            return
        }
        page.webView.loadUrl(routeUrl(page.tab))
    }

    private fun retryPage(page: WebTabPage) {
        hideError(page)
        if (!networkMonitor.isOnline()) {
            showError(page, getString(R.string.error_network))
            return
        }
        val current = page.webView.url
        if (current.isNullOrBlank() || current.startsWith("about:")) loadRoute(page) else page.webView.loadUrl(current)
    }

    private fun showError(page: WebTabPage, message: String) {
        val now = System.currentTimeMillis()
        if (now - page.lastErrorTime < 300) return
        page.lastErrorTime = now
        page.progress.isVisible = false
        page.loadingView.isVisible = false
        page.errorView.isVisible = true
        page.errorTitle.setText(R.string.error_title)
        page.errorMessage.text = message
        page.errorIcon.setImageResource(if (!networkMonitor.isOnline()) R.drawable.ic_cloud_off else R.drawable.ic_error_outline)
    }

    private fun hideError(page: WebTabPage) {
        page.errorView.isVisible = false
        page.loadingView.isVisible = false
    }

    private fun updateNavigationIcon() {
        val page = activeWebPage()
        val canBack = page != null && page.webView.canGoBack()
        if (canBack) toolbar.setNavigationIcon(R.drawable.ic_arrow_back) else toolbar.navigationIcon = null
    }

    private fun updateSessionFromUrl(page: WebTabPage, url: String?) {
        if (url.isNullOrBlank()) return
        val host = try {
            Uri.parse(url).host
        } catch (e: Exception) {
            null
        }
        if (!AppPrefs.isTrustedHost(this, host)) return
        page.isLoginPage = url.contains("/login", ignoreCase = true)
        if (currentTab == MainTab.PROFILE) updateProfileView()
    }

    /** 会话状态推断（仅用于“我的”页展示，不作为任何权限依据）：任一标签进入非登录的云枢页面即视为已进入会话。 */
    private fun inferSessionState(): Boolean? {
        val pages = webPages.values
        if (pages.isEmpty()) return null
        val loaded = pages.filter { it.loadStarted && !it.webView.url.isNullOrBlank() }
        if (loaded.isNotEmpty()) return loaded.any { !it.isLoginPage }
        // 无已加载页面时：被重置为登录页（如刚退出登录）视为未登录，否则尚未检测
        return if (pages.any { it.isLoginPage }) false else null
    }

    private fun resetAndReloadWebPages() {
        webPages.values.forEach { page ->
            page.loadStarted = false
            page.firstPageFinished = false
            page.isLoginPage = true
            hideError(page)
        }
        val page = webPages[currentTab]
        if (page != null) loadRoute(page)
    }

    // ---------- 原生“我的”页 ----------
    private fun bindProfileView(view: View) {
        view.findViewById<View>(R.id.rowSettings).setOnClickListener {
            settingsLauncher.launch(Intent(this, SettingsActivity::class.java))
        }
        view.findViewById<View>(R.id.rowAbout).setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }
        view.findViewById<View>(R.id.rowClearCache).setOnClickListener { clearAllCaches() }
        view.findViewById<View>(R.id.rowLogout).setOnClickListener { confirmLogout() }
    }

    private fun updateProfileView() {
        val view = nativeViews[MainTab.PROFILE] ?: return
        view.findViewById<android.widget.TextView>(R.id.profileServer).text =
            getString(R.string.profile_server_prefix, AppPrefs.getServerUrl(this))
        val sessionText = when (inferSessionState()) {
            true -> R.string.profile_session_logged_in
            false -> R.string.profile_session_logged_out
            null -> R.string.profile_session_checking
        }
        view.findViewById<android.widget.TextView>(R.id.profileSession).setText(sessionText)
        view.findViewById<android.widget.TextView>(R.id.profileVersion).text =
            getString(R.string.profile_version_fmt, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)
    }

    private fun clearAllCaches() {
        try {
            WebView(this).clearCache(true)
            cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
        } catch (e: Exception) {
            Log.w(TAG, "clear cache failed", e)
        }
        Toast.makeText(this, R.string.cache_cleared, Toast.LENGTH_SHORT).show()
    }

    private fun confirmLogout() {
        AlertDialog.Builder(this)
            .setTitle(R.string.logout_confirm_title)
            .setMessage(R.string.clear_cookies_confirm)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.confirm) { _, _ ->
                clearSession()
                Toast.makeText(this, R.string.logout_done, Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun clearSession() {
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        } catch (e: Exception) {
            Log.w(TAG, "clear session failed", e)
        }
        resetAndReloadWebPages()
        updateProfileView()
    }

    // ---------- WebView 配置（逐标签） ----------
    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView(page: WebTabPage) {
        val webView = page.webView
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        val settings: WebSettings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = true
        settings.setSupportZoom(false)
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.useWideViewPort = true
        settings.loadWithOverviewMode = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        settings.javaScriptCanOpenWindowsAutomatically = true
        settings.setSupportMultipleWindows(false)
        settings.cacheMode = WebSettings.LOAD_DEFAULT
        settings.mediaPlaybackRequiresUserGesture = true
        // 追加应用标识，便于服务端日志区分；不伪造钉钉/企微 UA。
        settings.userAgentString = settings.userAgentString + " QuanlianOffice/" + BuildConfig.VERSION_NAME

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, false)
        }

        page.swipeRefresh.setColorSchemeResources(R.color.brand_primary)
        page.swipeRefresh.setOnRefreshListener {
            if (page.errorView.isVisible) {
                retryPage(page)
            } else {
                webView.reload()
                page.swipeRefresh.postDelayed({ page.swipeRefresh.isRefreshing = false }, 1500)
            }
        }
        webView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            page.swipeRefresh.isEnabled = scrollY <= 0
        }
        page.retryButton.setOnClickListener { retryPage(page) }

        webView.addJavascriptInterface(DownloadBridge(page), "QuanlianDownload")
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            handleDownload(url, userAgent, contentDisposition, mimeType)
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return handleUri(page, request.url)
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!page.firstPageFinished) {
                    page.loadingView.isVisible = true
                    page.loadingText.setText(R.string.loading)
                    page.timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                    val timeout = Runnable {
                        if (!page.firstPageFinished && page.tab == currentTab) {
                            showError(page, getString(R.string.error_load_timeout))
                        }
                    }
                    page.timeoutRunnable = timeout
                    mainHandler.postDelayed(timeout, LOAD_TIMEOUT_MS)
                }
                page.progress.isVisible = true
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                page.firstPageFinished = true
                page.timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
                page.loadingView.isVisible = false
                page.progress.isVisible = false
                page.swipeRefresh.isRefreshing = false
                updateSessionFromUrl(page, url)
                if (page.tab == currentTab) updateNavigationIcon()
                injectWebViewCompatShim(view)
                injectBlobDownloadShim(view)
            }

            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                super.doUpdateVisitedHistory(view, url, isReload)
                updateSessionFromUrl(page, url)
                if (page.tab == currentTab) updateNavigationIcon()
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    showError(page, getString(R.string.error_generic) + "\n" + getString(R.string.error_detail, error.description?.toString() ?: ""))
                }
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request.isForMainFrame && errorResponse.statusCode >= 500) {
                    showError(page, getString(R.string.error_generic) + "\nHTTP " + errorResponse.statusCode)
                }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                // 严格证书校验：任何证书异常都终止加载，不做 bypass。
                handler.cancel()
                showError(page, getString(R.string.error_detail, "SSL 证书校验失败"))
            }

            override fun onRenderProcessGone(view: WebView, detail: android.webkit.RenderProcessGoneDetail): Boolean {
                Log.w(TAG, "WebView render process gone, didCrash=" + detail.didCrash())
                Toast.makeText(this@MainActivity, R.string.error_generic, Toast.LENGTH_LONG).show()
                recreate()
                return true
            }
        }
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                page.progress.progress = newProgress
                if (newProgress >= 100) page.progress.isVisible = false
            }

            override fun onShowFileChooser(webView: WebView, filePathCallback: ValueCallback<Array<Uri>>, fileChooserParams: FileChooserParams): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback
                chooserPage = page
                pendingChooserParams = fileChooserParams
                val hasCamera = ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (!hasCamera) {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                } else {
                    launchFileChooser(true)
                }
                return true
            }

            override fun onPermissionRequest(request: android.webkit.PermissionRequest) {
                val host = request.origin?.host
                val trusted = AppPrefs.isTrustedHost(this@MainActivity, host)
                val cameraGranted = ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                if (trusted && cameraGranted) {
                    val allowed = request.resources.filter { it == android.webkit.PermissionRequest.RESOURCE_VIDEO_CAPTURE }.toTypedArray()
                    if (allowed.isNotEmpty()) request.grant(allowed) else request.deny()
                } else {
                    request.deny()
                }
            }
        }
    }

    private fun launchFileChooser(cameraAllowed: Boolean) {
        if (chooserPage == null) return
        val params = pendingChooserParams
        val mimeTypes = params?.acceptTypes?.filter { it.isNotBlank() } ?: emptyList()
        val content = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            if (mimeTypes.isNotEmpty() && mimeTypes.none { it == "*/*" }) {
                putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes.toTypedArray())
            }
            if (params?.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            }
        }
        val chooser = Intent.createChooser(content, getString(R.string.file_chooser_title))
        if (cameraAllowed) {
            try {
                val dir = File(externalCacheDir ?: cacheDir, "camera").apply { mkdirs() }
                val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
                pendingCameraUri = uri
                val camera = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    putExtra(MediaStore.EXTRA_OUTPUT, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                }
                chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(camera))
            } catch (e: Exception) {
                Log.w(TAG, "camera intent unavailable", e)
                pendingCameraUri = null
            }
        }
        try {
            fileChooserLauncher.launch(chooser)
        } catch (e: ActivityNotFoundException) {
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
            chooserPage = null
        }
    }

    // ---------- URL 处理与安全边界 ----------
    /** @return true 表示由本方法处理（不交给 WebView 加载）。 */
    private fun handleUri(page: WebTabPage, uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return true
        return when (scheme) {
            "https" -> {
                if (AppPrefs.isTrustedHost(this, uri.host)) {
                    false // 可信域名：WebView 内加载
                } else {
                    openExternal(uri)
                    true
                }
            }
            "http" -> {
                // 禁止明文 HTTP：可信域名升级为 HTTPS 重新加载；其他域名不加载
                if (AppPrefs.isTrustedHost(this, uri.host)) {
                    val upgraded = uri.buildUpon().scheme("https").build()
                    page.webView.loadUrl(upgraded.toString())
                } else {
                    Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show()
                }
                true
            }
            "tel", "mailto", "sms", "geo" -> {
                openExternal(uri)
                true
            }
            "intent", "file", "content", "javascript", "data", "blob" -> true // 一律拦截
            else -> {
                // 第三方 App scheme（如 weixin://、dingtalk://）尝试交给系统处理
                openExternal(uri)
                true
            }
        }
    }

    private fun openExternal(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchScan() {
        val options = ScanOptions()
            .setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
            .setCaptureActivity(ScanActivity::class.java)
            .setPrompt(getString(R.string.scan_hint))
            .setBeepEnabled(false)
            .setOrientationLocked(false)
            .addExtra("SHOW_MISSING_CAMERA_PERMISSION_DIALOG", true)
            .addExtra("MISSING_CAMERA_PERMISSION_DIALOG_MESSAGE", getString(R.string.scan_camera_permission_message))
        scanLauncher.launch(options)
    }

    private fun handleScanResult(content: String) {
        val page = activeWebPage() ?: run {
            switchTab(MainTab.HOME)
            webPages[MainTab.HOME]
        } ?: return
        val uri = try { Uri.parse(content) } catch (e: Exception) { null }
        val scheme = uri?.scheme?.lowercase()
        if (uri != null && (scheme == "https" || scheme == "http") && AppPrefs.isTrustedHost(this, uri.host)) {
            val target = if (scheme == "http") uri.buildUpon().scheme("https").build() else uri
            Log.i(TAG, "scan result accepted, loading trusted host=" + uri.host)
            page.webView.loadUrl(target.toString())
        } else {
            Log.i(TAG, "scan result rejected: untrusted or non-http(s) content")
            AlertDialog.Builder(this)
                .setTitle(R.string.scan_title)
                .setMessage(getString(R.string.scan_result_untrusted, content.take(200)))
                .setPositiveButton(R.string.confirm, null)
                .show()
        }
    }

    // ---------- 下载 ----------
    private fun handleDownload(url: String, userAgent: String, contentDisposition: String?, mimeType: String?) {
        if (!url.startsWith("http://", true) && !url.startsWith("https://", true)) {
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_SHORT).show()
            return
        }
        val uri = Uri.parse(url)
        if (!AppPrefs.isTrustedHost(this, uri.host)) {
            Toast.makeText(this, R.string.download_failed, Toast.LENGTH_SHORT).show()
            return
        }
        val action = {
            try {
                val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                val request = DownloadManager.Request(uri).apply {
                    setMimeType(mimeType)
                    addRequestHeader("User-Agent", userAgent)
                    CookieManager.getInstance().getCookie(url)?.let { addRequestHeader("Cookie", it) }
                    setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    setTitle(fileName)
                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                }
                dm.enqueue(request)
                Toast.makeText(this, R.string.download_started, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.w(TAG, "download failed", e)
                Toast.makeText(this, R.string.download_failed, Toast.LENGTH_SHORT).show()
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingDownload = action
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            action()
        }
    }

    /**
     * 仅暴露“保存用户主动触发的 blob 下载”能力，不提供任何读取/执行/认证相关方法。
     * 调用前校验发起页面域名必须为可信域名，并限制单文件大小。
     */
    private inner class DownloadBridge(private val page: WebTabPage) {
        @JavascriptInterface
        fun saveBase64(fileName: String, mimeType: String, base64: String) {
            runOnUiThread {
                try {
                    val host = Uri.parse(page.webView.url ?: "").host
                    if (!AppPrefs.isTrustedHost(this@MainActivity, host)) return@runOnUiThread
                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                    if (bytes.size > MAX_BRIDGE_DOWNLOAD_BYTES) {
                        Toast.makeText(this@MainActivity, R.string.download_failed, Toast.LENGTH_SHORT).show()
                        return@runOnUiThread
                    }
                    val safeName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "download_${System.currentTimeMillis()}" }
                    val mime = mimeType.ifBlank { "application/octet-stream" }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val values = ContentValues().apply {
                            put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                            put(MediaStore.Downloads.MIME_TYPE, mime)
                            put(MediaStore.Downloads.IS_PENDING, 1)
                        }
                        val resolver = contentResolver
                        val item = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        if (item != null) {
                            resolver.openOutputStream(item)?.use { it.write(bytes) }
                            values.clear()
                            values.put(MediaStore.Downloads.IS_PENDING, 0)
                            resolver.update(item, values, null, null)
                            Toast.makeText(this@MainActivity, R.string.download_complete, Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).apply { mkdirs() }
                        val out = File(dir, safeName)
                        FileOutputStream(out).use { it.write(bytes) }
                        Toast.makeText(this@MainActivity, R.string.download_complete, Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "bridge save failed", e)
                    Toast.makeText(this@MainActivity, R.string.download_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /** WebView 兼容脚本（viewport 兜底 + 屏蔽图片/链接长按菜单），幂等注入，不修改服务器资源。 */
    private fun injectWebViewCompatShim(view: WebView) {
        val js = "(function(){" +
            "if(window.__qlCompatHooked)return;window.__qlCompatHooked=true;" +
            "var vp=document.querySelector('meta[name=viewport]');" +
            "if(!vp){vp=document.createElement('meta');vp.name='viewport';" +
            "vp.content='width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no';" +
            "document.head&&document.head.appendChild(vp);}" +
            "document.addEventListener('contextmenu',function(e){" +
            "var t=e.target;if(t&&(t.tagName==='IMG'||t.tagName==='A')){e.preventDefault();}});" +
            "})();"
        view.evaluateJavascript(js, null)
    }

    /** 拦截 blob: 下载点击，转为原生保存（受 DownloadBridge 域名校验与大小限制保护）。 */
    private fun injectBlobDownloadShim(view: WebView) {
        val js = "(function(){" +
            "if(window.__qlDownloadHooked)return;window.__qlDownloadHooked=true;" +
            "document.addEventListener('click',function(e){" +
            "var a=e.target&&e.target.closest?e.target.closest('a[download]'):null;if(!a)return;" +
            "var href=a.href||'';if(href.indexOf('blob:')!==0)return;" +
            "e.preventDefault();e.stopPropagation();" +
            "fetch(href).then(function(r){return r.blob()}).then(function(b){" +
            "if(b.size>20971520){return;}" +
            "var fr=new FileReader();fr.onload=function(){var s=String(fr.result);var i=s.indexOf(',');" +
            "if(window.QuanlianDownload&&i>0){window.QuanlianDownload.saveBase64(a.download||('download_'+Date.now()),b.type||'application/octet-stream',s.substring(i+1));}};" +
            "fr.readAsDataURL(b);}).catch(function(){});" +
            "},true);})();"
        view.evaluateJavascript(js, null)
    }

    // ---------- 顶部菜单 ----------
    private fun onMenuItem(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_refresh -> {
                activeWebPage()?.let { page -> if (page.errorView.isVisible) retryPage(page) else page.webView.reload() }
                true
            }
            R.id.action_scan -> {
                launchScan()
                true
            }
            R.id.action_settings -> {
                settingsLauncher.launch(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.action_about -> {
                startActivity(Intent(this, AboutActivity::class.java))
                true
            }
            else -> false
        }
    }

    // ---------- 返回键 ----------
    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val page = activeWebPage()
                if (page != null && page.webView.canGoBack()) {
                    page.webView.goBack()
                    return
                }
                if (currentTab != MainTab.HOME) {
                    switchTab(MainTab.HOME)
                    return
                }
                val now = System.currentTimeMillis()
                if (now - lastBackPressTime < 2000) {
                    finish()
                } else {
                    lastBackPressTime = now
                    Toast.makeText(this@MainActivity, R.string.double_press_exit, Toast.LENGTH_SHORT).show()
                }
            }
        })
    }

    // ---------- 生命周期 ----------
    override fun onStart() {
        super.onStart()
        networkMonitor.start()
    }

    override fun onStop() {
        networkMonitor.stop()
        super.onStop()
    }

    override fun onPause() {
        activeWebPage()?.webView?.onPause()
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        activeWebPage()?.webView?.onResume()
        // 设置页修改服务器地址后返回：重置所有网页标签并重新加载入口
        val currentBase = AppPrefs.getServerUrl(this)
        if (currentBase != lastLoadedBase) {
            lastLoadedBase = currentBase
            webPages.values.forEach {
                it.loadStarted = false
                it.firstPageFinished = false
                it.isLoginPage = false
            }
            if (currentTab.isWeb) switchTab(currentTab, forceReload = true) else updateProfileView()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        webPages.values.forEach { page ->
            try {
                page.webView.removeJavascriptInterface("QuanlianDownload")
                page.webView.stopLoading()
                page.webView.destroy()
            } catch (e: Exception) {
                // 忽略销毁阶段异常
            }
        }
        webPages.clear()
        super.onDestroy()
    }
}

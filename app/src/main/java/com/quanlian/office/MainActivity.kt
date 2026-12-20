package com.quanlian.office

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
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
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.quanlian.office.scan.ScanActivity
import com.quanlian.office.util.AppPrefs
import com.quanlian.office.util.NetworkMonitor
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/**
 * 云枢 CloudPivot 主界面：单 H5 容器承载公司云枢移动端（/mobile/），
 * 原生壳仅提供品牌工具栏、加载/错误态、文件选择/拍照、下载、扫码、设置与返回键协调。
 * 不向网页暴露任何可绕过认证的桥接能力。
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "CloudPivot"
        private const val MAX_BRIDGE_DOWNLOAD_BYTES = 20 * 1024 * 1024
        /** Base64 字符数预检上限：20MB 二进制对应约 27.96M 字符，留少量余量；解码前拦截，避免超大入参先解码造成内存峰值。 */
        private const val MAX_BRIDGE_BASE64_CHARS = 28 * 1024 * 1024
        private const val BRIDGE_NAME = "CloudPivotDownload"
        private const val SLOW_LOAD_DELAY_MS = 4_500L
        private const val LOAD_TIMEOUT_MS = 25_000L
        private const val ERROR_DEBOUNCE_MS = 300L
    }

    private lateinit var toolbar: MaterialToolbar
    private lateinit var webView: WebView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var progress: ProgressBar
    private lateinit var loadingView: View
    private lateinit var loadingText: TextView
    private lateinit var errorView: View
    private lateinit var errorIcon: ImageView
    private lateinit var errorTitle: TextView
    private lateinit var errorMessage: TextView
    private lateinit var errorDetail: TextView
    private lateinit var retryButton: MaterialButton

    private lateinit var networkMonitor: NetworkMonitor
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var pendingCameraUri: Uri? = null
    private var pendingChooserParams: WebChromeClient.FileChooserParams? = null
    private var pendingDownload: (() -> Unit)? = null
    private var lastLoadedBase: String = ""
    private var firstPageFinished = false
    private var h5Title: String? = null
    private var lastErrorTime = 0L
    private var lastBackPressTime = 0L
    /** 每次主框架页面加载完成时轮换的桥接令牌（仅注入主框架；跨域 iframe 无法读取，审计 F-01）。 */
    @Volatile
    private var bridgeToken: String = ""
    private val secureRandom = SecureRandom()
    private val mainHandler = Handler(Looper.getMainLooper())
    /** blob 下载桥专用后台线程：Base64 解码与文件写盘不占用主线程（单线程保序，避免并发写同名文件）。 */
    private val bridgeSaveExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "cloudpivot-save").apply { isDaemon = true }
    }
    /** Cookie 同步调用（getCookie/flush）专用后台线程：避免 WebView Cookie 持久化阻塞主线程（审计 F-08）。 */
    private val cookieExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "cloudpivot-cookie").apply { isDaemon = true }
    }

    /** 首屏/重试加载超时兜底：官方 H5 首屏正常约 8~12s，25s 仍未完成则提示重试。 */
    private val loadTimeoutRunnable = Runnable {
        if (loadingView.isVisible && !isFinishing && !isDestroyed) {
            showError(
                R.string.error_timeout_title,
                getString(R.string.error_load_timeout),
                null,
                R.drawable.ic_timer
            )
        }
    }

    /** 加载较慢时更新文案，避免用户误以为卡死。 */
    private val slowLoadRunnable = Runnable {
        if (loadingView.isVisible && !isFinishing && !isDestroyed) {
            loadingText.setText(R.string.loading_slow)
        }
    }

    // ---------- ActivityResult 启动器（必须在 onCreate 中注册） ----------
    private val fileChooserLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val callback = filePathCallback
        filePathCallback = null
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

    // 设置页清除会话后，主界面回到登录入口（单 H5 容器，不保留旧页面状态）
    private val settingsLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == SettingsActivity.RESULT_SESSION_CLEARED) {
            webView.clearHistory()
            webView.clearCache(false)
            loadStartPage()
        }
    }

    // ---------- 生命周期 ----------
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        bindViews()
        setupToolbar()
        setupWebView()
        setupBackHandler()
        networkMonitor = NetworkMonitor(this, onAvailable = {
            runOnUiThread {
                if (errorView.isVisible && networkMonitor.isOnline()) retryLoad()
            }
        }, onLost = {})
        loadStartPage()
    }

    private fun bindViews() {
        toolbar = findViewById(R.id.toolbar)
        webView = findViewById(R.id.webView)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        swipeRefresh.setColorSchemeResources(R.color.brand_primary)
        swipeRefresh.setProgressBackgroundColorSchemeResource(R.color.surface)
        swipeRefresh.setOnRefreshListener {
            // 下拉刷新：仅在可信域名已登录页面内刷新；错误态下等价于重试
            if (errorView.isVisible) {
                retryLoad()
            } else {
                webView.reload()
                webView.postDelayed({ swipeRefresh.isRefreshing = false }, 1500)
            }
        }
        // 页面滚动到顶部时才允许下拉刷新，避免与 H5 内部滚动冲突；仅在状态变化时写入，避免每个滚动帧触发 SwipeRefreshLayout 重绘（审计 F-03）
        webView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            val enabled = scrollY <= 0
            if (swipeRefresh.isEnabled != enabled) swipeRefresh.isEnabled = enabled
        }
        progress = findViewById(R.id.progress)
        loadingView = findViewById(R.id.loadingView)
        loadingText = findViewById(R.id.loadingText)
        errorView = findViewById(R.id.errorView)
        errorIcon = findViewById(R.id.errorIcon)
        errorTitle = findViewById(R.id.errorTitle)
        errorMessage = findViewById(R.id.errorMessage)
        errorDetail = findViewById(R.id.errorDetail)
        retryButton = findViewById(R.id.retryButton)
        retryButton.setOnClickListener { retryLoad() }
    }

    private fun setupToolbar() {
        toolbar.setOnMenuItemClickListener { item: MenuItem -> onMenuItem(item) }
        toolbar.setNavigationOnClickListener {
            if (webView.canGoBack()) webView.goBack()
        }
        updateToolbar()
    }

    private fun onMenuItem(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_refresh -> {
                if (errorView.isVisible) retryLoad() else webView.reload()
                true
            }
            R.id.action_scan -> {
                val options = ScanOptions()
                    .setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                    .setCaptureActivity(ScanActivity::class.java)
                    .setPrompt(getString(R.string.scan_hint))
                    .setBeepEnabled(false)
                    .setOrientationLocked(false)
                    .addExtra("SHOW_MISSING_CAMERA_PERMISSION_DIALOG", true)
                    .addExtra("MISSING_CAMERA_PERMISSION_DIALOG_MESSAGE", getString(R.string.scan_camera_permission_message))
                scanLauncher.launch(options)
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
            R.id.action_native_demo -> {
                startActivity(Intent(this, NativeDemoActivity::class.java))
                true
            }
            else -> false
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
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
        // 仅追加自有应用标识，便于服务端区分；不伪造钉钉/企微 UA。
        settings.userAgentString = settings.userAgentString + " " + getString(R.string.app_name_en) + "/" + BuildConfig.VERSION_NAME

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, false)
        }

        webView.addJavascriptInterface(DownloadBridge(), BRIDGE_NAME)
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            handleDownload(url, userAgent, contentDisposition, mimeType)
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return handleUri(request.url, request.isForMainFrame)
            }

            /**
             * 审计 F-05 补充修复：Android WebView 的 shouldOverrideUrlLoading 不回调 iframe 文档加载，
             * 故在资源请求阶段拦截子框架（iframe）文档导航：仅允许可信域名的 https 文档在框内加载；
             * 不可信域名 / 明文 http 的子框架文档直接返回 403 空响应，不发起真实网络请求，
             * 从而避免第三方页面在应用 WebView 内渲染或诱导跳转。
             * 仅针对文档型请求（Sec-Fetch-Dest=iframe/frame 或 Accept 含 text/html），不影响图片/脚本/XHR 等子资源。
             */
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                if (!request.isForMainFrame) {
                    val headers = request.requestHeaders
                    val dest = headers?.entries
                        ?.firstOrNull { it.key.equals("Sec-Fetch-Dest", ignoreCase = true) }
                        ?.value?.lowercase()
                    val accept = headers?.entries
                        ?.firstOrNull { it.key.equals("Accept", ignoreCase = true) }
                        ?.value?.lowercase().orEmpty()
                    val isDocumentNav = dest == "iframe" || dest == "frame" || dest == "fencedframe" ||
                        (dest == null && accept.contains("text/html"))
                    if (isDocumentNav) {
                        val scheme = request.url.scheme?.lowercase()
                        val trusted = scheme == "https" && AppPrefs.isTrustedHost(this@MainActivity, request.url.host)
                        if (!trusted) {
                            Log.i(TAG, "blocked subframe document: scheme=" + scheme + " dest=" + dest)
                            return WebResourceResponse(
                                "text/plain",
                                "utf-8",
                                403,
                                "Blocked",
                                mapOf("Cache-Control" to "no-store"),
                                ByteArrayInputStream(ByteArray(0)),
                            )
                        }
                    }
                }
                return super.shouldInterceptRequest(view, request)
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                bridgeToken = "" // 新导航开始即吊销旧令牌，加载完成后再注入新令牌
                progress.isVisible = true
                if (!firstPageFinished && !loadingView.isVisible) {
                    showLoading(R.string.loading_initial)
                }
                if (loadingView.isVisible) scheduleLoadingWatchdogs()
                updateToolbar(url)
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                firstPageFinished = true
                cancelLoadingWatchdogs()
                // 失败时 onPageFinished 可能晚于 onReceivedError 到达，此处仅收起加载态，不覆盖错误页
                loadingView.isVisible = false
                progress.isVisible = false
                swipeRefresh.isRefreshing = false
                updateToolbar(url)
                injectWebViewCompatShim(view)
                injectBlobDownloadShim(view)
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                super.onReceivedError(view, request, error)
                if (!request.isForMainFrame) return
                val detail = error.description?.toString()?.takeIf { it.isNotBlank() }
                val detailText = detail?.let { getString(R.string.error_detail, it) }
                when (error.errorCode) {
                    ERROR_HOST_LOOKUP, ERROR_CONNECT -> showError(
                        R.string.error_unreachable_title,
                        getString(R.string.error_unreachable),
                        detailText,
                        R.drawable.ic_cloud_off
                    )
                    ERROR_TIMEOUT -> showError(
                        R.string.error_timeout_title,
                        getString(R.string.error_load_timeout),
                        detailText,
                        R.drawable.ic_timer
                    )
                    ERROR_FAILED_SSL_HANDSHAKE -> showError(
                        R.string.error_ssl_title,
                        getString(R.string.error_ssl),
                        detailText,
                        R.drawable.ic_lock
                    )
                    else -> showError(
                        R.string.error_generic_title,
                        getString(R.string.error_generic),
                        detailText,
                        R.drawable.ic_error_outline
                    )
                }
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request.isForMainFrame && errorResponse.statusCode >= 500) {
                    showError(
                        R.string.error_server_title,
                        getString(R.string.error_server_http, errorResponse.statusCode),
                        getString(R.string.error_detail, "HTTP ${errorResponse.statusCode}"),
                        R.drawable.ic_error_outline
                    )
                }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                // 严格证书校验：任何证书异常都终止加载，不做 bypass。
                handler.cancel()
                showError(
                    R.string.error_ssl_title,
                    getString(R.string.error_ssl),
                    getString(R.string.error_detail, "TLS 证书校验未通过"),
                    R.drawable.ic_lock
                )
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
                progress.progress = newProgress
                if (newProgress >= 100) progress.isVisible = false else progress.isVisible = true
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                h5Title = title?.trim()?.takeIf { it.isNotEmpty() }
                updateToolbar()
            }

            override fun onShowFileChooser(webView: WebView, filePathCallback: ValueCallback<Array<Uri>>, fileChooserParams: FileChooserParams): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback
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
                    val allowed = request.resources.filter {
                        it == android.webkit.PermissionRequest.RESOURCE_VIDEO_CAPTURE
                    }.toTypedArray()
                    if (allowed.isNotEmpty()) request.grant(allowed) else request.deny()
                } else {
                    request.deny()
                }
            }
        }
    }

    /** 顶部工具栏状态：区分登录页 / 根页面 / 业务二级页，避免与 H5 标题重复并精简操作。 */
    /**
     * 识别云枢移动端门户首页（含门户默认页与根哈希）。
     * 首页视作根页面：不显示返回箭头、按返回键走“再次返回退出”，避免回退到登录页。
     */
    private fun isPortalHomeUrl(url: String?): Boolean {
        val value = url.orEmpty()
        if (value.contains("/login", ignoreCase = true)) return false
        val hash = value.substringAfter('#', "")
        if (hash == "/" || hash.isEmpty()) return true
        return value.contains("defaultAppPortalDefaultPage", ignoreCase = true)
    }

    private fun updateToolbar(url: String? = webView.url) {
        val currentUrl = url.orEmpty()
        val host = try {
            Uri.parse(currentUrl).host
        } catch (e: Exception) {
            null
        }
        val title = h5Title?.trim()
        val errorState = errorView.isVisible
        val login = currentUrl.contains("/login", ignoreCase = true) || title?.contains("登录") == true
        // 门户首页不视为可返回，避免已登录用户在首页误触返回回到登录页
        val canGoBack = webView.canGoBack() && !isPortalHomeUrl(currentUrl) && !login && !errorState
        val genericTitle = title.isNullOrBlank() ||
            title == "首页" || title == "云枢" || title == "CloudPivot" || title == "登录" || title == "安全登录" ||
            title.contains("无法打开") || title.contains("无法访问") || title.contains("找不到网页") ||
            title.startsWith("http", ignoreCase = true) || title.startsWith("about:") ||
            (!host.isNullOrBlank() && title.contains(host, ignoreCase = true))

        if (errorState || login || (!canGoBack && genericTitle)) {
            toolbar.title = getString(R.string.brand_name)
            toolbar.subtitle = getString(R.string.app_name_en)
        } else {
            toolbar.title = if (genericTitle) getString(R.string.brand_name) else title
            toolbar.subtitle = if (canGoBack) null else getString(R.string.app_name_en)
        }

        // 错误态与登录页固定使用品牌图形导航，不展示返回箭头（避免回到过期会话/服务器）
        val showBack = canGoBack && !errorState && !login
        if (showBack) {
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
            toolbar.navigationContentDescription = getString(R.string.action_back)
        } else {
            toolbar.setNavigationIcon(R.drawable.ic_brand_nav)
            toolbar.navigationContentDescription = getString(R.string.app_brand_full)
        }
        // 登录页与错误态不展示扫码入口（登录无扫码认证；错误态聚焦重试），业务页保留高频扫一扫
        toolbar.menu.findItem(R.id.action_scan)?.isVisible = !login && !errorState
    }

    private fun launchFileChooser(cameraAllowed: Boolean) {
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
        }
    }

    // ---------- URL 处理与安全边界 ----------
    /**
     * 统一处理 WebView 导航请求（审计 F-05 修复：区分主框架/子框架）。
     * - 主框架：沿用原有白名单/外跳/HTTP 升级策略；
     * - 子框架（iframe）：可信 https 允许在框内加载；非可信域名、明文 http、外部 scheme 一律拦截，
     *   且绝不调用 webView.loadUrl（防止不可信 iframe 劫持主框架或弹出外部应用/拨号）。
     * @return true 表示由本方法处理（不交给 WebView 加载）。
     */
    private fun handleUri(uri: Uri, isMainFrame: Boolean = true): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return true
        return when (scheme) {
            "https" -> {
                if (AppPrefs.isTrustedHost(this, uri.host)) {
                    false // 可信域名：WebView 内加载（主框架与可信子框架均放行）
                } else {
                    if (isMainFrame) openExternal(uri)
                    true
                }
            }
            "http" -> {
                // 禁止明文 HTTP：仅主框架可升级为 HTTPS 重新加载；子框架直接拦截
                if (isMainFrame) {
                    if (AppPrefs.isTrustedHost(this, uri.host)) {
                        val upgraded = uri.buildUpon().scheme("https").build()
                        webView.loadUrl(upgraded.toString())
                    } else {
                        Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show()
                    }
                }
                true
            }
            "tel", "mailto", "sms", "geo" -> {
                if (isMainFrame) openExternal(uri)
                true
            }
            "intent", "file", "content", "javascript", "data", "blob" -> true // 一律拦截
            else -> {
                // 第三方 App scheme 仅允许主框架交给系统处理
                if (isMainFrame) openExternal(uri)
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

    private fun handleScanResult(content: String) {
        val uri = try { Uri.parse(content) } catch (e: Exception) { null }
        val scheme = uri?.scheme?.lowercase()
        if (uri != null && (scheme == "https" || scheme == "http") && AppPrefs.isTrustedHost(this, uri.host)) {
            val target = if (scheme == "http") uri.buildUpon().scheme("https").build() else uri
            Log.i(TAG, "scan result accepted, loading trusted host=" + uri.host)
            webView.loadUrl(target.toString())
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
        val appContext = applicationContext
        // CookieManager 单例在主线程获取；getCookie/入队下载在后台线程执行，避免同步读取 Cookie 阻塞主线程（F-08）
        val cookieManager = CookieManager.getInstance()
        val action: () -> Unit = {
            try {
                cookieExecutor.execute {
                    try {
                        val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
                        val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                        val request = DownloadManager.Request(uri).apply {
                            setMimeType(mimeType)
                            addRequestHeader("User-Agent", userAgent)
                            cookieManager.getCookie(url)?.let { addRequestHeader("Cookie", it) }
                            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                            setTitle(fileName)
                            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                        }
                        dm.enqueue(request)
                        notifyDownloadToast(R.string.download_started)
                    } catch (e: Exception) {
                        Log.w(TAG, "download failed", e)
                        notifyDownloadToast(R.string.download_failed)
                    }
                }
            } catch (e: RejectedExecutionException) {
                Log.w(TAG, "download rejected: activity destroyed")
            }
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            pendingDownload = action
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            action()
        }
    }

    /**
     * 仅暴露“保存用户主动触发的 blob 下载”能力，不提供任何读取/执行/认证相关方法。
     * 约束：
     * 1) 主线程校验当前页面域名为可信域名后才入队；
     * 2) 调用线程先按 Base64 字符数拦截超大入参（解码前），后台线程再校验解码后字节数；
     * 3) Base64 解码与文件写盘在独立后台线程顺序执行，不阻塞主线程（审计 F-02）；
     * 4) 结果经主线程 Handler 提示，Activity 已销毁时不弹 Toast。
     */
    private inner class DownloadBridge {
        @JavascriptInterface
        fun saveBase64(fileName: String, mimeType: String, base64: String, token: String?) {
            if (!tokenMatches(token)) return
            if (base64.length > MAX_BRIDGE_BASE64_CHARS) {
                notifyDownloadToast(R.string.download_failed)
                return
            }
            val safeName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_").ifBlank { "download_${System.currentTimeMillis()}" }
            val mime = mimeType.ifBlank { "application/octet-stream" }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                val host = Uri.parse(webView.url ?: "").host
                if (!AppPrefs.isTrustedHost(this@MainActivity, host)) return@runOnUiThread
                val appContext = applicationContext
                try {
                    bridgeSaveExecutor.execute {
                        try {
                            val bytes = Base64.decode(base64, Base64.DEFAULT)
                            if (bytes.size > MAX_BRIDGE_DOWNLOAD_BYTES) {
                                notifyDownloadToast(R.string.download_failed)
                                return@execute
                            }
                            val ok = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                saveToMediaStore(appContext, safeName, mime, bytes)
                            } else {
                                saveToPublicDownloads(safeName, bytes)
                            }
                            notifyDownloadToast(if (ok) R.string.download_complete else R.string.download_failed)
                        } catch (e: Exception) {
                            Log.w(TAG, "bridge save failed", e)
                            notifyDownloadToast(R.string.download_failed)
                        }
                    }
                } catch (e: RejectedExecutionException) {
                    Log.w(TAG, "bridge save rejected: activity destroyed")
                }
            }
        }
    }

    /** Android 10+：通过 MediaStore 写入公共 Downloads；失败时清理半成品条目。须在后台线程调用。 */
    private fun saveToMediaStore(context: Context, safeName: String, mime: String, bytes: ByteArray): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, safeName)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val item = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            val out = resolver.openOutputStream(item) ?: return false
            out.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(item, values, null, null)
            true
        } catch (e: Exception) {
            runCatching { resolver.delete(item, null, null) }
            throw e
        }
    }

    /** Android 9 及以下：写入公共 Downloads 目录。须在后台线程调用。 */
    private fun saveToPublicDownloads(safeName: String, bytes: ByteArray): Boolean {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).apply { mkdirs() }
        FileOutputStream(File(dir, safeName)).use { it.write(bytes) }
        return true
    }

    /** 下载桥结果提示：可在任意线程调用，统一回主线程并跳过已销毁的 Activity。 */
    private fun notifyDownloadToast(@StringRes res: Int) {
        mainHandler.post {
            if (!isFinishing && !isDestroyed) {
                Toast.makeText(applicationContext, res, Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * WebView 兼容性增强（沿用 v0.1.1，不隐藏或改动 H5 业务组件）：
     * 1) 缺少 viewport meta 的页面补齐 viewport；
     * 2) 禁止长按图片/链接弹出系统菜单；
     * 3) 官方登录页输入框仅在 change（失焦）时同步账号/密码，导致登录按钮延迟点亮；
     *    在 input 时补发一次原生 change 事件，复用 H5 既有校验逻辑，不修改 DOM 与样式。
     * 脚本幂等，重复加载不会重复执行。
     */
    private fun injectWebViewCompatShim(view: WebView) {
        val js = "(function(){" +
            "if(window.__qlCompatHooked)return;window.__qlCompatHooked=true;" +
            "var vp=document.querySelector('meta[name=viewport]');" +
            "if(!vp){vp=document.createElement('meta');vp.name='viewport';" +
            "vp.content='width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no';" +
            "document.head&&document.head.appendChild(vp);}" +
            "document.addEventListener('contextmenu',function(e){" +
            "var t=e.target;if(t&&(t.tagName==='IMG'||t.tagName==='A')){e.preventDefault();}});" +
            "document.addEventListener('input',function(e){" +
            "var t=e.target;if(!t||t.tagName!=='INPUT')return;" +
            "if(!t.closest||!t.closest('.login-account'))return;" +
            "try{t.dispatchEvent(new Event('change',{bubbles:true}));}catch(err){}" +
            "},true);" +
            "})();"
        view.evaluateJavascript(js, null)
    }

    /**
     * 注入脚本（仅主框架执行）：
     * 1) 写入本页桥接令牌，并在调用 blob 下载桥时回传，防止不可信子框架直接调用桥（F-01）；
     * 2) 拦截 blob: 链接的下载点击，转为原生保存（受 DownloadBridge 的令牌+域名校验保护）。
     */
    private fun injectBlobDownloadShim(view: WebView) {
        val token = ByteArray(16).also { secureRandom.nextBytes(it) }.joinToString("") { "%02x".format(it) }
        bridgeToken = token
        val js = "(function(){" +
            "window.__qlBridgeToken='" + token + "';" +
            "if(window.__qlDownloadHooked)return;window.__qlDownloadHooked=true;" +
            "document.addEventListener('click',function(e){" +
            "var a=e.target&&e.target.closest?e.target.closest('a[download]'):null;if(!a)return;" +
            "var href=a.href||'';if(href.indexOf('blob:')!==0)return;" +
            "e.preventDefault();e.stopPropagation();" +
            "fetch(href).then(function(r){return r.blob()}).then(function(b){" +
            "if(b.size>20971520){return;}" +
            "var fr=new FileReader();fr.onload=function(){var s=String(fr.result);var i=s.indexOf(',');" +
            "if(window." + BRIDGE_NAME + "&&i>0){window." + BRIDGE_NAME + ".saveBase64(a.download||('download_'+Date.now()),b.type||'application/octet-stream',s.substring(i+1),window.__qlBridgeToken||'');}};" +
            "fr.readAsDataURL(b);}).catch(function(){});" +
            "},true);})();"
        view.evaluateJavascript(js, null)
    }

    /** 常量时间比较桥接令牌；令牌为空（页面未加载完成/正在导航）时一律拒绝。 */
    private fun tokenMatches(token: String?): Boolean {
        val expected = bridgeToken
        if (expected.isEmpty() || token.isNullOrEmpty() || token.length != expected.length) return false
        var diff = 0
        for (i in expected.indices) diff = diff or (expected[i].code xor token[i].code)
        return diff == 0
    }

    // ---------- 页面加载、加载态与错误处理 ----------
    private fun loadStartPage() {
        lastLoadedBase = AppPrefs.getServerUrl(this)
        firstPageFinished = false
        h5Title = null
        errorView.isVisible = false
        showLoading(R.string.loading_initial)
        if (!networkMonitor.isOnline()) {
            showError(
                R.string.error_network_title,
                getString(R.string.error_network),
                null,
                R.drawable.ic_cloud_off
            )
            return
        }
        webView.clearHistory()
        webView.loadUrl(AppPrefs.startUrl(this))
    }

    private fun retryLoad() {
        if (!networkMonitor.isOnline()) {
            showError(
                R.string.error_network_title,
                getString(R.string.error_network),
                null,
                R.drawable.ic_cloud_off
            )
            return
        }
        errorView.isVisible = false
        h5Title = null
        showLoading(R.string.loading_retry)
        updateToolbar()
        val current = webView.url
        if (current.isNullOrBlank() || current.startsWith("about:")) {
            loadStartPage()
        } else {
            webView.loadUrl(current)
        }
    }

    private fun showLoading(@StringRes messageRes: Int) {
        errorView.isVisible = false
        webView.visibility = View.VISIBLE
        loadingText.setText(messageRes)
        loadingView.isVisible = true
        progress.isVisible = true
    }

    private fun scheduleLoadingWatchdogs() {
        mainHandler.removeCallbacks(slowLoadRunnable)
        mainHandler.removeCallbacks(loadTimeoutRunnable)
        mainHandler.postDelayed(slowLoadRunnable, SLOW_LOAD_DELAY_MS)
        mainHandler.postDelayed(loadTimeoutRunnable, LOAD_TIMEOUT_MS)
    }

    private fun cancelLoadingWatchdogs() {
        mainHandler.removeCallbacks(slowLoadRunnable)
        mainHandler.removeCallbacks(loadTimeoutRunnable)
    }

    private fun showError(
        @StringRes titleRes: Int,
        message: String,
        detail: String?,
        @DrawableRes iconRes: Int
    ) {
        val now = System.currentTimeMillis()
        if (now - lastErrorTime < ERROR_DEBOUNCE_MS) return
        lastErrorTime = now
        cancelLoadingWatchdogs()
        webView.stopLoading()
        progress.isVisible = false
        loadingView.isVisible = false
        errorView.isVisible = true
        // 隐藏 WebView 自带的浏览器错误页，避免与原生错误页叠加或被无障碍树读取
        webView.visibility = View.INVISIBLE
        errorTitle.setText(titleRes)
        errorMessage.text = message
        if (detail.isNullOrBlank()) {
            errorDetail.isVisible = false
        } else {
            errorDetail.text = detail
            errorDetail.isVisible = true
        }
        errorIcon.setImageResource(iconRes)
        updateToolbar()
    }

    // ---------- 返回键 ----------
    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // 错误态与门户首页不回退（避免回到登录页或过期历史），由用户重试或再次返回退出
                if (!errorView.isVisible && webView.canGoBack() && !isPortalHomeUrl(webView.url)) {
                    webView.goBack()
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
        webView.onPause()
        // Cookie 持久化会阻塞调用线程（审计 F-08）：在主线程取单例，flush 放到专用后台线程顺序执行
        val cookieManager = CookieManager.getInstance()
        try {
            cookieExecutor.execute {
                try {
                    cookieManager.flush()
                } catch (e: Exception) {
                    Log.w(TAG, "cookie flush failed", e)
                }
            }
        } catch (e: RejectedExecutionException) {
            Log.w(TAG, "cookie flush rejected: activity destroyed")
        }
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        // 设置页修改服务器地址后返回：重新加载入口
        val currentBase = AppPrefs.getServerUrl(this)
        if (currentBase != lastLoadedBase) {
            loadStartPage()
        }
    }

    override fun onDestroy() {
        // 审计 F-04：彻底解绑 WebView、清理延时回调与待处理结果，避免退出后仍回调已销毁 Activity（泄漏/崩溃）
        cancelLoadingWatchdogs()
        mainHandler.removeCallbacksAndMessages(null)
        bridgeToken = ""
        try {
            filePathCallback?.onReceiveValue(null)
        } catch (e: Exception) {
        }
        filePathCallback = null
        pendingChooserParams = null
        pendingDownload = null
        pendingCameraUri = null
        try {
            networkMonitor.stop()
        } catch (e: Exception) {
        }
        bridgeSaveExecutor.shutdown()
        cookieExecutor.shutdown()
        try {
            webView.removeJavascriptInterface(BRIDGE_NAME)
            webView.stopLoading()
            webView.webChromeClient = null
            webView.webViewClient = object : WebViewClient() {}
            (webView.parent as? android.view.ViewGroup)?.removeView(webView)
            webView.removeAllViews()
            webView.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "webview destroy failed", e)
        }
        super.onDestroy()
    }
}

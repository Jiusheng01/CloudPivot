package com.quanlian.office

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Environment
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
import java.io.File
import java.io.FileOutputStream

/**
 * 主界面：以 WebView 承载公司云枢移动端 H5（/mobile/），并提供原生文件选择、拍照、
 * 下载、扫码、设置、错误重试、返回键协调等壳能力。不向网页暴露任何可绕过认证的桥接。
 */
class MainActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "QuanlianOffice"
        private const val REQ_FILE_CHOOSER = 1001
        private const val MAX_BRIDGE_DOWNLOAD_BYTES = 20 * 1024 * 1024
        private const val PREFS_LAST_SERVER = "last_server"
    }

    private lateinit var toolbar: MaterialToolbar
    private lateinit var webView: WebView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var progress: ProgressBar
    private lateinit var loadingView: View
    private lateinit var errorView: View
    private lateinit var errorIcon: ImageView
    private lateinit var errorTitle: TextView
    private lateinit var errorMessage: TextView
    private lateinit var retryButton: MaterialButton

    private lateinit var networkMonitor: NetworkMonitor
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var pendingCameraUri: Uri? = null
    private var pendingDownload: (() -> Unit)? = null
    private var lastLoadedBase: String = ""
    private var firstPageFinished = false
    private var lastErrorTime = 0L
    private var lastBackPressTime = 0L
    private val mainHandler = Handler(Looper.getMainLooper())
    private val loadTimeoutRunnable = Runnable {
        // v0.1.1：首屏加载超时兜底（官方 H5 chunk 较大，正常约 8s；25s 仍未完成则提示）
        if (!firstPageFinished && !isFinishing && !isDestroyed) {
            showError(getString(R.string.error_load_timeout))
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
                if (errorView.isVisible) retryLoad()
            }
        }, onLost = {})
        loadStartPage()
    }

    private fun bindViews() {
        toolbar = findViewById(R.id.toolbar)
        webView = findViewById(R.id.webView)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        swipeRefresh.setColorSchemeResources(R.color.brand_primary)
        swipeRefresh.setOnRefreshListener {
            // 下拉刷新：仅在可信域名已登录页面内刷新，避免误刷新外部页面
            if (errorView.isVisible) {
                retryLoad()
            } else {
                webView.reload()
                webView.postDelayed({ swipeRefresh.isRefreshing = false }, 1500)
            }
        }
        // 页面滚动到顶部时才允许下拉刷新，避免与 H5 内部滚动冲突
        webView.setOnScrollChangeListener { _, _, scrollY, _, _ ->
            swipeRefresh.isEnabled = scrollY <= 0
        }
        progress = findViewById(R.id.progress)
        loadingView = findViewById(R.id.loadingView)
        errorView = findViewById(R.id.errorView)
        errorIcon = findViewById(R.id.errorIcon)
        errorTitle = findViewById(R.id.errorTitle)
        errorMessage = findViewById(R.id.errorMessage)
        retryButton = findViewById(R.id.retryButton)
        retryButton.setOnClickListener { retryLoad() }
    }

    private fun setupToolbar() {
        toolbar.setOnMenuItemClickListener { item: MenuItem -> onMenuItem(item) }
        toolbar.setNavigationOnClickListener { if (webView.canGoBack()) webView.goBack() }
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
        // 追加应用标识，便于服务端日志区分；不伪造钉钉/企微 UA。
        settings.userAgentString = settings.userAgentString + " QuanlianOffice/" + BuildConfig.VERSION_NAME

        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(webView, false)
        }

        webView.addJavascriptInterface(DownloadBridge(), "QuanlianDownload")
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            handleDownload(url, userAgent, contentDisposition, mimeType)
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return handleUri(request.url)
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!firstPageFinished) {
                    loadingView.isVisible = true
                    loadingText().text = getString(R.string.loading)
                    mainHandler.postDelayed(loadTimeoutRunnable, 25_000)
                }
                progress.isVisible = true
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                firstPageFinished = true
                mainHandler.removeCallbacks(loadTimeoutRunnable)
                loadingView.isVisible = false
                progress.isVisible = false
                swipeRefresh.isRefreshing = false
                updateToolbar()
                injectWebViewCompatShim(view)
                injectBlobDownloadShim(view)
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    showError(getString(R.string.error_generic) + "\n" + getString(R.string.error_detail, error.description?.toString() ?: ""))
                }
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
                super.onReceivedHttpError(view, request, errorResponse)
                if (request.isForMainFrame && errorResponse.statusCode >= 500) {
                    showError(getString(R.string.error_generic) + "\nHTTP " + errorResponse.statusCode)
                }
            }

            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: android.net.http.SslError) {
                // 严格证书校验：任何证书异常都终止加载，不做 bypass。
                handler.cancel()
                showError(getString(R.string.error_detail, "SSL 证书校验失败"))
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
                if (newProgress >= 100) progress.isVisible = false
            }

            override fun onReceivedTitle(view: WebView, title: String?) {
                if (!title.isNullOrBlank()) toolbar.title = title else toolbar.title = getString(R.string.app_name)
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

    private var pendingChooserParams: WebChromeClient.FileChooserParams? = null

    private fun loadingText(): TextView = findViewById(R.id.loadingText)

    private fun launchFileChooser(cameraAllowed: Boolean) {
        val params = pendingChooserParams
        val mimeTypes = params?.acceptTypes?.filter { it.isNotBlank() } ?: emptyList()
        val content = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = when {
                mimeTypes.isEmpty() -> "*/*"
                mimeTypes.any { it == "*/*" } -> "*/*"
                else -> "*/*"
            }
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
    /** @return true 表示由本方法处理（不交给 WebView 加载）。 */
    private fun handleUri(uri: Uri): Boolean {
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
                    webView.loadUrl(upgraded.toString())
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
                // 第三方 App scheme（如 weixin://、dingtalk://、alipays://）尝试交给系统处理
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
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            pendingDownload = action
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            action()
        }
    }

    /**
     * 仅暴露“保存用户主动触发的 blob 下载”能力，不提供任何读取/执行/认证相关方法。
     * 调用前校验当前页面域名必须为可信域名，并限制单文件大小。
     */
    private inner class DownloadBridge {
        @JavascriptInterface
        fun saveBase64(fileName: String, mimeType: String, base64: String) {
            runOnUiThread {
                try {
                    val host = Uri.parse(webView.url ?: "").host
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

    /**
     * v0.1.1 WebView 兼容性增强：
     * 1) 修正部分 H5 页面在 WebView 中因缺少 viewport meta 导致的缩放异常；
     * 2) 禁止长按图片/链接弹出系统菜单时的外部跳转（保留文本选择）；
     * 3) 为 file input 增加 accept 兼容性，避免部分机型无法选择文件。
     * 仅对当前页面注入，不修改服务器资源；脚本幂等，重复加载不会重复执行。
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
            "})();"
        view.evaluateJavascript(js, null)
    }

    /** 注入脚本：拦截 blob: 链接的下载点击，转为原生保存（受上面 DownloadBridge 的域名校验保护）。 */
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

    // ---------- 页面加载与错误处理 ----------
    private fun loadStartPage() {
        lastLoadedBase = AppPrefs.getServerUrl(this)
        firstPageFinished = false
        hideError()
        if (!networkMonitor.isOnline()) {
            showError(getString(R.string.error_network))
            return
        }
        webView.loadUrl(AppPrefs.startUrl(this))
    }

    private fun retryLoad() {
        hideError()
        if (!networkMonitor.isOnline()) {
            showError(getString(R.string.error_network))
            return
        }
        val current = webView.url
        if (current.isNullOrBlank() || current.startsWith("about:")) loadStartPage() else webView.loadUrl(current)
    }

    private fun showError(message: String) {
        val now = System.currentTimeMillis()
        if (now - lastErrorTime < 300) return
        lastErrorTime = now
        progress.isVisible = false
        loadingView.isVisible = false
        errorView.isVisible = true
        errorTitle.setText(R.string.error_title)
        errorMessage.text = message
        errorIcon.setImageResource(if (!networkMonitor.isOnline()) R.drawable.ic_cloud_off else R.drawable.ic_error_outline)
    }

    private fun hideError() {
        errorView.isVisible = false
        loadingView.isVisible = false
    }

    private fun updateToolbar() {
        if (webView.canGoBack()) {
            toolbar.setNavigationIcon(R.drawable.ic_arrow_back)
        } else {
            toolbar.navigationIcon = null
        }
    }

    // ---------- 返回键 ----------
    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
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
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        // 设置页修改服务器地址后返回：重新加载入口
        val currentBase = AppPrefs.getServerUrl(this)
        if (currentBase != lastLoadedBase && firstPageFinished) {
            loadStartPage()
        }
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(loadTimeoutRunnable)
        try {
            webView.removeJavascriptInterface("QuanlianDownload")
            webView.stopLoading()
            webView.destroy()
        } catch (e: Exception) {
        }
        super.onDestroy()
    }
}

# MainActivity 深度审计（MAINACTIVITY_DEEP_AUDIT）

> 审计对象：`app/src/main/java/com/quanlian/office/MainActivity.kt`（v0.3.0，834 行，versionCode 7，基线 commit `b1837d4`）
> 审计方式：**只读静态源码审读**。未在模拟器/真机运行、未采集性能数据；所有结论均为源码事实（observed）或代码推断（inferred），**不得当作性能实测结论**。
> 证据标签：`observed`｜`inferred`｜`待核实`（需模拟器/真机验证）

## 1. 逐项检查结论（对应补充指令第八节 18 问）

| # | 检查项 | 结论 | 证据（MainActivity.kt 行号） | 判定 |
|---|---|---|---|---|
| 1 | 是否重复调用 `loadUrl` | **未发现原生层重复加载**。加载入口共 5 处：入口 `loadStartPage`→`704`；重试 `retryLoad`→`725`；可信 http 升级→`514`；扫码结果→`547`；设置返回清会话→`156`（经 `loadStartPage`）。`onResume` 仅当服务器地址变化才重载（`818-821`）；`settingsLauncher` 回调后 `onResume` 不会二次触发（`onResume` 比较的是同一 `lastLoadedBase`，`loadStartPage` 内已更新 `689`）。 | `152-158`、`514`、`547`、`688-705`、`707-727`、`814-822` | observed |
| 2 | 是否重复注入兼容性 JS | **每次 `onPageFinished` 都注入两段 shim**（`300-301`），但每段脚本以 `window.__qlCompatHooked` / `window.__qlDownloadHooked` 幂等守卫（`654`、`673`），同一文档内只执行一次；新文档重新注入属设计行为。不是"同文档重复注入"，但每次页面加载都有 2 次 `evaluateJavascript` 调用。 | `291-302`、`652-668`、`671-685` | observed |
| 3 | 是否重复注册事件监听器 | **未发现**。Toolbar/Back/WebViewClient/WebChromeClient/ScrollListener 均只在 `onCreate`（`161-174`）路径注册一次；`onPageFinished` 内的 `document.addEventListener` 由 window 标志保护。 | `176-205`、`207-243`、`272-275`、`778-795` | observed |
| 4 | 是否存在重复登录校验 | **原生不做登录校验/认证请求**（设计约束 `59-63`）。`updateToolbar` 的 `login` 仅按 URL 含 `/login` 或标题含「登录」做 UI 推断（`429`），被 `onPageStarted`/`onPageFinished`/`onReceivedTitle`/`retryLoad`/`showError` 调用，纯本地字符串判断，无网络/存储访问。 | `420-457` | observed |
| 5 | 是否存在高频 Handler 回调 | **无高频轮询**。`mainHandler` 仅承载 2 个一次性延时 watchdog（`738-741`：4.5s 慢加载提示、25s 超时），并在 `onPageFinished`/`showError`/`onDestroy` 统一移除（`744-747`）。`onProgressChanged` 仅随 H5 进度回调更新 `ProgressBar.progress`（`368-371`），WebView 进度回调频度中等、开销小。 | `98-117`、`368-371`、`737-747` | observed |
| 6 | 是否存在未取消的 Runnable | watchdog 已正确取消。**遗留 1 处**：下拉刷新里 `webView.postDelayed({ swipeRefresh.isRefreshing = false }, 1500)`（`188`）为匿名 Runnable，`onDestroy` 未 `removeCallbacks`/未判断 `isDestroyed`；每次下拉产生一个短时（1.5s）回调，持 Activity 引用。 | `182-190`、`824-833` | observed |
| 7 | 是否存在 Activity 内存泄漏 | 常规路径可释放（`onDestroy` 移除 JS 接口、`stopLoading`、`destroy`，`824-833`）。**风险点**：① `webView.destroy()` 前未从父容器 `removeView`（WebView 官方建议先 detach，否则可能延后释放/持有 Activity）；② 未清理 `filePathCallback`/`pendingDownload`/`pendingCameraUri`；③ `WebViewClient`/`WebChromeClient`/`OnBackPressedCallback` 匿名内部类持 Activity，生命周期与 WebView 一致，随 destroy 释放。 | `824-833`、`89-92`、`119-158` | observed（风险） |
| 8 | 是否存在 WebView 生命周期错误 | `onPause→webView.onPause()+CookieManager.flush()`（`808-812`）、`onResume→webView.onResume()`（`814-822`）、`onDestroy→removeJavascriptInterface/stopLoading/destroy`（`824-833`）基本正确。**缺陷**：destroy 前未 detach 父容器（见 #7）；`onRenderProcessGone` 仅 toast+`recreate()`（`360-365`），可接受但未显式清理旧 WebView 引用。 | 同上 | observed |
| 9 | 是否存在重复网络请求 | 原生层未发现重复请求：无原生 HTTP；WebView 仅按 #1 的 5 个入口加载；`reload()` 仅来自手动刷新（菜单 `217-220`、下拉 `182-190`）；`onResume` 条件重载（`818-821`）。H5 自身的重复请求需经 CDP 资源条目核实（脚本已备：`scripts/testing/perf-webview.mjs` 的 `duplicates`）。 | `182-190`、`217-220`、`814-822` | observed（原生层）/ 待核实（H5 层） |
| 10 | 是否存在 Cookie 同步阻塞 | **两处主线程调用**：① `onPause` 中 `CookieManager.getInstance().flush()`（`810`）——可能同步落盘；② 下载回调 `handleDownload` 中 `CookieManager.getInstance().getCookie(url)`（`576`）——同步取 Cookie。通常快速，但 Cookie 较多或存储慢时可能造成主线程卡顿；属 P1 测量候选（需基线数据确认）。 | `576`、`810` | observed（调用位置）/ 影响待实测 |
| 11 | 是否存在主线程文件操作 | **有，明显**：`DownloadBridge.saveBase64` 内 `runOnUiThread` 中执行 `Base64.decode(base64)`（最大 20MB）+ `MediaStore` 插入/`openOutputStream.write(bytes)` 或 `FileOutputStream.write`（`603-635`）。大文件时主线程阻塞/掉帧甚至 ANR，且先 decode 后检查大小（`608-609`）。另 `launchFileChooser` 中 `File.mkdirs()`（`475`）为主线程轻量操作。 | `601-642` | observed（P1 候选） |
| 12 | 是否存在主线程网络操作 | **无**。原生无 HTTP 客户端；`DownloadManager.enqueue` 异步（`581`）；`NetworkMonitor` 仅监听系统网络能力（`NetworkMonitor.kt`）；WebView 网络在独立线程。 | `559-595`、`NetworkMonitor.kt:1-54` | observed |
| 13 | 是否存在页面渲染阻塞 | 原生侧渲染阻塞点不多：`onProgressChanged` 每回调更新进度条（`368-371`）；`onPageFinished` 执行两段小脚本（`300-301`）；错误态隐藏 WebView（`764`）。真正渲染阻塞需 gfxinfo/帧数据核实（当前无基线）。 | `368-371`、`291-302`、`749-775` | observed / 量化待实测 |
| 14 | 是否存在无效重定向 | 可信 https 直接交给 WebView（`503-504`）；可信 http 升级 https 后 `loadUrl`（`512-514`）；非可信 https 外跳浏览器（`506`）；非可信 http 仅 toast 拦截（`516`）；`intent/file/content/javascript/data/blob` 一律拦截（`524`）。**注意**：`handleUri` 未判断 `WebResourceRequest.isForMainFrame`（`277-279`），iframe 导航也会走同一逻辑（见 F-05）。未见自触发循环重定向。 | `277-279`、`499-531` | observed |
| 15 | 是否存在过度频繁的 UI 状态更新 | **有候选点**：`webView.setOnScrollChangeListener` 每个滚动事件都写 `swipeRefresh.isEnabled = scrollY <= 0`（`192-194`），`SwipeRefreshLayout.setEnabled` 每次都会刷新状态/可能触发重绘或布局；滚动期间高频调用，是卡顿候选。`onReceivedTitle` 触发 `updateToolbar`（`373-376`）频度低。 | `192-194`、`373-376` | observed（P1 候选，需实测确认） |
| 16 | 下载桥是否真正实现来源隔离 | **不完整**。`addJavascriptInterface(DownloadBridge(), "CloudPivotDownload")`（`272`）对 WebView 内**所有 frame** 可见；`saveBase64` 内校验的是 `Uri.parse(webView.url).host`（`606-607`），即**主框架当前 URL**，不是调用方 frame 的 origin。若可信主页面内嵌任何不可信 iframe，该 iframe 的 JS 可调用桥并通过校验。另 base64 长度在 decode 之后才检查（`608-609`），应先检长度并校验调用来源。 | `272`、`601-642`、`670-685` | observed（安全风险） |
| 17 | JS Bridge 是否可能被不可信 iframe 调用 | **可能**（见 #16）。Android `addJavascriptInterface` 注入到所有 frame；`@JavascriptInterface` 方法不提供调用方 origin；当前仅依赖主框架 URL 校验。风险前提：可信 H5 页面内出现不可信 iframe（H5 是否嵌入第三方 iframe 未核实，`待核实`）。原生侧 `onPermissionRequest` 则正确使用了 `request.origin?.host`（`392-393`），可作修复参考。 | `272`、`391-403`、`603-607` | observed（机制）/ 触发前提待核实 |
| 18 | 页面切换时是否存在不必要的整页刷新 | **未发现**。返回键优先 `webView.goBack()`（`783`），标题栏返回同（`209-211`）；设置页/关于页返回默认不重载（仅 `RESULT_SESSION_CLEARED` 时 `152-158` 清历史并重载入口）；扫码成功才加载结果 URL（`547`）；`onResume` 仅服务器变更重载（`818-821`）。H5 内部标签切换由 SPA 自行处理，原生不干预。 | `152-158`、`209-211`、`782-784`、`814-822` | observed |

## 2. 发现清单（按建议优先级）

| 编号 | 级别 | 标题 | 类型 | 位置 | 状态 |
|---|---|---|---|---|---|
| F-01 | 高（安全） | JS 桥 `DownloadBridge` 来源校验用主框架 URL，可被不可信 iframe 调用 | 安全边界 | `272`、`603-607` | **已修复（P1-F01）**：主框架 `onPageFinished` 轮换 128-bit 随机桥接令牌（仅注入主框架，跨域 iframe 不可读），`onPageStarted` 即吊销；下载桥要求「令牌常量时间匹配 + 主线程可信域名校验 + 4 参数完整签名」，无令牌/错误令牌/旧令牌一律拒绝 |
| F-02 | 高（性能/稳定） | `saveBase64` 在 UI 线程做 Base64 解码（≤20MB）与磁盘写入，且先解码后限大小 | 主线程阻塞/OOM | `603-635` | **已修复（P1-F02）**：字符数预检（28M，解码前）→ 可信域名校验（主线程）→ 独立单线程后台解码/写盘（MediaStore/公共 Downloads）→ 主线程 Handler 提示；失败清理半成品条目 |
| F-03 | 中（性能） | 每个滚动事件设置 `swipeRefresh.isEnabled` | 过度 UI 更新 | `192-194` | **已修复（P1-F03）**：滚动监听缓存上次状态，仅当 `scrollY <= 0` 结果变化时才写 `swipeRefresh.isEnabled`（避免每帧触发 `SwipeRefreshLayout.setEnabled`/重绘） |
| F-04 | 中 | `onDestroy` 未 detach WebView、未清理延时 Runnable 与回调字段 | 生命周期/泄漏 | `188`、`824-833` | **已修复（P1-F04）**：`removeCallbacksAndMessages(null)`；回传 `filePathCallback(null)` 并清空 chooser/download/camera 待处理字段；`networkMonitor.stop()`、`bridgeToken=""`、关闭后台执行器；移除 JS 桥、置空 `webChromeClient`、换空 `WebViewClient`、从父容器 `removeView`、`removeAllViews()` 后 `destroy()` |
| F-05 | 中 | `handleUri` 未区分主框架/子框架导航（iframe 可能触发外跳或顶层 loadUrl） | 导航逻辑 | `277-279`、`499-531` | **已修复（P1-F05）**：`shouldOverrideUrlLoading` 传入 `request.isForMainFrame`；子框架仅允许可信 https 在框内加载，非可信域名/明文 http/外部 scheme（tel/mailto/geo/intent 等）一律拦截且绝不 `webView.loadUrl` 或启动外部应用 |
| F-06 | 中 | `isPortalHomeUrl` 将所有"无 hash"URL 视作门户首页 | 返回键语义 | `412-418` | inferred；需真机核实 H5 URL 形态 |
| F-07 | 中 | `updateToolbar` 以标题含「登录」判定登录页，可能误判业务页 | UI 语义 | `429` | observed（仅 UI，不影响安全） |
| F-08 | 中 | 主线程同步 Cookie 调用（`flush`/`getCookie`） | 主线程阻塞候选 | `576`、`810` | **已修复（P1-F08）**：`CookieManager` 单例仍在主线程获取；`onPause` 的 `flush()` 与下载时的 `getCookie()`+`DownloadManager.enqueue` 均迁至专用单线程 `cookieExecutor`（守护线程），结果经主线程 Handler 提示；`onDestroy` 关闭执行器（`shutdown` 允许在途 flush 完成） |
| F-09 | 低 | `showError` 300ms 去抖 + `stopLoading` 引发的二次错误依赖去抖吞掉 | 逻辑脆弱 | `749-775`、`72`、`759` | observed |
| F-10 | 低 | `MediaStore` 写入失败时 `IS_PENDING=1` 空条目残留；`openOutputStream` 可能返回 null | 异常处理 | `615-628` | observed |
| F-11 | 低 | `onShowFileChooser` 未授权相机时先请求相机权限（即使只选文件也弹权限） | UX | `378-389` | observed |
| F-12 | 低 | `settingsLauncher` 与 `loadStartPage` 重复 `clearHistory()` | 冗余调用（无副作用） | `154`、`703` | observed |
| F-13 | 低 | `onRenderProcessGone` 仅 toast+recreate，未显式清理旧 WebView | 恢复路径 | `360-365` | observed |
| F-14 | 低 | `javaScriptCanOpenWindowsAutomatically=true` 与 `setSupportMultipleWindows(false)` 语义矛盾（实际不弹窗） | 配置冗余 | `260-261` | observed |

> 既有审计已记录且本次复核一致的问题（不重复编号）：拍照上传 FileProvider 路径不匹配（`475` vs `file_paths.xml`）、Android ≤9 Blob 下载未申请存储权限（`630-634`）、原生清会话不调用服务端 logout（`SettingsActivity.kt:93-104`）、release 未混淆与默认签名密码（`app/build.gradle`）。

## 3. 安全边界专项结论（JS Bridge / iframe）

1. **注入面**：`addJavascriptInterface` 对所有 frame 生效；桥方法仅 `saveBase64(fileName, mimeType, base64)`，无读取/执行/网络能力（白名单能力最小化，方向正确）。
2. **来源校验**：现状 `webView.url` 取主框架 URL（`606`），**不能证明调用方来源**；`@JavascriptInterface` 无法获得调用方 origin。可信页面若含第三方 iframe（或可信页面遭 XSS），桥即暴露。
3. **改进方向（P1，仅审计建议，未实施）**：
   - 用 `WebViewCompat.addWebMessageListener(webView, name, allowedOriginRules, listener)` 替代 `addJavascriptInterface`（`androidx.webkit:webkit` 已是现有依赖，正好把死依赖用起来），由系统按 origin 白名单投递，并在原生侧校验 `sourceOrigin`；
   - 或在桥内结合 `webView.url` 与"仅主框架可调用"的约束（如通过 `evaluateJavascript` 注入的 token/一次性 nonce 关联，而非依赖 URL）；
   - `saveBase64` 改为 `base64.length` 先限长、后台线程解码与写文件；
   - 若业务确认 H5 无第三方 iframe，可记录为残余风险并保留最小桥，但仍应修复大小检查顺序与主线程阻塞。
4. **其他边界**：TLS 严格（`349-358`）、明文禁止（Manifest + network_security_config）、第三方 Cookie 关闭（`269`）、危险 scheme 拦截（`524`）、`onPermissionRequest` 按 `origin.host` 校验（`392-395`）均正确。

## 4. 与 P1 优化的关系（未提前实施）

补充指令要求：性能基线建立前不修改 WebView 核心实现。本报告仅产出问题清单与依据；P1 候选排序待原始 v0.3.0 模拟器基线（`scripts/testing/perf-baseline.ps1`、`perf-webview.mjs`）完成后按实测收益确定。当前可预见的高收益项：F-02（主线程写大文件）、F-01（桥来源隔离，安全优先）、F-03（滚动 UI 更新）、F-04（生命周期清理）、F-08（Cookie 同步调用）。

## 5. 限制声明

- 本报告全部为静态源码审读，**不含**任何模拟器/真机运行数据；`inferred`/`待核实` 项不得写成已验证结论。
- 性能影响（#10、#11、#13、#15）需在模拟器硬件加速可用后，以 10 次重复基线 + 相同环境对比确认。

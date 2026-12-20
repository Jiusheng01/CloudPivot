import UIKit
import WebKit

final class PortalController: UIViewController, WKNavigationDelegate, WKUIDelegate, WKDownloadDelegate {
    private var origin = PortalOrigin(UserDefaults.standard.string(forKey: "server") ?? "") ?? .standard
    private var browser: WKWebView!
    private let progress = UIProgressView(progressViewStyle: .bar)
    private var observations: [NSKeyValueObservation] = []
    private var locked = false
    private var files: [ObjectIdentifier: URL] = [:]
    private var downloads: [ObjectIdentifier: WKDownload] = [:]
    private let tempRoot = FileManager.default.temporaryDirectory.appendingPathComponent("CloudPivotTransfers", isDirectory: true)
    private let status = UILabel()
    private lazy var retry = UIButton(type: .system)
    private lazy var errorPanel = UIStackView(arrangedSubviews: [status, retry])

    override func viewDidLoad() {
        super.viewDidLoad(); view.backgroundColor = .systemBackground; title = "云枢"
        // Per-app temp directory only. Remove abandoned exports after termination.
        if FileManager.default.fileExists(atPath: tempRoot.path) { try? FileManager.default.removeItem(at: tempRoot) }
        status.textAlignment = .center; status.numberOfLines = 0
        retry.setTitle("重新打开云枢", for: .normal); retry.addTarget(self, action: #selector(home), for: .touchUpInside)
        errorPanel.axis = .vertical; errorPanel.spacing = 12; errorPanel.isHidden = true
        errorPanel.isLayoutMarginsRelativeArrangement = true; errorPanel.layoutMargins = UIEdgeInsets(top: 18, left: 20, bottom: 18, right: 20)
        errorPanel.backgroundColor = .secondarySystemBackground; errorPanel.layer.cornerRadius = 14
        for v in [errorPanel as UIView, progress as UIView] { v.translatesAutoresizingMaskIntoConstraints = false; view.addSubview(v) }
        let safe = view.safeAreaLayoutGuide
        NSLayoutConstraint.activate([errorPanel.centerYAnchor.constraint(equalTo: safe.centerYAnchor),errorPanel.leadingAnchor.constraint(equalTo: safe.leadingAnchor, constant: 20),errorPanel.trailingAnchor.constraint(equalTo: safe.trailingAnchor, constant: -20),progress.topAnchor.constraint(equalTo: safe.topAnchor),progress.leadingAnchor.constraint(equalTo: safe.leadingAnchor),progress.trailingAnchor.constraint(equalTo: safe.trailingAnchor)])
        mountWebView(); home()
    }
    private func mountWebView() {
        let config = WKWebViewConfiguration()
        config.websiteDataStore = .default()
        config.preferences.javaScriptCanOpenWindowsAutomatically = false
        let web = WKWebView(frame: .zero, configuration: config); browser = web
        web.navigationDelegate = self; web.uiDelegate = self; web.allowsBackForwardNavigationGestures = true
        web.translatesAutoresizingMaskIntoConstraints = false; view.insertSubview(web, at: 0)
        let safe = view.safeAreaLayoutGuide
        NSLayoutConstraint.activate([web.topAnchor.constraint(equalTo: safe.topAnchor),web.bottomAnchor.constraint(equalTo: safe.bottomAnchor),web.leadingAnchor.constraint(equalTo: safe.leadingAnchor),web.trailingAnchor.constraint(equalTo: safe.trailingAnchor)])
        observations = [
            web.observe(\.estimatedProgress, options: [.new]) { [weak self] web, _ in
                self?.progress.progress = Float(web.estimatedProgress); self?.progress.isHidden = !(web.estimatedProgress > 0 && web.estimatedProgress < 1)
            },
            web.observe(\.canGoBack, options: [.new]) { [weak self] _, _ in self?.toolbar() },
            web.observe(\.title, options: [.new]) { [weak self] _, _ in self?.toolbar() },
            web.observe(\.url, options: [.new]) { [weak self] _, _ in self?.toolbar() }
        ]; toolbar()
    }
    private func toolbar() {
        guard let web = browser, !locked else { return }
        let text = web.title?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        let atLogin = (web.url?.absoluteString.lowercased().contains("/login") == true) || text.contains("登录")
        title = text.isEmpty || atLogin || text.hasPrefix("http") ? "云枢" : String(text.prefix(36))
        navigationItem.leftBarButtonItem = !atLogin && web.canGoBack ? UIBarButtonItem(image: UIImage(systemName:"chevron.backward"),style:.plain,target:self,action:#selector(back)) : nil
        navigationItem.leftBarButtonItem?.accessibilityLabel = "返回"
        let actions = UIMenu(children:[
            UIAction(title:"刷新",image:UIImage(systemName:"arrow.clockwise")) { [weak self] _ in self?.reloadPage() },
            UIAction(title:"设置",image:UIImage(systemName:"gearshape")) { [weak self] _ in self?.settings() },
            UIAction(title:"关于云枢",image:UIImage(systemName:"info.circle")) { [weak self] _ in self?.about() }
        ])
        let more = UIBarButtonItem(image:UIImage(systemName:"ellipsis.circle"),menu:actions); more.accessibilityLabel = "更多"
        let scan = UIBarButtonItem(image:UIImage(systemName:"qrcode.viewfinder"),style:.plain,target:self,action:#selector(showScan)); scan.accessibilityLabel = "扫一扫"
        navigationItem.rightBarButtonItems = atLogin ? [more] : [more,scan]
    }
    @objc private func back() { if !locked && browser.canGoBack { browser.goBack() } }
    @objc private func home() {
        guard !locked else { return }
        errorPanel.isHidden = true
        #if DEBUG && targetEnvironment(simulator)
        if ProcessInfo.processInfo.arguments.contains("--offline-smoke") {
            browser.loadHTMLString("<meta name='viewport' content='width=device-width'><title>离线自检</title><h1>CloudPivot iOS</h1><p>模拟器离线自检，不连接云枢服务器。</p>",baseURL:nil)
            return
        }
        #endif
        browser.load(URLRequest(url:origin.entry, timeoutInterval:45))
    }
    private func reloadPage() { if !errorPanel.isHidden || browser.url == nil { home() } else { browser.reload() } }
    private func error(_ message: String) { status.text = message; errorPanel.isHidden = false; progress.isHidden = true }
    private func alert(_ heading: String,_ message: String) {
        guard presentedViewController == nil else { return }
        let a = UIAlertController(title:heading,message:message,preferredStyle:.alert); a.addAction(UIAlertAction(title:"好",style:.default)); present(a,animated:true)
    }
    private func settings() {
        let vc = SettingsController(origin:origin, change:{ [weak self] in self?.reset(to:$0) }, clear:{ [weak self] in self?.clearCache() }, logout:{ [weak self] in self?.reset(to:nil) })
        present(UINavigationController(rootViewController:vc),animated:true)
    }
    private func about() { alert("云枢 CloudPivot · iOS 0.1","面向云枢 8.6.51 的 iPhone 客户端。业务页面、账号与审批由公司服务器提供。\n\n当前入口：\(origin.entry.absoluteString)") }
    private func clearCache() {
        WKWebsiteDataStore.default().removeData(ofTypes:[WKWebsiteDataTypeDiskCache,WKWebsiteDataTypeMemoryCache],modifiedSince:.distantPast) { [weak self] in self?.alert("已清除网页缓存","登录会话和网页数据未清除。") }
    }
    private func reset(to newOrigin: PortalOrigin?) {
        guard !locked else { return }; locked = true
        browser.stopLoading(); browser.navigationDelegate=nil; browser.uiDelegate=nil; observations.removeAll(); browser.removeFromSuperview(); browser=nil
        navigationItem.rightBarButtonItems=nil; navigationItem.leftBarButtonItem=nil; view.isUserInteractionEnabled = false
        for task in downloads.values { task.delegate = nil; task.cancel { _ in } }; downloads.removeAll(); files.removeAll()
        try? FileManager.default.removeItem(at:tempRoot)
        WKWebsiteDataStore.default().removeData(ofTypes:WKWebsiteDataStore.allWebsiteDataTypes(),modifiedSince:.distantPast) { [weak self] in
            guard let self else { return }
            if let newOrigin { self.origin=newOrigin; UserDefaults.standard.set(newOrigin.base.absoluteString, forKey:"server") }
            self.locked=false; self.view.isUserInteractionEnabled=true; self.mountWebView(); self.home()
        }
    }
    @objc private func showScan() {
        let vc = Scanner { [weak self] value in
            guard let self, !self.locked else { return }
            guard let u=URL(string:value),self.origin.trusts(u) else { self.alert("未打开二维码","仅支持当前公司服务器的 HTTPS 链接。"); return }
            self.browser.load(URLRequest(url:u))
        }
        present(UINavigationController(rootViewController:vc),animated:true)
    }
    private func offerExternal(_ u: URL) {
        guard presentedViewController == nil, u.user == nil, u.password == nil else { return }
        let scheme = u.scheme?.lowercased() ?? ""
        guard ["https","tel","mailto","sms"].contains(scheme) else { return }
        let dest = scheme == "https" ? (u.host ?? "") : scheme
        let a = UIAlertController(title:"离开云枢？",message:"将使用系统应用打开：\(dest)",preferredStyle:.alert)
        a.addAction(UIAlertAction(title:"取消",style:.cancel)); a.addAction(UIAlertAction(title:"打开",style:.default) { _ in UIApplication.shared.open(u) })
        present(a,animated:true)
    }
    func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        guard !locked, webView === browser, let u=action.request.url else { decisionHandler(.cancel); return }
        let mainOrNew = action.targetFrame?.isMainFrame ?? true
        if u.absoluteString == "about:blank" && (!mainOrNew || webView.url == nil) { decisionHandler(.allow); return }
        if !origin.trusts(u) {
            decisionHandler(.cancel)
            if mainOrNew, action.sourceFrame.isMainFrame, origin.trusts(action.sourceFrame.request.url), action.navigationType == .linkActivated { offerExternal(u) }
            return
        }
        if action.shouldPerformDownload { decisionHandler(.download); return }
        // A trusted target=_blank is handled by createWebViewWith in the same container.
        decisionHandler(.allow)
    }
    func webView(_ webView: WKWebView, createWebViewWith configuration: WKWebViewConfiguration, for action: WKNavigationAction, windowFeatures: WKWindowFeatures) -> WKWebView? {
        if !locked, action.targetFrame == nil, origin.trusts(action.request.url) { browser.load(action.request) }; return nil
    }
    func webView(_ webView: WKWebView, decidePolicyFor response: WKNavigationResponse, decisionHandler: @escaping (WKNavigationResponsePolicy) -> Void) {
        guard !locked, webView === browser else { decisionHandler(.cancel); return }
        if response.isForMainFrame, let http=response.response as? HTTPURLResponse, http.statusCode >= 400 {
            decisionHandler(.cancel); error("服务器返回 HTTP \(http.statusCode)。请检查网络、服务器地址或登录状态。"); return
        }
        let disposition = (response.response as? HTTPURLResponse)?.value(forHTTPHeaderField:"Content-Disposition")?.lowercased() ?? ""
        if !response.canShowMIMEType || disposition.hasPrefix("attachment") {
            decisionHandler(response.isForMainFrame && origin.trusts(response.response.url) ? .download : .cancel); return
        }
        decisionHandler(.allow)
    }
    func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) { if webView === browser { errorPanel.isHidden=true; toolbar() } }
    private func failed(_ e: Error) { if (e as NSError).code != NSURLErrorCancelled && !locked { error("未能打开云枢。请检查网络和服务器地址后重试。") } }
    func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError e: Error) { if webView === browser { failed(e) } }
    func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError e: Error) { if webView === browser { failed(e) } }
    func webViewWebContentProcessDidTerminate(_ webView: WKWebView) { if webView === browser { error("网页进程已结束，可以重新打开。") } }

    // Decision-only dialogs for trusted pages; default TLS validation is never overridden.
    private func jsDialog(_ web: WKWebView,_ frame: WKFrameInfo,_ message: String, confirm: Bool, complete: @escaping (Bool)->Void) {
        guard origin.trusts(frame.request.url), frame.isMainFrame, web === browser, !locked, presentedViewController == nil else { complete(false); return }
        let a=UIAlertController(title:"云枢",message:String(message.prefix(1000)),preferredStyle:.alert)
        if confirm { a.addAction(UIAlertAction(title:"取消",style:.cancel) { _ in complete(false) }) }
        a.addAction(UIAlertAction(title:"确定",style:.default) { _ in complete(true) }); present(a,animated:true)
    }
    func webView(_ webView: WKWebView, runJavaScriptAlertPanelWithMessage message: String, initiatedByFrame frame: WKFrameInfo, completionHandler: @escaping ()->Void) {
        jsDialog(webView,frame,message,confirm:false) { _ in completionHandler() }
    }
    func webView(_ webView: WKWebView, runJavaScriptConfirmPanelWithMessage message: String, initiatedByFrame frame: WKFrameInfo, completionHandler: @escaping (Bool)->Void) {
        jsDialog(webView,frame,message,confirm:true,complete:completionHandler)
    }

    // Use WebKit's authenticated download. Never copy cookies into another client.
    func webView(_ webView: WKWebView, navigationAction: WKNavigationAction, didBecome download: WKDownload) { track(download) }
    func webView(_ webView: WKWebView, navigationResponse: WKNavigationResponse, didBecome download: WKDownload) { track(download) }
    private func track(_ d: WKDownload) { if locked { d.cancel { _ in }; return }; downloads[ObjectIdentifier(d)]=d; d.delegate=self }
    func download(_ download: WKDownload, willPerformHTTPRedirection response: HTTPURLResponse, newRequest request: URLRequest, decisionHandler: @escaping (WKDownload.RedirectPolicy)->Void) {
        decisionHandler(!locked && origin.trusts(request.url) ? .allow : .cancel)
    }
    func download(_ download: WKDownload, decideDestinationUsing response: URLResponse, suggestedFilename: String, completionHandler: @escaping (URL?)->Void) {
        guard !locked, downloads[ObjectIdentifier(download)] != nil, origin.trusts(response.url), presentedViewController == nil else { completionHandler(nil); return }
        let last = (suggestedFilename as NSString).lastPathComponent
        let safe = String(last.unicodeScalars.filter { !CharacterSet.controlCharacters.contains($0) && $0 != "/" && $0 != "\\" && $0 != ":" }.prefix(100).map(String.init).joined())
        let name = (safe.isEmpty || safe.hasPrefix(".")) ? "云枢附件" : safe
        let dialog=UIAlertController(title:"下载附件？",message:name,preferredStyle:.alert)
        dialog.addAction(UIAlertAction(title:"取消",style:.cancel){ _ in completionHandler(nil) })
        dialog.addAction(UIAlertAction(title:"下载",style:.default){ [weak self] _ in
            guard let self, !self.locked else { completionHandler(nil); return }
            let dir=self.tempRoot.appendingPathComponent(UUID().uuidString,isDirectory:true); let file=dir.appendingPathComponent(name)
            do { try FileManager.default.createDirectory(at:dir,withIntermediateDirectories:true,attributes:[.protectionKey:FileProtectionType.complete]); self.files[ObjectIdentifier(download)]=file; completionHandler(file) } catch { completionHandler(nil) }
        }); present(dialog,animated:true)
    }
    func downloadDidFinish(_ download: WKDownload) {
        let id=ObjectIdentifier(download); downloads.removeValue(forKey:id)
        guard let file=files.removeValue(forKey:id) else { return }
        let cleanup = { try? FileManager.default.removeItem(at:file.deletingLastPathComponent()); return }
        guard !locked, presentedViewController == nil else { cleanup(); return }
        let panel=UIActivityViewController(activityItems:[file],applicationActivities:nil)
        panel.popoverPresentationController?.barButtonItem=navigationItem.rightBarButtonItems?.first
        panel.completionWithItemsHandler={ _,_,_,_ in cleanup() }; present(panel,animated:true)
    }
    func download(_ download: WKDownload, didFailWithError e: Error, resumeData: Data?) {
        let id=ObjectIdentifier(download); downloads.removeValue(forKey:id)
        if let f=files.removeValue(forKey:id) { try? FileManager.default.removeItem(at:f.deletingLastPathComponent()) }
        if !locked && (e as NSError).code != NSURLErrorCancelled { alert("下载未完成","请重新打开附件。") }
    }
}

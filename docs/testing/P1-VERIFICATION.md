# P1 专项验证报告（F-01 / F-02 / F-03 / F-04 / F-05 / F-08）

> 日期：2026-12-20（阶段二十六首轮；**阶段二十七补充复测**，见 §9）
> 分支：`feature/cloudpivot-native-evolution`（基于 `50b7296`，阶段二十七续跑至 `fef2207`）
> 被测包：debug 验证包 `com.quanlian.office.debug`（`app/build/outputs/apk/debug/app-debug.apk`，WebView 调试开启，**不发布**）
> 设备：`emulator-5554`（AVD `CloudPivot_Dev_API35`，Android 15 / API 35 / x86_64，headless `swiftshader_indirect`）
> 工具：`scripts/testing/p1-verify.mjs`（ADB + WebView CDP，只读查询与测试文件；证据输出 `artifacts/testing/p1/`）
> 口径：**PASS** 有实际证据｜**FAIL** 实际失败｜**BLOCKED** 缺外部条件｜**NOT_RUN** 未执行｜**PARTIAL** 部分项完成。未实测的项不记 PASS。
> 红线执行：未修改云枢生产环境/数据库；未在日志/JSON 写入账号、密码、Cookie、Token 明文；页面登录态需用户在模拟器界面手动完成（本轮模拟器停在官方登录页，未代为登录）。

## 1. 总览

| 专项 | 结论 | 关键证据 |
|---|---|---|
| F-01 下载桥令牌与 iframe 安全 | **PASS（含 2 项未测/部分项）** | `f01-2026-12-20T06-25-05-803Z.json`、`info-*.json` |
| F-02 `saveBase64` 后台化与限制 | **PASS（写入失败注入/NOT_RUN）** | `f02-2026-12-20T06-27-49-075Z.json` |
| F-03 滚动监听去抖 | **BLOCKED（收益未量化）** | 构建通过；无真实列表滚动数据（见 §5） |
| F-04 生命周期与销毁清理 | **PASS（配置变更重建 NOT_RUN）** | `f04-lifecycle.log`、`f04-recreate.log`、`f04-renderer-recovered.png` |
| F-05 导航与 iframe 边界 | **PASS（修复后回归）** | `f05-2026-12-20T07-00-54-884Z.json`、`f05-frame-content-probe.json`、`f05-blocked-subframe.logcat.txt` |
| F-08 Cookie 异步化 | **PASS（持久化）/ 部分 NOT_RUN** | `f08-cookie.log` |

### 1.1 本轮修复记录

1. **F-05 子框架拦截补强（必须修复项）**：首轮 CDP 证据显示 `shouldOverrideUrlLoading` **不会**被 Android WebView 的子框架（iframe）导航回调，导致不可信 `https://example.com/` iframe 在首轮修复后仍实际加载出页面（`title: Example Domain`）。本轮在 `WebViewClient` 增加 `shouldInterceptRequest` 拦截：仅针对非主框架的**文档型请求**（`Sec-Fetch-Dest=iframe/frame/fencedframe`，或缺失该头时 `Accept` 含 `text/html`），若 scheme 非 https 或 host 不在可信列表，直接返回 `403 Blocked` 空响应（不发起真实网络请求）；图片/脚本/XHR 等子资源不受影响。
   - 回归证据（登录页 `https://zc.quanlianbao.cn/mobile/#/login`，token 长度 32）：
     - 可信 https iframe `https://zc.quanlianbao.cn/favicon.ico` 正常加载（frame 内容 `favicon.ico (64×64)`，`html=299`）；
     - 不可信 https iframe `https://example.com/` 被拦截：logcat `blocked subframe document: scheme=https dest=null`，frame 内容为空文档（`html=39`，无 "Example Domain" 正文）；
     - `http://zc.quanlianbao.cn/mobile/`、`tel:`、`mailto:`、`geo:`、`intent:`、`file:`、`content:`、`blob:` iframe 均未加载内容（空文档/`about:blank`），**未**触发顶层导航、未弹出外部浏览器/拨号，顶部 Activity 始终是 `com.quanlian.office.debug/.MainActivity`；
     - 主页面 href、桥令牌在全部步骤保持不变，`final_state` 无 FATAL/ANR。
2. **P2 编译修正**：Compose `isSystemInDarkTheme()` 不能在 `rememberSaveable` lambda 内调用，已移至外层；补齐全部 `p2_*` / `nav_*` 字符串资源与 `ProfileScreen` 的 `MaterialTheme` 导入。

## 2. F-01 下载桥令牌与 iframe 安全（11 项）

实现：`onPageStarted` 清空 `bridgeToken`；`onPageFinished` 用 `SecureRandom` 生成 128-bit 十六进制令牌写入 `window.__qlBridgeToken`（仅主框架）；`DownloadBridge.saveBase64(name, mime, base64, token)` 使用常量时间比较并校验可信域名；blob shim 自动回传令牌。

| # | 检查项 | 结果 | 证据/说明 |
|---|---|---|---|
| 1 | 真实登录页令牌存在 | PASS | `#/login` 页面 `window.__qlBridgeToken` 长度 32、hex；`info-*.json` |
| 2 | 登录后调用 | **NOT_RUN** | 需用户在模拟器手动登录；本轮未登录，机制与页面加载态一致 |
| 3 | 可信主页面调用 | PASS | 正确令牌生成文件 SHA256 与预期一致（`3bbad0ba…ef39d`），内容 `P1-F01-OK` |
| 4 | 跨域 iframe 不可调用 | PASS | `sandbox="allow-scripts"` srcdoc iframe 读令牌/调用父桥均 `SecurityError`，未生成攻击文件；令牌未泄露 |
| 5 | 同源 iframe 能力评估 | PASS（评估记录） | 同源 srcdoc iframe 可读父页面令牌并调用 `saveBase64`（`token_len=32|call_ok`）。同源内容属可信主文档自生成内容，属可信边界；桥仅保存文件能力（≤20MB、文件名净化），不含读取/执行/认证能力。**残余**：若 H5 存在 DOM XSS，同源 iframe 可经令牌调用保存文件（无数据外泄通道）。 |
| 6 | 错误/缺失令牌 | PASS | 3 参调用 `Method not found`，无文件；空令牌、32 位错误令牌、31 位错误令牌均被拒绝且无异常、无文件 |
| 7 | 外跳后旧令牌失效 | PARTIAL | 未单独做外跳浏览器复测；主框架重载（`Page.reload`）后旧令牌被拒、新令牌生效，`onPageStarted` 清空逻辑覆盖导航离页 |
| 8 | 刷新后旧令牌失效 | PASS | `token_rotation_on_reload`: rotated=true、oldTokenRejected=true、newTokenAccepted=true、hookedAfterReload=true |
| 9 | 销毁后失效 | PASS | `am force-stop` + 重启后新令牌与旧令牌不同，旧令牌被拒（`token_rotation_on_process_restart`） |
| 10 | 不可信页面不能调用其他敏感原生功能 | PASS | 桥暴露面：`Object.keys(window.CloudPivotDownload)=["saveBase64"]`，原型仅 `constructor`，无其他 `@JavascriptInterface`；跨域 iframe 无令牌 + 子框架文档被 F-05 拦截 |
| 11 | “随机令牌≠完整来源认证”评估 | PASS（评估记录） | 桥暴露范围最小化（仅 `saveBase64`）+ 令牌门禁（缺失/错误均拒绝）+ 可信 host 校验 + `setAcceptThirdPartyCookies(false)` + 子框架文档拦截。**残余**：`addJavascriptInterface` 注入对象在所有 frame 可见（跨域 iframe 可枚举到对象，但无令牌无法调用且不可信文档已在网络层被拦截）；未做按 frame 来源的细粒度鉴权（WebView API 不直接提供）。 |

## 3. F-02 `saveBase64`（16 项）

实现：`MAX_BRIDGE_BASE64_CHARS=28*1024*1024`（解码前预检）→ 解码后 `MAX_BRIDGE_DOWNLOAD_BYTES=20MB` 校验 → 单线程 `bridgeSaveExecutor` 后台解码/写盘（Q+ MediaStore `IS_PENDING`，异常删除半成品；<Q 公共 Downloads）→ 主线程 `mainHandler` 提示。

| 检查项 | 结果 | 证据/说明 |
|---|---|---|
| 16B | PASS | size=16，SHA256 匹配 |
| 1MB | PASS | 1,048,320 B，SHA256 匹配，调用返回 196ms（主线程未阻塞） |
| 12MB | PASS | 12,582,912 B，SHA256 匹配，调用返回 836ms，等待 527ms 后文件就绪 |
| 超限（解码后 >20MB） | PASS | 22,020,096 B 被拒，不落盘；20MB 限制未放宽 |
| 超限（解码前 >28M 字符） | PASS | 29,360,129 字符预检拒绝，不落盘 |
| 非法 Base64 | PASS | 后台捕获 `IllegalArgumentException: bad base-64`，无文件、不崩溃 |
| 非法 MIME | **观察项（通过但需记录）** | `mimeType="invalid mime/type"` 未做白名单，MediaStore 规整为 `text/plain` 保存 5B，无崩溃。**建议后续**：限制为常见下载 MIME 白名单或统一 `application/octet-stream` |
| 重复文件名 | PASS | 自动重命名为 `ql_p1_f02_dup (1).txt` |
| 超长文件名 | PASS | 234 字符名被净化/截断后保存并可按前缀检索 |
| 中断/保存中退出 | PASS | 12MB 保存中双击返回退出到 Launcher，文件 SHA256 完整；进程仍 cached（未发生 onDestroy 竞争崩溃） |
| 写入失败清理 | **NOT_RUN** | 未人为制造写盘失败（依赖代码路径：异常时删除 MediaStore 半成品，构建与静态审计确认） |
| 销毁时下载 | PASS | 与“保存中退出”同场景验证：文件完整、无崩溃 |
| 不崩溃/无 ANR | PASS | `f02-*.json` 与 logcat 无 FATAL/ANR |
| 用户可找到文件 | PASS | 文件位于公共 `Download`（`/sdcard/Download/ql_p1_*`） |
| 20MB 上限未放宽 | PASS | 常量 20MB 保留 |
| 主线程不阻塞 | PASS | 解码/写盘在 `bridgeSaveExecutor`；调用返回毫秒级（16B 135ms，含 CDP 往返） |

> 说明：JNI 字符串跨桥拷贝仍随 payload 线性耗时（发生在 WebView 桥接线程，非 Android 主线程），不在本次范围；残余记录同前。

## 4. F-03 滚动监听去抖

- 改动：`setOnScrollChangeListener` 仅在 `(scrollY <= 0)` 结果变化时写 `swipeRefresh.isEnabled`（避免每帧写状态）。
- 状态：**BLOCKED（收益未量化）**。模拟器本轮处于登录页/加载态，无稳定真实列表数据；未取得改前/改后 `gfxinfo`/Perfetto 帧率对比、下拉刷新实测。
- 已完成：构建通过；滚动冒烟无崩溃/应用 ANR（前序阶段记录）。
- 按新验收口径，原阶段记录“PASS（构建+冒烟）”**降级为 BLOCKED**，待用户手动登录后在同一模拟器、同一页面补测帧率与主线程耗时后再判 PASS。

## 5. F-04 生命周期（`f04-lifecycle.log` / `f04-recreate.log` / `f04-renderer-recovered.png`）

| 检查项 | 结果 | 说明 |
|---|---|---|
| 前后台切换 | PASS | HOME → 返回，Activity 恢复，pid/页面正常 |
| 连续进出（加载中退出） | PASS | 多次启停，无崩溃/ANR |
| 双击返回退出 | PASS | 回到 Launcher，无 `webview destroy failed` |
| 后台销毁后重建（`always_finish_activities=1`） | PASS | HOME 后重新启动 `TotalTime 728ms`，WebView 恢复 `#/login`，无 FATAL（测试后已还原该设置） |
| 文件选择生命周期 | PASS | chooser 打开 → HOME → 返回 chooser → BACK 回 MainActivity；取消后退出正常 |
| 相机权限 / getUserMedia | PASS | 授权后 `stream_ok:1`；退出无崩溃（相机权限弹窗流程已覆盖） |
| 用户手动改配置重建 | **NOT_RUN** | `MainActivity` 声明 `configChanges="orientation|screenSize|uiMode|..."`，旋转/深浅色不重建 Activity；未模拟系统杀进程后恢复 |
| Renderer 异常 | PASS（记录） | `adb root` 后 kill WebView renderer（PID 8782）：logcat `Renderer process crash detected`、`CloudPivot: WebView render process gone, didCrash=false`，`onRenderProcessGone` → `recreate()`，新 Activity 恢复（页面回到 `#/login`，见 `f04-renderer-recovered.png`），无应用崩溃 |
| 资源清理审计 | PASS（代码+日志） | `onDestroy`：`mainHandler.removeCallbacksAndMessages(null)`、`filePathCallback` 置空、`networkMonitor.stop`、`bridgeToken=""`、关闭 `bridgeSaveExecutor`/`cookieExecutor`、移除 JS 接口、`webChromeClient=null`、空 `WebViewClient`、`removeView`、`destroy()`；logcat 无 `webview destroy failed` |

## 6. F-05 导航与 iframe 边界（修复后回归）

见 §1.1。修复后 `f05-2026-12-20T07-00-54-884Z.json` 与 `f05-frame-content-probe.json` 证明：
- 不可信 https iframe → 内容空（被拦截），未发起真实页面加载；
- 可信 https iframe → 正常显示；
- http / tel / mailto / geo / intent / file / content / blob iframe → 空文档，无顶层导航、无外部应用、无崩溃；
- 主页面保持 `#/login` SPA、令牌未刷新（未发生整页重载）、顶部 Activity 不变。
- **残余**：拦截依赖 Chromium 请求头（`Sec-Fetch-Dest` 或 `Accept: text/html`），若未来 WebView 改变请求头行为需回归；主框架外跳外部应用行为沿用原白名单逻辑，本轮未重复外跳矩阵。

## 7. F-08 Cookie 异步化

实现：`cookieExecutor` 单线程守护线程；`onPause` 后台 `CookieManager.flush()`；`handleDownload` 后台 `getCookie` + `DownloadManager.enqueue`；Toast 经 `mainHandler` 回主线程；`onDestroy` `shutdown()`。

| 检查项 | 结果 | 说明 |
|---|---|---|
| 后台 flush 写入 | PASS | 设置测试 Cookie → HOME 后台 → `am force-stop` → 重启后 Cookie 仍在（`ql_f08_probe=1`，`f08-cookie.log`） |
| 无 `cookie flush failed` | PASS | logcat 无相关告警 |
| 退出清理 / 退出登录清会话 | **NOT_RUN** | 需用户同意清除当前会话；前序阶段已通过 debug 包验证清除流程 |
| 登录/刷新/后台恢复/进程重启 | 部分 PASS | 进程重启后 Cookie 持久化已验证；真实登录后的刷新/过期未验证（未登录） |
| 下载请求 `getCookie`+enqueue | **NOT_RUN** | 登录页无下载入口；需登录业务页触发 |
| 异步导致请求提前发送 | PASS（代码） | `getCookie` 与 `enqueue` 在同一后台任务内顺序执行，`Request` 构造完成后才 `enqueue`，未提前发送 |

## 8. 已知限制与下一步

- 模拟器为 headless/软件渲染，网络慢，H5 冷加载常需 15–30s；不将环境等待误判为缺陷/性能收益。
- 需用户手动登录模拟器后补测：F-01 登录后调用、F-03 帧率对比、F-08 下载链路、F-04 进程被杀恢复；TD-03 只读接口排查见 `docs/bugs/TD-03-APPLICATION-DETAIL-BLANK.md`。
- 原始证据：`artifacts/testing/p1/`。

## 9. 阶段二十七补充复测（2026-12-20，自主执行模式）

> 本轮会话状态：模拟器 `localStorage.token` 不存在（只读 CDP 探测，`artifacts/p27/`）；项目内无已授权测试凭据的本地安全配置；尝试用系统注入的凭据占位符执行表单登录后确认占位符在本环境未填充实际值（无效凭据尝试即停止，未暴力重试）。**因此所有需要登录态的在线用例如实标记 BLOCKED，不以任何方式伪造会话。**

### 9.1 F-01 下载桥安全（补充）

| 检查项 | 结果 | 说明 |
|---|---|---|
| AndroidX WebKit `WebViewCompat.addWebMessageListener` 调研 | **PASS（评估记录，未替换实现）** | API 属 `androidx.webkit:webkit:1.11.0`（已引入），`WebViewFeature.WEB_MESSAGE_LISTENER` 在当前 WebView（Chrome/124）受支持；`allowedOriginRules` 可按来源放行（如 `https://zc.quanlianbao.cn`）、`isMainFrame`/`sourceOrigin` 在 `WebMessageCompat`/`WebMessageListenerCompat` 可获得。**结论**：技术可行，且能把「JS 桥对象对所有 frame 可见」收紧为「指定来源+主/子框架可见性可控」，优于现有 `addJavascriptInterface`+令牌。**未替换原因**：替换涉及 blob shim 全链路与回归（需登录态下载用例配合），且现实现（令牌+可信域+子框架拦截）经阶段二十六验证有效；列为下一阶段独立任务，经回归后再切。 |

### 9.2 F-03 滚动性能（合成测试）

| 检查项 | 结果 | 说明 |
|---|---|---|
| 合成页面构建（100/500/1000 行） | PASS | `artifacts/testing/f03-scroll-page.html`（仅 Debug/内部验证，不入正式导航）；本地 HTTP（adb reverse 8090）加载，规避 file:// 禁用 |
| 连续滚动稳定性（各 60 次 swipe + 每 500ms 状态更新） | PASS | 三组均无崩溃/ANR，页面交互正常 |
| PSS 内存 | PASS（相对值） | 114,184 / 111,028 / 112,564 KB（100/500/1000 行），行数增长对内存影响平缓 |
| 帧耗时（gfxinfo janky/p90/p95/p99） | **EMULATOR_LIMITATION** | `swiftshader_indirect` 软件渲染下 janky=100%（454/454、676/676、670/670，`artifacts/testing/p1/f03-synth-*.json`）；软件渲染无法满足 16.67ms 帧截止，**帧率指标在本模拟器无区分度**，不得用于任何优化结论 |
| 真实业务列表滚动对比 | BLOCKED | 需登录态进入真实列表页 |
| F-03 修复（滚动去抖）收益判定 | 维持 BLOCKED | 同阶段二十六口径：改前/改后帧数据均无法在本环境采集；不冒充收益 |

### 9.3 F-05 导航安全（静态审查补充）

| 检查项 | 结果 | 说明 |
|---|---|---|
| HTTP 重定向 | PASS（代码审查） | 子框架拦截发生在 `shouldInterceptRequest`（资源请求层），重定向后的最终文档请求仍会再次经过该层；主框架 http→https 升级逻辑未变 |
| 请求头缺失场景 | PASS（记录） | `Sec-Fetch-Dest` 缺失时退化为 `Accept: text/html` 判断；两者皆缺失时**不拦截**（放行）——这是已记录的启发式边界：**请求头启发式不是完整的来源安全保证**，纵深防御仍依赖主框架 `handleUri` 白名单 + 桥令牌 |
| blob/data/about:blank | PASS（代码审查） | `shouldInterceptRequest` 只处理 http/https 文档；blob/data 子框架由 `handleUri` 的 scheme 拦截（阶段二十六回归覆盖）；about:blank 无网络请求 |
| 正常业务附件预览 | BLOCKED | 需登录态触发附件预览链路 |

### 9.4 F-08 Cookie 生命周期（补充）

| 检查项 | 结果 | 说明 |
|---|---|---|
| 并发下载与退出登录竞争 | BLOCKED | 需登录态+真实下载入口 |
| Cookie 清理后旧请求是否仍可执行 | BLOCKED | 需登录态；现有保护：`clearSession` 同时清 Cookie/WebStorage/缓存/历史 |
| 退出清理 | BLOCKED | 阶段二十四已验证 debug 包退出流程；本轮不为复测而清除环境 |

### 9.5 F-01/F-02/F-04 登录后用例

全部 **BLOCKED**（同 §9 会话状态说明）。

### 9.6 阶段二十七结论汇总

| 专项 | 阶段二十六 | 阶段二十七 |
|---|---|---|
| F-01 | PASS（11 项） | 补充 WebMessageListener 调研 PASS（未替换）；登录后用例 BLOCKED |
| F-02 | PASS（16 项） | 无新增（需登录态的用例 BLOCKED） |
| F-03 | BLOCKED | 合成测试 PASS+EMULATOR_LIMITATION（帧率）；真实列表 BLOCKED |
| F-04 | PASS | 无新增（进程被杀恢复 BLOCKED） |
| F-05 | PASS（修复后回归） | 静态审查补充 PASS（重定向/头缺失/blob 边界） |
| F-08 | PASS（持久化） | 下载/退出竞争 BLOCKED |

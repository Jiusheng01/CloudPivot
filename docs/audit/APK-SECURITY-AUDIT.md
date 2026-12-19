# APK 安全审计（APK-SECURITY-AUDIT）

> 审计对象：**v0.2.1**（`com.quanlian.office` 0.2.1(6)），SHA256 `cdcf930daf92e264dd70907c415d2f526362872275ffa9c412000abd18013c71`；基线 v0.1.3（单 H5 容器）。v0.2.0 原生 5 标签实现已被 v0.2.1 回退，其评审结论保留在文末历史章节。v0.3.0（品牌/UI 重构）校验见 `docs/visual-review.md` 第 4 节：TLS/域名/权限/JS 桥/Release 关闭调试/allowBackup 等基线不变，JS 桥改名 `CloudPivotDownload`，新增 `importantForAutofill=noExcludeDescendants` 与登录表单 `change` 兼容（不增删/隐藏 DOM）。
> 标签：`observed` / `inferred` / `unverified` / `N/A`。

## 1. 构建与签名配置（observed）

| 检查项 | 结果 | 等级 |
|---|---|---|
| Release 签名使用内部测试证书（`keystore/internal-test.jks`，`.gitignore` 不入库） | 通过 | observed |
| 签名方案 v2（v1/v3/v3.1/v4 未启用；minSdk 24 下 v2 足够） | 通过（`apksigner verify` 输出 `v2: true`） | observed |
| 与 v0.1.0~v0.2.0 同证书覆盖安装 | 通过（证书 SHA256 `d0e0f3c3…775330`） | observed |
| `debuggable=false`（Release） | 通过 | observed |
| `allowBackup=false`、`usesCleartextTraffic=false` | 通过（aapt2 xmltree） | observed |
| `network_security_config`（仅系统信任锚，明文禁止） | 通过 | observed |
| WebView 调试：Release 关闭；仅 debug 验证包（`com.quanlian.office.debug`）在 `BuildConfig.DEBUG` 下开启 `WebContentsDebuggingEnabled` | 通过；debug 包不发布，测试结束已登出 | observed（代码 + 真机） |
| `android:exported` 显式声明 | 全部 Activity 显式；仅 `SplashActivity`（LAUNCHER）与 AndroidX `ProfileInstallReceiver`（DUMP 保护）exported=true | observed |

## 2. 权限最小化（observed）

| 权限 | 用途 | 评估 |
|---|---|---|
| INTERNET | 访问云枢 | 必需 |
| ACCESS_NETWORK_STATE | 断网检测/自动重试 | 合理 |
| CAMERA | 扫码/拍照上传 | 合理，运行时申请 |
| WRITE_EXTERNAL_STORAGE (maxSdk 28) | Android 9 及以下下载/Blob 保存 | 仅旧系统；10+ 用 MediaStore |
| 未申请 | 定位、通讯录、短信、存储全盘、安装应用、悬浮窗、读日志、后台运行 | 符合最小化 |

## 3. 网络与 WebView 安全（observed 代码 + 静态验证）

| 检查项 | 结果 |
|---|---|
| 可信域名判定 | `Uri.host` 严格等于配置服务器 host（忽略大小写）；未配置/空 host 拒绝 |
| 协议 | 仅 https；可信 http 升级为 https；其他 http 拒绝并提示 |
| SSL 证书错误 | `handler.cancel()` + 错误页，无 bypass/自定义 TrustManager |
| 混合内容 | `MIXED_CONTENT_NEVER_ALLOW` |
| 文件访问 | `allowFileAccess=false`；`allowContentAccess=true`（文件选择需要） |
| 外链 | 非可信 https 交系统浏览器；`intent/file/content/javascript/data/blob` 一律拦截；`tel/mailto/sms/geo` 系统处理 |
| JS 桥 | 仅 `CloudPivotDownload.saveBase64(fileName, mimeType, base64)`（v0.3.0 起改名，原 `QuanlianDownload`）；校验发起页面为可信域名；单文件 ≤ 20MB；文件名过滤非法字符；无读取/执行/认证能力 |
| 文件选择 | 仅 `ACTION_GET_CONTENT` + 可选相机拍照（FileProvider 临时授权）；不接受任意本地路径 |
| 下载 | `DownloadListener` 仅可信 host；Cookie 仅取目标 URL 对应 Cookie；Blob 下载经 JS 桥校验 |
| 扫码结果 | 仅可信 host 的 https 可加载；http 升级 https；其他内容仅提示不加载；日志仅记 host 与分支，不记录二维码内容 |
| 会话清理 | v0.2.1 修复：设置页「退出登录并清除会话」→ 清 Cookie（`removeAllCookies` + `flush`）+ `WebStorage.deleteAllData` → `RESULT_SESSION_CLEARED` 回调主界面 → `clearHistory`、`clearCache(false)`、重载入口 → 登录页（真机验证，见 DEVICE-TEST-REPORT） |
| 二维码/剪贴板 | 无剪贴板读取，无后台剪贴板监听 |

## 4. 敏感信息与隐私

| 检查项 | 结果 | 等级 |
|---|---|---|
| 源码/资源/日志/APK 中硬编码账号密码/Token/Cookie | 未发现（dex URL 仅默认服务器；凭据关键字仅命中 AndroidX/ZXing 符号） | observed |
| 日志输出敏感数据 | `Log.i` 仅记录 host 与接受/拒绝分支；异常日志为通用消息 | observed |
| 测试凭据 | 仅环境变量 `TEST_USER`/`TEST_PWD`；本轮验证由用户本人在真机手动登录，未向任何文件/命令写入密码 | observed |
| 接口实时验证数据 | 通过 debug 包 CDP 只读 GET；Token 仅在页面内存读取组头，不落盘；只保存 HTTP 状态/errcode/errmsg/结构摘要（键名、类型、长度、计数），不保存原始响应 | observed |
| 第三方数据上传 | 无统计分析/广告/推送 SDK | observed |
| 截图/证据脱敏 | 截图仅含登录页/业务首页/设置页；无姓名/手机号/Token | observed |

## 5. 新增/变更代码安全评审（v0.2.1）

| 变更 | 风险点 | 结论 |
|---|---|---|
| 回退 v0.2.0 多标签与原生 5 标签（删除 `MainTab`、`ui/WebTabPage`、通讯录占位页、原生「我的」） | 减少 WebView 实例与页面状态，攻击面缩小；消除双导航 | 通过（净减代码） |
| `MainActivity` 注册 `settingsLauncher`（`registerForActivityResult`）接收 `RESULT_SESSION_CLEARED` | 回调中清历史/缓存并重载入口；无外部输入 | 通过 |
| `SettingsActivity` 恢复 `RESULT_SESSION_CLEARED = 100` 并仅在 `clearSession()` 成功后 `setResult` | 清会话失败不会误报成功；仍走原有 Cookie/WebStorage 清理 | 通过 |
| debug 构建 `resValue app_name = "云枢·验证"` + 独立 `applicationIdSuffix .debug` | 仅 debug；与正式包并存不覆盖；不进入 release APK（release 审计确认 label 为「云枢」、包名 `com.quanlian.office`） | 通过 |

## 6. 残余风险

1. **登录后业务权限**：客户端无法验证服务端权限模型；一切以云枢服务端为准。单账号（`admin:false`）只读接口达 L4；**多账号/多组织隔离（L5）未验证**，故通讯录类不做原生界面。
2. **H5 侧 XSS/跳转**：依赖云枢官方前端安全质量；原生仅做 URL/域名边界与危险 scheme 拦截。
3. **系统 WebView 漏洞**：依赖设备系统 WebView 版本更新（应用层 N/A）。
4. **内部测试证书**：正式发布前需替换为正式签名并妥善保管。
5. **JS 桥**：`saveBase64` 接收页面传入的 base64，已限制域名与大小；可信域名内被注入仍需云枢前端防护。
6. **debug 验证包**：`com.quanlian.office.debug` 开启 WebView 调试，仅限内部验证，**不得分发**；本轮验证结束已退出登录。

---

## 附录：v0.2.0 安全评审结论（历史，已回退）

v0.2.0 多标签 WebView（每标签独立 WebView + 同 JS 桥名绑定独立 `DownloadBridge(page)` 校验来源）、退出登录重置全部标签、扫码结果写入当前标签、文件选择回调绑定 `chooserPage` 等评审均通过；其"未开放通讯录占位页"与"原生会话状态推断"仅展示用途、不作权限依据。v0.2.1 回退后上述新增面均已移除，仅保留 `RESULT_SESSION_CLEARED` 联动。

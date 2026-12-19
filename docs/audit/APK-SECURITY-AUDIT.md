# APK 安全审计（APK-SECURITY-AUDIT）

> 审计对象：v0.2.0（`com.quanlian.office` 0.2.0(5)），SHA256 `10bf50c0…af1fc9d7`。基线 v0.1.3。
> 标签：`observed` / `inferred` / `unverified` / `N/A`。

## 1. 构建与签名配置（observed）

| 检查项 | 结果 | 等级 |
|---|---|---|
| Release 签名使用内部测试证书（keystore 不入库 `.gitignore`） | 通过 | observed |
| 签名方案 v2 | 通过（v1/v3 未启用，minSdk 24 下 v2 足够） | observed |
| v0.1.3 → v0.2.0 同证书覆盖安装 | 通过 | observed |
| `debuggable=false`（Release） | 通过（Manifest/默认） | observed |
| `allowBackup=false` | 通过 | observed |
| `usesCleartextTraffic=false` + `network_security_config`（仅系统信任锚，明文禁止） | 通过 | observed |
| WebView 调试：`setWebContentsDebuggingEnabled(BuildConfig.DEBUG)` | Release 关闭 | observed（代码） |
| `android:exported` 显式声明 | 全部 Activity 显式；仅 Splash exported=true（LAUNCHER 必需） | observed |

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
| JS 桥 | 仅 `QuanlianDownload.saveBase64(fileName, mimeType, base64)`；校验发起页面为可信域名；单文件 ≤ 20MB；文件名过滤非法字符；无读取/执行/认证能力 |
| 文件选择 | 仅 `ACTION_GET_CONTENT` + 可选相机拍照（FileProvider 临时授权）；不接受任意本地路径 |
| 下载 | `DownloadListener` 仅可信 host；Cookie 仅取目标 URL 对应 Cookie；Blob 下载经 JS 桥校验 |
| 扫码结果 | 仅可信 host 的 https 可加载；http 升级 https；其他内容仅提示不加载；日志仅记 host 与分支，不记录二维码内容 |
| 会话清理 | 退出登录清除 Cookie + WebStorage 并重置全部 WebView；`onPause` 时 flush Cookie |
| 二维码/剪贴板 | 无剪贴板读取，无后台剪贴板监听 |

## 4. 敏感信息与隐私

| 检查项 | 结果 | 等级 |
|---|---|---|
| 源码/资源/日志/APK 中硬编码账号密码/Token/Cookie | 未发现（dex 字符串审计仅默认服务器 URL） | observed |
| 日志输出敏感数据 | `Log.i` 仅记录 host 与接受/拒绝分支；异常日志为通用消息 | observed |
| 测试凭据 | 仅通过环境变量 `TEST_USER`/`TEST_PWD`；本次未提供，未写入任何文件 | observed |
| 首次/第三方数据上传 | 无统计分析 SDK、无广告 SDK | observed |
| 截图/证据脱敏 | 真机截图仅含登录页/原生页面；eTeams 研究截图已高斯模糊去除姓名/头像/组织/联系人 | observed |

## 5. 新增代码安全评审（v0.2.0）

| 变更 | 风险点 | 结论 |
|---|---|---|
| 多标签 WebView（每标签独立 WebView + 同一 JS 桥名） | 每个 WebView 绑定独立 `DownloadBridge(page)`，保存时校验发起页面 URL host | 通过 |
| 会话状态推断展示 | 仅用于「我的」页文案，不参与任何访问控制 | 通过 |
| 退出登录联动 | 清 Cookie/WebStorage 后重置所有标签，避免残留旧页面继续显示业务数据 | 通过 |
| 扫码结果写入当前标签 | 若当前为原生标签则先切回首页再加载；仍走可信域名校验 | 通过 |
| 文件选择回调 | `chooserPage` 仅记录来源标签，回调只交给原 `ValueCallback`；无跨页面泄漏 | 通过 |
| 未调用 `removeAllCookies` 同步回调 | WebView 清 Cookie 是异步行为，`flush` + 重置加载为目标路由；如个别机型残留可后续监听 `removeAllCookies(null)` 回调 | 待观察（unverified） |

## 6. 残余风险

1. **登录后业务权限**：客户端无法验证服务端权限模型；一切以云枢服务端为准（unverified，B-01 阻塞）。
2. **H5 侧 XSS/跳转**：依赖云枢官方前端安全质量；原生仅做 URL/域名边界与危险 scheme 拦截。
3. **系统 WebView 漏洞**：依赖设备系统 WebView 版本更新（已知限制，N/A 于应用层）。
4. **内部测试证书**：正式发布前需替换为正式签名并妥善保管（当前仅内部测试）。
5. **JS 桥**：`saveBase64` 接收页面传入的 base64，已限制域名与大小；恶意页面若在可信域名内被注入仍需云枢前端防护。

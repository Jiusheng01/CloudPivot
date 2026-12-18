# 兼容性说明（普通 WebView vs 钉钉/企微容器）

## 1. 实测结论（普通移动 Chrome UA + Edge 内核，非钉钉容器）

| 项 | 结果 | 证据 |
|---|---|---|
| `/mobile/` 可访问 | 200，返回移动端 SPA HTML | `evidence/test-results/api-smoke-result.json` |
| `/mobile/config.js` | `isMobile:true`、`apiHost=host+/api`、`oauthHost=host+/user` | 同上 |
| 登录页渲染 | 正常（"欢迎使用奥哲·云枢"、账号/密码输入框、登录按钮、当前组织与切换组织） | `evidence/screenshots/h5-01-login-page.png`、`h5-smoke-result.json` |
| 首屏耗时（冷缓存，桌面 Edge 移动模拟） | 约 8.0 秒（`waitForSelector(password)` 8006ms） | `h5-smoke-result.json` |
| 控制台致命错误 | 无（仅有一条密码框不在 form 内的 DOM verbose 提示） | 同上 |
| 登录接口 | 可正常发起 `getKey → get_code`，返回业务错误码（账号密码错误）而非协议错误 | 同上 + `api-smoke-result.json` |
| 钉钉/企微 UA 依赖 | 登录页不依赖；`config.js`/H5 内钉钉相关逻辑按 UA 分支，普通 WebView 不伪造 UA，相关 JSAPI 能力（钉钉免登、钉钉扫码、钉钉消息打开方式）不可用 | 勘察 `02`、`01` |
| `mobileView` / `weapp` | 不存在（移动端为独立 H5，不是 PC 页面响应式开关） | 勘察 `02` 关键词统计 |

## 2. 普通 WebView 中需要原生壳处理的问题与对策

| 问题 | 现象/风险 | App 对策 |
|---|---|---|
| 首次加载慢 | 官方首屏需加载 6 个预加载 chunk + main（约 2.8 MB）及后续路由 chunk，实测约 8 秒 | 启动页 + 加载态 + 顶部进度条；不显示空白 WebView |
| 文件选择 | `<input type=file>` 在 WebView 中默认不弹选择器 | `onShowFileChooser` 实现相册/文件选择 + 多选 + 相机拍照（FileProvider） |
| 相机 | H5 无法直接调起系统相机 | 同上（`ACTION_IMAGE_CAPTURE` + FileProvider + 运行时相机权限） |
| 附件下载（http/https） | WebView 默认不处理 | `DownloadListener` → DownloadManager（带 Cookie/UA，通知栏提示） |
| 附件下载（Blob） | H5 部分下载通过 XHR + Blob 生成 `blob:` 链接，WebView 原生不落盘 | 注入脚本拦截 `a[download][href^=blob:]` → base64 → 受限 JS 桥接保存到「下载」目录（≤20MB） |
| 文档预览 | 依赖服务端 `plugin/documentProcess` 插件返回 `documentUrl` | 不改造，H5 内直接展示；若服务端未启用插件则按 H5 原有提示降级（**待验证**插件状态） |
| 返回键 | Android 返回键默认直接退出 Activity，导致 H5 路由栈丢失 | 拦截返回键：`canGoBack()` → `goBack()`，根页面双击退出 |
| 键盘遮挡 | `adjustResize` 与 H5 输入框滚动 | Manifest 设置 `windowSoftInputMode="adjustResize"`；H5 自身有滚动容器 |
| 人员/日期/下拉选择 | H5 内部弹层（Vant/H3 组件）在 WebView 中正常渲染（实测登录页组件渲染正常） | 复用 H5 弹层，不拦截 |
| 旋转屏幕/重建 | Activity 重建会重新加载 H5 | `configChanges` 声明避免重建；状态由 H5 路由保持 |
| 网络中断 | 显示 WebView 默认错误页，体验差且无重试 | 自定义错误页（区分断网/一般错误）+ 重试按钮 + 网络恢复自动重试 |
| 证书异常 | 默认可能展示继续访问选项 | 直接取消并显示错误页，不允许 bypass |
| 非可信链接 | 可能跳出业务域 | 白名单：可信域名内加载，其他 https 交系统浏览器，危险 scheme 拦截 |
| 钉钉/企微容器能力 | 普通 WebView 无 JSAPI | 不伪造 UA/身份；账号密码/验证码登录仍可用；如企业要求钉钉免登，可在后续版本评估官方钉钉 SDK 集成 |

## 3. 兼容性边界（如实记录）

1. 本机无 Android 真机/模拟器（CPU 虚拟化被禁用，x86_64 模拟器要求硬件加速，启动失败），因此**未在 Android 设备上实测 WebView 内核版本差异**（如 Android 7 的 WebView 66、Android 14 的 WebView 120+）。
2. 上述 H5 渲染验证使用桌面 Edge（Chromium 内核）+ 移动 UA/视口，与 Android WebView 同源内核但版本与系统 WebView 可能不同；需在真机到位后按 `docs/test-report.md` 的"待执行用例"补测。
3. 钉钉/企微容器专属能力（免登、JSAPI 扫码、消息通知跳转）在普通 WebView 中不可用，属预期降级而非缺陷。

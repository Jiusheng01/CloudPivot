# 认证研究（AUTH_RESEARCH）

> 审计对象：`cloudpivot-mobile-app` master（**v0.3.0**）。
> 本文件聚焦「原生壳 + 云枢 H5」体系下的登录、Cookie/Session、会话判定、退出登录与多组织切换现状。
> 引用：`docs/research/api-validation/AUTH-SESSION-VALIDATION.md`（真机实测 2026-12-19，云枢 8.6.51）与本仓库源码。

## 1. 现有登录机制

- **原生壳不实现登录**：无登录页面、无认证接口调用、不读写 Token/Cookie（`MainActivity.kt:59-63` 设计约束）。登录完全由官方 H5 承担。
- 加载链：`SplashActivity`（600ms）→ `MainActivity.onResume` 检测服务器变更 → `loadStartPage()` → `webView.loadUrl(AppPrefs.startUrl())`（`MainActivity.kt:688-705,814-822`）。
- 入口 URL = `{server}/mobile/`（`AppPrefs.kt:26-30`，默认 `https://zc.quanlianbao.cn/mobile/`）。未登录时 H5 hash 重定向到 `#/login` 官方登录页。
- 官方登录链路（H5 内完成，RSA 加密）：
  1. `GET {host}/user/public/getKey` → RSA 公钥（公开，实测 200）；
  2. 前端 JSEncrypt 加密密码；
  3. `POST {host}/user/login/Authentication/get_code`；
  4. `GET {host}/user/login/Authentication/get_token`；
  5. 写 `localStorage`：`token / refresh_token / expireTime / corpId`；
  6. `GET {host}/api/api/organization/user/info_login` → 当前用户（含 admin 标志）。
  引用：`AUTH-SESSION-VALIDATION.md:30-38`。

## 2. 会话载体与 Cookie 管理（原生侧）

- 会话数据存放：WebView `localStorage`（`token` 753 字符、`refresh_token`、`expireTime`、`corpId`）+ Cookie + `sessionStorage.user`（键名见 `AUTH-SESSION-VALIDATION.md:47-51`）。
- 原生不读取、不打印、不落盘任何会话内容（`MainActivity.kt:59-63`；`docs/security.md:8`）。
- 原生 Cookie 策略：
  - `setAcceptCookie(true)`、`setAcceptThirdPartyCookies(webView, false)`（`MainActivity.kt:267-270`）；
  - `onPause` → `CookieManager.getInstance().flush()`（`810`）；
  - 下载时仅取目标 URL 对应 Cookie 附加给 DownloadManager（`576`）。

## 3. 会话有效性判定依据

**权威口径（服务端返回，非 URL/标题/Cookie 存在性）**：

1. `GET {server}/api/api/organization/user/info_login` 返回 `errcode=0` 且 `data.id` 非空 → 会话有效；
2. 任一业务只读接口返回 HTTP 401 / `errcode=401` → 会话失效（如无 Token `Full authentication is required…`、无效 Token `Cannot convert access token to JSON`）；
3. `errcode=40005`（无权限，如普通账号调 `get_corp_root_dept_info`）≠ 会话失效；
4. `errcode=10005/10009/50000` 表示接口可达但参数/类型/服务异常。
引用：`AUTH-SESSION-VALIDATION.md:65-71`（实测）。

- **原生现状**：应用内无此判定逻辑。工具栏仅以「URL 含 `/login` 或标题含『登录』」推断登录页（`MainActivity.kt:429`），用于 UI 态而非权限依据；登录态权威判定落在 H5 与服务端。
- 原生如需权威登录态展示，需按上述 `info_login` 口径接入（`TECHNICAL-DEBT.md` TD-11 记录）。

## 4. 退出登录逻辑

| 路径 | 实现 | 效果 | 验证 |
|---|---|---|---|
| H5 内退出按钮 | 云枢 H5：`OAuthApi.logout` → `POST /user/logout`（Bearer + `X-LowCode-*`）→ 清 `localStorage/sessionStorage` → 跳 `/login` | 服务端 + 本地双清理 | 页面级实测（v0.2.0） |
| 原生设置「退出登录并清除会话」 | `SettingsActivity.kt:93-104`：`removeAllCookies` + `flush` + `WebStorage.deleteAllData()` → `setResult(RESULT_SESSION_CLEARED=100)` → `MainActivity.kt:152-158`：`clearHistory` + `clearCache(false)` + `loadStartPage()` | **仅清本地**，回登录页 | debug 包真机实测；正式版复测待核实 |
| 服务端 Token 吊销 | 未验证（退出后未重放旧 Token 验证） | — | `待核实`（`AUTH-SESSION-VALIDATION.md:77`） |

**缺口**：原生退出路径不调用服务端 `/user/logout`，服务端会话不即时吊销；H5 内退出按钮才触发服务端注销。若用户在原生「退出登录」后旧 Token 仍可用，属于会话吊销缺口（需服务端与产品确认是否接受）。

## 5. 多组织切换

- **原生不实现组织切换**：`AppPrefs` 仅存服务器地址；无组织维度存储。
- H5 侧：官方登录页提供「当前组织 + 切换组织」（`AUTH-SESSION-VALIDATION.md:11`）；`corpId` 写入 localStorage 并用于请求头 `X-LowCode-Corpid`（`:36`）。
- 公开接口 `GET /user/public/relatedcorp/all_corp_info` 返回组织列表（实测 4 个组织，`:58`）——该接口属公开探测，**未写入任何文件**。
- 多账号/多组织隔离（L5）未验证：单账号 `admin=false` 只读接口达 L4，跨组织验证需第二普通账号 + 第二组织授权（`TECHNICAL-DEBT.md` TD-01）。

## 6. 原生与会话相关的其余观测

- 服务器地址变更（设置页）→ `MainActivity.onResume` 比对 `AppPrefs.getServerUrl()` 与 `lastLoadedBase`，不一致则 `loadStartPage()`（`MainActivity.kt:814-822`）——此时 Cookie/会话仍按新域名走（域名不同则无旧 Cookie，自然回到登录态）。
- 切换服务器域名后旧域名 Cookie 不清理（系统按域隔离）——行为合理，无需处理。
- `strings.xml:113` 的 `session_expired`（登录已失效，请重新登录）**在原生代码中无引用**，属未使用资源（可删或为未来原生提示预留）。

## 7. 结论与建议

1. 认证体系健康：登录/会话由官方 H5 加密完成，原生零凭据接触，符合「不重写认证」的方案 A 约束。
2. 建议后续验证：原生退出后服务端会话吊销行为（如可接受，文档化说明）；Token 过期与 401 自动刷新路径（`待核实`）。
3. 若原生需要「登录态/当前用户/组织」展示（`TECHNICAL-DEBT.md` TD-06），按 `info_login` 口径接入并遵守「Token 不落盘」约束。

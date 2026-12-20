# TD-03：应用详情二级页内容区持续为空（调查记录）

> 日期：2026-12-20（阶段二十六定位；**阶段二十七在线验证尝试**，见 §3.1）
> 状态：**静态定位高概率根因成立；在线实测仍 BLOCKED（本轮无有效登录态，详见 §3.1）**
> 影响：点击「机械租赁项目管理」进入应用详情页后，标题与搜索框正常显示，内容区持续空白 ≥40s（`artifacts/emulator/regression/23-app-detail-loading.png`、`24-app-detail.png`、`25-app-detail-40s.png`，三张 MD5 相同，无任何列表项/加载结束/空态提示）。
> 边界：属官方 H5 页面 + 应用配置问题；原生壳不注入 H5 组件、不隐藏/伪造内容、不修改生产数据库/组织权限/服务器配置。

## 1. 复现

1. 使用普通员工账号（`info_login.data.admin=false`）在模拟器登录云枢移动端；
2. 首页进入应用列表，点击「机械租赁项目管理」；
3. 页面路由变为 `/app-item/:appCode`，工具栏标题显示应用名、搜索框出现，内容区一直空白（等待 ≥40s 无变化）；
4. 对比：Workflow Center 等其它业务页正常显示（`28-workflow-center.png`），说明网络/登录态/WebView 基础渲染正常。

## 2. 证据与静态分析

### 2.1 路由与组件（本地 H5 资源）

- `docs/research/cloudpivot/MOBILE-ROUTE-MAP.md`：`/app-item/:appCode` → 路由组件 `app-item`，chunk `28519`；`/initial-item/:appCode` → chunk `21103`。
- `app-item` 组件（`evidence/raw/mobile_js/28519.b9be51e5.js`）：`created` 中 `listApi.getSingleAppInfo(appCode)` 成功后设置页面标题；模板渲染 `<apps-item :key="appCode" :appCode="appCode" :signAppCode="signAppCode"/>`，`AppsItem` 指向 chunk `53583`。
- `AppsItem`（`53583.d58c2045.js`）：`created/mounted` 调用 `load()` 与 `loadAppItem()`。
  - `loadAppItem()` 调用 `listApi.getFolder({ appCode, isMobile: true })`，在 `.then(t => { Array.isArray(t.data) && (t.data.forEach(e => e.open = false), e.appItem = t.data, e.currentApp = { code: e.appCode }, e.load(true)) })`。
  - `19079` 模块：`getFolder = L.Z.get(E.application.appListFunctionsByCode, { params: e })` → `/api/runtime/app/list_functions_by_appcode`（实际请求前缀为 `/api`，即 `/api/api/runtime/app/list_functions_by_appcode`）；`getFolderFind` → `list_functions_by_appcode_find`。
  - 模板：搜索栏 + `search-panel`（`folderSearch: true`）+ `item-list :appItem="appItem"`（`v-show="!showSearchPanel && !loading"`）；`onItem` 按 BizModel/Report/Page/Folder 分发到 `apps-form-list`/`apps-report`/自定义页。
- **关键逻辑缺陷（H5 侧）**：仅当 `Array.isArray(t.data)` 为真时才把 `loading` 置为 `false` 并写入 `appItem`；若接口返回 `errcode !== 0`、`data` 为 `null`/对象/`undefined`、或 HTTP 异常，`loading` 恒为 `true`、`appItem` 为空，`item-list` 永远不显示，也**没有失败提示/空态/重试**——表现正是“标题+搜索框正常、内容区永久空白 ≥40s 不变”。

### 2.2 接口侧线索（既有验证档案，非本轮新增在线验证）

- `docs/research/cloudpivot/API-CATALOG.md` 行 142~146：`/api/runtime/app/list_functions_by_appcode`、`list_functions_by_appcode_find`、`list_functions_by_id`、`list_page_apps_group`、`list_page_apps_group_v2` 均为 `unverified_authenticated`（仅在资源中提取，未在真实会话做过只读实测）。
- `evidence/api-validation/live-session-wave2.json`：`/api/api/runtime/app/list_apps?isMobile=true` 返回 HTTP 200、`errcode 0`、`data` 为数组（历史记录 2 个应用；本轮该账号应用列表可见项较少，待复核）；每个应用对象中 **`appFunctionList: null`、`children: []`、`content: null`、`type: null`、`packagePermissionModel: null`**，`builtInApp:false`、`fromAppMarket:true`、`enabled:true`。
- 该结构提示应用在列表接口层未携带功能定义；应用详情需由 `list_functions_by_appcode` 返回该应用的移动端功能列表。若该接口返回空/非数组/权限错误（如 40005、50000、401），H5 将落入 §2.1 的空白分支。

### 2.3 根因假设（按可能性排序）

| 级别 | 假设 | 依据 | 区分方法 |
|---|---|---|---|
| H1（最可能） | `list_functions_by_appcode`（带 `isMobile=true`）对该应用返回 `data` 非数组 / `errcode≠0`（服务端应用未配置移动端功能、普通账号无该应用功能权限、接口异常） | H5 源码分支 + `list_apps` 中 `appFunctionList=null` | 登录后 CDP 只读调用该接口看 HTTP 状态、`errcode`、`data` 类型 |
| H2 | 接口返回 401/会话权限问题（仅该接口或该应用鉴权失败） | 普通账号 `admin=false`；该接口未在真实会话验证 | 同上，同时比对 `info_login` 是否正常 |
| H3 | 接口返回合法空数组 `[]`，但 H5 对空数组没有空态渲染（显示空白且无提示） | 模板依赖 `appItem` 列表；`load(true)` 会关闭 loading，但空列表区域仍为白 | 接口 `data:[]` 则属 H5 空态缺失（前端问题） |
| H4 | 子资源加载失败（chunk `53583` 加载异常/JS 报错） | 本次仅静态读源码，尚未抓取该页面 Console/Network | 登录后抓 Console 异常与 Network 失败请求 |
| H5 | Android WebView 兼容性问题（接口正常但 DOM 未渲染） | 其它 H5 页面正常，可能性低 | 同页面在桌面 Chrome/手机浏览器对照；CDP 读取 DOM |

> **已排除/基本排除**：网络与 TLS（同页其它 H5 正常）、原生注入/占位覆盖（原生未向页面注入任何隐藏/占位 CSS/JS）、登录态整体失效（首页与 Workflow Center 正常）。

## 3. 待执行的在线只读验证（需有效登录态）

### 3.1 阶段二十七在线验证尝试（2026-12-20，自主执行模式）

- 模拟器冷启动后 debug 包 H5 登录页完整加载（`#/login`，欢迎语/表单/组织栏渲染正常）。
- 只读 CDP 探测 `localStorage`：`token/refresh_token/expireTime` 均**不存在**（仅残留 `corpId`）→ **无有效会话**。
- 项目内检查：无本地凭据安全配置文件；工作记忆中的凭据占位符在执行环境未被填充实际值（以占位符原文作为账号的表单提交被 H5 校验拒绝，无副作用）；随即停止，**不做密码猜测/暴力尝试**。
- 结论：本轮在线接口实测（§3 的 1–5 步）**BLOCKED**，H1–H5 假设的区分仍需有效登录态后执行。静态分析结论（§2.1 H5 分支缺陷 + §2.2 接口档案）不变，且**不以静态推断冒充实测**。

### 3.2 后续执行步骤（不变，需用户登录或提供授权凭据配置）

在模拟器 debug 验证包中由用户手动登录后，使用 WebView CDP 执行以下**只读**检查（不改数据、不打印 Token/Cookie 明文）：

1. 打开应用详情页，记录 `Page.getFrameTree`、`Runtime.evaluate` 的 `location.href`、`document.body.innerText`（脱敏截断）、页面 DOM 中 `item-list`/占位元素是否存在；
2. 开启 `Network.enable` + `Runtime.enable`，复现一次点击，保存 `Network.requestWillBeSent` / `Network.responseReceived` / `Runtime.exceptionThrown` / `consoleAPICalled` 摘要：重点看 `/api/api/runtime/app/list_functions_by_appcode` 的 HTTP 状态、响应 JSON 的 `errcode`/`errmsg`、`data` 的 `Array.isArray`/长度/为 null 或对象；
3. 在页面上下文内用 `localStorage.token`（仅内存中读取，不输出）对同一接口发只读 GET/POST（与 H5 相同参数：`appCode`、`isMobile=true`），对比页面内结果，确认是否权限/配置/服务端异常；
4. 若接口正常且返回数组：抓取该路由 Vue 组件的 `loading`/`appItem` 状态与 Console 报错，判断 H5 渲染/JS 异常；
5. 将结论回填本文件并把状态改为 PASS/FAIL 对应处置。

> 当前阻塞：本轮模拟器停在官方登录页（`#/login`），登录必须由用户在模拟器界面手动完成（红线：不代输凭据、不伪造会话）。因此在线接口结论暂记 **BLOCKED（待用户登录）**，不以静态推断冒充实测。

## 4. 管理员/服务端修复建议（无需原生改动）

- 确认该应用（「机械租赁项目管理」）在云枢管理后台已启用**移动端**功能/页面，并为普通员工角色授予对应应用与功能权限；
- 在服务端日志中检索 `list_functions_by_appcode` 对该 `appCode` 的响应（是否 50000 服务异常/40005 权限不足/返回 `data:null`）；
- 若接口对无移动端配置的应用合法返回空：建议 H5 端补充空态提示（“暂无可展示的移动端功能/请联系管理员配置”）与失败重试，避免永久空白；此项属官方 H5/服务端范畴，需由云枢管理员或 H5 维护方处理；
- 原生侧保持不注入内容、不设占位列表；待接口验证通过且功能确认后，再评估是否以原生列表承载（P2 规则：未验证不进导航）。

## 5. 本轮已完成 / 未完成

- 已完成：H5 源码路径与分支定位、接口档案交叉核对、假设分级、只读验证脚本步骤与管理员建议、复现证据索引。
- 未完成：登录后的接口实测与 Console/Network 抓取（BLOCKED：需用户手动登录模拟器）；未修改任何生产配置/数据库/前端代码。

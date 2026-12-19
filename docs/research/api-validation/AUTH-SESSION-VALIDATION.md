# 认证与会话验证（AUTH-SESSION-VALIDATION）

> 时间：2026-12-19 21:56 ~ 22:16（GMT+8）｜对象：奥哲云枢 8.6.51（https://zc.quanlianbao.cn）
> 验证方式：用户在真机 APP 内**手动登录**（正式版 v0.2.1 与独立验证包 `com.quanlian.office.debug` 各登录一次），通过本机调试通道在验证包 WebView 页面上下文内做**只读**验证。
> 隐私：只记录存在性与长度/结构，不记录任何 Token、Cookie、密码、姓名、手机号。

## 1. 结论摘要

| 项 | 结论 | 等级 |
|---|---|---|
| 登录页可用 | 官方 H5 登录页在真机 APP WebView 正常渲染（账号/密码/忘记密码/当前组织+切换组织） | 已验证（页面） |
| 手动登录成功 | 用户在真机 APP 内成功登录并进入门户首页、应用列表、流程中心、设置 | 已验证（页面级） |
| 登录后会话载体 | WebView `localStorage.token`（满足 Bearer）+ `corpId` + `refresh_token` + `expireTime`；Cookie 同时存在；`sessionStorage.user` 缓存用户对象 | 实测（只读摘要） |
| 普通账号身份 | `/api/organization/user/info_login` 返回 `admin: false` → 本次会话为**非管理员普通员工账号** | 实测（L4 单账号） |
| 未认证访问 | 无 Token / 无效 Token 访问 `/api/*` 均返回 HTTP 401（`errcode 401`）；无效 Token 返回 "Cannot convert access token to JSON" | 实测 |
| 登录接口直调成功路径 | `get_code → get_token` 成功响应未直调（不重复使用历史无效凭据；不读取/导出用户会话 Token） | 仅 L2（H5 静态 + 页面实证） |
| 退出登录（H5） | H5 退出按钮 → `POST /user/logout` → 清 localStorage/sessionStorage → 跳 `/login`（v0.2.0 真机实测回到登录页） | 已验证（页面） + L2（接口） |
| 清除会话（原生壳） | v0.2.1 设置页「退出登录并清除会话」→ 清 Cookie/WebStorage → 返回主界面重载入口 → 登录页（真机验证，见 `evidence/device-v0.2.1/23-debug-after-logout.png`） | 已验证（真机） |
| Token 过期/自动刷新 | 存在 `expireTime`、`refresh_token` 与刷新接口定义；过期行为与 401 自动刷新逻辑**未验证** | 未验证 |

## 2. 重要接口路径口径（本轮纠正）

云枢 H5 的 `config.js` 定义 `apiHost = https://<host>/api`，而前端业务模块中的路径常量本身又以 `/api/...` 开头，因此**实际请求 URL 为 `/api/api/...`**（例：`/api/api/runtime/workflow/get_work_count`）。
- 认证中心：`https://<host>/user/...`（如 `/user/public/getKey`、`/user/logout`）。
- 公开配置：`/api/public/...`（如 `/api/public/getKey`、`/api/public/system/config`）。
- 早期文档中的 370 条"接口路径"是**前端模块路径**；直接按 `/api/xxx` 访问会得到 HTTP 404（本轮已实测并纠正）。`docs/research/api-validation/api-validation-results.json` 中 `path` 字段沿用模块路径口径，实际调用时需前缀 `config.apiHost`（即再前置 `/api`）。

## 3. 登录链路（静态 + 页面实证）

```
1. GET  {host}/user/public/getKey            → {index, key(RSA 公钥)}        [实测 200，公开]
2. 前端 JSEncrypt.encrypt(password)          → 密码 RSA 密文
3. POST {host}/user/login/Authentication/get_code
        { username, password, index, url, portal:true, corpId, tenantId }      [历史无效凭据 → errcode 1000]
4. GET  {host}/user/login/Authentication/get_token?code&client_id=api&...      [未直调]
5. 写 localStorage: token / refresh_token / expireTime / corpId；corpId 另用于 X-LowCode-Corpid
6. GET  {host}/api/api/organization/user/info_login → 当前用户（含 admin 标志）  [实测 200 errcode=0]
```

- 登录方式（H5 页面能力，静态）：账号密码（RSA）、短信验证码、多租户、多组织、OAuth2 授权码、钉钉/企微容器免登。
- 普通 WebView 不伪造钉钉/企微 UA；采用账号密码/验证码登录。
- 历史 B-01（测试账号密码被拒，errcode 1000）不再重复尝试；现在由用户手动登录取得授权会话，**未把凭据或 Token 写入任何文件、日志或 Git**。

## 4. 会话实测摘要（脱敏）

来自 `evidence/api-validation/live-session-wave1.json` → `session`：
- `location`：`/mobile/#/portal-page/defaultAppPortal/defaultAppPortalDefaultPage`
- `localStorage` 键：`token`（存在，753 字符）、`refresh_token`（存在，813 字符）、`expireTime`（存在，10 字符）、`corpId`（存在，42 字符）、`tenantId`（空）、`stateConfig`、`menuInfo`、`locale`、`activeHour`、`login_jump`、`copy_link_url_path`、`cloudpivot_common_local_cache`
- `sessionStorage` 键：`user`、`isCheckedLastLoginTime`、`IS_WECHAT`
- `sessionStorage.user` 键（只记键名）：`username, id, name, imgUrl, parentDepartmentName, corpId, currentDeptId, currentDeptName, userId, …`
- 当前用户 `info_login` 的 `admin` 字段为 `false` → **普通员工账号**。

## 5. 未认证 / 无效 Token 行为（实测，无凭据）

| 请求 | 结果 | 证据 |
|---|---|---|
| GET `/api/public/getKey`、`/user/public/getKey` | 200，`{index, key}` | `http-probes.json` / `http-probes-2.json` |
| GET `/user/public/relatedcorp/all_corp_info` | 200，组织列表 4 个 | 同上 + `live-session-wave1.json` |
| GET `/api/organization/department/tree`（无 Token） | 401 `Full authentication is required…` | 同上 |
| GET `/api/organization/user/info_login`（无效 Token） | 401 `Cannot convert access token to JSON` | 同上 |
| GET `/api/runtime/organization/department/tree`（无效 Token） | 401 同上 | 同上 |
| GET 其他 `/api/*`（无 Token） | 401（`errcode 401`） | 同上 |
| 部分 `/api/organization/*` 在公网链路请求超时 | timeout（**不等于不存在**；带会话经页面上下文访问均正常 200） | 同上 |

## 6. 会话有效性判定规则（建议，取代"看 URL/标题"）

不能凭页面标题、URL 或"存在 Cookie"判断登录成功。验证接口能力时应以**服务端返回**为准：
1. `/api/api/organization/user/info_login` 返回 `errcode=0` 且 `data.id` 非空 → 会话有效；
2. 任一业务只读接口返回 `errcode=401` 或 HTTP 401 → 会话失效；
3. 业务无权限 `errcode=40005`（如 `get_corp_root_dept_info` 对普通账号返回 40005）≠ 会话失效；
4. `errcode=10005` 多为"缺少必传参数"，`10009` 多为类型转换/参数错误，`50000` 为服务异常 —— 均表示接口可达但调用不完整。

## 7. 退出登录

- H5 侧（`mobile_js/31578.1667bb6a.js`）：`OAuthApi.logout({redirect_uri:'/login', T: token})` → `POST /user/logout`（Header：`Authentication: Bearer <token>`、`X-LowCode-Enginecode`、`X-LowCode-Corpid`）→ 清 `token/refresh_token/expireTime/login_jump/copy_link_url_path/isExternalLinkUser` 与 `sessionStorage.user` → `location.href='/login'`。
- 原生壳侧（v0.2.1）：设置 → 退出登录并清除会话 → `CookieManager.removeAllCookies` + `flush` + `WebStorage.deleteAllData()` → 回主界面 `clearHistory` + 重载入口 → 登录页（真机 debug 包实测通过）。
- 服务端 Token 是否即时吊销：**未验证**（未在退出后重放旧 Token）。

## 8. 结论与剩余验证项

- 认证与会话已从"完全阻塞"变为"**由用户手动登录可稳定获得授权会话**"，并据此完成了 27 个只读接口的 L4（单账号）验证。
- 仍未验证：Token 有效期与自动刷新、过期后 H5 行为、服务端吊销、验证码/SSO 登录、多账号切换。
- 建议后续通过**测试账号**（非生产员工账号）+ 用户在真机上手动登录验证包的方式做写操作与多账号验证，继续遵守"不把凭据/Token 写入文件或日志"。

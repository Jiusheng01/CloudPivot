# 接口契约（App 依赖面）

> 本 App 首期不直接调用云枢业务 API（业务请求由官方 H5 同源发出），但客户端的可用性依赖以下接口/资源。验证等级：static_verified（勘察静态分析）/ http_verified（本次实际请求）/ runtime_verified（带有效账号运行验证）/ pending。
>
> **2026-12-19 更新**：接口验证已统一为 L0~L5 等级并建立逐条档案，见 `docs/research/api-validation/API-VALIDATION-REPORT.md` 与 `api-validation-results.json`（本文件为 v0.1.x 初始契约，保留作历史）。业务接口实际口径为 `{server}/api` + 模块路径（`/api/api/...`），列表接口多需 `isMobile=true`；未认证统一 401。

## 1. 直接依赖（客户端与测试脚本）

| 资源/接口 | 方法 | 用途 | 验证状态 | 备注 |
|---|---|---|---|---|
| `GET /mobile/` | GET | H5 入口（App 加载） | **http_verified**（200，11663~11693 bytes） | 首页含 `#app` 与 `/mobile/js/main.88d7605f.js` |
| `GET /mobile/config.js` | GET | H5 运行时配置 | **http_verified**（`isMobile:true`、`apiHost=/api`、`oauthHost=/user`） | — |
| `GET /user/public/getKey` | GET | 登录 RSA 公钥 | **http_verified**（200，`{index, key}`，index 32 位） | 不记录具体值 |
| `POST /user/login/Authentication/get_code` | POST(JSON) | 账号密码换 code | **http_verified（失败路径）**：测试账号返回 `errcode 1000 账号密码错误` | 字段：`username, password(RSA Base64), url, portal:true, index, corpId, tenantId` |
| `GET /user/login/Authentication/get_token` | GET | code 换 token | static_verified（未成功走通，因登录被拒） | 参数：`code, url, client_secret, client_id=api, redirect_uri, corpId, tenantId` |
| `GET /user/public/relatedcorp/all_corp_info` | GET | 组织列表（主组织/关联组织） | **http_verified**（返回 4 个组织：主组织 1 + 关联组织 3） | 公开接口 |
| `GET /api/runtime/workflow/get_work_count`（未带 Token） | GET | 验证 401 行为 | **http_verified**：HTTP 401，`errcode 401` | — |
| `GET /api/organization/user/info_login`（未带 Token） | GET | 验证 401 行为 | **http_verified**：HTTP 401，`errcode 401` | — |
| `GET /api/runtime/query/list`（未带 Token） | GET | 验证 401 行为 | **http_verified**：HTTP 401，`errcode 401` | — |

## 2. 登录接口实测记录（脱敏）

```
# 使用测试账号（账号名不在此记录）（密码通过环境变量传入，不记录）
POST /user/login/Authentication/get_code
body: { username, password: <RSA 密文 172 字符>, url: <oauth 授权跳转地址>, portal: true,
        index: <32 位>, corpId: <主组织 corpId>, tenantId: "" }
resp: {"errcode":1000,"errmsg":"账号密码错误"}

# 同一凭据在官方 H5 登录页（/mobile/#/login，Edge 移动 UA）执行官方 JSEncrypt 流程：
resp: {"errcode":1000,"errmsg":"账号密码错误"}
```

结论：登录接口本身可达、RSA 加密与请求格式正确（H5 官方链路同样得到业务错误码而非协议错误），但**给定测试账号密码不被服务端接受**，需要确认/重置凭据。

## 3. 间接依赖（H5 内部使用，供后续原生扩展参考）

见勘察报告 `mobile-client-research/03-API接口清单.md`（370 个接口）。核心分组：

- 待办/已办/待阅/我发起的：`/api/runtime/workflow/search_workitems`、`list_finished_workitems`、`search_circulates`、`list_my_workflow`、`get_work_count`
- 审批：`POST /api/runtime/form/submit`（`actionCode=agree|disAgree`、`approval`、`replayToken`）、`POST /api/runtime/workflow/reject_workItem`、`forward_workItem`、`assist_workItem`、`revoke_workitem`、`circulate_workItem`、`abort_instance`
- 表单：`GET /api/runtime/form/load`、`load_child`、`POST /save`、`/submit`、`/add`、`GET /getReplayToken`、`getWorkItems`、`getActivitiesInfo`
- 查询：`GET /api/runtime/query/list`、`getListConfigData`、`POST /export_data`
- 组织：`GET /api/organization/department/tree`、`list_user`、`/api/runtime/organization/*`
- 文件：`POST /api/aliyun/upload`、`GET /api/aliyun/download`、`POST /api/aliyun/download_multi`、`POST /api/runtime/plugin/documentProcess`
- AI：`/api/runtime/ai/*`、`/api/ai/knowledge/*`

## 4. 错误码（已观测）

| errcode | 含义 | 来源 |
|---|---|---|
| 0 | 业务成功（部分接口） | 静态 |
| 200 | get_code 成功（返回 code） | 静态 |
| 401 | 未认证（HTTP 401，JSON `errcode:401`） | **http_verified** |
| 1000 | 账号密码错误 | **http_verified** |
| 10001 | 登录失败（账号不存在于该组织/参数校验失败等） | **http_verified**（非主组织 corpId / 追加非法字符时） |
| 40005 | 无权限（前端跳转无权限页） | 静态 |
| 100005 / 100011 / 100012 / 201006 / 999999 等 | 验证码相关（频繁/错误/发送失败/手机号无效/未开启） | 静态（`33423` 登录组件） |

## 5. 兼容性约定

- 若云枢升级后登录接口字段或错误码变化，客户端无需改动（登录在 H5 内）；但需回归 H5 登录页与 `config.js`。
- 设置页可切换服务器地址（https），便于测试环境/升级验证环境切换。

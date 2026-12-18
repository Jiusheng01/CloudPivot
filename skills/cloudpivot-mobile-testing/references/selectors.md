# 选择器与定位参考（云枢移动端 H5 8.6.51）

## 登录页（`/mobile/#/login`）

- 账号输入框：`input[type=text]`，placeholder `请输入账号`
- 密码输入框：`input[type=password]`，placeholder `请输入密码`
- 登录按钮：不是 `<button>` 文本精确匹配，而是 `button.h3think-button`（内部 `span` 文本 `登 录`，中间有空格）
- 登录按钮是否可用：`button.h3think-button` 的 `disabled` / class 含 `disabled`（对应 Vue 组件 `loginDisabled` 为 `true` 才允许提交，命名与直觉相反）
- 登录页根组件：`document.querySelector('#app').__vue__` 向下查找 `$data` 含 `passWord` 的 `login-account` 组件
  - 设置 `vm.userName`、`vm.passWord`、`vm.loginDisabled = true` 后调用 `vm.login()` 可触发官方登录链路
- 自定义输入组件 `login-input` 在输入时可能清空 DOM value（安全输入框行为），自动化输入需以组件状态或真实键入为准

## 登录接口

- `GET /user/public/getKey` → `{index, key}`
- `POST /user/login/Authentication/get_code`（JSON）字段：`username, password(RSA Base64), url, portal:true, index, corpId, tenantId`
  - 成功：`errcode=200, code=...`；密码错误：`errcode=1000, errmsg=账号密码错误`；其他：`10001 登录失败`
- `GET /user/login/Authentication/get_token?code&url&client_secret&client_id=api&redirect_uri&corpId&tenantId`

## 待办 / 审批

- 待办路由：`/mobile/#/my-instances/workitems`
- 表单详情：`/mobile/#/form/detail?workitemId=<id>&workflowInstanceId=<id>&workitemType=unfinishedWorkitem`
- 审批页：`/mobile/#/form/approval/<workflowInstanceId>`
- 流程跟踪：`/mobile/#/form/workflow-track/<workflowInstanceId>/<workItemId>/`

## 页面加载耗时

- 首次打开 `/mobile/#/login`（普通移动 Chrome UA、冷缓存）约 8~12 秒（需加载 6 个首屏 chunk 与主包），之后路由切换明显更快。
- App 启动页 + WebView 首次加载期间应展示加载态，避免白屏观感。

## WebView 注意

- 官方 H5 对钉钉/企微 UA 有专属逻辑（JSAPI），普通 WebView 不伪造这些 UA；非钉钉环境相关能力会降级。
- 下载：H5 附件下载部分通过 XHR + Blob 实现，普通 WebView 需通过注入脚本 + 原生桥接保存（见 `MainActivity.injectBlobDownloadShim` 与 `DownloadBridge`）。

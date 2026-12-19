# eTeams 与 CloudPivot 对照矩阵（ETEAMS-CLOUDPIVOT-COMPARISON）

> 产品体验参考 eTeams，业务能力以云枢为准，代码与视觉独立实现。
> 按任务要求每项记录：eTeams 实际实现方式 / 云枢现有能力 / 当前 APP 实现状态 / 技术架构差异 / 推荐实现方式 / 原生或 H5 / 接口依赖 / 开发优先级 / 测试方法 / 当前阻塞。

## 1. 总览矩阵

| 功能域 | eTeams 实现方式（证据） | 云枢现有能力（证据） | 当前 APP（v0.2.0） | 推荐实现方式 | 原生/H5 | 接口依赖 | 优先级 | 测试方法 | 阻塞 |
|---|---|---|---|---|---|---|---|---|---|
| 应用框架/导航 | 原生底部 5 标签（消息/应用/新建/通讯录/我）`observed` | H5 自带底部菜单（`mobile-bottom-menu`） | ✅ 原生底部 5 标签（首页/工作台/待办/通讯录/我的）`IMPLEMENTED`，真机已验证切换 | 原生多标签壳 + 每标签 WebView，保留各自返回栈 | 原生 | 无 | P0 | 真机点击切换、截图、返回键 | 无 |
| 登录 | 原生登录（账号/验证码/组织/扫码）`static` | H5 `/login`（RSA 密码、验证码、多租户/组织）`static_verified` | 复用 H5 登录页；真机渲染正常 `VERIFIED`（页面）；成功登录 `BLOCKED` | 继续复用 H5 登录，不接管密码 | H5 | `/user/public/getKey`、`get_code`、`get_token`、`listtenant`、`all_corp_info` | P0 | 登录页渲染 + 成功/失败提示 + 会话保持 | B-01 凭据 |
| 首页/工作聚合 | 原生任务聚合流（待办/流程/延期/日程/团队动态）`observed` | H5 门户 `/portal-page`、`/home`；待办在 `/my-instances/workitems` `static_verified` | 首页标签 = H5 入口（门户/登录页）`IMPLEMENTED` | 近期 H5 门户；v0.3 起用已授权 API 做原生首页卡片（待办数/常用应用/最近使用） | 混合 | `workflow/get_work_count`、`app/list`、`favorites/*` | P0 | 登录后首页截图、待办数展示 | B-01 |
| 工作台/应用 | 原生列表 + 常用分组 + 搜索 + 溢出菜单 `observed` | H5 `/apps`（应用列表、`appPackageTree`、收藏、最近使用）`static_verified` | 工作台标签 = H5 `#/apps` `IMPLEMENTED` | H5 承载应用列表；后续原生外壳下拉/搜索优化 | H5 | `/api/runtime/app/*`、`favorites/*` | P0 | 登录后进入应用列表，验证动态应用显示 | B-01 |
| 待办 | 首页聚合「个人待办/待办流程」`observed` | H5 `/my-instances/workitems` + `searchWorkitems`、批量/快捷审批 `static_verified` | 待办标签 = H5 `#/my-instances/workitems` `IMPLEMENTED` | H5 承载列表与快捷审批 | H5 | `/api/runtime/workflow/search_workitems` 等 | P0 | 登录后待办列表、打开表单、审批动作 | B-01/B-02 |
| 审批详情/流程轨迹 | 原生/混合（推断） | H5 `/form/approval/:id`、`/form/workflow-track/...`、`form-mobile-approval-action` `static_verified` | H5 内可达 `IMPLEMENTED` | H5 承载，禁止自建审批 UI | H5 | `formApi.submit`、`rejectWorkItem`、`getReplayToken`、`getLatestHandSign` | P0 | 授权测试应用中发起→审批→轨迹 | B-01/B-03 |
| 动态表单/子表/关联 | 客户/表单为原生+RN/Web 混合 `inferred` | H5 50 控件 + `form-mobile-*` 引擎 `static_verified` | H5 自动适配（新表单零发版）`IMPLEMENTED` | 长期复用 H5；原生只做容器/附件/扫码 | H5 | `/api/runtime/form/load` 等 | P0 | 官方表单页渲染与提交 | B-01/B-04 |
| 新建/快捷发起 | 独立整页 8 宫格快捷入口 `observed` | H5 发起入口 `/initial-item/:appCode`、`/my-instances/initial-instance` `static_verified` | `MISSING`（可从 H5 首页/待办发起） | v0.3+ 原生「发起」聚合页跳 H5 表单（不写死业务） | 混合 | `appPackageTree`、发起接口 | P1 | 入口跳转正确、未知 schema 降级 | B-01 |
| 通讯录 | 原生：组织架构/群聊/同部门/下属/常用联系人/搜索 `observed` | H5 无独立路由；组织 API 齐全 `static_verified` | 原生未开放占位页 `IMPLEMENTED`（明确状态） | v0.5 原生通讯录（组织树+搜索+详情），复用组织 API | 原生 | `/api/organization/*`（需验证） | P2 | 组织树加载、搜索、详情、脱敏 | B-01 |
| 消息中心 | 首页「消息」含 99+ 角标 `observed` | H5 无独立路由；待阅 `/my-instances/circulates` | `MISSING`（通知/红点未做） | v0.5 原生消息中心（服务端通知/待阅 API） | 原生 | 待验证（通知/待阅） | P2 | 列表/已读/跳转 | B-01 |
| 个人中心 | 原生：名片/组织/关注/待办/设置/足迹 `observed` | H5 `/setting` 简单设置；无原生个人中心 | ✅ 原生「我的」：服务器、会话状态、设置、关于、清缓存、退出登录 `VERIFIED`（真机） | 保持原生，逐步加多组织/账号安全 | 原生 | 无（本地 + 会话状态推断） | P0 | 真机：设置/关于/清缓存/退出→回登录页 | 无 |
| 多组织切换 | 「我加入的组织」`observed` | 登录页/设置页组织切换、`all_corp_info`、请求头 `X-LowCode-Corpid` `static_verified` | H5 内支持；原生展示当前服务器 `IMPLEMENTED` | 不做原生重写；v0.5 可在「我的」展示组织入口跳 H5 | H5 | `all_corp_info` | P2 | 切换组织后应用/待办变化 | B-01 |
| 扫码 | 顶栏「扫一扫」`observed` | H5 无 | ✅ ZXing 原生扫码（v0.1.3，真机多种码验证）`VERIFIED` | 保持；结果仅可信 HTTPS URL 可加载 | 原生 | 无 | P1 | 扫码/拒绝非可信内容 | 无 |
| 附件上传下载 | 原生文件/相机 + 下载 `observed`（能力） | H5 `<input type=file>` + `/api/aliyun/download*` `static_verified` | ✅ 原生文件选择/拍照/DownloadManager/Blob 桥 `IMPLEMENTED`（登录后未全验证） | 保持；v0.4 完善附件预览 | 混合 | `/api/aliyun/download`、`download_multi` | P1 | 登录后上传/下载/预览 | B-01/B-06 |
| 推送/通知 | 厂商推送通道 + `:pushservice` `observed` | 无 | `MISSING` | v0.5+ 接入厂商推送（需服务端配合） | 原生 | 待定 | P3 | 通知送达 | 需服务端 |
| 主题与视觉 | 深色顶栏 + 白卡片 + 浅灰分组 + 彩色语义图标 `observed` | 官方 H5 蓝色品牌 | 品牌蓝顶栏 + Material3 底栏 + 白卡片 `VERIFIED` | 延续；v0.3 统一列表/卡片规范 | 原生 | 无 | P1 | 真机截图走查 | 无 |

## 2. 关键技术差异

| 维度 | eTeams | CloudPivot（我们） |
|---|---|---|
| 业务引擎 | 自研（IM/审批/表单/客户/考勤…），依赖海量三方 SDK | 云枢服务端引擎 + 官方 H5，APP 不重造引擎 |
| 混合栈 | Java/Kotlin + RN（IM）+ 内嵌 React Web + 自有 WebView + OSGi | Kotlin + 原生 View + 每标签 WebView |
| 体积/依赖 | 217 MB，116 个 `.so`，11 dex | ~5 MB，1 dex，无 native 库（除 ZXing 纯 Java） |
| 权限模型 | 96 行高敏权限（后台定位、全盘存储、读日志等） | 4 项（INTERNET/网络状态/相机/旧版写存储 maxSdk28） |
| 原生边界 | 大量高频页原生 | 原生壳（导航/首页壳/我的/扫码/文件/下载）+ H5 业务页 |

## 3. 推荐落地顺序（与 DEVELOPMENT-ROADMAP 一致）

1. **P0（v0.2.0 已完成）**：原生底部导航 + 三业务标签 H5 容器 + 原生「我的」+ 通讯录未开放占位 + 会话清理联动 + 返回栈 + 真机验证。
2. **P0（v0.3.0）**：拿到有效凭据后验证登录→工作台→待办→审批全链路；引入原生首页（待办数/常用应用/最近使用，全部来自已授权接口）。
3. **P1（v0.4.0）**：附件上传下载预览闭环；扫码跳转业务；页面参数传递。
4. **P2（v0.5.0）**：原生通讯录、消息中心、多组织入口、全局搜索、应用收藏。

## 4. 合规边界

- 不复制 eTeams 源码/资源/文案；仅参考交互范式（底部导航、卡片列表、搜索、新建宫格）。
- 不引入 eTeams 的高敏权限与三方 SDK 清单。
- 云枢所有接口权限、数据隔离以服务端为准；APP 不缓存业务数据到明文存储（仅 WebView 默认缓存）。

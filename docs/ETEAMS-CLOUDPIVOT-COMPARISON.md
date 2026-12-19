# eTeams 与 CloudPivot 对照矩阵（ETEAMS-CLOUDPIVOT-COMPARISON）

> 体验参考 eTeams，功能范围以云枢实际能力为准，**是否进入开发以真实接口验证为准**（`docs/research/api-validation/`、`docs/research/FUNCTION-API-FEASIBILITY.md`）。
> 当前 APP：**v0.2.1**（单 H5 容器；v0.2.0 原生 5 标签已回退，实现保存在 `backup/v0.2.0-snapshot`）。
> 字段：eTeams 实现方式（证据）/ 云枢现有能力（证据）/ 当前 APP / 接口验证现状 / 推荐实现 / 原生或 H5 / 优先级 / 阻塞。

## 1. 总览矩阵

| 功能域 | eTeams 实现（evidence） | 云枢现有能力（evidence） | 当前 APP（v0.2.1） | 接口验证现状 | 推荐实现 | 原生/H5 | 优先级 | 阻塞 |
|---|---|---|---|---|---|---|---|---|
| 应用框架/导航 | 原生底部 5 标签（消息/应用/新建/通讯录/我）`observed` | H5 自带底部 4 标签（首页/流程中心/应用列表/设置）`observed` | 单 H5 容器，唯一一级导航=H5 底部 4 标签 `VERIFIED` | — | 保持单 H5；原生不叠加一级导航 | H5 | P0 | 无 |
| 登录 | 原生登录 `static` | H5 `/login`（RSA/验证码/组织）`observed` | 官方登录页；用户真机手动登录成功 `VERIFIED`（页面级） | 认证中心 `/user/*`；`info_login` L4 | 继续复用 H5 登录 | H5 | P0 | 无 |
| 首页/工作聚合 | 原生任务聚合 `observed` | H5 门户 `observed` | H5 门户 `VERIFIED` | `get_work_count`、`list_apps`、`list_favorites_app`、`list_recent_bizModel` L4（单账号） | 优先 H5 门户；原生卡片属"未决导航决策"，不默认开发 | H5（可混合） | P1 | 导航决策 |
| 工作台/应用 | 原生列表 `observed` | H5 `/apps` `observed` | H5 `#/apps` `VERIFIED`（2 分组/1 应用） | `list_apps/list_app_groups/list_page_apps_group` L4 | H5 承载，不重复建原生 | H5 | P0 | 无 |
| 待办/流程中心 | 原生聚合 `observed` | H5 `/my-instances/*` `observed` | H5 承载 | `search_workitems`、`list_finished_workitems`、`search_circulates`、`list_my_workflow`、`get_work_count` L4（本账号空） | H5 承载；原生列表待导航决策 | H5 | P0 | 无 |
| 审批详情/流程轨迹 | 混合 `inferred` | H5 `/form/...` `observed` | H5 二级页打开（无 H5 底栏，内容区空待查） | 表单/流程接口未带会话验证（L1） | H5 承载，禁止自建审批 UI | H5 | P0 | TD-03 待查 |
| 动态表单/子表/关联 | 混合 `inferred` | H5 50 控件 `observed` | H5 自动适配 | `form/load` 等 L1 | 长期 H5 | H5 | P0 | — |
| 新建/快捷发起 | 整页 8 宫格 `observed` | H5 发起入口 `observed` | 由 H5 提供 | 发起接口 L1 | 不做原生 | H5 | P2 | — |
| 通讯录 | 原生（组织/搜索/群聊）`observed` | **无独立 H5 页面**；仅选人控件用组织接口 `observed` | **不设入口**（已移除占位页） | 组织/人员接口 L4（单账号）但**需 L5**；字段过度暴露、分页/层级未确认 | L5 通过 + 字段裁剪 + 隐私评审后才可原生只读；否则永不加入 | 原生（条件性） | P2 | **BLOCKED**（L5/需第二账号+第二组织） |
| 消息中心 | 原生消息 tab `observed` | 无页面/无接口（L0）`static` | 不支持，不设入口 | 无 | 不做（除非服务端提供接口） | — | — | **UNSUPPORTED** |
| 个人中心/我的 | 原生 `observed` | H5 `#/setting` 部分 `observed` | 无原生「我的」；工具栏「更多」→ 设置/关于 `VERIFIED` | `info_login` L4（单账号） | 保持；原生用户信息展示需 Token 内存桥接评审 | 原生壳 | P2 | 安全评审 |
| 多组织切换 | 「我加入的组织」`observed` | H5 登录页/设置页 `observed` | H5 提供 | `all_corp_info` 公开/`get_tenant_list`/`update_current_dept`（写，L2） | 不原生重写；保持 H5 | H5 | P2 | L5 |
| 扫码 | 顶栏扫一扫 `observed` | 无 | 原生 ZXing 扫码 `VERIFIED`（v0.1.3 实扫） | 壳能力 | 保持 | 原生 | P1 | 无 |
| 附件上传下载 | 原生 + 下载 `observed` | H5 控件 + `/api/aliyun/*` `static` | 壳文件选择/拍照/下载/Blob 桥 `IMPLEMENTED`（未在表单内验证） | 上传/下载 L2 | 保持；写/上传验证限授权实验应用 | 混合 | P1 | 授权实验应用 |
| 推送/通知 | 厂商推送 `observed` | 无 | 不支持 | 无 | 不做（需服务端） | — | — | **UNSUPPORTED** |
| 主题与视觉 | 深色顶栏+白卡片 `observed` | 官方 H5 蓝 | 品牌蓝工具栏 + 官方 H5 `VERIFIED` | — | 延续 | 原生+H5 | P2 | 无 |

## 2. 关键技术差异

| 维度 | eTeams | CloudPivot（我们） |
|---|---|---|
| 业务引擎 | 自研（IM/审批/表单/CRM/考勤…），依赖海量三方 SDK | 云枢服务端引擎 + 官方 H5，APP 不重造引擎 |
| 混合栈 | Java/Kotlin + RN（IM）+ 内嵌 React Web + OSGi | Kotlin + 单 WebView（v0.2.1） |
| 体积/依赖 | 217 MB，116 `.so`，11 dex | ~5 MB，1 dex，无 native 库 |
| 权限模型 | 96 行高敏权限 | 4 项（INTERNET/网络状态/相机/旧版写存储） |
| 原生边界 | 大量高频页原生 | 仅壳能力（启动/扫码/文件/下载/设置/清会话）+ H5 全部业务 |
| 入口设限 | 按功能预置 5 标签 | 未验证不设入口；不重复 H5 导航 |

## 3. 推荐落地顺序（与 DEVELOPMENT-ROADMAP 一致）

1. **P0（v0.2.1 已完成）**：回退双导航 → 单 H5 容器；修复清除会话回登录页；接口验证档案（385 条/27 L4）；可行性矩阵；导航重设计；通讯录/组织隔离/会话报告。
2. **条件项（v0.3.x）**：L5 通过后评估原生只读（当前用户/组织、待办计数卡片、常用/最近应用）；**先决策导航，再开发**。
3. **条件项（v0.4.0+）**：通讯录（仅当 L5 通过且字段裁剪/隐私评审通过）。
4. **P1（待授权实验应用）**：授权实验应用内写路径/附件上传验证（不改生产数据）。
5. **不做**：消息中心、推送/IM、在线更新（无接口依据/无服务端支持）。

## 4. 合规边界

- 不复制 eTeams 源码/资源/文案；仅参考交互范式。
- 不引入 eTeams 的高敏权限与三方 SDK。
- 云枢接口权限与数据隔离以服务端为准；APP 不持久化业务数据；接口验证仅保存结构摘要。

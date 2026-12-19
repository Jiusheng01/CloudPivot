# 泛微 eTeams 页面清单（ETEAMS-PAGE-INVENTORY）

> 状态：`observed`（真机截图/UI 层级）；`static`（Manifest/资源静态可见）；`unknown`（未进入）。截图：`screenshots/01~05`。

| # | 页面 | 入口 | 关键元素 | 状态 | 截图 |
|---|---|---|---|---|---|
| 1 | 消息/首页 | 底部「消息」 | 头像、扫码、加号、搜索框、筛选图标、任务聚合列表（个人待办/待办流程/已延期/团队分享/团队动态/今天到期任务/今天的日程/下属工作成效）、99+ 角标 | observed | `screenshots/01-home-tasks.png` |
| 2 | 应用 | 底部「应用」 | 搜索框、溢出菜单、常用分组、应用列表（图标+标题+说明+箭头） | observed | `screenshots/02-apps.png` |
| 3 | 新建 | 底部居中「+」 | 日期行、4 列圆形快捷图标（写日报/安排任务/上传文件/提交申请/新建客户/新建联系人/客户联系记录/出勤） | observed | `screenshots/05-create.png` |
| 4 | 通讯录 | 底部「通讯录」 | 搜索（姓名/首字母/全拼/电话/编号）、筛选、组织架构/群聊/同部门/我的下属/更多、常用联系人 | observed | `screenshots/03-contacts.png` |
| 5 | 我 | 底部「我」 | 个人名片+二维码、我加入的组织、关注事项、个人待办、标签、电子签名、密码设置、群组管理、部门组管理、关注人员、我的足迹 | observed | `screenshots/04-me.png` |
| 6 | 登录/启动 | LAUNCHER `com.weaver.app.businesskit.module.login.StartActivity` | 登录页（未采集，设备已登录） | static / unknown | — |
| 7 | 引导页 | `activity.GuideActivity` | 首次启动引导 | static | — |
| 8 | 选人页 | `module.employee.fake.PickUserActivity` | 人员选择 | static | — |
| 9 | 分享 | `module.message.ui.ShareActivity` | 系统分享接收 | static | — |
| 10 | 聊天记录搜索 | `module.message.ui.SearchChatHistoryActivity` | 历史消息检索 | static | — |
| 11 | 音视频通话 | `CallService` / `CallVoipService` / `CallSoundService` | Agora 通话 | static | — |
| 12 | 空白容器 | `activity.EmptyActivity` | 通用容器 | static | — |
| 13 | 支付宝结果 | `com.alipay.sdk.app.AlipayResultActivity` | 支付回调 | static | — |
| 14 | 推送点击页 | 小米/华为等 `NotificationClickedActivity` 等 | 推送跳转 | static | — |

> Manifest 共 193 个 Activity，以上为可识别语义的代表项；其余为厂商 SDK 与内部组件。完整清单见 `ETEAMS-COMPONENT-INVENTORY.json` 的 `components_all_names`。

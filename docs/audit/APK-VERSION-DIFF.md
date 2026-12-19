# APK 版本差异（APK-VERSION-DIFF）

> 对比：v0.1.3（`53c6d71`）→ v0.2.0（本次）｜工具：`apk-reverse/scripts/apk_diff.py`、`aapt2`、`apksigner`、`dex_strings.py`。

## 1. 身份与元数据

| 项 | v0.1.3 | v0.2.0 | 差异 |
|---|---|---|---|
| 包名 | com.quanlian.office | com.quanlian.office | 不变 |
| versionName | 0.1.3 | 0.2.0 | +0.0.7 |
| versionCode | 4 | 5 | +1 |
| APK 大小 | 4,989,605 B | 5,010,765 B | +21,160 B（+0.42%） |
| SHA256 | `8c1bba43…5f4b57` | `10bf50c0…f1fc9d7` | 新 |
| 签名证书 SHA256 | `d0e0f3c3…775330` | 同左 | 一致（可覆盖） |
| 签名方案 | v2 | v2 | 一致 |
| minSdk / targetSdk | 24 / 34 | 24 / 34 | 一致 |
| 权限 | 4 项 | 4 项 | 无新增 |
| 导出组件 | Splash + ProfileInstallReceiver | 同左 | 无变化 |
| 组件总数（Activity/Provider/Receiver） | 6/2/1 | 6/2/1 | 无变化（新页面为 Fragment/View 级，不是 Activity） |

## 2. 条目级差异（`apk_diff.py --summary`）

```
A (v0.1.3) entries=925
B (v0.2.0) entries=936
only in A (removed) : 0
only in B (added)   : 11
content changed     : 163
identical           : 762
```

新增 11 项（资源）：
- `res/menu/menu_bottom_nav.xml`（底部导航菜单）
- `res/layout/view_tab_web.xml`、`view_tab_contacts.xml`、`view_tab_profile.xml`（从 `activity_main.xml` 拆出的标签页布局）
- `res/color/nav_item.xml`（导航选中色选择器）
- `res/drawable/ic_nav_home.xml`、`ic_nav_apps.xml`、`ic_nav_todo.xml`、`ic_nav_contacts.xml`、`ic_nav_me.xml`
- `res/drawable/bg_pill.xml`
- （编译产物中已合并资源表，此处按源资源计 11 项）

内容变化（163 项）：`classes.dex`（MainActivity 重写、新增 MainTab/WebTabPage、SettingsActivity 返回值）、`resources.arsc`、`AndroidManifest.xml`（资源引用与版本）、编译后的布局/菜单/字符串等。

## 3. DEX 变化（dex_strings 统计）

| 项 | v0.1.3 | v0.2.0 |
|---|---|---|
| 自有顶层类 | 10 | 12（+MainTab、ui.WebTabPage） |
| 类条目总数（扫描计数） | 5,001 | 5,001 |
| 依赖 | AndroidX、Material、ZXing、SwipeRefreshLayout | 不变（未新增依赖） |
| native 库 | 无 | 无 |

## 4. 功能差异（用户可见）

| 功能 | v0.1.3 | v0.2.0 |
|---|---|---|
| 底部导航 | 无 | 5 标签（首页/工作台/待办/通讯录/我的） |
| 首页 | 单 WebView（入口 `/mobile/`） | 首页标签（`/mobile/`） |
| 工作台 | H5 内导航 | 独立标签（`#/apps`） |
| 待办 | H5 内导航 | 独立标签（`#/my-instances/workitems`） |
| 通讯录 | 无 | 原生占位（明确未开放） |
| 我的 | 无（仅工具栏菜单） | 原生个人中心（服务器/会话状态/设置/关于/清缓存/退出/版本） |
| 退出登录 | 设置页清 Cookie（页面不刷新） | 清除后所有标签重置并回登录页 |
| 返回键 | WebView 后退→双击退出 | 网页后退→非首页回首页→双击退出 |
| 会话过期页刷新 | 无 | 其他标签已登录时自动重载过期登录页 |

## 5. 回归结论

- 覆盖安装成功（同证书 v2）。
- 真机（Xiaomi 15 / Android 17）启动、5 标签切换、通讯录占位、我的页、设置页、退出登录确认→个人中心状态更新→首页回登录页、工作台返回键回首页、无崩溃/无 crash buffer 记录。详见 `docs/audit/DEVICE-TEST-REPORT.md`。
- 登录后业务回归：BLOCKED（B-01 凭据）。

# APK 版本差异（APK-VERSION-DIFF）

> 审计对象：**v0.2.1**（2026-12-19，回退 v0.2.0 原生 5 标签 + 接口能力验证；v0.3.0 品牌/UI 重构的构建校验见 `docs/visual-review.md`）｜工具：`apk-reverse/scripts/apk_diff.py`、`aapt2`、`apksigner`、`dex_strings.py`。
> 对比基线：v0.2.0（快照，已回退）与 v0.1.3（单 H5 容器基线）。

## 1. 身份与元数据

| 项 | v0.1.3 | v0.2.0 | v0.2.1 |
|---|---|---|---|
| 包名 | com.quanlian.office | com.quanlian.office | com.quanlian.office |
| versionName | 0.1.3 | 0.2.0 | 0.2.1 |
| versionCode | 4 | 5 | 6 |
| APK 大小 | 4,989,605 B | 5,010,765 B | 4,990,105 B |
| SHA256 | `8c1bba43…5f4b57` | `10bf50c0…f1fc9d7` | `cdcf930d…013c71` |
| 签名证书 SHA256 | `d0e0f3c3…775330` | 同左 | 同左（可覆盖） |
| 签名方案 | v2 | v2 | v2 |
| minSdk / targetSdk | 24 / 34 | 24 / 34 | 24 / 34 |
| 权限 | 4 项+动态权限 | 同左 | 同左（无新增） |
| 导出组件 | Splash + ProfileInstallReceiver | 同左 | 同左 |
| 条目数 | 925 | 936 | 925 |
| dex 字节数 | 9,195,764 | 9,210,176 | 9,196,880 |
| 自有顶层类 | 11 | 13 | 11 |

## 2. v0.2.0 → v0.2.1（回退）

```
A (v0.2.0) entries=936
B (v0.2.1) entries=925
only in A (removed) : 11
only in B (added)   : 0
content changed     : 163
identical           : 762
```

移除 11 项（v0.2.0 新增的双导航资源）：
- `res/menu/menu_bottom_nav.xml`
- `res/layout/view_tab_web.xml`、`view_tab_contacts.xml`、`view_tab_profile.xml`
- `res/color/nav_item.xml`
- `res/drawable/ic_nav_home/apps/todo/contacts/me.xml`（5 个）
- `res/drawable/bg_pill.xml`

DEX：删除 `MainTab`、`ui.WebTabPage`；`MainActivity` 还原为单 WebView + `settingsLauncher` 会话清理回调；`SettingsActivity` 恢复 `RESULT_SESSION_CLEARED = 100`。

功能差异（用户可见）：

| 功能 | v0.2.0 | v0.2.1 |
|---|---|---|
| 底部导航 | 原生 5 标签（与 H5 底部 4 标签并存，双导航） | **无原生导航**；仅 H5 自带底部 4 标签 |
| 首页/工作台/待办 | 独立 WebView 标签 | 单 WebView，H5 内导航 |
| 通讯录 | 原生未开放占位页 | 移除（不设入口） |
| 我的 | 原生个人中心 | 移除（保留工具栏「更多」菜单） |
| 退出登录 | 全标签重置 | 设置页清除会话 → 主界面 `clearHistory` + 重载入口回登录页 |
| 扫码/文件/下载/错误页/超时/外链/安全基线 | 保留 | 保留（同 v0.1.3） |
| 应用内二级页 | — | 独立 WebView（H5 路由），无 H5 底部导航（真机观察） |

## 3. v0.1.3 → v0.2.1（净差异）

```
A (v0.1.3) entries=925
B (v0.2.1) entries=925
only in A (removed) : 0
only in B (added)   : 0
content changed     : 5
identical           : 920
```

| 变更条目 | 说明 |
|---|---|
| `classes.dex` | 9,195,764 → 9,196,880 B（+1,116 B）：`MainActivity` `settingsLauncher` + `SettingsActivity` `RESULT_SESSION_CLEARED` |
| `AndroidManifest.xml` | 同大小 9,048 B（versionCode/versionName 编码变化） |
| `assets/dexopt/baseline.prof` / `.profm` | 随 dex 变化的编译产物 |
| `META-INF/version-control-info.textproto` | 构建元数据 |

即：**相对 v0.1.3 仅一处行为修正（清除会话回登录页），无资源增删、无权限/组件变化**。

## 4. v0.1.3 → v0.2.0（历史快照，已被回退）

- 新增 11 项导航相关资源，变更 163 项（`MainActivity` 重写为多标签壳、新增 `MainTab`/`ui.WebTabPage`）。
- 用户可见差异：原生 5 标签、多标签 WebView、通讯录占位、原生「我的」、退出登录全标签重置、返回栈、过期登录页自动重载。
- 处置：v0.2.0 实现保存在分支 `backup/v0.2.0-snapshot`（提交 `598228e`），`release/cloudpivot-mobile-v0.2.0.apk` 保留作历史；master 已回退。

## 5. 回归结论（v0.2.1）

- 覆盖安装成功（同证书 v2，v0.2.0 → v0.2.1 与 v0.1.3 → v0.2.1 均可）。
- 真机（Xiaomi 15 / Android 17）验证：单导航（仅 H5 底部 4 标签）、应用列表（默认/众创两分组、应用「机械租赁项目管理」）、应用二级页无 H5 底栏（但内容区为空，原因未确认，见 DEVICE-TEST-REPORT 备注）、工具栏菜单、设置页显示版本 0.2.1、设置页清除会话回登录页（debug 验证包实测，截图 23）、无崩溃。
- 登录后接口只读验证：单账号（`admin:false`）4 波共 27 个接口 L4（见 `docs/research/api-validation/API-VALIDATION-REPORT.md`）。
- 多账号/多组织隔离（L5）：未验证。

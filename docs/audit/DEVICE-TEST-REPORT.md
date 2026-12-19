# 真机测试报告（DEVICE-TEST-REPORT）— v0.2.0

> 设备：Xiaomi 15（24129PN74C，`dada`），Android 17（API 37），屏幕 1200×2670，WebView 158.x，ADB 序列号 `5ac0e127`（USB）。
> 被测包：`release/cloudpivot-mobile-v0.2.0.apk`（`com.quanlian.office` 0.2.0 / versionCode 5，SHA256 `10bf50c0…af1fc9d7`）。
> 方法：ADB 覆盖安装、启动、`input tap`/`keyevent`、`screencap`、`uiautomator dump`、`logcat` 检查。所有截图/日志在 `evidence/device-v0.2.0/`。
> 凭据：未提供有效测试账号（B-01），未进行任何登录/写操作；未卸载、未清除任何其他应用数据。

## 1. 结果总览

| 用例 | 结果 | 证据 |
|---|---|---|
| D-01 覆盖安装（v0.1.3 → v0.2.0，同证书） | PASS | `adb install -r` → Success |
| D-02 冷启动至登录页 | PASS | `f01-home-login.png`；UI 文本含「欢迎使用奥哲·云枢」「登 录」「当前组织 美霖创服」 |
| D-03 底部 5 标签渲染与选中态 | PASS | `ui-home.xml`：首页/工作台/待办/通讯录/我的 节点与 bounds |
| D-04 工作台标签加载（`#/apps`） | PARTIAL | `02-workbench.png`：WebView 加载成功；未登录 → H5 重定向登录页（应用列表待 B-01） |
| D-05 待办标签加载（`#/my-instances/workitems`） | PARTIAL | `03-todo.png`：同上 |
| D-06 通讯录未开放占位页 | PASS | `04-contacts.png`；文本含未开放说明与「规划于 v0.5.0」 |
| D-07 我的页（原生） | PASS | `07-r2-profile.png` / `f02-profile.png`；服务器、会话状态「未登录（当前显示云枢登录页）」、设置/关于/清缓存/退出、版本 v0.2.0（5） |
| D-08 我的 → 设置页 | PASS | `08-r2-settings.png`；标题「设置」、版本 0.2.0、返回正常 |
| D-09 清除缓存 | PASS（提示） | `09-r2-clearcache.png`（Toast 截图）；无崩溃 |
| D-10 退出登录确认弹窗 | PASS | `f03-logout-dialog.png` / `.xml`：「退出登录」「将清除本机保存的网页登录会话与 Cookie，确定继续？」取消/确定 |
| D-11 退出后「我的」状态刷新 | PASS | `f04-after-logout-profile.xml`：「未登录（当前显示云枢登录页）」 |
| D-12 退出后首页回登录页 | PASS | `f05-home-after-logout.png/.xml`：登录页元素完整 |
| D-13 工作台标签按返回键回首页 | PASS | `13-r2-back-to-home.png`；`ui-r2-back-home.xml` 标题「首页」+ 登录页内容 |
| D-14 无崩溃/无 ANR | PASS | `logcat -b crash` 无记录；仅见一次 `AndroidRuntime: Shutting down VM`（为 `am force-stop` 导致，非崩溃） |
| D-15 登录/工作台应用列表/待办/审批/表单/附件 | **BLOCKED** | B-01 无有效测试账号（历史 errcode 1000） |
| D-16 断网/恢复、横竖屏旋转、后台切换、进程重启保持登录 | 未执行（NOT RUN） | 本轮聚焦框架回归；列入 v0.3.0 回归清单 |

## 2. 详细步骤（关键记录）

### D-01 安装
```
adb install -r release/cloudpivot-mobile-v0.2.0.apk  → Success
dumpsys package com.quanlian.office → versionName=0.2.0 versionCode=5
```

### D-02~D-03 启动与首屏
- `am start -n com.quanlian.office/.SplashActivity` → 12s 后截图：顶部蓝色工具栏「首页」+ 扫一扫/刷新/更多；内容区云枢登录页；底部 5 标签（首页选中）。
- UI 层级节点：`首页`/`扫一扫`/`刷新`/`更多选项` 与底部 5 个标签文本。

### D-06 通讯录
- 点击通讯录标签（840, 2475）→ 原生页面：图标、「通讯录」、说明文案、「状态：未开放（规划于 v0.5.0）」。无假数据。

### D-07~D-09 我的与设置
- 点击我的标签（1080, 2475）→ 卡片式页面（截图见 `07-r2-profile.png`）。
- 点击「设置」→ `SettingsActivity` 打开：服务器地址、提示、保存并重新加载、清除缓存、退出登录并清除会话、关于、版本 0.2.0。
- 返回我的 → 点击「清除缓存」→ Toast 提示（截图）→ 页面正常。

### D-10~D-12 退出登录联动（v0.2.0 新增）
1. 我的 → 「退出登录并清除会话」→ 弹窗（标题「退出登录」）。
2. 点击「确定」→ `clearSession()`：`removeAllCookies` + `flush` + `WebStorage.deleteAllData`；`resetAndReloadWebPages()`；Profile 状态立即变为「未登录（当前显示云枢登录页）」。
3. 切到首页 → Home WebView 重新加载 → 登录页（`f05-home-after-logout.png`）。
4. 记录：未崩溃，无 crash buffer 记录。

### D-13 返回键
- 工作台标签加载后按 `KEYCODE_BACK` → 因 WebView 无可后退历史且当前非首页 → 切回首页标签；UI 标题「首页」+ 登录页内容。

## 3. 已知问题与限制

1. **登录后业务未验证**：B-01 凭据被拒（errcode 1000），工作台应用列表、待办/审批/表单/附件仅完成到「H5 页面加载 + 重定向登录页」层面，标 PARTIAL/BLOCKED，不视为通过。
2. 工作台/待办标签未登录时展示登录页属云枢 H5 路由守卫的正常行为；登录后跨标签登录态同步逻辑已在代码实现（`isLoginPage + otherLoggedIn` 重载规则），需凭有效凭据真机复验（TD-02）。
3. 退出登录清 Cookie 为 WebView 异步操作；本次真机复测首页正常回到登录页，个别机型行为 unverified。
4. 断网/恢复、横竖屏、后台切换、进程重启本轮未复测（TD-09）。
5. 首次加载官方 H5 约 8~12s（网络因素）；25s 超时兜底生效逻辑继承 v0.1.1。

## 4. 与 v0.1.3 回归对比

| 能力 | v0.1.3 | v0.2.0 |
|---|---|---|
| 登录页渲染 | PASS | PASS |
| 扫码（竖/横屏/实扫） | PASS（专项） | 代码继承，未复测（入口仍在工具栏） |
| 设置/关于 | PASS | PASS（设置已复测；关于入口保留） |
| 退出登录 | 仅清 Cookie | 清 Cookie + WebStorage + 全标签重置（PASS） |
| 底部导航 | 无 | 5 标签（PASS） |
| 通讯录占位 | 无 | PASS |

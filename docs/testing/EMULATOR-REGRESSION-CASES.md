# 模拟器功能回归用例（原始 v0.3.0，18 项 + 扫码专项）

> 日期：2026-12-20
> 状态：**已完成（2026-12-20）** —— 用户在模拟器窗口手动登录成功。01~08、10、11、12、15、16、17、18 **PASS**；09 应用详情二级页内容为空（TD-03 复现）**FAIL**（Workflow Center 业务页正常）；13/14 **BLOCKED**（无可用附件/上传入口）；扫码 S-01 扫码页+虚拟预览 **PASS**，S-02 识别 NOT_RUN，S-03 **EMULATOR_LIMITATION**。
> 对象：未做任何 P1 修改的原始版本 —— 优先 `release/cloudpivot-mobile-v0.3.0.apk`（5,285,971 B，SHA256 `690a1b57ffafd6b1dff0562402f70890a39a55928396f50073c5892d87e07ec1`）；需要 WebView 调试时用 debug 验证包 `com.quanlian.office.debug`（`app-debug.apk`，6,544,011 B，SHA256 `8d4823a09d3a34486309b5dff799d4112f1f4e354f65b741640c9b83cec907a0`）。
> 口径：**PASS** 实际测试通过｜**FAIL** 实际测试失败｜**BLOCKED** 缺外部条件｜**NOT_RUN** 未执行｜**EMULATOR_LIMITATION** 模拟器无法完整验证的硬件能力。禁止把 NOT_RUN/BLOCKED/EMULATOR_LIMITATION 记为 PASS。
> 设备约束：所有命令必须显式 `-s emulator-5554`；不触碰任何真机 serial。
> 凭据红线：登录只能由用户在模拟器界面手动完成；账号/密码/Token/Cookie 不写入命令、日志、截图文件名。

## 0. 准入条件（全部满足后才开始执行）

| 条件 | 验证方式 | 当前状态 |
|---|---|---|
| 硬件加速可用 | `emulator -accel-check` 退出码 0 | PASS（AEHD 2.2，`accel: 0`） |
| AVD 存在 | `avdmanager list avd` 含 `CloudPivot_Dev_API35` | PASS |
| 模拟器启动并可识别 | `start-emulator.ps1` 启动 → `adb -s emulator-5554 devices` 显示 `device` | PASS（无窗口首启约 136s；窗口模式约 16 分钟，内存分页所致） |
| 系统启动完成 | `adb -s emulator-5554 shell getprop sys.boot_completed` = `1` | PASS（API 35 / Android 15 / x86_64） |
| 网络/HTTPS/云枢域名可达 | 应用 WebView 实测加载登录页 | PASS（`https://zc.quanlianbao.cn/mobile/#/login`） |
| 原始 APK 校验 | `sha256sum` 与上表一致 | PASS（仅文件校验） |

## 1. 证据与命令约定

- 证据目录：`artifacts/emulator/regression/<yyyyMMdd-HHmm>/`（日志 `*.log`、截图 `NN-*.png`、`result.json`）。
- 统一入口：`powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 <check|start|install|launch|screenshot|logs|stop>`；安装原始正式包用 `install -ApkPath release/cloudpivot-mobile-v0.3.0.apk`。
- 每步记录：时间、命令、退出码、截图/日志路径、实际观察；失败保留现场，不修改 APK 绕过。
- 模拟器截图：`adb -s emulator-5554 exec-out screencap -p > <file>.png`（脚本 `dev.ps1 screenshot -Name <label>` 已封装，输出到 `artifacts/emulator/screenshots/`）。

## 2. 18 项功能用例

| # | 用例 | 步骤 | 预期结果 | 证据 | 状态 |
|---|---|---|---|---|---|
| 01 | 安装 APK | `dev.ps1 install -ApkPath release/cloudpivot-mobile-v0.3.0.apk` | `Success`；`dumpsys package` 显示 versionName 0.3.0 / versionCode 7 / targetSdk 34 | `artifacts/emulator/acceptance-20261220/acceptance.txt`（安装输出 Success） | **PASS**（2026-12-20） |
| 02 | 启动 App | `am start -W -S -n com.quanlian.office/com.quanlian.office.SplashActivity` | 无崩溃；进入 Splash→MainActivity；冷启动 `TotalTime` 记录到基线 | 首次 `Status: ok / TotalTime: 3868ms`（无窗口首启）；logcat 无应用崩溃；`artifacts/perf/perf-baseline-emulator-v0.3.0-original-20261220-111252.json` | **PASS**（窗口模式下宿主机内存紧张时冷启动曾 35.5s，属环境分页影响，已记入基线说明） |
| 03 | 启动页 | 启动后截图 + 加载期截图 | 显示「云核」图标 + 「云枢 CloudPivot」+ 加载进度条/「正在加载云枢移动端…」「HTTPS 安全连接」 | `artifacts/emulator/regression/03-splash-4s.png`、`04-after-12s.png` | **PASS**（2026-12-20） |
| 04 | 品牌 Logo | 检查启动页、登录页、关于页、设置页品牌图形 | 启动页/工具栏/关于/设置均为「云核」图标 + 「云枢 CloudPivot」；无旧品牌残留/裁切 | 03、06、09、11 号截图 | **PASS**（2026-12-20） |
| 05 | 登录页 | 等待 H5 加载（约 25s，软件渲染/首启偏慢）；点击账号输入框 | 登录页显示（奥哲·云枢登录页、账号/密码、登录按钮、当前组织、切换组织）；URL `https://zc.quanlianbao.cn/mobile/#/login`；前端 8.6.51；点击输入框获得焦点、页面不跳动；AVD `hw.keyboard=yes` 时 `mInputShown=true` 无软键盘遮挡（无硬件键盘遮挡场景待窗口模式复看） | `06-after-57s.png`、`07-login-keyboard.png`、`13-windowed-login-ready.png`（网络恢复后同页）、`16-login-page-windowed.png` | **PASS**（软键盘遮挡：`hw.keyboard=no` 时未复测，标注部分覆盖） |
| 06 | 授权测试账号登录 | 用户在模拟器窗口手动输入授权账号并登录（不记录凭据） | 登录成功进入工作台/首页；无证书/域名错误 | `artifacts/emulator/regression/20-after-login.png`（登录后 Home；界面语言 English，账号设置） | **PASS**（2026-12-20，用户手动完成） |
| 07 | 工作台 | 登录后观察首页 | 工作台内容加载完成（非空壳/非占位）；与真机对照无回归 | `20-after-login.png`：显示 Home、To-do Task（To-do/Done/Circulate/My Workflow）、My Favorites（真实空态 "There is currently no application, click to add"）、My Chart（真实空态）、底部 4 标签；无崩溃 | **PASS**（2026-12-20） |
| 08 | 应用列表 | 底部 Apps 标签 | 列表可见；条目来自真实接口 | `21-apps.png`（骨架屏+loading，切换后约 10s 内）、`22-apps-loaded.png`：「默认」/「众创」标签，默认下 1 个应用「机械租赁项目管理」 | **PASS**（2026-12-20） |
| 09 | 业务页面 | 点击应用进入详情；另到 Workflow Center 业务页 | 页面加载完成，非空白；TD-03 单独记录实际表现 | `23-app-detail-loading.png`/`24-app-detail.png`/`25-app-detail-40s.png`（3 张 MD5 完全相同）：标题「机械租赁项目管理」+ 搜索栏正常，但**内容区持续空白超过 40s**，复现已知 TD-03（原因未确认）；`28-workflow-center.png`：Workflow Center 正常（To-do/Done/Circulate/My Workflow、All 0/Paused 0、空态 "No result"、新建按钮） | **FAIL（TD-03 复现）**｜Workflow Center 业务页 **PASS** |
| 10 | 页面返回 | 原生返回键 / H5 返回箭头 | 不退出 App；返回上一级路由 | `26-back-to-apps.png`（详情页左上角返回箭头→应用列表）；`27-system-back.png`（Apps 标签下系统 BACK 仍停留在 App，未退出）；`33-back-from-scan.png`（扫码页系统 BACK 返回 H5 Settings）；`12-back-to-main.png`（原生逐级返回） | **PASS**（2026-12-20） |
| 11 | 设置 | 原生：工具栏 ⋮ → 设置；H5：底部 Settings 标签 | 原生设置页正常；H5 个人中心正常 | 原生：`09-settings.png`、`10-settings-bottom.png`；H5：`29-h5-settings.png`（Version V8.6.51、Switch English、Deptment） | **PASS**（2026-12-20） |
| 12 | 关于 | 设置 → 关于云枢 | 显示云核 Logo、云枢 CloudPivot、版本 0.3.0 (Build 7)、产品介绍、隐私与数据、安全特性；无旧版本号残留 | `11-about.png` | **PASS**（2026-12-20） |
| 13 | 文件选择 | 在可上传文件的 H5 页面点击文件选择 | 拉起系统文件选择器；选中文件后 H5 收到结果；取消不崩溃 | 未触发：唯一应用详情页内容为空（TD-03），Workflow Center 无待办/流程数据，H5 内无上传入口（`<input type=file>` 无法到达）；未伪造入口 | **BLOCKED**（无可用附件/上传入口） |
| 14 | 文件下载 | 在可下载附件/Blob 下载的页面触发下载 | 下载桥正常触发；保存位置/内容正确 | 未触发：同 13，无附件入口/数据 | **BLOCKED** |
| 15 | 后台恢复 | H5 Settings 标签按 Home → `am start -W -n .../SplashActivity` 切回 | 返回后页面保留、不整页重载/白屏；登录态保持 | `35-resume-from-bg.png`：直接回到离开时的 Settings 标签；输出 `Activity not started, its current task has been brought to the front`，`TotalTime 802ms / WaitTime 1158ms` | **PASS**（2026-12-20） |
| 16 | 进程重启 | `am force-stop com.quanlian.office` → `am start -W -n .../SplashActivity` | 重新启动可用，不崩溃 | `TotalTime 3532ms`；`artifacts/emulator/regression/restart/t03~t09`（启动页加载中）、`t36`（Home 标题出现，内容空白）、`t48`（首页内容完整）；无 FATAL；logcat 见前端 `ReferenceError: languages is not defined` 与 HWUI 长帧 6049ms（已记入性能观察） | **PASS**（2026-12-20；软件渲染下首页完整约 40~48s） |
| 17 | 登录态恢复 | force-stop 冷启动后 | 已登录会话保持，不要求重新登录 | `restart/t36.png`、`restart/t48.png`：冷启动后直接进入 Home 工作台（未回登录页） | **PASS**（2026-12-20） |
| 18 | 退出登录 | ⋮ → 设置 → 滚动到「退出登录并清除会话」→ 确认框「退出登录?」→ 点「退出并清除」 | 回到登录页；会话清除；再次进入不残留登录态 | `42-logout-dialog.png`（确认框：将清除网页登录会话、Cookie 与本地网页存储）、`43~48-logout-*.png`（Loading 后进入登录页：欢迎使用奥哲·云枢/账号/密码/登录/当前组织 美霖创服）；logcat `AxiosError: 401` on `#/login`；force-stop 冷启动后仍停登录页（`49~53-relaunch-after-logout-*.png`，`#/login` 401，85s Loading，110–125s 登录页） | **PASS**（2026-12-20；退出后重新加载约 60–90s，软件渲染） |

## 3. 扫码专项（能力边界单列）

| 用例 | 方法 | 预期 | 状态标注 |
|---|---|---|---|
| S-01 模拟器扫码页/虚拟摄像头预览 | 点顶部扫码图标 → 系统相机权限弹窗 → While using the app | 扫码页打开；相机预览可用 | **PASS（仅扫码页与预览链路）**：`30-scan-entry.png`（H5 扫一扫页 + 权限请求）、`31-scan-permission.png`（"Allow 云枢 to take pictures..."）、`32-scan-after-grant.png`（原生 `com.quanlian.office.scan.ScanActivity` 虚拟摄像头 virtualscene 预览 + 扫码框 + "将二维码放入框内，即可自动识别"）；`dumpsys package` → `CAMERA: granted=true`。**不作为真实摄像头验收** |
| S-02 二维码识别 | 虚拟场景（棋盘格）不含二维码；未做受控二维码导入 | 识别结果回调进入 H5 | **NOT_RUN**（未验证识别链路） |
| S-03 真实摄像头扫码（硬件能力） | 模拟器无真实光学摄像头与对焦 | 无法验证 | **EMULATOR_LIMITATION**（不得宣称真机扫码通过） |

## 4. 结果记录模板

```text
日期/时间：
模拟器：CloudPivot_Dev_API35（emulator 37.3.10 / API 35 / x86_64）
APK：release/cloudpivot-mobile-v0.3.0.apk（SHA256 已核对）
网络：
WebView 版本：`adb -s emulator-5554 shell dumpsys package com.google.android.webview | grep versionName`
| # | 用例 | 结果(PASS/FAIL/BLOCKED/NOT_RUN/EMULATOR_LIMITATION) | 证据路径 | 备注 |
```

## 5. 当前结论（2026-12-20 更新，全部执行完毕）

- **PASS（16 项次）**：01 安装、02 启动、03 启动页、04 品牌 Logo、05 登录页、06 登录（用户手动）、07 工作台、08 应用列表、10 页面返回（原生+H5+扫码返回+系统 BACK）、11 设置（原生 + H5 Settings 标签）、12 关于、15 后台恢复、16 进程重启、17 登录态恢复、18 退出登录；09 的 Workflow Center 业务页正常；扫码 S-01 扫码页+虚拟预览。
- **FAIL**：09 应用详情二级页内容区持续为空 ≥40s（3 张截图 MD5 一致）——复现已知问题 TD-03，原因未确认，未掩盖。
- **BLOCKED**：13 文件选择、14 文件下载（唯一应用详情页为空、无待办/流程数据，H5 无上传/附件入口，无法触发；未伪造入口）。
- **NOT_RUN**：S-02 二维码识别（虚拟场景棋盘格无可识别二维码）。
- **EMULATOR_LIMITATION**：S-03 真实摄像头扫码硬件能力。
- 环境备注：窗口模式模拟器网络走移动网络 eth0（`PARTIAL_CONNECTIVITY`），WebView 加载 HTTPS 正常；软件渲染 `swiftshader_indirect` 下页面加载/首屏明显偏慢（冷启动首页完整：截图观察 ≈40–48s；uiautomator 轮询中位 105s；退出后登录页约 60–90s），所有数据仅作同环境相对对比。
- 证据：`artifacts/emulator/regression/`（20~53 号截图、restart/ 序列、ui-probe.xml）；性能数据 `artifacts/perf/` 与 `docs/testing/PERFORMANCE-BASELINE.md` §5–§6。
- 真机历史验证见 `evidence/device-v0.3.0/`、`docs/test-report.md`、`docs/visual-review.md`；本次模拟器回归独立成卷，不冒充真机结果。

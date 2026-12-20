# 模拟器功能回归用例（原始 v0.3.0，18 项 + 扫码专项）

> 日期：2026-12-20
> 状态：**执行中（2026-12-20）** —— 硬件加速已解除（AEHD 2.2，accel 0）；01~05、11、12 已 PASS；06 起登录后用例等待用户在模拟器窗口手动登录；扫码硬件能力待测。
> 对象：未做任何 P1 修改的原始版本 —— 优先 `release/cloudpivot-mobile-v0.3.0.apk`（5,285,971 B，SHA256 `690a1b57ffafd6b1dff0562402f70890a39a55928396f50073c5892d87e07ec1`）；需要 WebView 调试时用 debug 验证包 `com.quanlian.office.debug`（`app-debug.apk`，6,544,011 B，SHA256 `8d4823a09d3a34486309b5dff799d4112f1f4e354f65b741640c9b83cec907a0`）。
> 口径：**PASS** 实际测试通过｜**FAIL** 实际测试失败｜**BLOCKED** 缺外部条件｜**NOT_RUN** 未执行｜**EMULATOR_LIMITATION** 模拟器无法完整验证的硬件能力。禁止把 NOT_RUN/BLOCKED/EMULATOR_LIMITATION 记为 PASS。
> 设备约束：所有命令必须显式 `-s emulator-5554`；不触碰任何真机 serial。
> 凭据红线：登录只能由用户在模拟器界面手动完成；账号/密码/Token/Cookie 不写入命令、日志、截图文件名。

## 0. 准入条件（全部满足后才开始执行）

| 条件 | 验证方式 | 当前状态 |
|---|---|---|
| 硬件加速可用 | `emulator -accel-check` 退出码 0 | **BLOCKED**（当前退出码 11） |
| AVD 存在 | `avdmanager list avd` 含 `CloudPivot_Dev_API35` | PASS |
| 模拟器启动并可识别 | `dev.ps1 start` 退出码 0 → `adb -s emulator-5554 devices` 显示 `device` | **BLOCKED** |
| 系统启动完成 | `adb -s emulator-5554 shell getprop sys.boot_completed` = `1` | **BLOCKED** |
| 网络/HTTPS/云枢域名可达 | 系统浏览器或 curl 实测业务域名 | **BLOCKED** |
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
| 06 | 授权测试账号登录 | **由用户在模拟器界面手动输入**测试账号密码并提交（不记录凭据） | 登录成功进入工作台/首页；`fps`/页面正常；未出现证书/域名错误；失败时保留错误提示截图并标 FAIL | 登录前后截图、脱敏 logcat | **BLOCKED**（需用户在模拟器手动登录） |
| 07 | 工作台 | 登录后观察首页 | 工作台内容加载完成（非空壳/非占位）；与真机 `evidence/device-v0.3.0/debug/20-home-light.png` 对照无回归 | 工作台截图 | **BLOCKED** |
| 08 | 应用列表 | 导航到应用/应用中心列表页 | 列表可见、可滚动；条目来自真实接口（与 `data-*`/接口档案口径一致）；空列表按实际标注 | 列表截图、日志 | **BLOCKED** |
| 09 | 业务页面 | 从应用列表进入任一可用业务页 | 页面加载完成，非空白；已知问题 TD-03（应用详情二级页内容为空）单独记录实际表现，不掩盖 | 业务页截图 | **BLOCKED** |
| 10 | 页面返回 | 系统返回键 | 原生页 About→Settings→MainActivity 逐级返回，不退出 App；H5 业务页返回待登录后测 | `12-back-to-main.png`（返回后登录页状态保留） | **部分 PASS**（原生返回 PASS；H5 返回 **BLOCKED** 待登录） |
| 11 | 设置 | 工具栏 ⋮ → 设置 | 设置页正常渲染：云枢品牌头、HTTPS、服务器地址 `https://zc.quanlianbao.cn`、保存并重新加载、清除缓存、退出登录并清除会话、关于云枢、底部版本 0.3.0 (Build 7)；不崩溃 | `09-settings.png`、`10-settings-bottom.png` | **PASS**（2026-12-20） |
| 12 | 关于 | 设置 → 关于云枢 | 显示云核 Logo、云枢 CloudPivot、版本 0.3.0 (Build 7)、产品介绍、隐私与数据、安全特性；无旧版本号残留 | `11-about.png` | **PASS**（2026-12-20） |
| 13 | 文件选择 | 在可上传文件的 H5 页面点击文件选择（如审批/表单附件入口，需业务账号权限） | 拉起系统文件选择器（`app_process` 无崩溃）；选中文件后 H5 收到结果；取消不崩溃 | 选择器截图、回调日志 | **BLOCKED**（依赖授权业务页面；无入口时标 BLOCKED 并说明） |
| 14 | 文件下载 | 在可下载附件/Blob 下载的页面触发下载 | 下载桥正常触发：保存到应用外部/下载目录（按 MainActivity 现有实现）；通知/提示符合实现；文件大小与内容正确 | 截图、`/sdcard/Download` 或应用目录 `ls -la`、日志 | **BLOCKED** |
| 15 | 后台恢复 | 打开业务页后按 Home（`KEYCODE_HOME`），再从最近任务切回 | 返回后 WebView 页面保留，不整页重载/白屏；登录态保持 | 切回前后截图、日志 | **BLOCKED** |
| 16 | 进程重启 | `adb -s emulator-5554 shell am kill com.quanlian.office`（或 `am force-stop`）后重新启动 | 应用重新启动并恢复到可用状态（登录态按实现保留/回登录页，不崩溃、不白屏） | 重启前后截图、logcat | **BLOCKED** |
| 17 | 登录态恢复 | 冷启动后进入首页，或直接从后台恢复 | 已登录会话保持（除非用户执行清除会话/退出登录）；Cookie/localStorage 与原生同步正常；回登录页时登录流程可用 | 首页/登录页截图、脱敏日志 | **BLOCKED** |
| 18 | 退出登录 | 通过应用/关于页的退出登录入口（或 H5 退出）退出 | 回到登录页；会话清除；再次进入不残留上一天登录态 | 退出后截图 | **BLOCKED**（正式包退出会清会话，需用户同意后执行） |

## 3. 扫码专项（能力边界单列）

| 用例 | 方法 | 预期 | 状态标注 |
|---|---|---|---|
| S-01 模拟器虚拟摄像头扫码 | AVD 已配 `hw.camera.back=virtualscene`；先尝试用虚拟场景中的二维码图片/受控测试输入完成扫码 | 摄像头预览可用、可识别受控二维码并返回结果 | 可实际执行后按结果记 PASS/FAIL；**不作为真实摄像头硬件验收** |
| S-02 二维码图片导入 / 受控测试输入 | 若虚拟场景无法提供稳定二维码，则用受控测试输入验证扫码回调链路 | 扫码结果回调进入 H5 页面 | 验证回调链路，不代表相机能力 |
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

## 5. 当前结论（2026-12-20 更新）

- **已解除**：硬件加速（AEHD 2.2，`accel: 0`）；模拟器启动验收通过（无窗口首启约 136s；窗口模式因宿主机可用内存仅约 0.2GB 分页交换，启动约 16 分钟）。
- **PASS**：01 安装、02 启动、03 启动页、04 品牌 Logo、05 登录页、11 设置、12 关于；10 原生返回 PASS、H5 返回待测。
- **BLOCKED 待用户操作**：06 授权账号登录及后续 07~09、13~14、15~18（登录需在模拟器窗口由用户手动输入账号密码；不得写入命令/日志）。
- **NOT_RUN**：扫码 S-01/S-02；S-03 真实摄像头 = **EMULATOR_LIMITATION**。
- 环境备注：窗口模式模拟器网络走移动网络 eth0（`PARTIAL_CONNECTIVITY`），WebView 仍成功加载 HTTPS 登录页；无窗口首启走 WiFi 正常。
- 真机历史验证见 `evidence/device-v0.3.0/`、`docs/test-report.md`、`docs/visual-review.md`；本次模拟器回归独立成卷，不冒充真机结果。

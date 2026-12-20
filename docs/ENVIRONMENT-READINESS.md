# 环境就绪检查（ENVIRONMENT-READINESS）

> 日期：2026-12-20
> 范围：`D:/android-dev/sdk`（Android SDK）+ `D:/android-dev/jdk/jdk17.0.21_1` + `D:/android-dev/gradle/gradle-8.7` + AVD + 硬件加速
> 原始证据：`artifacts/env/emulator-readiness.txt`、`artifacts/emulator/start-attempt*.log`
> 状态口径：**PASS**（实际验证通过）｜**FAIL**（实测失败）｜**BLOCKED**（缺外部条件）｜**NOT_RUN**（未执行）

## 1. 宿主机基线（实测）

| 项 | 实测值 | 结论 |
|---|---|---|
| 操作系统 | Windows 10 专业版 10.0.19045（64 位） | — |
| CPU | Intel Core i5-7200U @ 2.50GHz，2 核 4 线程 | — |
| CPU 虚拟化 | `VirtualizationFirmwareEnabled=True`、`VMMonitorModeExtensions=True`、SLAT=True | PASS（BIOS VT-x 已开） |
| 内存 | 8,481,771,520 B（≈7.9 GiB） | — |
| 磁盘可用 | C: 115.6 GB，D: 145.6 GB | — |
| 当前进程权限 | 非管理员（Admin=False） | 影响：无法启用 WHPX / 安装驱动 |
| 运行中的虚拟化 | `Win32_ComputerSystem.HypervisorPresent=False`（Hyper-V hypervisor 未运行） | — |
| Windows 可选功能 | `HypervisorPlatform=2`（Disabled）、`VirtualMachinePlatform=2`（Disabled） | WHPX 未启用 |

## 2. SDK 组件检查

| 组件 | 实际路径 / 版本 | 结论 |
|---|---|---|
| SDK root | `D:/android-dev/sdk`（`local.properties` / 脚本默认值一致；未发现第二个有效 SDK 根） | PASS |
| platform-tools | `adb.exe` 37.0.3 | PASS |
| emulator | `emulator/emulator.exe` 37.3.10（build 16970787） | PASS |
| cmdline-tools | `cmdline-tools/latest/bin/avdmanager.bat`、`sdkmanager.bat`（仅 `latest`，未重复安装） | PASS |
| build-tools | 34.0.0（`aapt2.exe` 存在） | PASS |
| platforms | android-34（`android.jar` 存在） | PASS |
| system image | `system-images/android-35/google_apis/x86_64` rev 9（约 3.5 GB） | PASS |
| extras | `extras/google/usb_driver`（r13）；sdkmanager 无 AEHD 包；已另行下载官方 **AEHD v2.2** 至 `D:/android-dev/dl/aehd-v2.2`（来源 GitHub `google/android-emulator-hypervisor-driver` release v2.2，资产经 `api.github.com` 获取） | 已就绪（待管理员安装） |
| JDK | `D:/android-dev/jdk/jdk17.0.21_1`（Corretto 17） | PASS |
| Gradle | `D:/android-dev/gradle/gradle-8.7/bin/gradle.bat` | PASS |
| 环境变量 | 当前 shell 未全局设置 `ANDROID_HOME/ANDROID_SDK_ROOT/JAVA_HOME`；脚本通过 `scripts/android/lib/AndroidEnv.ps1` 统一解析并注入子进程 | PASS（脚本层已覆盖） |

> AEHD 包状态：`sdkmanager --list` 中已无 `hypervisor` / `aehd` 相关包（Google 已将 AEHD 标记为 2026-12-31 停用，当前推荐 WHPX）。`extras/google` 下仅 `usb_driver`。
> 已离线暂存 AEHD v2.2（2026-03-27 签名，GPLv2）：`D:/android-dev/dl/aehd-windows_v2_2_0.zip`（175,928 B，SHA256 `d3468debb88c706c5f45d2909d19a8db775ce9b31d9458579c705bdfc29d8a19`），解压目录 `D:/android-dev/dl/aehd-v2.2/`（`aehd.Sys`、`aehd.Inf`、`aehd.cat`、`silent_install.bat`、`silent_install_safe.bat`、`README.txt`）。**未安装**（需管理员）。

## 3. AVD（CloudPivot_Dev_API35）

已创建：`C:/Users/Ben/.android/avd/CloudPivot_Dev_API35.avd`（ini：`CloudPivot_Dev_API35.ini`）

| 配置项 | 实测值 | 要求 | 结论 |
|---|---|---|---|
| AVD 名称 | `CloudPivot_Dev_API35` | CloudPivot_Dev_API35 | PASS |
| Target / Tag / ABI | Android 35（API 35）/ `google_apis` / `x86_64` | API 35 Google APIs x86_64 | PASS |
| CPU 核数 | `hw.cpu.ncore=2` | 2 核 | PASS |
| RAM | `hw.ramSize=2048M`（emulator 37.3.10 启动时自动抬到 2560MB 下限） | 2048MB | PASS（见备注） |
| 分辨率 / DPI | 720×1600 / 320 dpi | 720×1600 / 320 | PASS |
| GPU | `hw.gpu.enabled=yes`，`hw.gpu.mode=auto` | 优先硬件加速 | PASS（实际渲染后端待模拟器启动后确认） |
| 数据分区 | `disk.dataPartition.size=8589934592`（8 GiB） | 8GB | PASS |
| Quick Boot | `fastboot.forceFastBoot=yes`（冷启动/快照默认） | 启用 | PASS |
| 摄像头 | `hw.camera.back=virtualscene`，前置 none | 扫码可用虚拟摄像头 | PASS（待启动后实测） |
| 设备壳 | `showDeviceFrame=no`（轻量化） | — | — |

> 备注：API 35 镜像启动日志出现 `Increasing RAM size to 2560MB`，为 emulator 对 API 35 的最低内存要求，AVD 配置值仍为 2048M。另存有一个旧 AVD `CloudPivot_Pixel_8`（1080×2400/420dpi/1536M），不用于本项目测试，未删除。

## 4. 硬件加速检查（已解除：AEHD 2.2）

| 检查 | 实测结果 | 结论 |
|---|---|---|
| `emulator -accel-check` | **退出码 0**：`accel: 0 / AEHD (version 2.2) is installed and usable.` | **PASS**（2026-12-20，用户以管理员执行方案 A 后） |
| 安装后核实 | `C:/Windows/System32/drivers/aehd.sys` 存在（403,080 B，2024-03-27）；服务 `aehd` 状态 Running / StartType System；当前会话仍非管理员但驱动已由用户提权安装 | PASS |
| AEHD 驱动 | 已安装官方 v2.2（暂存包 `D:/android-dev/dl/aehd-v2.2/`） | **PASS** |
| WHPX | `HypervisorPlatform` 可选功能 Disabled（InstallState=2）；`HypervisorPresent=False` | 未启用 |
| Hyper-V | hypervisor 未运行；`HvHost` 服务存在（Stopped/Manual） | 无冲突（Hyper-V 也未启用；与 AEHD 兼容性前提满足） |
| 软件模拟（TCG） | 曾尝试：官方明确拒绝 `x86_64 emulation currently requires hardware acceleration!`（`start-tcg.log`）；`start-tcg2.log` 崩溃（exit 139） | 不采用（已无需使用） |

证据：`artifacts/emulator/start-attempt.log`（默认检查失败）、`start-tcg.log`（TCG 被拒绝）、`start-tcg2.log`（TCG 崩溃）、`artifacts/env/emulator-readiness.txt`。

### 解除过程记录（2026-12-20：用户已执行方案 A）

- 用户以管理员执行 `D://android-dev//dl//aehd-v2.2//silent_install.bat`；随后验证 `accel: 0`、服务 `aehd` Running、`aehd.sys` 存在。
- 未启用 WHPX、未改安全配置、未重启。

以下为原始备选方案（留档）：

- **方案 A（AEHD v2.2，已下载好，通常无需重启）**
  1. 以管理员身份运行：`D:\android-dev\dl\aehd-v2.2\silent_install.bat`（自动 UAC 提权；脚本执行 `RUNDLL32 SETUPAPI.DLL,InstallHinfSection DefaultInstall 132 .\aehd.Inf` 后 `sc start aehd`）。或管理员 cmd 中：`cd /d D:\android-dev\dl\aehd-v2.2 && silent_install.bat`。
  2. 验证：`sc query aehd` 应为 `RUNNING`；`C:\Windows\System32\drivers\aehd.sys` 应存在；`D:\android-dev\sdk\emulator\emulator.exe -accel-check` 应返回 `accel: 0`。
  3. 直接执行 `scripts/android/dev.ps1 start`（无需重启即可尝试；若要求重启则重启后再试）。
  - 前提：AEHD 与 Hyper-V/WHPX 互斥；本机当前 `HypervisorPresent=False`、WHPX 未启用，满足安装条件。若未来启用 WSL2/核心隔离等占用 hypervisor 的功能，需卸载 AEHD 改用 WHPX。
  - 卸载：管理员运行 `silent_install.bat -u`。
- **方案 B（WHPX，Google 现行推荐，需重启）**
  1. 管理员执行：`DISM /Online /Enable-Feature /FeatureName:HypervisorPlatform /All /NoRestart`（或「启用或关闭 Windows 功能」勾选 *Windows 虚拟机监控程序平台*）。
  2. 重启电脑（必须）。
  3. 验证：`emulator -accel-check` 应返回 0（显示 WHPX 可用，版本号 ≥ 2.0）；再执行 `scripts/android/dev.ps1 start`。
  - 注意：WHPX 与 AEHD **不要同时启用**；已装 AEHD 时先 `silent_install.bat -u`。

> 依据补充指令：不擅自关闭 Windows 安全功能；需管理员/重启时记录为阻塞并继续其他任务。以上方案仅启用/安装官方虚拟化加速组件，不修改安全防护配置。

## 5. 模拟器启动验收（3.4）逐项状态

| 检查项 | 状态 | 实测证据（2026-12-20） |
|---|---|---|
| AVD 成功创建 | **PASS** | 见 §3 |
| 模拟器成功启动 | **PASS** | 无窗口模式（`-Headless -gpu swiftshader_indirect -no-snapshot-load`）约 **136s** 完成启动；窗口模式因宿主机可用内存仅约 0.2GB 发生分页交换，启动约 16 分钟（环境限制，已记录） |
| ADB 识别模拟器（`emulator-5554`） | **PASS** | `adb devices -l` → `emulator-5554 device product:sdk_gphone64_x86_64 model:sdk_gphone64_x86_64` |
| `sys.boot_completed=1` | **PASS** | Android 15（API 35），x86_64，`wm size 720×1600 / density 320`；WebView `com.google.android.webview 124.0.6367.219` |
| 桌面正常显示 | **PASS** | `artifacts/emulator/screenshots/accept-02-home-after-wait.png`（唤醒并等待后桌面正常；启动瞬间截图曾因渲染未完成全黑） |
| 网络 | **PASS（带备注）** | 无窗口首启：WiFi `AndroidWifi` 10.0.2.16，网关/外网/DNS 均通；窗口启动：移动网络 eth0 10.0.2.15，`PARTIAL_CONNECTIVITY`（系统联网校验地址被宿主机沙箱拦截），但 WebView 仍成功加载 HTTPS |
| HTTPS / 云枢域名访问 | **PASS** | 应用 WebView 加载 `https://zc.quanlianbao.cn/mobile/#/login` 成功（console 前端版本 8.6.51，未登录 401 由页面处理）；截图 `artifacts/emulator/regression/06-after-57s.png` |
| 模拟器截图 | **PASS** | `adb -s emulator-5554 exec-out screencap -p` 正常（`artifacts/emulator/`） |
| 安装 APK | **PASS** | `dev.ps1 install -ApkPath release/cloudpivot-mobile-v0.3.0.apk` → `Success`；versionName 0.3.0 / versionCode 7（`artifacts/emulator/acceptance-20261220/acceptance.txt`） |

## 6. 自动化脚本实测记录

全部脚本静态校验（PowerShell AST + UTF-8 BOM + 严格 UTF-8 解码）通过：**15 个 .ps1 全部 PASS**（`dev.ps1 validate` 退出码 0）。

| 命令 | 结果 | 退出码 | 说明 |
|---|---|---|---|
| `dev.ps1 check` | RESULT=PASS | 0 | 工具链/AVD 全 OK；`ACCEL=BLOCKED` 单独报告 |
| `dev.ps1 validate` | RESULT=PASS | 0 | 15 个脚本 AST/BOM/编码校验通过 |
| `dev.ps1 build -Flavor debug` | BUILD SUCCESSFUL | 0 | `app-debug.apk` 6,544,011 B，SHA256 `8d4823a09d3a34486309b5dff799d4112f1f4e354f65b741640c9b83cec907a0` |
| `dev.ps1 start` | PASS（解除加速后实测） | 0 | 经 `start-emulator.ps1 -Headless` 约 136s 启动成功；此前 BLOCKED 记录保留于历史证据 |
| `dev.ps1 install` | Success | 0 | 原始 v0.3.0 安装成功（devices 在线）；`launch/screenshot/logs` 经 adb 实测通过，`dev.ps1` 封装路径待下一轮用脚本复跑 |
| `dev.ps1 stop` | [WARN] no running emulator | 0 | 安全空操作 |
| `run-tests.ps1` | RESULT=BLOCKED | 2 | start-emulator BLOCKED，其余步骤 NOT_RUN |
| `perf-baseline.ps1` | PASS（已实测） | 0 | 原始 v0.3.0 冷/热启动各 10 次（`artifacts/perf/perf-baseline-emulator-v0.3.0-original-20261220-111252.json`） |
| 功能回归用例 | 已执行（部分 PASS） | — | `docs/testing/EMULATOR-REGRESSION-CASES.md`（18 项 + 扫码专项，结果已回填） |
| AEHD v2.2 包暂存 | PASS（下载/解压/哈希） | — | `D:/android-dev/dl/aehd-v2.2`，待管理员执行 `silent_install.bat` |

## 7. 结论（2026-12-20 更新）

- 工具链、SDK 34 + API 35 系统镜像、轻量 AVD、AEHD 2.2 硬件加速、统一脚本入口均已就绪（PASS）；模拟器启动验收全部通过（§5）。
- 原始 v0.3.0 模拟器功能回归（18 项 + 扫码专项）**已执行完毕**：14 项功能 + 2 项次 PASS；09 应用详情内容为空 FAIL（TD-03 复现）；13/14 文件能力 BLOCKED（无入口）；S-01 扫码页+虚拟预览 PASS；S-02 NOT_RUN；S-03 EMULATOR_LIMITATION。详见 `docs/testing/EMULATOR-REGRESSION-CASES.md`。
- 性能基线：ADB 冷/热启动与内存/帧、登录页 CDP 热/冷缓存、登录后冷启动/标签切换/进入返回均已采集；数据与口径见 `docs/testing/PERFORMANCE-BASELINE.md` §5–§6；**登录后 CDP 指标仍为 NOT_RUN**（release 包不可调试，需 debug 包再登录一次）。
- 环境限制：宿主机 8GB，窗口模式模拟器运行时可用内存紧（曾约 0.2GB，启动 16 分钟并出现一次 SystemUI ANR）；界面为 English（账号语言）；软件渲染 `swiftshader_indirect` 下加载缓慢。正式前后对比统一用同一模式与参数，并确保宿主机内存充足。

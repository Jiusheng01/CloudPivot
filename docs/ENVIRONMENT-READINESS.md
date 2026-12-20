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

## 4. 硬件加速检查（关键阻塞）

| 检查 | 实测结果 | 结论 |
|---|---|---|
| `emulator -accel-check` | 退出码 **11**，输出 `accel: 11 / Unable to open AEHD device: ERROR_ACCESS_DENIED` | **BLOCKED** |
| 原因核实 | 驱动不存在（`C:/Windows/System32/drivers/aehd.sys` 缺失、无 `aehd` 服务、`Get-PnpDevice` 无 AEHD 设备），emulator 找不到 AEHD 设备节点即报 `ERROR_ACCESS_DENIED`；**并非**已有驱动但权限被拒 | 已定位 |
| AEHD 驱动 | 未安装；官方 v2.2 安装包已下载暂存至 `D:/android-dev/dl/aehd-v2.2/` | 待管理员安装 |
| WHPX | `HypervisorPlatform` 可选功能 Disabled（InstallState=2）；`HypervisorPresent=False` | 未启用 |
| Hyper-V | hypervisor 未运行；`HvHost` 服务存在（Stopped/Manual） | 无冲突（Hyper-V 也未启用；与 AEHD 兼容性前提满足） |
| 尝试软件模拟（TCG） | 官方日志明确拒绝：`x86_64 emulation currently requires hardware acceleration!`（`start-tcg.log`）；早期 `start-tcg2.log` 中 TCG 尝试崩溃（exit 139），均不可用 | FAIL（不作为方案） |

证据：`artifacts/emulator/start-attempt.log`（默认检查失败）、`start-tcg.log`（TCG 被拒绝）、`start-tcg2.log`（TCG 崩溃）、`artifacts/env/emulator-readiness.txt`。

### 解除阻塞的管理员操作（二选一，需用户授权/管理员终端；当前会话非管理员，不自动提权）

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

| 检查项 | 状态 | 说明 |
|---|---|---|
| AVD 成功创建 | **PASS** | 见 §3 |
| 模拟器成功启动 | **BLOCKED** | 无可用 hypervisor；`dev.ps1 start` 返回退出码 2 |
| ADB 识别模拟器（`emulator-5554`） | **BLOCKED** | 无运行中的模拟器（`adb devices` 为空） |
| `sys.boot_completed=1` | **BLOCKED** | 同上 |
| 桌面正常显示 / 网络 / HTTPS / 云枢域名访问 | **BLOCKED** | 同上 |
| 模拟器截图 / 安装 APK | **BLOCKED** | 同上（脚本已就绪：`dev.ps1 screenshot / install`） |

## 6. 自动化脚本实测记录

全部脚本静态校验（PowerShell AST + UTF-8 BOM + 严格 UTF-8 解码）通过：**15 个 .ps1 全部 PASS**（`dev.ps1 validate` 退出码 0）。

| 命令 | 结果 | 退出码 | 说明 |
|---|---|---|---|
| `dev.ps1 check` | RESULT=PASS | 0 | 工具链/AVD 全 OK；`ACCEL=BLOCKED` 单独报告 |
| `dev.ps1 validate` | RESULT=PASS | 0 | 15 个脚本 AST/BOM/编码校验通过 |
| `dev.ps1 build -Flavor debug` | BUILD SUCCESSFUL | 0 | `app-debug.apk` 6,544,011 B，SHA256 `8d4823a09d3a34486309b5dff799d4112f1f4e354f65b741640c9b83cec907a0` |
| `dev.ps1 start` | [BLOCKED] | 2 | 明确给出加速不可用与两种管理员修复方案，不启动进程 |
| `dev.ps1 install / launch / screenshot / logs` | [BLOCKED] | 2 | 设备未在线；未触碰任何物理设备 |
| `dev.ps1 stop` | [WARN] no running emulator | 0 | 安全空操作 |
| `run-tests.ps1` | RESULT=BLOCKED | 2 | start-emulator BLOCKED，其余步骤 NOT_RUN |
| `perf-baseline.ps1` | [BLOCKED] | 2 | 设备未在线；脚本待模拟器可用后运行 |
| 功能回归用例 | 已就绪 | — | `docs/testing/EMULATOR-REGRESSION-CASES.md`（18 项 + 扫码专项，全部 BLOCKED） |
| AEHD v2.2 包暂存 | PASS（下载/解压/哈希） | — | `D:/android-dev/dl/aehd-v2.2`，待管理员执行 `silent_install.bat` |

## 7. 结论

- 工具链、SDK 34 + API 35 系统镜像、轻量 AVD、统一脚本入口均已就绪（PASS）。
- **唯一关键阻塞**：Windows 侧无可用硬件加速（WHPX 未启用 / AEHD 未安装，且当前非管理员）。已暂存官方 **AEHD v2.2**（管理员运行 `D:\android-dev\dl\aehd-v2.2\silent_install.bat`，通常无需重启），或管理员启用 WHPX 并重启（二选一）。
- 该阻塞导致：模拟器启动验收、原始版模拟器功能回归、真实性能基线、P1 实测对比全部处于 **BLOCKED/NOT_RUN**。在此之前不修改 WebView 核心实现。

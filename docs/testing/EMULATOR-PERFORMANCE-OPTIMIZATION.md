# 模拟器性能与稳定性优化（阶段二十七 §5）

> 日期：2026-12-20｜设备：宿主 i5-7200U（2 核 4 线程 / 8GB）/ AVD `CloudPivot_Dev_API35`（API 35 x86_64, 2 vCPU, 2048MB, 720×1600, 320dpi）

## 1. 结论速览

| 项 | 状态 | 说明 |
|---|---|---|
| AEHD 2.2 CPU 虚拟化 | **正常** | `emulator -accel-check` accel 0；模拟器可正常启动（无窗口模式） |
| GPU 渲染模式 | **软件渲染（瓶颈确认）** | `-gpu swiftshader_indirect`；宿主无独立 GPU/硬件 GPU 加速可用，gfxstream 后端加载成功但实际为软件实现 |
| WebView 版本 | 系统 WebView（API 35 google_apis 镜像自带） | — |
| 模拟器内存占用 | 约 2GB（按 AVD 配置） | — |
| 宿主可用内存 | 长期偏紧 | 运行模拟器 + Gradle Daemon 时曾出现 SystemUI/Messages ANR 弹窗（本轮实测）；应用进程被系统回收过 1 次（非崩溃） |
| 分页交换 | 宿主内存不足时发生 | 与历史记录一致（窗口模式启动 16 分钟案例） |
| Gradle Daemon 内存 | `-Xmx2048m` | 构建后建议 `gradle --stop` 释放 |
| 网络延迟 | 模拟器内访问公网慢 | H5 首屏/Chunk 加载常 15–30s，属环境限制，非 App 缺陷 |

## 2. CPU 虚拟化 vs GPU 图形渲染（本轮澄清）

- **CPU 虚拟化（AEHD）**：已安装并生效，解决的是「能不能跑」的问题（历史 BLOCKED 已解除）。
- **GPU 图形渲染（swiftshader_indirect）**：宿主机 i5-7200U 核显在 headless 模式下不可用硬件加速，只能软件渲染。它决定的是「帧渲染多快」，与 AEHD 无关。
- **实测证据**：F-03 合成滚动测试中 `swiftshader_indirect` 下 **janky frames = 100%**（454/454、676/676、670/670，见 `artifacts/testing/p1/f03-synth-*.json`）。软件渲染无法满足 16.67ms 帧截止，属**环境属性**，不得作为 App 性能结论。

## 3. 已执行的稳定性处理

1. **单模拟器原则**：全程仅运行 `CloudPivot_Dev_API35` 一个实例。
2. **无窗口启动**：`-no-window -gpu swiftshader_indirect -no-snapshot-load -no-boot-anim`（注意：`-Headless` 不是合法参数，正确为 `-no-window`）。
3. **ANR 弹窗处置**：本轮出现 Messages/SystemUI ANR 弹窗（宿主内存压力），通过点击 Wait 恢复，未重启模拟器；应用本身无 ANR/崩溃。
4. **应用进程回收**：Demo Activity 曾被系统回收回 Launcher 1 次（低内存），重新启动正常——属环境行为，logcat 无 FATAL。
5. **真实崩溃修复**：期间发现 1 例真实代码崩溃（Compose 嵌套滚动约束），已修复并回归（commit `5a3599a`），与模拟器环境无关。

## 4. 轻量 AVD（CloudPivot_Lite_API34）

**本轮未创建。** 理由：
- 现有 AVD 已是 2 vCPU/2048MB/720p 的轻量配置；
- API 34 镜像未安装（下载约 1.2GB + 磁盘占用），在宿主内存紧张时下载/解压反而加剧交换；
- GPU 瓶颈与 AVD 参数无关（软件渲染是宿主硬件决定），换 AVD 无法改善帧率；
- 现有 AVD 的有效会话/数据保留原样。

## 5. 建议（下一阶段）

1. 帧率/卡顿类指标在模拟器上仅记录稳定性与内存（PSS），**帧耗时指标以真机为准**（Xiaomi 15 可用）；
2. 构建后执行 `gradle --stop` 释放 Daemon 内存；
3. 模拟器长时间运行后若 ANR 弹窗频发，可 `adb emu kill` 后冷启动（约 136s）；
4. 保持 `-no-snapshot-load` 冷启动（快照加载在本机曾出现不稳定）。

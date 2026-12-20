# 性能基线方案与状态（PERFORMANCE-BASELINE）

> 日期：2026-12-20
> 对象：**未做 P1 修改的原始 v0.3.0**（`release/cloudpivot-mobile-v0.3.0.apk`，5,285,971 B，SHA256 `690a1b57ffafd6b1dff0562402f70890a39a55928396f50073c5892d87e07ec1`；验证包 `app/build/outputs/apk/debug/app-debug.apk` 6,544,011 B，仅用于 CDP 采样，**不发布**）。
> 当前状态：**BLOCKED** —— 模拟器无硬件加速（见 `docs/ENVIRONMENT-READINESS.md`），设备未在线；性能数据全部 **NOT_RUN**，未产生任何数值结论。

## 1. 测试脚本（已就绪，待模拟器可用后执行）

| 脚本 | 层级 | 采集内容 |
|---|---|---|
| `scripts/testing/perf-baseline.ps1` | ADB / 系统 | 冷启动（`am force-stop` + `am start -W -S`）、热启动（Home 后 `am start -W`）× 10 次；`dumpsys meminfo`（TOTAL PSS）、`dumpsys gfxinfo`（Total frames rendered / Janky frames）、`dumpsys cpuinfo`；设备/WebView 版本元数据；输出原始 JSON + min/median/p90/max |
| `scripts/testing/perf-webview.mjs` | CDP + Web Performance API | 重载 × 10 次读取 `PerformanceNavigationTiming`（DNS/TCP/TLS/TTFB/响应/DCL/load）、Paint（FCP）、资源条目汇总（数量/传输量/最慢资源/重复请求）、`longtask`（PerformanceObserver 注入，仅 debug 验证包运行期测量）；输出 JSON + 统计；支持 `--cold-cache` / 热缓存 |

运行命令（模拟器解锁后）：

```powershell
# 1) 启动模拟器（需要已启用 WHPX/AEHD）
powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 start
# 2) ADB 侧基线（原始 v0.3.0 正式包）
powershell -ExecutionPolicy Bypass -File scripts/testing/perf-baseline.ps1 -Serial emulator-5554 -Package com.quanlian.office -Repeats 10 -Label v0.3.0-original
# 3) WebView 侧基线（安装 debug 验证包，手动登录/进入目标页后执行）
powershell -ExecutionPolicy Bypass -File scripts/android/dev.ps1 install -Flavor debug
#    端口转发（pid 以实际进程为准）：
#    adb -s emulator-5554 forward tcp:9223 localabstract:webview_devtools_remote_<pid>
node scripts/testing/perf-webview.mjs --port 9223 --repeats 10 --out artifacts/perf/webview-baseline-v0.3.0.json
node scripts/testing/perf-webview.mjs --port 9223 --repeats 10 --cold-cache --out artifacts/perf/webview-baseline-v0.3.0-cold.json
```

## 2. 指标与判定口径

| 要求指标 | 采集途径 | 当前状态 |
|---|---|---|
| 冷启动耗时 / 热启动耗时 | `am start -W`（TotalTime/WaitTime）×10 → min/median/p90/max | NOT_RUN（BLOCKED） |
| WebView 初始化耗时 | CDP `PerformanceNavigationTiming`（startTime→domContentLoaded/load）+ 首次绘制 | NOT_RUN（BLOCKED） |
| 登录页可交互耗时 | CDP 在登录页重载后读 DCL/load/FCP + 可交互事件标记；需登录页 URL（`#/login`） | NOT_RUN（BLOCKED） |
| 登录后首页可交互耗时 | 同上，登录后首页（`/mobile/#/`） | NOT_RUN（BLOCKED，需授权测试账号手动登录） |
| 页面切换 / 页面返回耗时 | CDP 前后时间戳 + 截图/UI 状态（H5 SPA 内部路由，需手工步骤脚本化） | NOT_RUN（BLOCKED） |
| DNS / TCP / TLS / TTFB | `PerformanceNavigationTiming`（domainLookup/connect/secureConnection/responseStart） | NOT_RUN（BLOCKED） |
| JS/CSS 加载耗时 | `PerformanceResourceTiming`（byType 汇总 + 最慢资源） | NOT_RUN（BLOCKED） |
| JavaScript 长任务 | PerformanceObserver `longtask`（仅验证包，运行期注入观测） | NOT_RUN（BLOCKED） |
| 页面重复请求 | 资源条目同名计数（`duplicates`） | NOT_RUN（BLOCKED） |
| 内存占用 | `dumpsys meminfo` TOTAL PSS | NOT_RUN（BLOCKED） |
| CPU 占用 | `dumpsys cpuinfo` 进程占比 | NOT_RUN（BLOCKED） |
| 页面掉帧 | `dumpsys gfxinfo` Janky frames / 总帧 | NOT_RUN（BLOCKED） |
| WebView Renderer 异常 | logcat `onRenderProcessGone`/`RenderProcessGone`/crash 关键字 + `logcat -b crash` | NOT_RUN（BLOCKED） |

## 3. 测试矩阵与统计规则（预先约定）

- 每组至少 **10 次**重复；记录 **min / median / P90 / max**（P90 采用 nearest-rank）。
- 环境记录：同一模拟器（`CloudPivot_Dev_API35`，API 35，x86_64，720×1600/320dpi，2 vCPU，2048M 配置）、同一系统镜像（google_apis rev 9）、同一网络条件（宿主机当前网络）、WebView 版本（`dumpsys webviewupdate`）。
- 分别测试：**冷缓存 / 热缓存** × **冷启动 / 热启动**。
- 优化前后必须使用相同模拟器、镜像、网络、采样方法；只做同环境相对对比。
- **模拟器数据仅用于同环境相对对比，不等同真实手机性能。**
- 注意：`am start -W` 只反映 Activity 启动相关时间，**不代表网页加载完成/可交互时间**；网页可交互时间必须用 CDP/页面状态单独测量。

## 4. 附加说明

- Perfetto：模拟器内 `perfetto` 可抓取系统 trace 作为补充（本期未接入脚本；如需可追加 `adb shell perfetto` 配置）。
- H5 层数据依赖真实登录会话；无授权测试账号时登录后页面指标标记 BLOCKED（登录页本身无需凭据可测）。
- 扫码/摄像头虚拟化在模拟器上属受控能力，与性能基线无关；真实硬件能力标记 EMULATOR_LIMITATION。

## 5. 首次实测记录：原始 v0.3.0（2026-12-20，模拟器）

### 5.1 测试环境（所有本轮数据共用）

| 项 | 值 |
|---|---|
| 模拟器 | `CloudPivot_Dev_API35`，`emulator-5554`，emulator 37.3.10，Android 15（API 35），x86_64 |
| 显示 | 720×1600 / 320dpi；GPU 后端 `-gpu swiftshader_indirect`（**软件渲染**，与后续对比必须保持同参数） |
| 加速 | AEHD 2.2（`emulator -accel-check` → accel 0） |
| 内存 | AVD 配置 2048M，API 35 启动自动抬至 2560M；宿主机 8GB（窗口模式下可用内存一度仅约 0.2GB，出现分页/一次 SystemUI ANR） |
| 网络 | 模拟器 NAT（首次无窗口启动走 WiFi `AndroidWifi` 10.0.2.16；后一次窗口启动走移动网络 eth0 10.0.2.15，`PARTIAL_CONNECTIVITY` 但 HTTPS 加载成功） |
| WebView | `com.google.android.webview` 124.0.6367.219 |
| 被测包 | `com.quanlian.office` v0.3.0（versionCode 7，原始正式包，未做 P1 修改）；CDP 用 `com.quanlian.office.debug`（同源码 debug 包） |
| 原始数据 | `artifacts/perf/perf-baseline-emulator-v0.3.0-original-20261220-111252.json`、`artifacts/perf/webview-login-hot-v0.3.0.json`、`artifacts/perf/webview-login-cold-v0.3.0.json`、`artifacts/perf/perf-baseline-run.log` |

> 口径：以下仅为**同一模拟器/软件渲染环境**下的原始基线，用于同一环境下 P1 前后相对对比，不代表真机性能。无窗口启动（截图验收用）与窗口启动（待用户手动登录）的渲染/内存状态不同，跨模式数值不可直接比较。

### 5.2 ADB 侧：冷启动 / 热启动（各 10 次）

| 阶段 | 指标 | n | min | median | P90 | max |
|---|---|---|---|---|---|---|
| 冷启动（`am force-stop` 后 `am start -W -S`） | TotalTime (ms) | 10 | 3085 | 3277 | 3362 | 3510 |
| 冷启动 | WaitTime (ms) | 10 | 3198 | 3533 | 3665 | 3703 |
| 冷启动 | 内存 TOTAL PSS (KB) | 10 | 53775 | 54565 | 55056 | 55065 |
| 热启动（Home 后 `am start -W`） | WaitTime (ms) | 10 | 546 | 633.5 | 1316 | 1750 |
| 热启动 | TOTAL PSS (KB) | 10 | 71755 | 72728 | 73586 | 75200 |

说明：
- 热启动时 `am start -W` 不输出 `TotalTime`（目标 Activity 已在栈顶/任务复用），脚本记录为空；热启动以 `WaitTime` 为准。此为采集侧缺口，下轮可仅用 WaitTime 对比或在脚本中补 `TotalTime` 兼容解析。
- `dumpsys gfxinfo` 的 Janky frames 为**进程累计值**（冷启动 2~14/7~16；热启动累计增长到 673/686），不能直接当作单次启动掉帧率；需要单次掉帧时应先 `am force-stop` 再采或在 P1 评估中改为固定采样窗口。

### 5.3 WebView 侧：登录页（CDP + Web Performance API，各 10 次）

| 指标 | 热缓存（默认，10 次） min / median / P90 / max | 冷缓存（`Network.setCacheDisabled`，10 次） min / median / P90 / max |
|---|---|---|
| TTFB (ms) | 613.5 / 1192.6 / 1612.4 / 2825.8 | 646.2 / 1841.4 / 3267.5 / 19075.1 |
| DOMContentLoaded (ms) | 1803.8 / 2982.7 / 4372.4 / 5408.1 | load 事件 10 次均未在 45s 等待内触发（n/a） |
| load (ms) | 1814.6 / 2987.9 / 4377.2 / 5408.8 | n/a（同上） |
| FCP (ms) | 2166.4 / 3292.8 / 4453.9 / 5373 | 6314.8 / 8396.6 / 9490.9 / 26751.3 |
| 资源条目数 | 12 / 14 / 14 / 14 | 5 / 6 / 6 / 6 |
| 导航资源 transferSize (B) | 8649 / 8747 / 8747 / 8747 | 8649 / 8747 / 8747 / 8747 |
| 重复请求组 | 0 / 0 / 0 / 0 | 0 / 0 / 0 / 0 |
| JS 长任务数量 | 2 / 3 / 3 / 5 | 0 / 1 / 2 / 5 |
| JS 长任务总时长 (ms) | 504 / 647 / 703 / 713 | 0 / 69.5 / 185 / 501 |

说明与限制：
- DNS/TCP/TLS 列均为 0：页面为 SPA 且 CDP reload 复用已建立的连接/内存缓存，`PerformanceNavigationTiming` 未给出可分离的分段值；不代表没有网络耗时（见 TTFB/response）。要分离 DNS/TCP/TLS 需在全新 WebView 进程或清空连接后测，列入 P1 前补测项。
- 冷缓存下 10 次 `Page.loadEventFired` 均在 45s 内未触发（资源被禁用缓存 + 软件渲染 + 宿主机内存压力），因此无 DCL/load 汇总；FCP/TTFB 仍有效。该结果同时提示冷缓存场景的加载完成时间可能在数十秒量级，P1 后应复测同条件对比。
- 登录页资源数 14（热缓存）/ 6（冷缓存）；冷缓存下 `load` 未完成说明有资源/脚本在等待，需结合 `docs/audit/MAINACTIVITY_DEEP_AUDIT.md` 的 F-01~F-14 在 P1 中复核是否存在重复初始化/阻塞。
- 页面级 DOM 交互（点击输入、路由切换）与登录后首页指标尚未测（需手动登录后执行）；未测项仍为 **NOT_RUN / BLOCKED**。

### 5.4 与原始审计的关系

以上数据只建立“原始版本现状”，**未据此认定任何缺陷原因**；P1 优化候选按 `docs/audit/MAINACTIVITY_DEEP_AUDIT.md` 与本次实测共同排序，每项优化后需同环境复测并对比（见主控文档）。

## 6. 登录后实测：原始 v0.3.0（2026-12-20，用户手动登录态）

> 环境与 §5.1 相同：`CloudPivot_Dev_API35` / emulator-5554 / API 35 / 720×1600@320dpi / `-gpu swiftshader_indirect`（软件渲染）/ AEHD 2.2 / 无任何 P1 修改的原始正式包 `com.quanlian.office` v0.3.0。
> 差异：本节为**窗口模式**模拟器（用户需在窗口内手动登录）；网络走移动网络 eth0（`PARTIAL_CONNECTIVITY`，WebView HTTPS 正常）；宿主机 8GB 内存下可用内存偏紧。
> 凭据红线：登录由用户在模拟器界面手动完成，脚本仅做点击/读取 UI 文本做出现判定，**不读取、不写入**任何账号/密码/Token/Cookie。

### 6.1 冷启动 → Home 可交互（uiautomator dump 轮询法，10 轮）

方法：`am force-stop com.quanlian.office` → 等 2.5s → `am start -W -n .../SplashActivity` → 反复 `uiautomator dump /sdcard/ui.xml` + `cat`（每次前先 `rm -f` 防止读到上一屏残留），直到 UI 文本同时含 `To-do Task` 与 `My Favorites`。单次 dump 往返约 2.7s，检测精度约 ±1–3s；加载动画期间 dump 可能等待/失败。**方法本身明显干扰软件渲染下的页面加载，仅适合同方法（优化前后）相对对比，不代表真机。**

| 指标 | n | min | median | P90 | max |
|---|---|---|---|---|---|
| `am start -W` TotalTime (ms) | 10 | 3263 | 4124 | 6291 | 6851 |
| `am start -W` WaitTime (ms) | 10 | 3443 | 4552.5 | 6428 | 7025 |
| 冷启动 → Home 可交互 (s) | 8（2 轮 120s 未检出，记 null） | 94.4 | 105.0 | 126.2 | 126.2 |

- Raw TotalTime (ms)：`[5336, 3546, 4702, 6291, 3263, 5762, 6851, 3395, 3521, 3357]`
- Raw Home 可交互 (s)：`[114.8, 101.1, 126.2, 123.6, 94.4, 108.9, null, 100.2, 96.4, null]`
- 文件：`artifacts/perf/postlogin-v0.3.0-original-cold.json` / `.log`

**轻量对照（截图序列，1 次样本）**：`am force-stop` 后按 3s 间隔截图（`artifacts/emulator/regression/restart/t03~t48.png`）：加载期显示 Splash“网络较慢，仍在安全加载中…”，t36 时标题已为 Home 但内容区空白，t48 首页内容完整（约 40–48s 量级）。与 uiautomator 轮询法（105s 中位）差异很大，原因是轮询 dump 增加 CPU/无障碍开销且等待加载动画空闲；**两种方法不可混用**，P1 前后对比必须用同一方法。

期间观察（logcat，脱敏）：
- 前端 console：`Uncaught (in promise) CanceledError: interrupt`（90411.160df1fb.js）、`Uncaught ReferenceError: languages is not defined`（96555.832083bb.js）。
- HWUI `Davey! duration` 记录到 1080ms / 2410ms / 1069ms / 6049ms（软件渲染 + 首屏）。

### 6.2 标签切换与二级页进入/返回（uiautomator 轮询，10 轮；单位秒）

| 操作（判定文本） | n | min | median | P90 | max |
|---|---|---|---|---|---|
| Home → Apps（`机械租赁项目管理` 出现） | 10 | 4.316 | 6.788 | 9.490 | 9.827 |
| Apps → 应用详情（`默认` 消失且详情标题+`Search` 出现） | 10 | 3.951 | 4.414 | 5.207 | 5.290 |
| 详情 → 返回列表（点击左上角返回箭头，`默认` 重现） | 10 | 4.929 | 8.267 | 9.505 | 9.917 |
| Apps → Workflow Center（`Paused`/`No result` 出现） | 10 | 3.880 | 5.330 | 6.521 | 6.891 |
| Workflow Center → Home（`To-do Task` 出现） | 10 | 3.657 | 3.999 | 5.502 | 5.746 |

- 文件：`artifacts/perf/postlogin-v0.3.0-original-interact.json`（由运行日志 `postlogin-v0.3.0-original.log` 重建，n=10 完整）。
- 说明：检测延迟 ≤1 次 dump（约 2.7s）。“应用详情”判定仅表示标题/搜索框出现；其内容区为空（TD-03 复现），**不代表详情页可用**。

### 6.3 其他已观察项（单次，非 10 次统计，仅记录）

| 场景 | 实测 | 备注 |
|---|---|---|
| 后台恢复（Home → 经 SplashActivity 切回） | `TotalTime 802ms` / `WaitTime 1158ms`，直接回到离开时的 Settings 标签，无重载 | `35-resume-from-bg.png` |
| 进程重启后冷启动（`am start -W`） | `TotalTime 3532ms` | 首次（`restart/` 序列） |
| 退出登录 → 登录页出现 | 确认退出后约 60–90s 出现登录页（期间 `#/login` 返回 401） | `43~48-logout-*.png` |
| 退出后再次 force-stop 冷启动 | 85s 仍 Loading；110–125s 显示登录页（无残留登录态） | `49~53-relaunch-after-logout-*.png` |

### 6.4 未测项（NOT_RUN）

- 登录后首页的 CDP 指标（FCP/LCP/TTFB/资源瀑布/长任务/重复请求）：release 包不开启 WebView 调试；`com.quanlian.office.debug` 需用户再次手动登录后才能采集。
- 页面级重复请求与网络瀑布、DNS/TCP/TLS 分段（需 CDP + 全新 WebView 进程）。

### 6.5 基线状态与 P1 排序依据

- 基线状态：原始 v0.3.0 已具备可对比基线——ADB 冷/热启动与内存/帧（§5.2）、登录页 CDP 热/冷缓存（§5.3）、登录后冷启动与标签切换/进入返回（§6.1–6.2）。
- P1 候选（静态审计 `docs/audit/MAINACTIVITY_DEEP_AUDIT.md` + 本次实测）：F-02 `saveBase64` 主线程解码/写盘与先解码后限大小、F-01 JS 桥来源校验依赖主框架 URL（iframe 可调用）、F-04 `onDestroy` 未 detach/未清理 Runnable、F-03 滚动高频写 `swipeRefresh.isEnabled`、F-08 Cookie 同步调用。每项必须有明确问题、修改依据、同环境同方法复测结果（见 `CLOUDPIVOT_MASTER_EXECUTION.md`）。

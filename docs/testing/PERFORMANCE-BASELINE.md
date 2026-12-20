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

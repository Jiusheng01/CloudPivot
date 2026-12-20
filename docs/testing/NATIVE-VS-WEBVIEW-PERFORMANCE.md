# 原生 vs WebView 性能对比（阶段二十七 §11）

> 日期：2026-12-20｜设备：AVD `CloudPivot_Dev_API35`（API 35 x86_64, 2 vCPU, 2048MB, swiftshader_indirect）｜宿主 i5-7200U/8GB
> 结论性质：**模拟器环境数据仅作相对对比与冒烟验证；帧率类指标在本环境无区分度（软件渲染），不代表真机表现。**

## 1. 对照对象

| 代号 | 对象 | 版本 |
|---|---|---|
| A | 原始 v0.3.0 WebView 基线 | 0.3.0/7（`release/cloudpivot-mobile-v0.3.0.apk`） |
| B | P1 优化后 WebView | feature 分支 P1 六项合入后（同一 WebView 架构） |
| C | Compose 原生工作台/应用中心（本轮 P2/P3） | feature 分支 `82974fc`（debug 构建实测；R8 release 3.11MB） |

## 2. 已测数据（模拟器）

### 2.1 C（Compose 原生）实测

| 指标 | 结果 | 方法 |
|---|---|---|
| Demo 冷启动 | ~10–14s | 模拟器软件渲染环境值（阶段二十六已记录 14.6s；本轮体感一致），**不代表真机** |
| 工作台渲染（品牌栏/Hero/状态卡/能力列表/底部导航） | 正常 | 截图 `artifacts/p27/native-demo-workspace2.png` |
| 应用中心渲染（Loading/Offline/重试） | 正常 | `artifacts/p27/apps-data-screen.png`；真实请求→超时→Offline 链路实测 |
| 数据链路端到端（ApiClient→Repo→VM→UI） | PASS | 无凭据请求→401→Unauthorized 渲染（工作台探针）；超时→Offline（应用中心） |
| PSS 内存（合成滚动 100/500/1000 行） | 114/111/113MB | gfxinfo+meminfo，见 `artifacts/testing/p1/f03-synth-*.json` |
| 合成滚动稳定性 | 无崩溃 | 三组各 60 次 swipe + 高频状态更新 |
| 滚动帧耗时 | EMULATOR_LIMITATION | swiftshader 下 janky=100%，无区分度（详见 EMULATOR-PERFORMANCE-OPTIMIZATION.md） |

### 2.2 A/B（WebView）对照数据

- 阶段二十四已建立 A 的基线：ADB 冷/热启动 ×10、登录页 CDP ×10、登录后切换/进入返回 ×10（详见 `docs/testing/PERFORMANCE-BASELINE.md` §5/§6）。
- B 与 A 的差异（F-02 后台保存/F-03 去抖/F-04 清理/F-08 Cookie 异步）均为主线程负载优化，**在模拟器软件渲染下不可测**（帧指标无区分度），未重复采集。
- A/B/C 的**同条件可对比指标**仅限：冷启动耗时（am start -W，环境值）、PSS、崩溃/ANR 计数。

### 2.3 可回答的核心问题

> 「原生化之后是否比 WebView 更快？」

**本轮在模拟器上无法严格回答**（帧率/渲染指标受软件渲染支配，网络受模拟器环境支配）。已确认的事实：
1. Compose 原生页**不依赖 H5 资源下载与 SPA 启动**，首帧不等待网络（工作台骨架即时渲染；数据区独立 Loading）——架构上消除了「白屏等 chunk」问题；
2. 原生页内存（PSS ~113MB 含系统 WebView 预载）与 WebView 页同数量级，无额外内存风险；
3. APK 体积经 R8 后 3.11MB，比 v0.3.0 WebView 版（5.29MB）**更小**；
4. **真机（Xiaomi 15）同条件对比列为下一阶段任务**（真机可用，登录态可复用）。

## 3. 测量方法说明（防止指标误读）

- 不将 `am start -W` 的 TotalTime 等同于业务可交互时间；C 的「可交互」以数据探针状态渲染为准（UIAutomator 文本探测）。
- UIAutomator 高频轮询在模拟器上干扰明显，本轮仅低频文本探测（≤10 次/用例）。
- WebView 页 CDP Performance 指标需登录态（debug 包可调试），本轮 BLOCKED。
- 每项稳定指标 ≥10 次重复的口径仅在真机对比时执行（模拟器噪声过大，10 次中位数仍不可信，故只报单次环境值并标 EMULATOR_LIMITATION）。

## 4. 下一阶段

1. 真机 A/B/C 对比（同网络/同方法/≥10 次，min/median/P90/max）；
2. WebView CDP Performance 需登录态后补测；
3. 原生页接入真实数据后的启动→可交互全链路计时（Trace/Perfetto）。

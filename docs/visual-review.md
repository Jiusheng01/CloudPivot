# 云枢 CloudPivot v0.3.0 视觉走查与真机验证记录

> 日期：2026-12-19｜真机：Xiaomi 15（型号 24129PN74C，Android 17，1200×2670，density 520，序列号 `5ac0e127`）｜版本：v0.3.0（versionCode 7）
>
> 证据目录：`evidence/device-v0.3.0/`（正式版 `com.quanlian.office`）、`evidence/device-v0.3.0/debug/`（debug 验证包 `com.quanlian.office.debug`）；构建日志 `evidence/logs/build-v0.3.0-*.log`。

## 1. 走查方法

1. **规范对照**：以 `docs/ui-design-system.md` 的 Token、字号、间距、工具栏/卡片/按钮/加载/错误/扫码规范逐项核对布局 XML 与实际截图。
2. **真机截图**：ADB `screencap` 采集 1200×2670 原始截图，覆盖启动页、加载态、登录页、首页、业务 H5 标签、应用详情、原生设置、关于、退出确认弹窗、扫一扫、断网/不可达错误页、深色/浅色模式、桌面图标。
3. **层级/无障碍**：`uiautomator dump` 检查文本节点、按钮坐标、错误页是否残留 H5 自带错误页文本；检查标题栏与 H5 标题是否重复。
4. **交互回归**：ADB 点击/输入/返回、CDP（仅 debug 包）读取 DOM 布局与 Vue 状态，量化验证键盘弹出前后视口与元素坐标、登录按钮类名变化。
5. **性能与安全**：`am start -W` 冷启动计时、`dumpsys meminfo` 内存、`apksigner verify` 证书指纹、`aapt2 dump badging` 包名/版本/权限/图标，Release 确认 WebView 远程调试不可用。

## 2. 品牌与图标核对

| 项目 | 结果 | 证据 |
|---|---|---|
| 桌面名称/图标 | 桌面显示「云枢」+ 云核图标（深蓝渐变圆角底、白云、菱形核心）；与 debug 包「云枢·验证」并列仍可区分 | `01-home-icon.png` |
| 图标母版 | 用户指定图标与 `docs/brand/cloudpivot-logo-master-1024.png` 逐像素一致（差异 0） | 文件 SHA256 `de76c16b…51c362` |
| 自适应/替代图标 | `mipmap-anydpi-v26` 前景/背景/单色；`mipmap-night-*` 深色背景；5 密度旧版 PNG；`roundIcon` 已声明 | `aapt2 dump xmltree`、`docs/brand/icon-preview.png` |
| 启动页 | 固定浅色渐变 + 淡蓝轨道环 + 品牌图标 + 「云枢 / CloudPivot / 企业移动办公客户端」+ 底部「HTTPS 安全连接」；深色系统模式下仍为浅色；无旧品牌名称与多余装饰；日志无崩溃 | `02-splash-release.png` |
| 旧品牌残留 | 应用内 strings/drawable/layout/menu、APK label、权限弹窗（「云枢·验证」已见）、通知渠道、README/AGENTS/CHANGELOG/发布文档已替换；历史 APK/证据保留 | `apk` badging label=`云枢`；详见第 6 节 |

## 3. 页面逐项核对

### 3.1 工具栏
- 60dp 品牌渐变（`#173B70 → #1B4A94 → #2563EB`）在 1080/1200 宽度下过渡自然；标题 19sp 白色、副标题 10sp 浅蓝字距 0.14。
- 登录页：品牌图形导航 + 「云枢 / CloudPivot」，仅溢出菜单（刷新页面/设置/关于云枢），无扫一扫。`32-login.png`、`33-settings.png`
- 门户首页：图形导航 + 「云枢 / CloudPivot」+ 扫一扫 + 溢出；无原生底部导航，H5 底部 4 标签正常。`04-after-load-release.png`、`11-home-light-release.png`
- 业务页：显示 H5 真实标题「我的流程」「应用」「设置」「机械租赁项目管理」，无重复标题、无原生占位入口。`59-workflow.png`、`60-apps.png`、`61-settings-tab.png`、`63-app-detail.png`
- 二级页返回：系统返回键与工具栏返回箭头均回到「应用」列表。`64-back-from-detail.png`、`65-back-toolbar.png`
- 首页返回：提示「再按一次退出云枢」（带品牌图标 Toast），不退回登录页。`58-home-back-toast.png`

### 3.2 加载态与错误态
- 深色加载态：深色背景 + 品牌图标 + 云枢/CloudPivot + 进度条 + 「正在加载云枢移动端…」+ HTTPS 安全连接胶囊，层级清晰。`03-loading-release.png`、`31-loading.png`
- 断网错误页（正式版，深色）：云枢图形导航（无返回箭头）、隐藏扫一扫、红色离线云图标徽章、标题「网络连接不可用」、说明、浅蓝「重新加载」按钮、页脚「云枢 CloudPivot · 安全连接」。`09-error-offline-release.png`
- 恢复网络后自动重试并回到已登录首页，会话保持。`10-recovered-network-release.png`
- 不可达/其他错误（debug，`127.0.0.1:9`）：标题「页面加载失败」+ 说明 + 错误详情 `net::ERR_UNSAFE_PORT` + 重试；无障碍树仅含原生错误节点，不再读取到 WebView 自带「网页无法打开」。`74-error-final.png`

### 3.3 登录页与输入体验（官方 H5 原样保留）
- 浅色登录页：官方 H5 内容原样（欢迎语、图标、账号/密码框、忘记密码、登录按钮、当前组织/切换组织），原生工具栏与加载态包裹统一。`32-login.png`、`45/48-login-ready.png`
- **缺陷复现与修复记录**（用户反馈：输入账号时底部组织栏上移、密码输完登录按钮不亮/需点两下）：
  - 修复前（`adjustResize`）：键盘弹出后 WebView 视口由 369×698 压缩为 369×375（密码聚焦时 359），底部组织栏由 y=636 跳到 y=314，与「忘记密码」重叠；登录按钮位于 y=368，超出可视区被裁切；密码输入中 Vue 模型 `passWord` 长度为 0、按钮保留 `--disabled` 类，需失焦后才启用。证据：`41-login-account-focus.png`、`43/44` 及 CDP 记录。
  - 修复后（`adjustPan` + 登录表单 `input` 补发原生 `change`）：键盘打开时视口保持 369×698、组织栏 y=636 不变；密码输入后按钮立即移除 `--disabled`，蓝色高亮；收起键盘单击一次登录成功进入门户首页。证据：`46-login-account-fixed.png`、`48-login-ready.png`、`49/50/56/57` 及 CDP 记录。
- 密码框聚焦时系统隐私保护导致 `screencap` 为黑屏（设备行为，非页面缺陷）。
- 登录成功后系统弹出「保存账号密码？」属系统密码管理行为，已选择取消；应用自身不保存凭据。`56-after-login-final.png`

### 3.4 原生页面
- **设置页（浅色/深色）**：品牌 Hero 卡（图标 + 云枢 CloudPivot + 企业移动办公客户端 + HTTPS 胶囊）、分组标题「连接与入口 / 缓存与会话 / 产品信息」、卡片圆角与描边、52dp 输入框、主按钮、图标底块、右箭头，底部版本信息；退出登录破坏性操作用错误红。`33-settings.png`、`68-settings-final.png`、`05-settings-dark-release.png`
- **关于页（浅色/深色）**：Hero 卡（84dp 图标 + 云枢 CloudPivot + 版本 0.3.0（Build 7）+ 标语）、产品介绍、隐私与数据、安全特性三条、服务地址（品牌蓝可选中）、声明、页脚；文字对比度与行距正常，长文不截断。`69/70-about-*.png`、`06/07-about-dark-release.png`
- **退出确认弹窗**：标题「退出登录？」、说明、取消/退出并清除；底色中性白（修正 Material 3 紫色调）；确认后清 Cookie/WebStorage 并回到官方登录页。`71-logout-dialog.png`、`73-dialog-white.png`、`72-after-logout.png`
- **溢出菜单**：刷新页面/设置/关于云枢，浅色中性表面。`67-overflow-business.png`

### 3.5 扫一扫
- 竖屏：顶部渐变遮罩、圆形返回、标题「扫一扫」、右上「云枢」胶囊；正方形取景框 + 四角框线；绿色光波（单帧峰值位置随帧变化）；底部提示胶囊；无黄色定位点。`66-scan-from-business.png`
- 深色系统下：`08-scan-dark-release.png`
- 横屏：取景框比例 0.58、提示与取景框间距 10dp，不重叠（v0.1.3 证据 + debug 复测）。
- 功能保留：可信域名限制、相机权限弹窗（label「云枢·验证」/「云枢」）、退出后 `Device 0 is closed` 相机释放。

### 3.6 深色/浅色与系统栏
- 深色：主界面加载/错误/设置/关于/扫码（相机黑底）正常；状态栏深底白字；导航栏深底浅色图标（手势条）。`03/05/06/07/08/09` 系列。
- 浅色：设置/关于/首页/扫码页正常；状态栏深蓝底白字，导航栏浅底深色手势条。`11-home-light-release.png` 等。
- 浅色启动页在深色系统下保持浅色（`02-splash-release.png` 为系统深色模式时捕获）。

## 4. 性能与安全核对

| 指标 | 结果 | 证据 |
|---|---|---|
| 冷启动（SplashActivity） | `TotalTime 145ms` / `WaitTime 146ms`（另加 600ms 启动页停留） | `evidence/logs/release-coldstart.txt` |
| 首页加载完成后内存 | TOTAL PSS 147,431 KB ≈ 144 MB；1 个 WebView、60 个 View；无多 WebView 泄漏 | `evidence/logs/release-meminfo.txt` |
| 崩溃/ANR | 正式版与 debug 测试全程未出现 `FATAL EXCEPTION`/ANR | logcat / 操作连续 |
| Release 调试关闭 | 正式版 WebView CDP 端口不可用（`setWebContentsDebuggingEnabled(false)`） | 9224 转发无 `/json` 输出 |
| 签名 | APK Signature Scheme v2；证书 SHA256 `d0e0f3c3f8e2eac3005270e0f85ca05b946a0209b1e52bdcdba3f6b523775330`（与 v0.2.1 一致） | `apksigner verify --print-certs` |
| 包信息 | `com.quanlian.office`，versionCode 7 / versionName 0.3.0，minSdk 24 / targetSdk 34；label 云枢；权限 4 项（存储 maxSdk 28） | `aapt2 dump badging/xmltree` |
| 覆盖安装 | `adb install -r` 直接覆盖 v0.2.1，原登录会话保留并进入门户首页 | `04-after-load-release.png` |
| 隐私 | 未写入任何账号密码/Token/Cookie；密码聚焦截图黑屏未采集敏感画面；CDP 仅 debug 包、仅内存读取结构/状态 | 全流程命令与证据核查 |

## 5. 走查发现与修复清单

| 编号 | 发现 | 处理 | 回归结果 |
|---|---|---|---|
| VR-01 | 横屏扫码提示与取景框底部重叠 | 横屏取景框比例 0.68→0.58、提示间距 8dp→10dp、底部留白 16dp→18dp | 布局正常，提示不重叠 |
| VR-02 | debug 包应用内标题/启动页显示「云枢·验证」 | 新增固定 `brand_name=云枢`，仅桌面 label 使用变体名 | 应用内统一云枢，桌面区分「云枢·验证」 |
| VR-03 | 错误页工具栏仍显示 H5 标题「网页无法打开」并出现扫一扫；返回箭头可回到过期历史 | 错误态标题强制品牌、隐藏扫一扫与返回箭头；`loadStartPage` 清历史；错误态屏蔽 WebView 返回；隐藏 WebView 避免自带错误页叠加/被无障碍读取 | `74-error-final.png`、无障碍树仅原生节点 |
| VR-04 | 启动页与 Android 12+ 系统启动图标可能重叠 | 重写启动页布局/逻辑，Logo 居中 160dp，文字块运行时定位于 Logo 下方；`values-v31` 使用同背景与图标 | `02-splash-release.png` 对齐良好 |
| VR-05 | 登录页键盘压缩视口导致组织栏上浮遮挡、登录按钮延迟/需双击 | `MainActivity` 改 `adjustPan`；兼容脚本对登录表单 `input` 补发 `change` | 视口保持 698、组织栏 y=636 不变；按钮即时点亮；单击登录成功 |
| VR-06 | 登录按钮在密码态视觉可点击但实际 disabled；弹出系统密码保存框可能被误认为应用行为 | 修复按钮状态同步；文档注明系统提示属系统行为并可取消 | 单击登录通过 |
| VR-07 | 弹窗/溢出菜单底色偏 Material 3 紫色 | M3 `colorSurfaceContainer*` 统一为品牌中性表面并关闭 `elevationOverlayEnabled` | 弹窗纯白/深色中性，`73-dialog-white.png` |
| VR-08 | 已登录首页按返回可退到登录页 | `isPortalHomeUrl` 识别门户首页与根 hash；首页不显示返回箭头，返回提示再按退出 | `57-home-final.png`、`58-home-back-toast.png` |
| VR-09 | 关于页/设置页旧版信息与视觉不统一 | 全面重写布局与主题、图标、字号、圆角、分组与版本格式 | `68/69/70/05/06/07` 截图通过 |
| VR-10 | 正文次级文字对比度偏低 | 关于页说明文字统一次级色（`#6B7280` / 深色 `#9CA3AF`）与 14sp 正文行距 | 截图目视与对比度核算通过 |

## 6. 验收四类清单

### 6.1 品牌类
- [x] 中文名「云枢」、英文「CloudPivot」、完整署名「云枢 CloudPivot」贯穿桌面、启动页、工具栏、设置、关于、错误、扫码、权限弹窗。
- [x] 包名 `com.quanlian.office` 保持不变；签名不变；v0.2.1 可直接覆盖并保留登录。
- [x] 新图标（云核）在桌面、启动页、设置/关于 Hero、加载态、通知/系统场景一致；自适应/单色/深色/圆形齐全。
- [x] 启动页浅色品牌设计，深色系统下仍为浅色，无旧品牌与多余装饰。
- [x] 当前版本化文档与发布说明统一品牌；历史 APK、历史截图、Git 提交保留原貌。

### 6.2 UI / 体验类
- [x] 统一工具栏（标题、副标题、返回/品牌图标语义、扫一扫显隐、溢出菜单）。
- [x] 加载态、错误态（断网/不可达/超时/SSL/5xx/通用）具备清晰图标、说明、重试与详情。
- [x] 设置页、关于页、退出确认弹窗、扫码页视觉与品牌一致。
- [x] 登录页保留官方 H5 结构与交互，仅原生层包裹与兼容修复；键盘场景与按钮即时点亮已修复并量化验证。
- [x] 深色/浅色系统模式均可用；中文无截断、无溢出遮挡（1200×2670 实机 + 布局 `ScrollView`/`weight` 约束）。
- [x] 无旧版重复首页/工作台/待办入口/原生底部导航/空白通讯录/无业务支撑卡片。

### 6.3 业务类
- [x] 正式版保留既有登录会话，门户首页、H5 底部标签（首页/流程中心/应用列表/设置）、站点内导航与二级页返回正常。
- [x] 登录→门户完整流程用用户授权测试账号在 debug 验证包验证（凭据不落盘）：登录页 → 首页门户 → 流程中心 → 应用列表 → 应用详情 → 设置标签。
- [x] 退出登录并清除会话：debug 验证包实测清除后回到官方登录页（正式版未直接退出以保留用户会话）。
- [ ] 业务写操作/表单提交/审批（需授权隔离实验应用，未验证，如实标记）。
- [ ] L5 多账号/多组织隔离（需第二普通账号+第二组织，未验证）。
- 已知遗留：TD-03 应用详情二级页内容区为空（H5 侧，正式版与 debug 包均可复现，标题/返回正常）。

### 6.4 技术类
- [x] Release 构建成功（`assembleRelease -x lint`，48 任务），无编译错误。
- [x] APK 校验：包名/版本/权限/label/roundIcon/allowBackup=false/usesCleartextTraffic=false/windowSoftInputMode；v2 签名证书与 v0.2.1 一致。
- [x] 覆盖安装 v0.2.1 保留会话；`screencap`/`uiautomator`/CDP 验证通过；无崩溃/ANR。
- [x] 安全红线守住：未修改云枢服务器/前端/数据库/权限；未伪造 UA；未隐藏 H5 组件；未写入凭据。

## 7. 未覆盖与说明

- 真机仅 Xiaomi 15（Android 17）一台；其他厂商/系统版本（Android 7~15 各 OEM 的 WebView/输入法差异）未做矩阵验证。
- 密码框聚焦时无法截屏，登录页键盘打开的画面以 CDP 视口/元素坐标量化数据与收起键盘后的截图作为证据。
- 正式版未主动退出登录（避免清除用户当前会话）；退出清会话流程由同源代码的 debug 验证包验证，历史 v0.2.1 正式版已直接验证同逻辑。
- 应用详情页空内容为官方 H5 行为，客户端未做任何内容注入或占位。

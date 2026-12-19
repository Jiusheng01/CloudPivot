# 云枢 CloudPivot UI 设计系统（UI Design System）

> 版本：v0.3.0｜适用：`com.quanlian.office` Android 客户端｜实现入口：`app/src/main/res/values/{colors,themes,strings}.xml`、`values-night/*`、`res/layout/*`、`res/drawable/*`

## 1. 设计原则

1. **一个容器，一套视觉**：业务页面与一级导航全部由云枢官方 H5（`/mobile/`）承担；原生层只做品牌、工具栏、加载/错误态、设置、关于、扫码与安全边界，不叠加第二套底部导航。
2. **深蓝立骨架，蓝色做行动**：顶栏与启动页用深蓝建立稳定品牌感，科技蓝只用于按钮、链接、进度与可点击焦点。
3. **克制装饰，信息优先**：细描边卡片 + 浅灰背景 + 少量品牌渐变，不使用重阴影、玻璃拟态或大面积高饱和色块。
4. **状态完整**：每个异步过程都有加载、成功、失败与重试反馈；不让用户停留在无解释的空白页。
5. **系统一致**：状态栏、导航栏、权限弹窗、字体与深色模式均跟随 Android 规范；品牌名称在所有系统界面保持一致。

## 2. 设计 Token

### 2.1 颜色

见 `docs/brand-design.md` §3。实现约束：

- 布局中只允许引用 `@color/*` 或主题属性（`?attr/colorOnPrimary` 等），禁止写死 `#RRGGBB`（扫码取景绘制与渐变 drawable 除外）。
- 浅色 / 深色各一套语义值；`bg_toolbar` 在两种模式下保持深蓝品牌渐变。
- 错误语义只用于错误提示与破坏性操作（退出登录），成功语义用于安全校验列表。

### 2.2 字体层级

| Token / Style | 字号 | 字重 | 颜色 | 用途 |
|---|---|---|---|---|
| `TextAppearance.CloudPivot.ToolbarTitle` | 19 sp | Medium | 白 | 顶栏主标题 |
| `TextAppearance.CloudPivot.ToolbarSubtitle` | 10 sp（字距 0.14） | Medium | `brand_link_on_deep` | 顶栏 CloudPivot 副标题 |
| `TextAppearance.CloudPivot.PageTitle` | 22 sp | Medium | `brand_on_surface` | 保留给大标题 |
| `TextAppearance.CloudPivot.SectionTitle` | 13 sp（字距 0.03） | Medium | `text_secondary` | 分组标题 |
| `TextAppearance.CloudPivot.CardTitle` | 15 sp | Medium | `text_primary` | 行标题、卡片标题 |
| `TextAppearance.CloudPivot.Body` | 14 sp，行距 +3 dp | Regular | `text_primary` | 卡片正文 |
| `TextAppearance.CloudPivot.BodySecondary` | 13 sp，行距 +3 dp | Regular | `text_secondary` | 列表辅助说明 |
| `TextAppearance.CloudPivot.Caption` | 12 sp，行距 +2 dp | Regular | `text_tertiary` | 页脚、版本、错误详情 |
| 行副标题 | 12 sp | Regular | `text_secondary` | 设置行说明 |
| 按钮文字 | 15 sp | Medium | `?attr/colorOnPrimary` | 主操作按钮 |

- 最小正文 12 sp，且仅用于辅助信息；标题不小于 15 sp；不使用全大写英文长句。
- 行高：信息行采用 `wrap_content + minHeight`，允许中文/大字体自动换行，不设定会截断说明文字的固定高度。
- 文本超长：工具栏标题由 Toolbar 自动省略；说明文本可换行；版本号、服务地址居中/可选中。

### 2.3 间距、圆角与描边

| 项 | 值 |
|---|---|
| 基准网格 | 4 dp；常用间距 4 / 8 / 10 / 12 / 14 / 16 / 22 / 24 / 28 |
| 页面左右边距 | 16 dp（错误态 32 dp；启动页 24 dp） |
| 卡片内边距 | 16 dp（信息行 14 dp 横向、12 dp 纵向） |
| 卡片圆角 | 16 dp；Hero 卡 20 dp；说明块 14 dp；图标底 10 dp；按钮/输入框 12 dp；胶囊 14–20 dp |
| 描边 | 1 dp `@color/divider`；不使用卡片投影（`elevation=0`） |
| 最小点击区 | 44–48 dp；设置行最小高度 72 dp |
| 图标尺寸 | 顶栏图形标 24 dp；行图标 21 dp（40 dp 底）/ 20 dp（36 dp 底）；箭头 20 dp；安全清单图标 18 dp |

### 2.4 图标体系

- 原生图标统一为 24 × 24 viewport 的 Material 风格线性/填充图标，几何笔画、简洁、同视觉重量；来源为 Material Symbols 语义的原创 path 组装或现成 Material 路径，不提取泛微资源。
- 品牌图形标（云核）为自有图标；工具栏左侧使用 24 dp 白色透明 PNG（五密度 `drawable-*dpi/ic_brand_nav.png`），不参与系统 tint。
- 图标着色统一通过 `app:tint="@color/..."`；业务色：品牌蓝（普通）、错误红（破坏性）、次级灰（箭头）。
- 线性图标清单：`ic_server`、`ic_cache`、`ic_logout`、`ic_info`、`ic_shield`、`ic_chevron_right`、`ic_lock`、`ic_timer`、`ic_error_outline`、`ic_cloud_off`、`ic_check_circle`、`ic_refresh`、`ic_scan`、`ic_arrow_back`。

## 3. 核心组件

### 3.1 品牌工具栏（60 dp）

- 背景：`@drawable/bg_toolbar`（#173B70 → #1B4A94 → #2563EB）。
- 状态栏：`@color/brand_deep`，浅色图标；导航栏：`@color/surface`（深色模式 `@color/background`），手势/按钮反色适配。
- 标题 19 sp Medium 白色；副标题 10 sp `brand_link_on_deep`；标题 + 副标题堆叠，左对齐。
- 左侧导航图标按上下文切换：
  - 根页面 / 登录页 / 错误页：云核图形标，内容描述「云枢 CloudPivot」；根页面不显示返回。
  - WebView 可后退：白色返回箭头，点击 `webView.goBack()`。
- 右侧动作只保留一个高频可见动作「扫一扫」+ 溢出菜单；刷新移入菜单，减少拥挤：
  - 登录页：隐藏扫一扫（官方 H5 登录无扫码认证），菜单含刷新页面 / 设置 / 关于云枢。
  - 业务页：显示扫一扫，菜单同上。
  - 错误态：隐藏扫一扫，聚焦重试；菜单仍可进入设置修正服务器地址或查看关于。
- 标题去重策略：`h5Title` 为空、首页、登录、URL、错误页标题（无法打开/无法访问/找不到网页）或与站点域名相同时，使用品牌标题「云枢 / CloudPivot」；业务子页使用 H5 真实标题，有历史栈时不再显示副标题。

### 3.2 卡片与信息行

- 卡片：`@drawable/bg_card`，16 dp 圆角、1 dp 描边、白色/深色 `surface`。
- Hero 卡：`@drawable/bg_hero`，`surface → brand_soft` 315° 渐变 + 20 dp 圆角，用于设置页与关于页品牌头部。
- 信息行：左侧 40 dp 圆角方形图标底（`brand_soft`；破坏性操作 `error_soft`）+ 中间标题/副标题 + 右侧 20 dp 箭头；整行可点击，使用 `?attr/selectableItemBackground` 水波纹；行间分割线从文字起点（66 dp）缩进。
- 分组标题位于卡片上方 8 dp，左右 4 dp 缩进。

### 3.3 按钮

- 主按钮：Material 3 填充按钮，高 48 dp，圆角 12 dp，文字 15 sp Medium，颜色使用主题 `colorPrimary / colorOnPrimary`，自动适配深色模式对比度。
- 错误态「重新加载」：与主按钮同规格，带 8 dp 间距的刷新图标和 164 dp 最小宽度。
- 不使用文字按钮堆叠做列表操作，列表可点击区域统一用信息行承载。

### 3.4 加载态（`loadingView`）

适用：首屏加载、重试加载、切换服务器后重新进入。位于工具栏下方内容区，背景 `@color/background`。

- 居中纵向：76 dp 品牌图标 → 「云枢」22 sp（`brand_on_surface`）→ `CloudPivot` 11 sp 字距 0.22（`brand_primary`）→ 28 dp 不确定进度环 → 状态文案 → 「HTTPS 安全连接」盾形锁胶囊（`bg_chip`）。
- 文案阶段：
  - 初始：「正在加载云枢移动端…」
  - 重试：「正在重新加载…」
  - 超过 4.5 s 仍未完成：「网络较慢，仍在安全加载中…」
  - 超过 25 s 触发超时错误页。
- 首次加载 `loadingView` 默认可见，避免启动白屏；`onPageFinished` 收起。页面内跳转不遮罩内容，仅显示顶部 3 dp 线性进度条。
- H5 自身的 SPA 加载动画属于官方页面内容，原生层不注入 CSS/JS 篡改。

### 3.5 错误态（`errorView`）

- 居中布局：96 dp `error_soft` 圆形底 + 44 dp 语义图标 → 20 sp 标题 → 14 sp 说明（居中、行距 4 dp）→ 12 sp 错误详情（可选，`text_tertiary`）→ 「重新加载」按钮 → 品牌页脚「云枢 CloudPivot · 安全连接」。
- 错误分类与图标 / 文案：

| 场景 | 标题 | 图标 | 说明 |
|---|---|---|---|
| 设备无网络（加载前 / 恢复监听） | 网络连接不可用 | `ic_cloud_off` | 当前设备未连接网络，请检查 Wi-Fi 或移动网络后重试。 |
| 主机解析 / 连接失败 | 无法连接服务器 | `ic_cloud_off` | 无法连接到服务器，请检查网络或服务地址后重试。 |
| 加载超时（25 s） | 加载超时 | `ic_timer` | 页面加载时间较长或服务器响应异常，请检查网络后重新加载。 |
| TLS 证书 / 握手失败 | 安全连接失败 | `ic_lock` | 服务器证书校验未通过，已停止加载以保护数据安全。 |
| HTTP 5xx | 服务暂时不可用 | `ic_error_outline` | 服务器响应异常（HTTP xxx），请稍后重试。 |
| 其他主文档错误 | 页面加载失败 | `ic_error_outline` | 无法连接到服务器，请检查网络或服务地址后重试。 |

- 错误详情仅在非空时显示，用于排障，不作为主要信息。
- 300 ms 去抖避免错误回调重复覆盖；错误出现时停止当前加载并取消 watchdog。
- 网络恢复监听：错误页可见且网络恢复时自动重试一次；用户也可点击「重新加载」。
- 错误态下 `onPageFinished` 若晚到，只收起加载覆盖层，不覆盖错误页。

### 3.6 启动页（Splash）

- 固定浅色背景：`#FAFCFF → #EDF3FE` 315° 渐变；状态栏/导航栏浅色底、深色图标，深色模式下保持相同浅色品牌视觉。
- 中心 160 dp 云核图标（与 Android 12+ 系统启动页图标同位置、同尺寸，减少转场重叠）；背后 260 dp 细线轨道环（`bg_splash_halo`，低透明度品牌蓝）。
- 图标下方 16 dp 处依次出现：`云枢` 32 sp Medium 深蓝（字距 0.16）→ `CloudPivot` 14 sp Medium 科技蓝（字距 0.24）→ 28×3 dp 品牌蓝短线 → 「企业移动办公客户端」13 sp `text_secondary`。
- 底部居中：锁图标 + 「HTTPS 安全连接」12 sp `text_secondary`。
- 停留约 600 ms 后淡入淡出切换至 `MainActivity`，无网络请求，不阻塞启动。
- Android 12+ 系统启动页主题（`values-v31`）使用同一 `@color/splash_bg` 与 `@mipmap/ic_launcher`，系统图标退出后与自定义启动页 Logo 衔接。

### 3.7 设置页（Settings）

自上而下：

1. **品牌卡**：52 dp 图标 + 「云枢 CloudPivot」17 sp + 「企业移动办公客户端」12 sp + 右侧 `HTTPS` 锁形胶囊。
2. **连接与入口**：服务器地址卡，含 36 dp 图标底、标题、52 dp 输入框（圆角 12 dp、URL 键盘、IME 完成即保存）、默认地址说明、全宽主按钮「保存并重新加载」。仅允许 `https://` 地址；保存后返回主页重新加载入口。
3. **缓存与会话**：两行卡片——「清除缓存」（品牌蓝图标，清理缓存文件不退出登录）、「退出登录并清除会话」（错误红图标与标题，弹窗二次确认后清除 Cookie + WebStorage 并回到登录页）。
4. **产品信息**：「关于云枢」行，进入关于页。
5. **页脚**：`云枢 CloudPivot · 版本 0.3.0（Build 7）`，12 sp 居中。

### 3.8 关于页（About）

1. **Hero 品牌卡**：84 dp 图标 → 「云枢 CloudPivot」22 sp → 版本 `版本 x.y.z（Build n）` 13 sp → 「企业移动办公客户端」12 sp。
2. **产品介绍**：说明产品定位与复用私有化云枢服务端能力。
3. **隐私与数据**：明确不收集、不上传个人数据，账号密码仅在官方登录页处理。
4. **安全特性**：三条带绿色对勾的说明——严格 HTTPS 校验、可信域名限制、最小权限/受限 JS 桥/Release 关闭调试。
5. **服务地址**：15 sp 品牌蓝、可选中文本 + 说明。
6. **声明块**：`surface_alt` 圆角说明，标注非奥哲官方应用与不包含厂商专有资源。
7. **页脚**：品牌署名。

### 3.9 扫码页（Scan）

- 保留 v0.1.3 已实机验证的能力：竖屏默认、横竖屏跟随设备、绿色动态扫描线、无黄色定位点、相机权限处理、可信域名跳转、资源释放。
- 视觉更新：
  - 顶部 136 dp 深色渐变遮罩（`#D90B1628 → transparent`），左侧 42 dp 圆形半透明返回按钮，标题「扫一扫」18 sp Medium 白色，右侧深色胶囊品牌标「云核 + 云枢」。
  - 取景框：居中正方形；竖屏边长 = 宽度 × 78%；横屏边长 = min(高度 × 58%, 宽度 × 60%)，为提示文案预留空间，避免横屏时提示遮挡取景框。
  - 四角白色圆角描边（3.5 dp，圆角端点），框外 60% 黑色遮罩；绿色光波在框内自上而下循环（`#07C160 → #3CE87F`）。
  - 提示文案：深色玻璃胶囊（`#B3101B2E`、1 dp 白色 22% 描边、20 dp 圆角）位于取景框下方，竖屏间距 28 dp、横屏 10 dp，自动夹紧在安全区域内，不越过导航栏。
- 扫码结果只接受可信域名的 HTTPS（HTTP 自动升级 HTTPS），其余内容以原生对话框提示不受信任。

### 3.10 系统权限与弹窗

- 相机、存储等系统权限弹窗自动使用应用 label：正式版「云枢」，debug 验证包「云枢·验证」（仅内部使用，不发布）。
- 退出登录使用 Material 3 对话框：标题「退出登录？」、取消 / 退出并清除；弹窗、溢出菜单表面色统一为中性卡片白/深色表面（`colorSurfaceContainer*` 与 `elevationOverlayEnabled=false`），不出现基线紫色调。
- Toast 文案统一中文，短句无感叹号；扫码结果不受信任使用 `MaterialAlertDialog` 风格原生对话框。

## 4. 单 H5 容器与双导航防线

- **保留架构**：`MainActivity` 仅一个 `WebView`，业务入口固定为 `{server}/mobile/`；一级导航为云枢 H5 底部 4 标签（首页 / 流程中心 / 应用列表 / 设置）。
- **禁止事项**：
  - 未登录页面不显示原生业务导航；登录页仅展示官方 H5 登录。
  - 不新增第二套原生底部导航、不出现两个首页/两个待办入口/空白通讯录。
  - 不创建没有接口与权限验证支撑的原生卡片或入口。
- **H5 边界**：不修改云枢服务器前端；不通过 CSS/JS 隐藏、重排或替换 H5 登录表单与业务组件。仅保留最小兼容脚本：缺失 viewport 时补齐、禁止图片/链接长按菜单、登录表单输入时补发原生 `change` 事件（复用官方 H5 既有校验，不增删节点、不改样式）与受限 blob 下载桥。
- **登录页视觉与交互**：官方登录页保持原样，原生层以统一品牌工具栏（无扫一扫）、启动页与加载态包裹，形成完整品牌体验。
- **登录输入体验**：主界面窗口为 `adjustPan`，软键盘弹出不再压缩 WebView 视口，官方登录页底部「当前组织 / 切换组织」不随键盘上浮或遮挡表单；密码输入过程中即触发官方校验并点亮「登录」按钮，收起键盘后单击一次即可登录（真机验证）。密码框聚焦时系统安全策略可能令截屏为黑屏，属于设备隐私保护，不作为缺陷。
- **返回语义**：门户首页与登录页使用品牌图形导航（不显示返回箭头）；已登录首页按返回键给出「再按一次退出云枢」而非退回登录页；业务子页显示返回箭头，工具栏返回与系统返回键一致回到上一 H5 页面；错误态不回到过期历史，仅提供「重新加载」与再次返回退出。

## 5. 深色模式与系统适配

- 原生页面（主工具栏、加载、错误、设置、关于）跟随系统深浅色；深色模式下使用 `values-night` 语义色，按钮前景使用 `colorOnPrimary` 自动切换。
- 启动页固定浅色；扫码页固定深色相机取景；H5 页面外观由云枢官方 H5 自身决定。
- 状态栏：原生页深蓝底白字（启动页浅底黑字，扫码页黑底白字）；导航栏：浅色模式浅底深色图标，深色模式深底浅色图标。
- 窗口软键盘：`MainActivity` 使用 `adjustPan`（保持 WebView 全高，软键盘只覆盖底部、不引发 H5 视口重排；官方登录页底部组织栏不会跳到表单上）；`SettingsActivity` 使用 `adjustResize`（输入框位于滚动容器内，软键盘可滚动可见）。
- WebView 设置 `android:importantForAutofill="noExcludeDescendants"`，避免原生自动填充下拉干扰 H5；应用自身不保存账号密码。
- API 24+ 均可用；`mipmap-anydpi-v26` 提供自适应与单色层；`values-v31` 提供系统启动页背景与图标。
- 横竖屏：主界面 `configChanges` 保留 WebView 状态；扫码页 `screenOrientation="user"` 跟随设备方向，布局与提示自动重算。

## 6. 无障碍与可读性

- 主要正文与背景对比度：`#1F2937` / `#FFFFFF` ≈ 14.7:1；`#6B7280` / `#FFFFFF` ≈ 4.8:1；`#7A8494` / `#FFFFFF` ≈ 3.8:1（仅 12 sp 辅助信息）；品牌蓝 `#2563EB` / 白 ≈ 5.2:1。
- 可点击行具备 `clickable/focusable` 与水波纹反馈；图标按钮提供 `contentDescription`（返回、品牌、关闭等）。
- 文本不使用固定高度截断；关键说明允许换行；服务地址支持长按选择。
- 不依赖颜色单独传达状态：错误同时提供图标、标题与说明；安全清单使用对勾 + 文字。

## 7. 验收对照

| 验收项 | 实现位置 |
|---|---|
| 登录页视觉统一 | 品牌工具栏（登录态隐藏扫一扫）、启动页、加载态；官方 H5 登录原样保留 |
| 工具栏视觉统一 | `bg_toolbar` + `activity_main.xml` + `MainActivity.updateToolbar()` |
| 设置页重新设计 | `activity_settings.xml` + `SettingsActivity` |
| 关于页重新设计 | `activity_about.xml` + `AboutActivity` |
| 加载页面重新设计 | `loadingView` + `showLoading()` + 4.5 s 慢加载文案 + 25 s 超时 |
| 错误页面重新设计 | `errorView` + 分类 `showError()` + 网络恢复自动重试 |
| 扫码页面风格统一 | `activity_scan.xml` + `view_scan_scanner.xml` + `ScanViewfinderView` |
| 字体与图标统一 | 语义色 + TextAppearance + 统一线性图标 |
| 无重复导航 | 单 WebView，无原生底部导航 |
| 无空白占位 | 无通讯录/消息/原生卡片占位 |

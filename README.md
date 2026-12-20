# 云枢 CloudPivot · Android 原生化实验

**当前分支：`feature/cloudpivot-native-evolution`｜0.4.0-dev（构建 8）｜未发布。**

如果只是要安装公司内测版，请去 [Android v0.3.0 Releases](https://github.com/Jiusheng01/CloudPivot/releases/tag/cloudpivot-v0.3.0-baseline)。实验分支的构建不是那个 APK；稳定版的安装和使用说明在 [仓库首页](https://github.com/Jiusheng01/CloudPivot/blob/master/README.md)。

## 在试什么

不推翻现有云枢 H5。实验入口独立于稳定版业务导航，用 Jetpack Compose 试验工作台、应用列表和原生壳；应用详情仍打开 WebView。网络和会话基础层已有单测，未经权限和业务验证的功能不接入稳定版。

| 项 | 现状 |
| --- | --- |
| 原生工作台 / 应用列表 | 已有原型及状态界面；模拟器核对了无登录会话、离线与重试等状态。 |
| 已登录后的真实业务数据 | 未验收。不能用模拟器页面能打开推断接口或组织权限已打通。 |
| 应用详情（TD-03） | 仍待验证；页面能进入和内容正常渲染是两项检查。 |
| 性能 | 现有模拟器报告不能代表真机收益；待同设备、同账号对比。 |

## 本地看 Demo

1. 按 [Android 开发说明](https://github.com/Jiusheng01/CloudPivot/blob/master/docs/development.md) 准备 JDK 17、Android SDK 34 和 Gradle 8.7。
2. 在这个分支的仓库根目录执行 `gradle --no-daemon :app:assembleDebug`，把 Debug 包装到模拟器或获准的测试设备。
3. 打开应用，在右上角菜单选「原生架构 Demo」。需要验证真实数据时，使用授权测试账号；不要使用生产账号自动化跑业务写操作。

## 接手文档

- [当前进度](docs/PROGRESS.md)：阶段 27、已验证与被阻塞的项。
- [P2 原生架构](docs/architecture/P2-NATIVE-ARCHITECTURE.md)：早期 Demo 与 Compose 分层设计。
- [原生与 WebView 性能对比](docs/testing/NATIVE-VS-WEBVIEW-PERFORMANCE.md) · [TD-03 应用详情空白](docs/bugs/TD-03-APPLICATION-DETAIL-BLANK.md)。
- [环境与启动说明](docs/ENVIRONMENT-READINESS.md) · [项目接管说明](AGENTS.md)。

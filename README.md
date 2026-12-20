<p align="center">
  <img alt="云核 Cloud Core" src="docs/brand/cloudpivot-logo-mark-blue-1024.png" width="96">
</p>
<h1 align="center">云枢 CloudPivot</h1>
<p align="center">把公司的云枢移动门户装到手机上：查看待办、打开业务应用、填写表单、审批。<br>独立客户端，非奥哲官方 App。</p>
<p align="center">
  <a href="https://github.com/Jiusheng01/CloudPivot/releases/download/cloudpivot-v0.3.0-baseline/cloudpivot-mobile-v0.3.0.apk"><strong>下载 Android APK</strong></a> ·
  <a href="https://github.com/Jiusheng01/CloudPivot/releases/tag/cloudpivot-v0.3.0-baseline">查看版本与校验值</a> ·
  <a href="docs/README.md">文档</a>
</p>

## Android：三步开始

**当前内测稳定版：v0.3.0（构建 7），需要 Android 7.0+。**

1. 从 [GitHub Releases](https://github.com/Jiusheng01/CloudPivot/releases/tag/cloudpivot-v0.3.0-baseline) 下载 `cloudpivot-mobile-v0.3.0.apk`；私有仓库需要登录有访问权的 GitHub 账号。
2. 安装后打开桌面的「云枢」。如果连不上，在右上角菜单的「设置」里确认服务器地址；请使用公司提供的 HTTPS 地址。
3. 用现有云枢账号登录。登录后进入云枢移动门户，能看到哪些业务和操作由你的云枢权限决定。

[安装与校验说明](release/安装说明.md) · [更新说明](release/更新说明.md) · [已知问题](release/已知问题.md)

## 哪些是 App 做的，哪些由云枢提供？

| App 提供 | 云枢移动端提供 |
| --- | --- |
| 启动页、返回与刷新、连接错误提示 | 登录、组织切换、门户、应用和流程中心 |
| 原生扫码、文件选择、下载处理、服务器设置 | 表单和审批逻辑、数据权限、业务附件能力 |

Android 稳定版用 Kotlin + 单 WebView，复用云枢的 `/mobile/`，不改服务端，也不替换原有业务导航。当前对接基线是奥哲云枢 8.6.51。

## 各版本开发到哪一步？

| 版本 | 当前状态 | 从哪里看 |
| --- | --- | --- |
| **Android v0.3.0** · `master` | 小米 15 覆盖安装保留了旧会话；新登录另在 Debug 包验证。 | [开发与构建](docs/development.md) · [真机走查](docs/visual-review.md) |
| **Android 0.4.0-dev** · 实验分支 | Compose 工作台与应用列表正在验证，未发布，不替代稳定版。 | [实验分支说明](https://github.com/Jiusheng01/CloudPivot/tree/feature/cloudpivot-native-evolution#readme) |
| **iOS 0.1.0** · 实验分支 | GitHub Actions 的模拟器编译已通过；未签名、未做真机验证，暂不可安装到 iPhone。 | [iOS 工程说明](https://github.com/Jiusheng01/CloudPivot/blob/ci/ios-simulator-build/ios/README.md) · [构建记录](https://github.com/Jiusheng01/CloudPivot/actions/runs/50646631860) |

已知问题：二级应用详情曾出现空白，原因未确认；多组织隔离和业务写入仍需授权环境验收。Android APK 使用内部测试签名，不是面向全员的正式发布。

## 开发与维护

- [Android 源码](app/) · [工具链与测试脚本](scripts/) · [文档索引](docs/README.md)
- [开发与提交](CONTRIBUTING.md) · [发布检查单](docs/release-checklist.md) · [版本日志](CHANGELOG.md)
- [提交普通 Bug](https://github.com/Jiusheng01/CloudPivot/issues/new?template=bug_report.md) · [私下报告安全问题](SECURITY.md)

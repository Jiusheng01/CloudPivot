# 云枢 CloudPivot

面向私有化奥哲云枢 8.6.51 的独立移动客户端，非奥哲官方 App。客户端复用云枢移动端 `/mobile/`：原生处理扫码、设置、缓存和错误提示，表单与审批仍由云枢后台处理。

## 先看你要做什么

| 用途 | 从这里开始 | 当前状态 |
| --- | --- | --- |
| **安装 Android** | [v0.3.0 APK 下载](https://github.com/Jiusheng01/CloudPivot/releases/tag/cloudpivot-v0.3.0-baseline) · [安装与校验说明](release/安装说明.md) | 当前内测稳定版，versionCode 7，Android 7.0+ |
| **开发 Android** | [Android 开发说明](docs/development.md) · [app/](app/) | 默认分支 `master`，Kotlin + 单 WebView，业务导航由云枢 H5 提供 |
| **查看 Android 原生化原型** | [实验分支](https://github.com/Jiusheng01/CloudPivot/tree/feature/cloudpivot-native-evolution) · [原型架构](https://github.com/Jiusheng01/CloudPivot/blob/feature/cloudpivot-native-evolution/docs/architecture/P2-NATIVE-ARCHITECTURE.md) | Compose 原型，不是 v0.3.0 APK 的实现 |
| **查看 iPhone 工程** | [iOS 工程说明](https://github.com/Jiusheng01/CloudPivot/blob/ci/ios-simulator-build/ios/README.md) · [通过的 Actions 构建](https://github.com/Jiusheng01/CloudPivot/actions/runs/50646631860) | Xcode 16.4 无签名模拟器编译通过；未签名、未在真机验证、没有 iPhone 安装包 |

APK 放在 GitHub Releases，不在源码目录里。iOS 工程暂留 `ci/ios-simulator-build` 分支，签名和分发暂停；Actions 的模拟器产物会过期，不能装在 iPhone 上。

## 仓库结构

| 目录 | 内容 |
| --- | --- |
| [`app/`](app/) | Android 客户端源码和资源 |
| [`scripts/`](scripts/) | Android 工具链准备与测试脚本 |
| [`docs/`](docs/README.md) | 开发、架构、设计、测试和研究文档索引 |
| [`design/`](design/) / [`evidence/`](evidence/) | 品牌素材脚本 / 历史验证证据 |
| [`release/`](release/) | 版本元数据、校验值、安装说明和已知问题；不存安装包 |

## 验证与使用边界

- Android v0.3.0 已在 Xiaomi 15 上完成覆盖安装并保留原有会话；全新登录用 Debug 包验证。详见 [视觉与真机走查](docs/visual-review.md)。
- 二级应用详情曾出现内容空白（TD-03），原因未确认；多组织隔离与业务写入仍需在授权测试环境验收。详见 [已知问题](release/已知问题.md)。
- Release APK 使用内部测试证书，不是面向全员的正式分发。不要把证书私钥、账号、Token 或业务数据放进仓库；不要用生产账号跑自动化测试。

[更新日志](CHANGELOG.md) · [安全说明](docs/security.md) · [Android v0.3.0 原始完整说明](https://github.com/Jiusheng01/CloudPivot/blob/b1837d46725e746649fbc8b447c72b521b63428e/README.md)

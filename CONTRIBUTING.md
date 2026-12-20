# 开发与提交

CloudPivot 是私有的公司移动客户端。这里说明有仓库权限的维护者如何接手；这份文档不是开放授权或开源许可证。

## 从正确的分支开始

| 工作 | 基线 | 从哪里开始 |
| --- | --- | --- |
| Android 稳定版修复 | `master` | [Android 构建](docs/development.md) |
| Android 原生化原型 | `feature/cloudpivot-native-evolution` | [原型架构](https://github.com/Jiusheng01/CloudPivot/blob/feature/cloudpivot-native-evolution/docs/architecture/P2-NATIVE-ARCHITECTURE.md) |
| iOS 工程 | `ci/ios-simulator-build` | [iOS 构建](https://github.com/Jiusheng01/CloudPivot/blob/ci/ios-simulator-build/ios/README.md)，签名与分发暂停 |

1. 从对应基线建短分支，提交一个清楚的变更。PR 写明目标分支、影响平台、已做的验证和没做的验证。
2. Android 改动先构建 Debug；改到登录、列表详情、附件、扫码或权限时，用获准的测试环境复走受影响的路径。iOS 区分编译、模拟器运行和真机验证。
3. 新能力进入稳定版前，确认服务端和账号权限支持。页面上出现入口不等于流程可用；不能以管理员验证替代普通员工验收。
4. 更新对应文档；涉及发包时走 [发布检查单](docs/release-checklist.md)。APK、IPA、签名材料和带业务数据的截图不要提交到 Git。

普通缺陷用 [Issue 模板](https://github.com/Jiusheng01/CloudPivot/issues/new?template=bug_report.md)；涉及安全或数据的走 [安全反馈](SECURITY.md)。仓库接手约定见 [AGENTS.md](AGENTS.md)，开发机路径只作历史参考。

---
name: cloudpivot-mobile-testing
description: 云枢移动端 App 与 H5 的自动化测试技能：检查 Android 设备/模拟器、安装并启动 APK、采集截图与 Logcat、执行 ADB 冒烟、用 Playwright 验证 /mobile H5 页面与登录链路、生成测试报告。适用于本仓库（cloudpivot-mobile-app）的回归测试与升级兼容性验证。
---

# cloudpivot-mobile-testing

用于 `cloudpivot-mobile-app`（云枢 CloudPivot）及其依赖的云枢移动端 H5 的自动化测试。所有脚本只读为主、不写入云枢生产业务数据、不把账号密码/Token 写入报告。

## 能力

| 能力 | 脚本 | 说明 |
|---|---|---|
| 接口连通性与认证行为冒烟 | `scripts/api-smoke.mjs`（项目根目录 `scripts/testing/` 同名脚本） | `/mobile/`、`config.js`、RSA 公钥、未认证 401、可选测试账号登录（只读校验用户信息与待办数） |
| H5 冒烟（普通移动浏览器/WebView） | `scripts/h5-smoke.mjs` | 用系统 Edge/Chrome（playwright-core）以 Android Chrome UA 打开 `/mobile/#/login`，校验登录页渲染、字段、控制台错误，可选登录并截图 |
| Android 设备/模拟器冒烟 | `scripts/adb-device-test.sh` | 检查设备→安装 APK→启动→截图→返回键→重启→采集 Logcat，输出 `evidence/` |
| 业务全流程（需有效测试账号） | `testcases/business-flow.md` | 登录→工作台→实验应用→新建数据→提交→审批→检查状态→退出 |
| 元素定位参考 | `references/selectors.md` | H5 登录页、待办、审批页的稳定选择器与定位技巧（Vue 实例、坐标点击等） |

## 使用顺序

1. `node scripts/testing/api-smoke.mjs`（无需凭据；有测试账号时设置 `TEST_USER`/`TEST_PWD`）
2. `node scripts/testing/h5-smoke.mjs`
3. `bash scripts/testing/adb-device-test.sh`（需已连接设备或运行中的模拟器；无设备时脚本返回退出码 2 并在报告中记录 `NO_DEVICE`）

## 约束

- 凭据只通过环境变量传入，不落盘、不打印；测试结果文件中的 `token/code/password` 字段会被脚本脱敏为 `***`。
- 不对生产环境做压力测试/攻击性测试；提交、审批等有副作用的接口不自动重试。
- 业务写操作仅限已授权实验应用与测试数据；测试账号无效时，登录及依赖登录的用例标记为 `BLOCKED` 而不是通过。
- 设备不可用（无真机且模拟器无硬件加速）时如实记录缺口，不伪造截图/日志。

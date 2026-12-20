# GitHub 上传前安全审计与同步机制（2026-12-20）

- 目标仓库：`https://github.com/Jiusheng01/CloudPivot.git`（Private，管理员权限；同步前 `size=0`、无分支、无标签）
- 审计范围：全部 15 个提交（`29158ed` → `81c0abd`，含本次同步提交）、3 个本地分支（`master`、`feature/cloudpivot-native-evolution`、`backup/v0.2.0-snapshot`）、1 个标签（`cloudpivot-v0.3.0-baseline`）、536 个受控文件、全部可达历史对象。
- 结论：**未发现账号、密码、Token、Cookie、签名私钥、云密钥或个人敏感数据进入 Git 历史**，可以上传到私有仓库；仓库必须保持 Private，历史中的内部技术资料与租户界面截图不得公开。

## 1. 检查项与结果

| 检查项 | 方法 | 结果 |
|---|---|---|
| remote 配置 | `git remote -v` | 原无 remote；本次配置 `origin` |
| 分支与提交 | `git branch -a -vv`、`git log --all` | `master = b1837d4`；`feature/cloudpivot-native-evolution = 81c0abd`；`backup/v0.2.0-snapshot = 598228e`；标签指向 `b1837d4` |
| 签名/密钥文件 | 遍历全部历史对象路径，匹配 `*.jks/*.keystore/*.p12/*.pem/*.key/*.apk/*.aab/*.env/local.properties/.git-credentials` | 0 命中；`keystore/internal-test.jks`、`*.apk`、`local.properties` 均被忽略且从未入库 |
| 凭据字符串 | 对全部提交内容扫描 `ghp_`/`github_pat_`/`AKIA…`/`PRIVATE KEY`/JWT `eyJ…`/真实 `Bearer <长串>`/`password=…` 字面量 | 0 命中 |
| 会话数据 | 检查 `evidence/api-validation/live-session-wave1~4.json`、`api-validation-results.json`、`artifacts/perf/*.json` | 仅保存键名、类型、长度、结构摘要；无 token/refresh_token/cookie 原值，无 `eyJ` 串 |
| 测试脚本 | `scripts/testing/*.mjs`、`h5-smoke.mjs`、`api-smoke.mjs` | 凭据只读环境变量 `TEST_USER`/`TEST_PWD`，代码与文档无明文账号 |
| 日志 | `evidence/logs/*.txt`、`artifacts/**/*.log` | 构建日志、logcat、性能日志；无 Cookie/Authorization/Token 值（logcat 命中仅为系统窗口 `token` 字段名） |
| 个人信息 | 扫描邮箱、手机号正则 | 命中均为浮点数/第三方 CDN URL 数字子串，无真实邮箱/手机号/身份证 |
| 企业信息 | 人工抽查 `evidence/`、`artifacts/`、`docs/` 与截图 | 仅包含已授权测试租户的界面证据：组织显示名「美霖创服」、测试应用名「机械租赁项目管理」、服务地址 `https://zc.quanlianbao.cn`；无客户名单、业务单据数据、员工个人信息 |
| 签名口令说明 | `keystore/README.md` | 仅记录自签名内部测试证书（`internal-test.jks`，未入库）的默认口令 `android`；非生产签名密钥。生产签名（公司密钥）不纳入本仓库 |
| 第三方资料 | `docs/research/eteams/`、`docs/research/cloudpivot/`、`evidence/audit/*/classes.dex` | 内部技术调研与自有构建 APK 的静态审计产物（`classes.dex` 与自建 APK 一致），仅限私有仓库内部使用 |
| 大文件 | `git ls-tree -r -l` | 最大文件 8.8 MB（`evidence/audit/v0.*/classes.dex`），远低于 GitHub 100 MB 限制；仓库 pack 约 53.8 MB |

## 2. `.gitignore` 加固

在原有规则（`.gradle/`、`build/`、`local.properties`、`*.apk`、`*.aab`、`*.jks`、`*.keystore`、`local.env`、`node_modules/`）基础上新增：

- 构建/缓存/临时产物：`.kotlin/`、`out/`、`app/release/`、`app/debug/`、`scripts/build/`、`*.hprof`、`*.class`、`*.tmp`、`*.bak`、`*.swp`、`*~`、`__pycache__/`、`*.pyc`、`.vscode/`、`artifacts/**/tmp/`
- 凭据/签名：`.env`、`.env.*`、`*.p12`、`*.pfx`、`*.pem`、`*.key`、`*.cer`、`*.der`、`*.mobileprovision`、`.netrc`、`.git-credentials`、`**/keystore/*.jks`、`**/keystore/*.keystore`
- 审计中间产物：`*.dex`（保留已归档的 `evidence/audit/*/classes.dex`）
- 发布二进制：`release/*.apk`、`release/*.aab`（正式 APK 走 GitHub Releases）

> 注意：`.gitignore` 不能清除已进入历史的内容；本次审计确认历史中无需清除的敏感文件，故**不改写历史、不 force push**，保留 `b1837d4` 及之后全部安全提交的原始 SHA。

## 3. 远程同步记录

- `origin`：`https://github.com/Jiusheng01/CloudPivot.git`（仓库为空且 Private，满足条件后才添加）
- 推送内容（普通 push，禁止 force）：
  - `master` → `refs/heads/master`（`b1837d4`，v0.3.0 原始稳定分支）
  - `feature/cloudpivot-native-evolution` → 同名远程分支（`81c0abd` 及后续提交）
  - `cloudpivot-v0.3.0-baseline` → 同名 Tag（指向 `b1837d4`）
  - 未推送 `backup/v0.2.0-snapshot`（已回退的 v0.2.0 快照不出现在远程；仅保留在本地备份分支）
- 验证：`git ls-remote origin` 与 GitHub API 逐项比对分支/Tag 的 Commit SHA 与本地一致。

## 4. 后续自动同步机制（约定）

1. 每完成一个独立开发任务：改代码 → 构建 → 安装/回归测试 → 同参数复测 → `docs/PROGRESS.md` 更新 → 单次 Commit → Push 当前分支。
2. `docs/PROGRESS.md` 是进度唯一入口；`docs/test-report.md`、`docs/testing/PERFORMANCE-BASELINE.md`、`docs/audit/*`、架构文档随任务同步更新。
3. 重大功能通过 Pull Request 合入（feature → master），不本地直接合并、不 force push、不改写已推送历史。
4. 正式 APK 通过 GitHub Releases 管理并附 SHA256，不提交 APK 到源码目录；`release/` 仅保留说明与校验文本。
5. 不提交凭据、Token、Cookie、签名文件、原始业务数据；截图/日志仅保留已授权的界面证据，不做未脱敏的业务数据上传。
6. 远程仓库保持 Private；如需公开，必须先做独立的脱敏清理（重写历史并更换仓库）。

## 5. 待办（后续 P1 及以后）

- P1 首项：`MainActivity.kt` F-02 `saveBase64` 主线程解码/写盘 + 先校验大小再解码。
- 其次 F-01 桥接来源隔离、F-04 `onDestroy` 清理、F-03 滚动高频繁 UI 写入、F-08 Cookie 同步调用。

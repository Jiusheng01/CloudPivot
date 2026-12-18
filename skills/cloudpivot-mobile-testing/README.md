# cloudpivot-mobile-testing

本项目自建的移动端测试技能，供后续回归与云枢升级兼容性验证复用。

## 目录

```
skills/cloudpivot-mobile-testing/
├── SKILL.md                  # 技能说明（WorkBuddy Skill 格式）
├── README.md
├── scripts/
│   ├── api-smoke.mjs         # 与 ../../scripts/testing/api-smoke.mjs 相同的副本
│   ├── h5-smoke.mjs          # 与 ../../scripts/testing/h5-smoke.mjs 相同的副本
│   └── adb-device-test.sh    # 与 ../../scripts/testing/adb-device-test.sh 相同的副本
├── references/
│   └── selectors.md
└── testcases/
    └── business-flow.md
```

## 运行前准备

```bash
# 项目根目录
npm install                 # 安装 playwright-core（仅测试用）
export BROWSER_PATH="C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe"   # 可选，默认即此路径
# 有有效测试账号时（不要写入任何文件）
export TEST_USER=... TEST_PWD=...
node scripts/testing/api-smoke.mjs
node scripts/testing/h5-smoke.mjs
ADB=/d/android-dev/sdk/platform-tools/adb.exe bash scripts/testing/adb-device-test.sh
```

## 产物

- `evidence/screenshots/`：H5 截图、Android 截图（若设备可用）
- `evidence/logs/`：Logcat 摘要
- `evidence/test-results/`：`api-smoke-result.json`、`h5-smoke-result.json`、`device-test.txt`

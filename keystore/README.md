# 签名证书说明

- `internal-test.jks`：**仅用于内部测试**的自签名证书（别名 `internal`，默认口令 `android`，可通过环境变量 `KEYSTORE_PASSWORD` / `KEY_ALIAS` 覆盖）。
- 该文件已被 `.gitignore` 排除，不提交到 Git；可用 `scripts/setup/gen-keystore.sh` 重新生成。
- 使用不同证书重新构建的 APK 不能覆盖安装旧版本（需先卸载），因此本目录保留当前 release APK 对应的 `internal-test.jks` 以便后续内部升级。
- 正式发布签名（公司密钥）、应用市场发布与全员分发不在本阶段授权范围。

#!/usr/bin/env bash
# 生成内部测试签名证书（若不存在）。发布签名应由公司正式密钥替换，不属于本阶段范围。
# 用法：./scripts/setup/gen-keystore.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
KS="$ROOT/keystore/internal-test.jks"
if [ -f "$KS" ]; then
  echo "已存在: $KS"
  exit 0
fi
mkdir -p "$ROOT/keystore"
PASS="${KEYSTORE_PASSWORD:-android}"
keytool -genkeypair -v -keystore "$KS" -alias "${KEY_ALIAS:-internal}" \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "$PASS" -keypass "$PASS" \
  -dname "CN=Quanlian Office Internal Test, OU=Internal, O=Quanlian, L=Beijing, ST=Beijing, C=CN"
echo "已生成内部测试证书: $KS（默认口令仅用于内部测试，可通过 KEYSTORE_PASSWORD 覆盖）"

#!/bin/bash
# No network, credentials, portal changes or Apple upload. Signing uses existing local identities.
set -euo pipefail
cd "$(dirname "$0")/.."
mode="${1:-simulator}"; shift || true
if [[ "$(uname -s)" != Darwin ]] || ! command -v xcodebuild >/dev/null; then
  echo "需要 macOS 和完整 Xcode（含 iOS SDK）；本脚本不生成伪 IPA。" >&2
  exit 69
fi
out="$(pwd)/output"; mkdir -p "$out"
testbin="$(mktemp -d "$out/policy.XXXXXX")"
trap 'rm -f "$testbin/tests"; rmdir "$testbin" || true' EXIT
xcrun --sdk macosx swiftc CloudPivot/Origin.swift Tests/main.swift -o "$testbin/tests"
"$testbin/tests"
base=(-project CloudPivot.xcodeproj -scheme CloudPivot -derivedDataPath "$out/DerivedData" COMPILER_INDEX_STORE_ENABLE=NO)
case "$mode" in
  simulator)
    xcodebuild "${base[@]}" -configuration Debug -destination 'generic/platform=iOS Simulator' build CODE_SIGNING_ALLOWED=NO
    echo "$out/DerivedData/Build/Products/Debug-iphonesimulator/CloudPivot.app（仅模拟器，非 IPA）"
    ;;
  smoke)
    device="${1:?请先启动一个 iPhone 模拟器，再传入其 UDID（xcrun simctl list devices booted）}"
    xcodebuild "${base[@]}" -configuration Debug -destination "platform=iOS Simulator,id=$device" build CODE_SIGNING_ALLOWED=NO
    xcrun simctl install "$device" "$out/DerivedData/Build/Products/Debug-iphonesimulator/CloudPivot.app"
    xcrun simctl launch "$device" com.quanlian.cloudpivot.ios.pilot --offline-smoke
    echo "模拟器应显示「离线自检」。此模式不连接业务系统。";;
  archive)
    : "${TEAM_ID:?需已获授权的 Apple Team ID}" "${BUNDLE_ID:?需已注册且与签名匹配的 Bundle ID}"
    archive="$out/CloudPivot-$(date +%Y%m%d-%H%M%S).xcarchive"
    xcodebuild "${base[@]}" -configuration Release -destination 'generic/platform=iOS' -archivePath "$archive" DEVELOPMENT_TEAM="$TEAM_ID" PRODUCT_BUNDLE_IDENTIFIER="$BUNDLE_ID" archive
    echo "已创建本地归档：$archive；尚未导出 IPA。";;
  export)
    archive="${1:?传入上一步的 .xcarchive 路径}"; options="${2:?传入此团队通过 Xcode 生成的 ExportOptions.plist 路径}"
    # Only device-installable local exports; do not allow App Store Connect uploads via this script.
    method=$(/usr/libexec/PlistBuddy -c 'Print :method' "$options")
    dest=$(/usr/libexec/PlistBuddy -c 'Print :destination' "$options" 2>/dev/null || echo export)
    case "$method" in release-testing|debugging|ad-hoc|development) ;; *) echo "请选注册设备的本地测试导出类型，不会上传 Apple。"; exit 2;; esac
    [[ "$dest" == export ]] || { echo "拒绝非本地导出。"; exit 2; }
    folder="$out/ipa-$(date +%Y%m%d-%H%M%S)"
    xcodebuild -exportArchive -archivePath "$archive" -exportPath "$folder" -exportOptionsPlist "$options"
    find "$folder" -maxdepth 1 -type f -name '*.ipa' -print
    ;;
  *) echo "用法：bash scripts/build.sh simulator | smoke <模拟器UDID> | archive | export <归档> <导出配置>"; exit 2;;
esac

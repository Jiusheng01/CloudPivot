#!/usr/bin/env bash
# Android 设备 / 模拟器自动化冒烟测试（ADB）。
# 用法：ADB=/path/to/adb APK=release/cloudpivot-mobile-v0.1.0.apk ./scripts/testing/adb-device-test.sh
# 产物：evidence/screenshots/*.png、evidence/logs/*.log、evidence/test-results/device-test.txt
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ADB="${ADB:-adb}"
APK="${APK:-$ROOT/release/cloudpivot-mobile-v0.1.0.apk}"
PKG="${PKG:-com.quanlian.office}"
SHOTS="$ROOT/evidence/screenshots"
LOGS="$ROOT/evidence/logs"
RES="$ROOT/evidence/test-results"
mkdir -p "$SHOTS" "$LOGS" "$RES"
REPORT="$RES/device-test.txt"
: > "$REPORT"
say() { echo "$@" | tee -a "$REPORT"; }

say "== Android 设备测试 $(date '+%Y-%m-%d %H:%M:%S') =="
say "ADB: $ADB"
"$ADB" start-server >/dev/null 2>&1 || true
DEVICES=$("$ADB" devices | awk 'NR>1 && $2=="device" {print $1}')
if [ -z "$DEVICES" ]; then
  say "RESULT: NO_DEVICE — 未检测到已授权的 Android 设备或运行中的模拟器，设备测试未执行。"
  exit 2
fi
SERIAL=$(echo "$DEVICES" | head -1)
say "设备: $SERIAL"
"$ADB" -s "$SERIAL" shell getprop ro.build.version.release | tee -a "$REPORT" >/dev/null
say "Android 版本: $("$ADB" -s "$SERIAL" shell getprop ro.build.version.release | tr -d '\r')"
say "机型: $("$ADB" -s "$SERIAL" shell getprop ro.product.model | tr -d '\r')"

if [ ! -f "$APK" ]; then say "RESULT: FAIL — 未找到 APK: $APK"; exit 1; fi

say "[1] 安装 APK"
"$ADB" -s "$SERIAL" install -r "$APK" 2>&1 | tee -a "$REPORT" | tail -2

say "[2] 清空日志并启动 APP"
"$ADB" -s "$SERIAL" logcat -c
"$ADB" -s "$SERIAL" shell am start -W -n "$PKG/.SplashActivity" 2>&1 | tee -a "$REPORT" | grep -E "Status|TotalTime|Error" || true
sleep 12

say "[3] 截图（启动后）"
"$ADB" -s "$SERIAL" exec-out screencap -p > "$SHOTS/android-01-launch.png"

say "[4] 当前前台 Activity"
"$ADB" -s "$SERIAL" shell dumpsys activity activities 2>/dev/null | grep -E "mResumedActivity|topResumedActivity" | head -2 | tee -a "$REPORT"

say "[5] 返回键测试"
"$ADB" -s "$SERIAL" shell input keyevent 4
sleep 1
"$ADB" -s "$SERIAL" shell input keyevent 4
sleep 1
"$ADB" -s "$SERIAL" shell dumpsys activity activities 2>/dev/null | grep -E "mResumedActivity|topResumedActivity" | head -1 | tee -a "$REPORT"

say "[6] 重新启动并采集日志"
"$ADB" -s "$SERIAL" shell am start -n "$PKG/.SplashActivity" >/dev/null 2>&1
sleep 8
"$ADB" -s "$SERIAL" exec-out screencap -p > "$SHOTS/android-02-relaunch.png"
"$ADB" -s "$SERIAL" logcat -d -v time 2>/dev/null | grep -E "AndroidRuntime|FATAL|QuanlianOffice|chromium|WebView" | tail -60 > "$LOGS/logcat-launch.log"
say "[7] 日志摘要（最后 10 行）"
tail -10 "$LOGS/logcat-launch.log" | tee -a "$REPORT"
say "RESULT: DONE — 截图见 evidence/screenshots/android-*.png，日志见 evidence/logs/logcat-launch.log"

#!/usr/bin/env bash
# 开发环境准备脚本（说明性 + 可执行，按需修改路径）。
# 本脚本只安装本地构建工具，不触碰任何云枢生产服务器。
set -euo pipefail

DEV_ROOT="${DEV_ROOT:-D:/android-dev}"
JDK_DIR="${JDK_DIR:-$DEV_ROOT/jdk}"
SDK_DIR="${SDK_DIR:-$DEV_ROOT/sdk}"
GRADLE_DIR="${GRADLE_DIR:-$DEV_ROOT/gradle}"
DL_DIR="${DL_DIR:-$DEV_ROOT/dl}"

echo "== 1. 目录 =="
mkdir -p "$JDK_DIR" "$SDK_DIR" "$GRADLE_DIR" "$DL_DIR"

if [ ! -x "$JDK_DIR/jdk17.0.21_1/bin/java" ] && [ ! -f "$JDK_DIR/jdk17.0.21_1/bin/java.exe" ]; then
  echo "== 2. 下载 JDK 17 (Amazon Corretto) =="
  curl -L --retry 3 -o "$DL_DIR/jdk17.zip" "https://corretto.aws/downloads/latest/amazon-corretto-17-x64-windows-jdk.zip"
  python -c "import zipfile,sys; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])" "$DL_DIR/jdk17.zip" "$JDK_DIR"
fi

if [ ! -d "$SDK_DIR/platforms/android-34" ]; then
  echo "== 3. 下载 Android 命令行工具 =="
  curl -L --retry 3 -o "$DL_DIR/cmdline-tools.zip" "https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"
  mkdir -p "$SDK_DIR/cmdline-tools"
  python -c "import zipfile,sys; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])" "$DL_DIR/cmdline-tools.zip" "$SDK_DIR/cmdline-tools-tmp"
  rm -rf "$SDK_DIR/latest"; mv "$SDK_DIR/cmdline-tools-tmp/cmdline-tools" "$SDK_DIR/latest"; rm -rf "$SDK_DIR/cmdline-tools-tmp"
fi

export JAVA_HOME="$JDK_DIR/jdk17.0.21_1"
export PATH="$JAVA_HOME/bin:$PATH"
echo "== 4. 接受许可并安装 SDK 组件 =="
yes | "$SDK_DIR/latest/bin/sdkmanager.bat" --sdk_root="$SDK_DIR" --licenses >/dev/null 2>&1 || true
"$SDK_DIR/latest/bin/sdkmanager.bat" --sdk_root="$SDK_DIR" "platform-tools" "platforms;android-34" "build-tools;34.0.0"

if [ ! -d "$GRADLE_DIR/gradle-8.7" ]; then
  echo "== 5. 下载 Gradle 8.7 =="
  curl -L --retry 3 -o "$DL_DIR/gradle.zip" "https://mirrors.cloud.tencent.com/gradle/gradle-8.7-bin.zip"
  python -c "import zipfile,sys; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])" "$DL_DIR/gradle.zip" "$GRADLE_DIR"
fi

echo "== 完成 =="
echo "JAVA_HOME=$JDK_DIR/jdk17.0.21_1"
echo "ANDROID_HOME=$SDK_DIR"
echo "GRADLE=$GRADLE_DIR/gradle-8.7/bin/gradle"

#!/bin/bash
# 下载构建所需依赖到 tools/
#   android.jar      Android SDK Platform 35（编译 + d8）
#   android-old.jar  旧版 android.jar（给老版本 aapt 解析资源表用）
#   xposed-api.jar   Xposed API 82（仅编译期使用，不打进 APK）
#   r8.jar           提供 d8 编译器
#
# 另需本机已安装：JDK 17+、aapt、zipalign、apksigner、keytool、curl、unzip、python3
set -euo pipefail

BASE="$(cd "$(dirname "$0")" && pwd)"
T="$BASE/tools"
mkdir -p "$T/sdk"

echo "[1/4] Android SDK Platform 35"
curl -fL -o "$T/platform.zip" https://dl.google.com/android/repository/platform-35_r02.zip
unzip -q -o "$T/platform.zip" -d "$T/sdk"
rm -f "$T/platform.zip"

echo "[2/4] android-old.jar (aapt)"
curl -fL -o "$T/android-old.jar" \
  https://maven.aliyun.com/repository/public/com/google/android/android/4.1.1.4/android-4.1.1.4.jar

echo "[3/4] xposed-api.jar"
curl -fL -o "$T/xposed-api.jar" \
  https://maven.aliyun.com/repository/public/de/robv/android/xposed/api/82/api-82.jar

echo "[4/4] r8.jar (d8)"
curl -fL -o "$T/r8.jar" \
  https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.2.42/r8-8.2.42.jar

ls -la "$T"
echo "完成，接着运行 ./build.sh"

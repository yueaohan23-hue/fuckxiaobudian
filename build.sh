#!/bin/bash
# 手工构建 Xposed 模块 APK：javac -> d8 -> aapt -> zipalign -> apksigner
# 依赖由 ./setup-tools.sh 下载到 tools/
set -euo pipefail

BASE="$(cd "$(dirname "$0")" && pwd)"
T="$BASE/tools"
AJ="$T/sdk/android-35/android.jar"
OUT="$BASE/build"
DIST="$BASE/out"
KEYSTORE="$T/keystore.jks"

for required in "$AJ" "$T/android-old.jar" "$T/xposed-api.jar" "$T/r8.jar"; do
    if [ ! -f "$required" ]; then
        echo "缺少依赖：$required，请先运行 ./setup-tools.sh" >&2
        exit 1
    fi
done

rm -rf "$OUT" "$DIST"
mkdir -p "$OUT/classes" "$OUT/dex" "$DIST"

echo "[1/5] javac"
find "$BASE/src" -name '*.java' > "$OUT/sources.txt"
javac -encoding UTF-8 -source 8 -target 8 -nowarn \
    -cp "$AJ:$T/xposed-api.jar" \
    -d "$OUT/classes" @"$OUT/sources.txt"

echo "[2/5] d8"
(cd "$OUT/classes" && jar cf "$OUT/classes.jar" .)
java -cp "$T/r8.jar" com.android.tools.r8.D8 \
    --min-api 21 --lib "$AJ" --classpath "$T/xposed-api.jar" \
    --output "$OUT/dex" "$OUT/classes.jar"

echo "[3/5] aapt"
aapt package -f \
    -M "$BASE/AndroidManifest.xml" \
    -S "$BASE/res" \
    -A "$BASE/assets" \
    -I "$T/android-old.jar" \
    -F "$OUT/unsigned.apk"

python3 - "$OUT/unsigned.apk" "$OUT/dex/classes.dex" <<'PY'
import sys, zipfile, shutil
apk, dex = sys.argv[1], sys.argv[2]
tmp = apk + '.tmp'
with zipfile.ZipFile(apk) as src, zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED) as dst:
    for item in src.infolist():
        if item.filename == 'classes.dex':
            continue
        dst.writestr(item, src.read(item.filename))
    dst.write(dex, 'classes.dex')
shutil.move(tmp, apk)
PY

echo "[4/5] zipalign"
zipalign -f 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

echo "[5/5] sign"
if [ ! -f "$KEYSTORE" ]; then
    echo "生成调试签名密钥 $KEYSTORE（正式发布请换成自己的）"
    keytool -genkeypair -keystore "$KEYSTORE" -storepass android -keypass android \
        -alias key -keyalg RSA -keysize 2048 -validity 10000 \
        -dname "CN=module, OU=module, O=module, L=na, S=na, C=CN" >/dev/null 2>&1
fi
apksigner sign \
    --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
    --v1-signing-enabled true --v2-signing-enabled true --v3-signing-enabled true \
    --out "$DIST/XbudAdKiller-2.0.apk" "$OUT/aligned.apk"

apksigner verify --print-certs "$DIST/XbudAdKiller-2.0.apk" | head -3
ls -la "$DIST"

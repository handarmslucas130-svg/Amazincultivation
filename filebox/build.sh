#!/usr/bin/env bash
# Builds and signs the FileBox debug APK with the SDK tools directly (no Gradle).
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
WORKSPACE="$(cd "$ROOT/.." && pwd)"
SDK="$WORKSPACE/tools/android-sdk"
BT="$SDK/build-tools/35.0.0"
JAR="$SDK/platforms/android-35/android.jar"
JAVA_HOME="${JAVA_HOME:-$WORKSPACE/tools/jdk}"
export PATH="$JAVA_HOME/bin:$PATH"

OUT="$ROOT/build"
APK_UNSIGNED="$OUT/filebox-unsigned.apk"
APK_ALIGNED="$OUT/filebox-aligned.apk"
APK_FINAL="$OUT/FileBox-1.1-debug.apk"
KEYSTORE="$ROOT/debug.keystore"

rm -rf "$OUT" "$ROOT/gen" "$ROOT/res-compiled.zip"
mkdir -p "$OUT" "$ROOT/gen" "$OUT/classes" "$OUT/dex"

echo "[1/7] compiling resources"
"$BT/aapt2" compile --dir "$ROOT/res" -o "$ROOT/res-compiled.zip"

echo "[2/7] linking resources"
"$BT/aapt2" link \
  -o "$APK_UNSIGNED" \
  -I "$JAR" \
  --manifest "$ROOT/AndroidManifest.xml" \
  -R "$ROOT/res-compiled.zip" \
  --auto-add-overlay \
  --java "$ROOT/gen" \
  --min-sdk-version 24 \
  --target-sdk-version 35 \
  --version-code 2 --version-name 1.1

echo "[3/7] compiling Java"
find "$ROOT/src" "$ROOT/gen" -name '*.java' > "$OUT/sources.txt"
javac -source 11 -target 11 -nowarn -encoding UTF-8 \
  -classpath "$JAR" \
  -d "$OUT/classes" \
  @"$OUT/sources.txt"

echo "[4/7] dexing"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --lib "$JAR" --min-api 24 --release \
  --output "$OUT/dex" @"$OUT/classes.txt"

echo "[5/7] packaging"
cp "$APK_UNSIGNED" "$APK_ALIGNED"
(cd "$OUT/dex" && zip -q -u "$APK_ALIGNED" classes.dex)
"$BT/zipalign" -f 4 "$APK_ALIGNED" "$OUT/filebox-zipaligned.apk"

if [ ! -f "$KEYSTORE" ]; then
  echo "[6/7] creating debug keystore"
  keytool -genkeypair -keystore "$KEYSTORE" -alias debug \
    -storepass android -keypass android \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=FileBox Debug,O=FileBox,C=BR" >/dev/null 2>&1
else
  echo "[6/7] reusing debug keystore"
fi

echo "[7/7] signing"
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android --key-pass pass:android \
  --ks-key-alias debug --min-sdk-version 24 \
  --out "$APK_FINAL" "$OUT/filebox-zipaligned.apk"
"$BT/apksigner" verify --print-certs "$APK_FINAL" | head -4

echo
echo "APK: $APK_FINAL"
ls -lh "$APK_FINAL"

#!/usr/bin/env bash
# بناء ندير الأصلي: aapt2 + javac + d8 + zipalign + apksigner (بدون Gradle)
set -euo pipefail
cd "$(dirname "$0")"
ulimit -v unlimited 2>/dev/null || true

JAVA_HOME="${JAVA_HOME:-/scratch/work/jdk-17.0.13+11}"
SDK="${ANDROID_HOME:-/scratch/work/sdk}"
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
export PATH="$JAVA_HOME/bin:$PATH"

for f in "$BT/aapt2" "$BT/zipalign" "$BT/apksigner" "$BT/lib/d8.jar" "$PLATFORM"; do
  [ -e "$f" ] || { echo "مكوّن ناقص: $f" >&2; exit 1; }
done

rm -rf build
mkdir -p build/gen build/classes build/dex keys

echo "[1/6] تصريف الموارد"
"$BT/aapt2" compile --dir res -o build/res.zip

echo "[2/6] ربط الموارد"
"$BT/aapt2" link -o build/base.apk \
  -I "$PLATFORM" \
  --manifest AndroidManifest.xml \
  build/res.zip \
  --java build/gen \
  -A assets \
  --min-sdk-version 23 --target-sdk-version 34 \
  --version-code 113 --version-name 2.4.9

echo "[3/6] تصريف جافا"
find src build/gen -name '*.java' > build/sources.txt
javac -J-Xmx700m -J-XX:MaxMetaspaceSize=300m -nowarn -source 8 -target 8 \
  -bootclasspath "$PLATFORM" -encoding UTF-8 \
  -d build/classes @build/sources.txt > build/javac.log 2>&1 || { grep -v 'bootstrap class path' build/javac.log; exit 1; }

echo "[4/6] إنشاء dex"
find build/classes -name '*.class' > build/classes.txt
java -Xmx700m -XX:MaxMetaspaceSize=300m -cp "$BT/lib/d8.jar" com.android.tools.r8.D8 \
  --release --min-api 23 --lib "$PLATFORM" --output build/dex @build/classes.txt

echo "[5/6] التجميع"
cp build/base.apk build/unsigned.apk
(cd build/dex && zip -q -X ../unsigned.apk classes.dex)
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk

echo "[6/6] التوقيع"
KS="${NADIR_KEYSTORE:-keys/nadir-native.jks}"
ALIAS="${NADIR_KEY_ALIAS:-nadir}"
PASS="${NADIR_KEY_PASSWORD:-nadir2026}"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass "$PASS" -keypass "$PASS" -alias "$ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Nadir Native' >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$PASS" --key-pass "pass:$PASS" \
  --ks-key-alias "$ALIAS" --out build/NadirNative.apk build/aligned.apk
"$BT/apksigner" verify --print-certs build/NadirNative.apk | head -5
ls -la build/NadirNative.apk
echo "تم: build/NadirNative.apk"

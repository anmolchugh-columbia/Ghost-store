#!/bin/sh
# Build with a JDK 17+ and official Android SDK platform/build-tools 35.
set -eu
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Set ANDROID_JAR to platforms/android-35/android.jar}"
: "${BUILD_TOOLS:?Set BUILD_TOOLS to Android SDK build-tools/35.0.0}"
: "${KEYSTORE:?Set KEYSTORE to the private release keystore}"
: "${STORE_PASSWORD:?Set STORE_PASSWORD (never commit it)}"
export STORE_PASSWORD
rm -rf build
mkdir -p build/classes build/dex
"$BUILD_TOOLS/aapt" package -f -M AndroidManifest.xml -S res -A assets -I "$ANDROID_JAR" -F build/resources.apk
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$ANDROID_JAR:$BUILD_TOOLS/core-lambda-stubs.jar" -d build/classes src/com/anmol/blacklinerally/*.java
jar cf build/classes.jar -C build/classes .
"$BUILD_TOOLS/d8" --release --min-api 23 --lib "$ANDROID_JAR" --output build/dex build/classes.jar
cp build/resources.apk build/unsigned.apk
(cd build/dex && zip -q ../unsigned.apk classes*.dex)
"$BUILD_TOOLS/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk
"$BUILD_TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-key-alias blackline-rally --ks-pass env:STORE_PASSWORD --key-pass env:STORE_PASSWORD --out build/blackline-rally-v1.apk build/aligned.apk
"$BUILD_TOOLS/apksigner" verify --verbose build/blackline-rally-v1.apk

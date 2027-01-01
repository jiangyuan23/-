#!/bin/bash
set -e
export JAVA_HOME="$HOME/workspace/tools/jdk17"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="$HOME/workspace/tools/android-sdk"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
APP="$HOME/workspace/tools/dao-shu-ri-android"
OUT="$APP/build"
rm -rf "$OUT"
mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/gen"
# Link manifest/resources first (generates R.java)
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/res.zip"
"$BT/aapt2" link -o "$OUT/app-unsigned.apk" -I "$ANDROID_JAR" \
  --manifest "$APP/AndroidManifest.xml" --java "$OUT/gen" "$OUT/res.zip" \
  --min-sdk-version 24 --target-sdk-version 34 --version-code 67 --version-name 8.10
# Compile Java (no third-party deps)
javac -encoding UTF-8 -source 8 -target 8 -bootclasspath "$ANDROID_JAR" -d "$OUT/classes" \
  $(find "$APP/src" "$OUT/gen" -name '*.java')
# Dex
"$BT/d8" --lib "$ANDROID_JAR" --min-api 24 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
# Add dex
cd "$OUT/dex" && zip -q "$OUT/app-unsigned.apk" classes.dex
# Align
"$BT/zipalign" -f 4 "$OUT/app-unsigned.apk" "$OUT/app-aligned.apk"
# Debug keystore
KS="$APP/debug.keystore"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -keystore "$KS" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US"
fi
mkdir -p "$HOME/workspace/your_files"
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
  --out "$HOME/workspace/your_files/dao-shu-ri.apk" "$OUT/app-aligned.apk"
echo "BUILD_OK"
ls -lh "$HOME/workspace/your_files/dao-shu-ri.apk"
"$BT/aapt" dump badging "$HOME/workspace/your_files/dao-shu-ri.apk"
"$BT/apksigner" verify --verbose "$HOME/workspace/your_files/dao-shu-ri.apk"

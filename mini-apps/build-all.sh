#!/bin/bash
set -e
export JAVA_HOME="$HOME/workspace/tools/jdk17"
export PATH="$JAVA_HOME/bin:$PATH"
SDK="$HOME/workspace/tools/android-sdk"
BT="$SDK/build-tools/34.0.0"
ANDROID_JAR="$SDK/platforms/android-34/android.jar"
KS="$HOME/workspace/tools/dao-shu-ri-android/debug.keystore"
mkdir -p "$HOME/workspace/your_files"
for APP in "$HOME"/workspace/tools/mini-apps/dong-*; do
  NAME=$(basename "$APP")
  OUT="$APP/build"
  rm -rf "$OUT"; mkdir -p "$OUT/classes" "$OUT/dex" "$OUT/gen"
  "$BT/aapt2" compile --dir "$APP/res" -o "$OUT/res.zip"
  "$BT/aapt2" link -o "$OUT/app-unsigned.apk" -I "$ANDROID_JAR" \
    --manifest "$APP/AndroidManifest.xml" --java "$OUT/gen" "$OUT/res.zip" \
    --min-sdk-version 24 --target-sdk-version 34 --version-code 1 --version-name 1.0
  javac -encoding UTF-8 -source 8 -target 8 -cp "$ANDROID_JAR" -d "$OUT/classes" \
    $(find "$APP/src" "$OUT/gen" -name '*.java')
  "$BT/d8" --lib "$ANDROID_JAR" --min-api 24 --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
  (cd "$OUT/dex" && zip -q "$OUT/app-unsigned.apk" classes.dex)
  "$BT/zipalign" -f 4 "$OUT/app-unsigned.apk" "$OUT/app-aligned.apk"
  "$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --key-pass pass:android \
    --out "$HOME/workspace/your_files/$NAME.apk" "$OUT/app-aligned.apk"
  echo "== $NAME"
  "$BT/aapt" dump badging "$HOME/workspace/your_files/$NAME.apk" | head -n 2
  "$BT/apksigner" verify "$HOME/workspace/your_files/$NAME.apk" && echo "SIGN_OK $NAME"
  ls -lh "$HOME/workspace/your_files/$NAME.apk"
done
echo ALL_MINI_OK

#!/bin/bash
# Builds the Game Box launcher APK (no Gradle). Does NOT touch the TV box.
# Usage: bash ~/onnGame/build-launcher.sh
LOG="$HOME/onnGame/build-launcher.log"
{
  set -e
  export JAVA_HOME="$(/usr/libexec/java_home -v 17)"
  export PATH="$JAVA_HOME/bin:$PATH"
  SDK="$HOME/Library/Android/sdk"
  BT="$SDK/build-tools/36.0.0"
  PLATFORM="$SDK/platforms/android-36/android.jar"
  KS="$HOME/.android/debug.keystore"
  cd "$HOME/onnGame/launcher"
  B=build
  rm -rf "$B" && mkdir -p "$B/classes"
  "$BT/aapt2" compile --dir res -o "$B/res.zip"
  "$BT/aapt2" link -I "$PLATFORM" --manifest AndroidManifest.xml -o "$B/app.unsigned.apk" "$B/res.zip"
  javac --release 8 -Xlint:-options -encoding UTF-8 -classpath "$PLATFORM" -d "$B/classes" $(find src -name '*.java')
  "$BT/d8" --release --min-api 29 --lib "$PLATFORM" --output "$B" $(find "$B/classes" -name '*.class')
  (cd "$B" && zip -q app.unsigned.apk classes.dex)
  "$BT/zipalign" -f -p 4 "$B/app.unsigned.apk" "$B/app.aligned.apk"
  "$BT/apksigner" sign --ks "$KS" --ks-pass pass:android --ks-key-alias androiddebugkey \
    --key-pass pass:android --out "$B/gamebox.apk" "$B/app.aligned.apk"
  mkdir -p "$HOME/onnGame/apks"
  cp "$B/gamebox.apk" "$HOME/onnGame/apks/gamebox.apk"
  ls -lh "$HOME/onnGame/apks/gamebox.apk"
  echo "OK"
} 2>&1 | tee "$LOG"

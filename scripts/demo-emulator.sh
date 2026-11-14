#!/usr/bin/env bash
# Runs the app on an Android emulator (no physical device needed) with a visible window.
# Needs: JDK 17, Android SDK with cmdline-tools, emulator and an arm64/x86_64 system image.
#   ANDROID_HOME   SDK root (default: /opt/homebrew/share/android-commandlinetools)
#   JAVA_HOME      JDK 17
#   AVD_NAME       default: pc35
set -euo pipefail
cd "$(dirname "$0")/.."
export ANDROID_HOME="${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}"
AVD="${AVD_NAME:-pc35}"
ADB="$ANDROID_HOME/platform-tools/adb"
ARCH="$(uname -m | sed 's/arm64/arm64-v8a/;s/x86_64/x86_64/')"
IMG="system-images;android-35;google_apis;$ARCH"

if ! "$ANDROID_HOME/emulator/emulator" -list-avds | grep -qx "$AVD"; then
  yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "emulator" "platform-tools" "$IMG"
  echo no | "$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager" create avd -n "$AVD" -k "$IMG" -d pixel_6 --force
fi

./gradlew assembleDebug
if ! "$ADB" devices | grep -q "emulator-.*device$"; then
  nohup "$ANDROID_HOME/emulator/emulator" -avd "$AVD" -no-audio -no-boot-anim -gpu host >/tmp/emulator.log 2>&1 &
  "$ADB" wait-for-device
  until [ "$("$ADB" shell getprop sys.boot_completed | tr -d '\r')" = "1" ]; do sleep 2; done
fi
"$ADB" install -r app/build/outputs/apk/debug/app-debug.apk
"$ADB" shell am start -n com.hackathon.parentalcontrols/.MainActivity
echo "App is running in the emulator window."

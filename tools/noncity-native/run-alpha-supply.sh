#!/usr/bin/env bash
# Disposable offline emulator only. Refuses existing app installs and never clears app data.
set -euo pipefail
[[ $# = 3 && "$1" =~ ^emulator-[0-9]+$ ]] || { echo "Usage: $0 emulator-PORT PRODUCTION_DEBUG.apk DEBUG_KEYSTORE" >&2; exit 2; }
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Set ANDROID_SDK_ROOT}}
src=$(cd "$(dirname "$0")"; pwd)
root=$(cd "$src/../.."; pwd)
serial=$1
apk=$(realpath "$2")
keystore=$(realpath "$3")
bt="$sdk/build-tools/${BUILD_TOOLS_VERSION:-35.0.0}"
j="${JAVA_HOME:?Set JAVA_HOME}/bin"
classes="$root/app/build/intermediates/javac/productionDebug/compileProductionDebugJavaWithJavac/classes"
android="$sdk/platforms/android-36/android.jar"
device(){ "$sdk/platform-tools/adb" -s "$serial" "$@"; }
[[ "$(device shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || exit 2
[[ -z "$(device shell pm path in.gullytycoon.game | tr -d '\r')" ]] || { echo "Refusing to replace an installed game." >&2; exit 2; }
metadata=$("$bt/aapt" dump badging "$apk")
grep -Fq "package: name='in.gullytycoon.game'" <<<"$metadata"
grep -Fxq application-debuggable <<<"$metadata"
device shell settings put global airplane_mode_on 1
device shell am broadcast -a android.intent.action.AIRPLANE_MODE --ez state true >/dev/null
device shell svc wifi disable
[[ "$(device shell settings get global wifi_on | tr -d '\r')" == 0 ]]
[[ "$(device shell settings get global airplane_mode_on | tr -d '\r')" == 1 ]]
routes4=$(device shell ip -4 route show default)
routes6=$(device shell ip -6 route show default)
[[ -z "${routes4//$'\r'/}" && -z "${routes6//$'\r'/}" ]]
work=$(mktemp -d);trap 'rm -rf "$work"' EXIT
mkdir "$work/classes" "$work/dex"
"$j/javac" -source 8 -target 8 -cp "$android:$classes" -d "$work/classes" "$src/AlphaSupplyProbe.java"
mapfile -t files < <(find "$work/classes" -name '*.class')
"$bt/d8" --min-api 24 --lib "$android" --output "$work/dex" "${files[@]}"
"$bt/aapt2" link -I "$android" --manifest "$src/AlphaSupplyAndroidManifest.xml" -o "$work/raw.apk"
(cd "$work/dex" && zip -q "$work/raw.apk" classes.dex)
"$bt/zipalign" -f 4 "$work/raw.apk" "$work/aligned.apk"
"$bt/apksigner" sign --ks "$keystore" --ks-pass pass:android --out "$work/probe.apk" "$work/aligned.apk"
for item in "$apk" "$work/probe.apk"; do
  name="/data/local/tmp/gully-alpha-probe-${item##*/}"
  device push "$item" "$name"
  read -r digest _ < <(sha256sum "$item")
  read -r copied _ < <(device shell sha256sum "$name" | tr -d '\r')
  test "$digest" = "$copied"
  device shell pm install "$name"
  device shell rm "$name"
done
device shell am instrument -w -r in.gullytycoon.game.alphasupplytest/in.bharatempire.game.AlphaSupplyProbe | tee "$work/result.txt"
grep -Fq 'ALPHA_SUPPLY passed' "$work/result.txt"
grep -q 'INSTRUMENTATION_CODE: -1' "$work/result.txt"

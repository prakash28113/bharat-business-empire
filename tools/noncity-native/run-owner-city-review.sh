#!/usr/bin/env bash
# Disposable offline emulator only. Refuses existing app installs and never clears app data.
set -euo pipefail
[[ $# = 3 && "$1" =~ ^emulator-[0-9]+$ ]] || { echo "Usage: $0 emulator-PORT PLAYTEST_QA.apk DEBUG_KEYSTORE" >&2; exit 2; }
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Set ANDROID_SDK_ROOT}}
src=$(cd "$(dirname "$0")"; pwd)
root=$(cd "$src/../.."; pwd)
serial=$1
apk=$(realpath "$2")
keystore=$(realpath "$3")
bt="$sdk/build-tools/${BUILD_TOOLS_VERSION:-35.0.0}"
j="${JAVA_HOME:?Set JAVA_HOME}/bin"
classes="$root/app/build/intermediates/javac/qaDebug/compileQaDebugJavaWithJavac/classes"
android="$sdk/platforms/android-36/android.jar"
device(){ "$sdk/platform-tools/adb" -s "$serial" "$@"; }
[[ "$(device shell getprop ro.kernel.qemu | tr -d '\r')" == 1 ]] || exit 2
[[ -z "$(device shell pm path in.gullytycoon.game.qa.ownerreview23 | tr -d '\r')" ]] || { echo "Refusing to replace an installed game." >&2; exit 2; }
metadata=$("$bt/aapt" dump badging "$apk")
grep -Fq "package: name='in.gullytycoon.game.qa.ownerreview23'" <<<"$metadata"
grep -Fxq application-debuggable <<<"$metadata"
device shell svc wifi disable
device shell svc data disable
[[ "$(device shell settings get global wifi_on | tr -d '\r')" == 0 ]]
routes4=$(device shell ip -4 route show table all)
routes6=$(device shell ip -6 route show table all)
# Check policy routing tables too. Ignore unreachable/prohibit routes.
if grep -qE '^[[:space:]]*default([[:space:]]|$)' <<<"$routes4"$'\n'"$routes6"; then
    echo "A default network route remains; use an offline emulator." >&2
    exit 2
fi
work=$(mktemp -d);trap 'rm -rf "$work"' EXIT
mkdir "$work/classes" "$work/dex"
"$j/javac" -source 8 -target 8 -cp "$android:$classes" -d "$work/classes" "$src/OwnerCityReviewProbe.java"
mapfile -t files < <(find "$work/classes" -name '*.class')
"$bt/d8" --min-api 24 --lib "$android" --output "$work/dex" "${files[@]}"
"$bt/aapt2" link -I "$android" --manifest "$src/OwnerCityReviewAndroidManifest.xml" -o "$work/raw.apk"
(cd "$work/dex" && zip -q "$work/raw.apk" classes.dex)
"$bt/zipalign" -f 4 "$work/raw.apk" "$work/aligned.apk"
"$bt/apksigner" sign --ks "$keystore" --ks-pass pass:android --out "$work/probe.apk" "$work/aligned.apk"
for item in "$apk" "$work/probe.apk"; do
  name="/data/local/tmp/gully-playtest-probe-${item##*/}"
  device push "$item" "$name"
  read -r digest _ < <(sha256sum "$item")
  read -r copied _ < <(device shell sha256sum "$name" | tr -d '\r')
  test "$digest" = "$copied"
  device shell pm install "$name"
  device shell rm "$name"
done
device shell am instrument -w -r in.gullytycoon.game.qa.ownerreview23.playtestprobe/in.bharatempire.game.OwnerCityReviewProbe | tee "$work/result.txt"
for shot in mumbai-home-native hyderabad-home-native;do
 device exec-out run-as in.gullytycoon.game.qa.ownerreview23 cat "files/$shot.png" >"$root/$shot.png" || :
done
grep -Fq 'GULLY_PLAYTEST_FIXES passed' "$work/result.txt"
grep -q 'INSTRUMENTATION_CODE: -1' "$work/result.txt"

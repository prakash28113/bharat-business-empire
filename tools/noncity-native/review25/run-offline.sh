#!/usr/bin/env bash
# Prebooted, disposable Android emulator only; never clear data on a handset.
set -euo pipefail
[[ "${GULLY_DISPOSABLE_QA:-}" == 1 && $# = 3 && "$1" =~ ^emulator-[0-9]+$ ]] ||
  { echo 'Set GULLY_DISPOSABLE_QA=1 and supply emulator-PORT QA25.apk debug.keystore' >&2; exit 2; }
here="$(cd "$(dirname "$0")";pwd)"; root="$(cd "$here/../../..";pwd)"
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Set Android SDK path}}
adb="$sdk/platform-tools/adb";bt="$sdk/build-tools/${BUILD_TOOLS_VERSION:-35.0.0}"
j="${JAVA_HOME:?Set Java home}/bin"; android="$sdk/platforms/android-36/android.jar"
serial=$1;apk=$(realpath "$2");keystore=$(realpath "$3")
target=in.gullytycoon.game.qa.ownerreview25
classes="$root/app/build/intermediates/javac/qaDebug/compileQaDebugJavaWithJavac/classes"
d(){ timeout 180 "$adb" -s "$serial" "$@" </dev/null; }
[[ "$(d shell getprop ro.kernel.qemu|tr -d '\r')" == 1 && "$(d shell getprop sys.boot_completed|tr -d '\r')" == 1 ]]
[[ -z "$(d shell pm path "$target"|tr -d '\r')" && -z "$(d shell pm path in.gullytycoon.game|tr -d '\r')" ]]
metadata=$("$bt/aapt" dump badging "$apk")
grep -Fq "package: name='$target' versionCode='25'" <<<"$metadata"
grep -Fxq application-debuggable <<<"$metadata"
permissions=$("$bt/aapt" dump permissions "$apk")
! grep -q 'android.permission.INTERNET' <<<"$permissions"
d shell svc wifi disable; d shell svc data disable
routes=$( (d shell ip -4 route show table all;d shell ip -6 route show table all) )
! grep -Eq '^default ' <<<"$routes"
d shell settings put system font_scale 1.3
d shell wm size 640x1440; d shell wm density 320
for k in window_animation_scale transition_animation_scale animator_duration_scale;do d shell settings put global "$k" 0;done
d shell input keyevent 82
temp=$(mktemp -d)
proof=${GULLY_QA_LOG_DIR:-$temp}
mkdir -p "$proof"
trap 'rm -rf "$temp"' EXIT
mkdir "$temp/classes" "$temp/dex" "$temp/src"
{
  printf '<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="%s.combined">\n' "$target"
  printf ' <application android:label="Gully offline review" android:debuggable="true"/>\n'
  while read -r name suffix marker;do
    printf ' <instrumentation android:name="in.bharatempire.game.%s" android:targetPackage="%s"/>\n' "$name" "$target"
  done <"$here/checks.list"
  printf '</manifest>\n'
} >"$temp/AndroidManifest.xml"
while read -r name suffix marker;do
  file="$here/../$name.java";if [ -f "$here/$name.java" ]; then file="$here/$name.java"; elif [ -f "$here/../review24/$name.java" ]; then file="$here/../review24/$name.java"; fi
  sed -e "s/in.gullytycoon.game.qa.ownerreview24/$target/g" -e "s/in.gullytycoon.game.qa.ownerreview23/$target/g" -e "s/in.gullytycoon.game.qa.playtestfixes/$target/g" "$file" >"$temp/src/$name.java"
done <"$here/checks.list"
"$j/javac" -source 8 -target 8 -cp "$android:$classes" -d "$temp/classes" "$temp"/src/*.java
mapfile -t class_files < <(find "$temp/classes" -name '*.class')
"$bt/d8" --min-api 24 --lib "$android" --output "$temp/dex" "${class_files[@]}"
"$bt/aapt2" link -I "$android" --manifest "$temp/AndroidManifest.xml" -o "$temp/raw.apk"
(cd "$temp/dex";zip -q "$temp/raw.apk" classes.dex)
"$bt/zipalign" -f 4 "$temp/raw.apk" "$temp/aligned.apk"
"$bt/apksigner" sign --ks "$keystore" --ks-pass pass:android --out "$temp/probe.apk" "$temp/aligned.apk"
d install --no-streaming "$apk"
d install --no-streaming "$temp/probe.apk"
actual=$(d shell pm path "$target"|tr -d '\r')
sha256sum "$apk" | tee "$proof/local-apk-sha.txt"
[[ "$(d shell sha256sum "${actual#package:}"|cut -d' ' -f1)" == "$(sha256sum "$apk"|cut -d' ' -f1)" ]]
failed=0
while read -r name suffix marker;do
  [[ "$(d shell getprop ro.kernel.qemu|tr -d '\r')" == 1 && "$target" == in.gullytycoon.game.qa.ownerreview25 ]]
  d shell pm clear "$target"
  if ! d shell am instrument -w -r "$target.combined/in.bharatempire.game.$name" | tee "$proof/$name.log";then failed=1;continue;fi
  if ! grep -Fq 'INSTRUMENTATION_CODE: -1' "$proof/$name.log";then failed=1;fi
  if [[ "$name" == OwnerMumbaiAuditProbe ]]; then
    d exec-out run-as "$target" cat files/review25-header.png > "$proof/header.png" || true
  fi
done <"$here/checks.list"
exit "$failed"

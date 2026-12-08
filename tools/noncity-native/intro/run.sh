#!/usr/bin/env bash
# Exact APK screen test on a disposable, offline emulator only. No handset or Play account.
set -euo pipefail
[[ "${GULLY_DISPOSABLE_QA:-}" == 1 && $# = 3 && "$1" =~ ^emulator-[0-9]+$ ]]
here="$(cd "$(dirname "$0")" && pwd)"; root="$(cd "$here/../../.." && pwd)"
SDK="${ANDROID_SDK_ROOT:?}"; adb="$SDK/platform-tools/adb"; bt="$SDK/build-tools/${BUILD_TOOLS_VERSION:-35.0.1}"
java="${JAVA_HOME:?}/bin"; android="$SDK/platforms/android-36/android.jar"; serial="$1"; apk="$(realpath "$2")"; key="$(realpath "$3")"
target=in.gullytycoon.game.qa.intro28
d(){ timeout 165 "$adb" -s "$serial" "$@" </dev/null; }
[[ "$(d shell getprop ro.kernel.qemu |tr -d '\r')" == 1 && "$(d shell getprop sys.boot_completed|tr -d '\r')" == 1 ]]
[[ -z "$(d shell pm path in.gullytycoon.game|tr -d '\r')" ]]
if [[ -n "$(d shell pm path "$target" |tr -d '\r')" ]]; then d uninstall "$target"; fi
if [[ -n "$(d shell pm path "$target.native" |tr -d '\r')" ]]; then d uninstall "$target.native"; fi
routes=$( (d shell ip -4 route show table all; d shell ip -6 route show table all) )
! grep -q '^default ' <<<"$routes"
meta="$("$bt/aapt" dump badging "$apk")";grep -Fq "package: name='$target' versionCode='28'" <<<"$meta"
perm="$("$bt/aapt" dump permissions "$apk")";! grep -q android.permission.INTERNET <<<"$perm"
d shell settings put system font_scale 1.3
d shell settings put global animator_duration_scale 1
d shell wm size 640x1440; d shell wm density 320
tmp="$(mktemp -d)";trap 'rm -rf "$tmp"' EXIT
mkdir "$tmp/classes" "$tmp/dex"
classes="$root/app/build/intermediates/javac/qaDebug/compileQaDebugJavaWithJavac/classes"
"$java/javac" -source 8 -target 8 -cp "$android:$classes" -d "$tmp/classes" "$here/IntroReviewProbe.java"
mapfile -t inputs < <(find "$tmp/classes" -name '*.class')
"$bt/d8" --min-api 24 --lib "$android" --output "$tmp/dex" "${inputs[@]}"
cat > "$tmp/AndroidManifest.xml" <<EOF
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="$target.native">
<application android:debuggable="true" android:label="Intro QA"/>
<instrumentation android:name="in.bharatempire.game.IntroReviewProbe" android:targetPackage="$target"/>
</manifest>
EOF
"$bt/aapt2" link -I "$android" --manifest "$tmp/AndroidManifest.xml" -o "$tmp/raw.apk"
(cd "$tmp/dex"; zip -q "$tmp/raw.apk" classes.dex)
"$bt/zipalign" -f 4 "$tmp/raw.apk" "$tmp/aligned.apk"
"$bt/apksigner" sign --ks "$key" --ks-pass pass:android --out "$tmp/probe.apk" "$tmp/aligned.apk"
d install --no-streaming "$apk";d install --no-streaming "$tmp/probe.apk"
actual="$(d shell pm path "$target"|tr -d '\r')"
[[ "$(d shell sha256sum "${actual#package:}"|cut -d' ' -f1)" == "$(sha256sum "$apk"|cut -d' ' -f1)" ]]
d shell am instrument -w -r "$target.native/in.bharatempire.game.IntroReviewProbe" | tee "$tmp/result.log"
grep -q 'GULLY_INTRO_NATIVE passed' "$tmp/result.log"
grep -q 'INSTRUMENTATION_CODE: -1' "$tmp/result.log"

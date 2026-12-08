#!/usr/bin/env bash
# Runs only against a disposable emulator and isolated QA packages.
set -euo pipefail
if [ "$#" -lt 3 ] || [ "$#" -gt 4 ]; then
  echo "Usage: ANDROID_SDK_ROOT=... JAVA_HOME=... $0 emulator-PORT QA.apk DEBUG_KEYSTORE [language|receipt|migration|finance|supply]" >&2
  exit 2
fi
serial=$1
apk=$(realpath "$2")
keystore=$(realpath "$3")
case "${4:-language}" in
  language) probe=ShellLanguage; suffix=shelltest; expected=NON_CITY_SHELL ;;
  receipt) probe=PurchaseReplay; suffix=receipttest; expected=PURCHASE_REPLAY ;;
  migration) probe=Build20Replay; suffix=migrationtest; expected=BUILD20_REPLAY ;;
  finance) probe=FinanceLanguage; suffix=financelocaletest; expected=FINANCE_LANGUAGE ;;
  supply) probe=SupplyRuntime; suffix=supplytest; expected=QA_SUPPLY_RUNTIME ;;
  *) echo "Use language, receipt, migration, finance, or supply probe mode." >&2; exit 2 ;;
esac
[[ "$serial" =~ ^emulator-[0-9]+$ ]] || { echo "A disposable emulator is required; no phone data will be cleared." >&2; exit 2; }
sdk=${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Set ANDROID_SDK_ROOT}}
bt="$sdk/build-tools/${BUILD_TOOLS_VERSION:-35.0.0}"
j="${JAVA_HOME:?Set JAVA_HOME}/bin"
root=$(cd "$(dirname "$0")/../.."; pwd)
src="$root/tools/noncity-native"
classes="$root/app/build/intermediates/javac/qaDebug/compileQaDebugJavaWithJavac/classes"
pkg=in.gullytycoon.game.qa.phase3travel
if [ "${4:-language}" = supply ]; then pkg=in.gullytycoon.game.qa.supply; fi
adb="$sdk/platform-tools/adb"
device(){ "$adb" -s "$serial" "$@"; }
[[ "$(device shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]] || { echo "Selected Android target is not an emulator." >&2; exit 2; }
metadata=$("$bt/aapt" dump badging "$apk")
grep -Fq "package: name='$pkg'" <<<"$metadata" || { echo "Not the expected isolated QA package." >&2; exit 2; }
grep -Fxq application-debuggable <<<"$metadata" || { echo "Refusing a non-debug APK." >&2; exit 2; }
if [ "${4:-language}" = supply ]; then
  permissions=$("$bt/aapt" dump permissions "$apk")
  if grep -Fq android.permission.INTERNET <<<"$permissions"; then
    echo "Supply QA must not request INTERNET permission." >&2
    exit 2
  fi
fi
test -f "$classes/in/bharatempire/game/ShellLanguage.class" || { echo "Assemble the connected QA Debug variant first." >&2; exit 2; }
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir "$work/classes" "$work/dex"
android="$sdk/platforms/android-36/android.jar"
"$j/javac" -source 8 -target 8 -cp "$android:$classes" -d "$work/classes" "$src/${probe}Probe.java"
mapfile -t class_files < <(find "$work/classes" -name '*.class')
JAVA_HOME="${JAVA_HOME}" "$bt/d8" --min-api 24 --lib "$android" --output "$work/dex" "${class_files[@]}"
assets=()
if [ "${4:-language}" = migration ]; then assets=(-A "$root/app/src/test/resources/noncity"); fi
"$bt/aapt2" link -I "$android" --manifest "$src/${probe}AndroidManifest.xml" "${assets[@]}" -o "$work/raw.apk"
(cd "$work/dex" && zip -q "$work/raw.apk" classes.dex)
"$bt/zipalign" -f 4 "$work/raw.apk" "$work/aligned.apk"
"$bt/apksigner" sign --ks "$keystore" --ks-pass pass:android --out "$work/probe.apk" "$work/aligned.apk"
for item in "$apk" "$work/probe.apk"; do
  name="/data/local/tmp/gully-shell-${item##*/}"
  device push "$item" "$name"
  read -r local_digest _ < <(sha256sum "$item")
  read -r remote_digest _ < <(device shell sha256sum "$name" | tr -d '\r')
  test "$local_digest" = "$remote_digest"
  device shell pm install -r "$name"
  device shell rm "$name"
done
device shell pm clear "$pkg"
device shell am instrument -w -r "$pkg.$suffix/in.bharatempire.game.${probe}Probe" | tee "$work/result.txt"
grep -Fq "$expected passed" "$work/result.txt"
grep -q 'INSTRUMENTATION_CODE: -1' "$work/result.txt"

#!/usr/bin/env bash
set -euo pipefail
package=in.bharatempire.game.qa
component="$package/in.bharatempire.game.MainActivity"
runner="$package.test/androidx.test.runner.AndroidJUnitRunner"
mkdir -p qa-evidence
adb logcat -c
adb shell getprop > qa-evidence/device-properties.txt
adb shell wm size > qa-evidence/display-size.txt
adb shell wm density > qa-evidence/display-density.txt
run_test() {
  adb shell am instrument -w -r -e class "$1" "$runner" | tee "qa-evidence/$2.txt"
  if ! rg -q 'OK \([0-9]+ tests?\)' "qa-evidence/$2.txt"; then echo 'Instrumentation did not pass' >&2; return 1; fi
}
run_test in.bharatempire.game.LifecycleSeedTest lifecycle-seed
adb shell am force-stop "$package"
run_test in.bharatempire.game.LifecycleVerifyTest lifecycle-after-force-stop
for sample in 1 2 3; do
  adb shell am force-stop "$package"
  adb shell am start -W -n "$component" | tee "qa-evidence/startup-$sample.txt"
  rg -q 'Status: ok' "qa-evidence/startup-$sample.txt"
done
adb shell dumpsys gfxinfo "$package" > qa-evidence/gfxinfo.txt
adb shell dumpsys meminfo "$package" > qa-evidence/meminfo.txt
adb shell dumpsys batterystats "$package" > qa-evidence/batterystats.txt
adb logcat -d > qa-evidence/logcat.txt
adb logcat -b crash -d > qa-evidence/crashes.txt
if rg -q 'FATAL EXCEPTION' qa-evidence/crashes.txt; then echo 'Crash buffer contains a fatal exception' >&2; exit 1; fi
adb pull "/sdcard/Android/data/$package/files/qa-screenshots" qa-evidence/ || true

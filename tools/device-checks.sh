#!/usr/bin/env bash
set -euo pipefail
package=in.bharatempire.game.qa
component="$package/in.bharatempire.game.MainActivity"
runner="$package.test/androidx.test.runner.AndroidJUnitRunner"
mkdir -p qa-evidence
# Connected Gradle tests uninstall their APKs; reinstall both before restart tests.
timeout 60s adb install -r app/build/outputs/apk/qa/debug/app-qa-debug.apk
timeout 60s adb install -r app/build/outputs/apk/androidTest/qa/debug/app-qa-debug-androidTest.apk
adb_cmd() { timeout 45s adb "$@"; }
adb_cmd logcat -G 4M || true
adb_cmd logcat -c
adb_cmd shell getprop > qa-evidence/device-properties.txt
adb_cmd shell wm size > qa-evidence/display-size.txt
adb_cmd shell wm density > qa-evidence/display-density.txt
run_test() {
  timeout 120s adb shell am instrument -w -r -e class "$1" "$runner" | tee "qa-evidence/$2.txt"
  if ! grep -Eq "OK \([0-9]+ tests?\)" "qa-evidence/$2.txt"; then echo "Instrumentation did not pass" >&2; return 1; fi
}
run_test "in.bharatempire.game.GameDeviceTest#dashboardNavigationAndScreenshots" screenshots
run_test "in.bharatempire.game.GameDeviceTest#responsiveLayoutsAndLargeFonts" responsive-layouts
run_test "in.bharatempire.game.GameDeviceTest#hugeCurrencyFitsHeader" large-currency
run_test "in.bharatempire.game.GameDeviceTest#sustainedNavigationProbe" sustained-workload
run_test in.bharatempire.game.LifecycleSeedTest lifecycle-seed
adb_cmd shell am force-stop "$package"
run_test in.bharatempire.game.LifecycleVerifyTest lifecycle-after-force-stop
for sample in 1 2 3; do
  adb_cmd shell am force-stop "$package"
  adb_cmd shell am start -W -n "$component" | tee "qa-evidence/startup-$sample.txt"
  grep -Eq "Status: ok" "qa-evidence/startup-$sample.txt"
done
adb_cmd shell dumpsys gfxinfo "$package" > qa-evidence/gfxinfo.txt
adb_cmd shell dumpsys meminfo "$package" > qa-evidence/meminfo.txt
adb_cmd shell dumpsys batterystats "$package" > qa-evidence/batterystats.txt
adb_cmd logcat -d > qa-evidence/logcat.txt
adb_cmd logcat -b crash -d > qa-evidence/crashes.txt
if grep -Eq "FATAL EXCEPTION" qa-evidence/crashes.txt; then echo "Crash buffer contains a fatal exception" >&2; exit 1; fi
adb_cmd pull "/sdcard/Android/data/$package/files/qa-screenshots" qa-evidence/ || true
# Summaries remain visible in CI even when artifact downloads are unavailable.
grep -E "Total frames rendered|Janky frames|percentile|TOTAL PSS|TOTAL RSS" qa-evidence/gfxinfo.txt qa-evidence/meminfo.txt || true
grep "durable_save_ms=" qa-evidence/logcat.txt | tail -10 || true

grep -E "QA_IMAGE_|QA_PERF" qa-evidence/logcat.txt || true

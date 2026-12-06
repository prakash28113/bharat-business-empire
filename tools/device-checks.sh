#!/usr/bin/env bash
set -euo pipefail
package=in.gullytycoon.game.qa
component="$package/in.bharatempire.game.MainActivity"
runner="$package.test/androidx.test.runner.AndroidJUnitRunner"
python3 tools/check-crashes.py --self-test
mkdir -p qa-evidence
adb_cmd() { timeout --kill-after=5s 45s adb "$@"; }
collect() {
  result=$?
  set +e
  adb_cmd shell dumpsys gfxinfo "$package" > qa-evidence/gfxinfo.txt
  adb_cmd shell dumpsys meminfo "$package" > qa-evidence/meminfo.txt
  adb_cmd shell dumpsys batterystats "$package" > qa-evidence/batterystats.txt
  adb_cmd logcat -d > qa-evidence/logcat.txt
  adb_cmd logcat -b crash -d > qa-evidence/crashes.txt
  adb_cmd pull "/sdcard/Android/data/$package/files/qa-screenshots" qa-evidence/
  grep -E 'QA_IMAGE_|QA_FAILURE|QA_PERF|QA_NAV|durable_save_ms=' qa-evidence/logcat.txt || true
  echo "QA_EXIT_STATUS=$result"
  cat qa-evidence/crashes.txt
  grep -E 'Total frames rendered|Janky frames|TOTAL PSS|TOTAL RSS' qa-evidence/gfxinfo.txt qa-evidence/meminfo.txt || true
  return "$result"
}
trap collect EXIT
timeout 60s adb install -r app/build/outputs/apk/qa/debug/app-qa-debug.apk
timeout 60s adb install -r app/build/outputs/apk/androidTest/qa/debug/app-qa-debug-androidTest.apk
adb_cmd logcat -G 4M || true
adb_cmd logcat -c
adb_cmd shell getprop > qa-evidence/device-properties.txt
adb_cmd shell wm size > qa-evidence/display-size.txt
adb_cmd shell wm density > qa-evidence/display-density.txt
run_test() {
  timeout --kill-after=5s 900s adb shell am instrument -w -r -e class "$1" "$runner" | tee "qa-evidence/$2.txt"
  grep -Eq 'OK \([1-9][0-9]* tests?\)' "qa-evidence/$2.txt"
  if grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|Process crashed' "qa-evidence/$2.txt"; then return 1; fi
}
run_test in.bharatempire.game.GameDeviceTest gameplay-responsive-and-performance
run_test in.bharatempire.game.LifecycleSeedTest lifecycle-seed
adb_cmd shell am force-stop "$package"
run_test in.bharatempire.game.LifecycleVerifyTest lifecycle-after-force-stop
run_test in.bharatempire.game.ProgressMigrationTest progress-install-over-old-save
run_test in.bharatempire.game.ProgressWiringTest progress-wiring-and-property-grandfathering
run_test in.bharatempire.game.QaDepthTest qa-depth-offline-missions-celebration
run_test in.bharatempire.game.LayoutAuditTest layout-audit-default
adb_cmd shell settings put system font_scale 1.6
run_test in.bharatempire.game.LayoutAuditTest layout-audit-font-1.6
adb_cmd shell settings put system font_scale 1.0
adb_cmd shell wm size 720x1280
adb_cmd shell wm density 320
run_test in.bharatempire.game.LayoutAuditTest layout-audit-narrow-720x1280
adb_cmd shell wm size reset
adb_cmd shell wm density reset
run_test in.bharatempire.game.SupplyTrialDeviceTest supply-trial-device
adb_cmd shell wm size reset
adb_cmd shell wm density reset
adb_cmd shell settings put system font_scale 1.0
for sample in 1 2 3; do
  adb_cmd shell am force-stop "$package"
  adb_cmd shell am start -W -n "$component" | tee "qa-evidence/startup-$sample.txt"
  grep -Eq 'Status: ok' "qa-evidence/startup-$sample.txt"
done
adb_cmd logcat -b crash -d > qa-evidence/crashes.txt
python3 tools/check-crashes.py qa-evidence/crashes.txt "$package"
echo 'QA_COMPLETE: gameplay, force-stop recovery and three cold starts passed'
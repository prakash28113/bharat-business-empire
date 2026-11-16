# Bharat Business Empire — v0.7.1-rc1

Native offline Indian business tycoon game. Package: `in.bharatempire.game`.
Original v0.6 skyline and brand preserved, with navy, gold and saffron UI, illustrated cards,
interactive simulated stock history, earnings animation, and system-bar safe layout.

## Build

Android Studio with JDK 17, Android SDK 35 and Build Tools 35.0.0.
AGP 8.7.3; Gradle 8.9. Official wrapper files are checked in with the Gradle distribution SHA-256 pinned. On Linux use `bash gradlew` if the checkout did not retain the executable bit.

```
gradle :app:testProductionDebugUnitTest :app:lintProductionDebug :app:assembleProductionDebug
```

APK: `app/build/outputs/apk/production/debug/app-production-debug.apk` (debug signed, for testing).
Standalone numeric regression checks (JDK 17+): `java tools/RunRegression.java`.

## Gameplay

Ten businesses, five property markets, four fictional stocks, hustle upgrades,
achievement rewards, daily bonus and local wealth ranks. No real money or online leaderboard.
Offline earnings are 50% of passive income, capped at eight hours. Existing
`empire_save_v1` preferences remain compatible; invalid numeric values are repaired.
Foreground earnings use monotonic elapsed time. Progress saves durably on transactions and pause, with periodic checkpoints every 15 seconds.

## Verification limits

See CHANGELOG.md and the PR CI evidence. A successful build alone is not physical-device verification.
Device-clock manipulation remains possible in this fully offline game. Stock history
is a session chart and restarts on process recreation. Debug signing is not a production
signing strategy. No Play Store publication is configured.


## QA isolation and release gate

Use `qaDebug` (application ID `in.bharatempire.game.qa`) for disposable instrumentation fixtures.
Never run fixture-clearing tests against the production application ID. `productionDebug`
preserves `in.bharatempire.game` and migrates legacy preferences without deleting them.

Run `gradle :app:connectedQaDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=in.bharatempire.game.GameDeviceTest`,
then `bash tools/device-checks.sh` with the QA app and test APK installed. Instrumentation
captures screenshots of all five tabs. The shell script seeds progress, force-stops the
QA process, starts a new instrumentation process, verifies holdings and captures startup,
memory, frame and save timing logs. Emulator measurements are not physical-phone performance.

No exported Google Stitch assets were supplied or integrated. 0.8 is gated on the 0.7.1
reliability milestone and is not claimed implemented by this candidate.

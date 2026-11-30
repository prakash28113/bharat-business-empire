> Latest checkpoint: [CURRENT_CHECKPOINT.md](CURRENT_CHECKPOINT.md). Branch `claude/v0.8-r2-baseline` is built and emulator-verified (API 29/35) by `.github/workflows/claude-ci.yml`; evidence is on the `ci-results` branch.

# Gully Tycoon (formerly Bharat Business Empire) — v0.8 development candidate

**© 2026 Prakash. All rights reserved.** Source, art and design are proprietary and are public only for development. No reuse, redistribution or derivative apps/games without written permission. See [LICENSE](LICENSE).

A native Android, offline Indian business tycoon game. All companies, banking, prices and financial news are fictional gameplay. No real money, securities or financial services.

## Playable systems

- Twelve businesses across ten industries, with level gates, buying/selling, revenue, 12% operating expenses and twenty upgrade levels.
- Employees, team training, managers and automation. Payroll is deducted from operating income.
- Eight fictional stocks with buy/sell confirmations, moved-quote rejection, saved watchlist flags, cost basis, unrealized returns and dividends. The interactive chart currently follows Bharat Tech; it is not a complete chart for every company.
- Five residential/commercial properties, buying/selling, ten upgrade levels and rent after 8% maintenance.
- Fictional savings, deposits/withdrawals, credit eligibility, one active business loan, interest, a 24-hour game repayment deadline and automatic available-cash repayment at maturity.
- Levels, achievement rewards, daily rewards, missions, regional milestones and non-reset prestige bonuses.

Offline operating earnings and dividends are paid at 50% for a maximum eight hours. Savings and debt accrue simulated interest for the capped elapsed time. A clock rollback pays no negative-time earnings. The local device clock is not authoritative anti-cheat protection.

## Build

JDK 17; Android SDK 35; Build Tools 35.0.0; Gradle 8.9; AGP 8.7.3.

```sh
bash gradlew :app:testProductionDebugUnitTest :app:lintProductionDebug :app:assembleProductionDebug :app:assembleQaDebug :app:assembleQaDebugAndroidTest
java tools/RunRegression.java
```

Production testing APK: `app/build/outputs/apk/production/debug/app-production-debug.apk`.
The debug signature is for testing, not a production release signing strategy.

## Save compatibility and architecture

`Simulation` isolates Android-independent business, workforce, bank, property, market and progression rules. `GameContent` holds append-only content identifiers. `Economy` contains shared numeric guards. `SaveCodec` normalizes v1/v2 saves into version 3, and `SaveStore` retains atomic current/previous recovery snapshots. UI extraction remains incremental; the activity still owns screen composition and orchestration.

Original v0.7 preference keys and the first ten business indexes are preserved. Legacy stock cost basis is initialized from the saved market price because historical purchase prices were not recorded. Downgrading to a pre-v3 app is not supported. Do not replace a real player's saves with QA fixtures.

## Device QA

Only `qaDebug`, application ID `in.gullytycoon.game.qa`, is used for disposable fixtures. The production application ID is `in.gullytycoon.game` (matches the Play Console app; the Java package names stay `in.bharatempire.game`).

CI builds and verifies APKs once, then uses the same artifacts for direct AndroidJUnitRunner instrumentation. `tools/device-checks.sh` checks gameplay, responsive layouts, large fonts, persistence, interrupted writes, force-stop recovery and startup samples. It captures screenshots and failure evidence before emulator shutdown. Small JPEG previews in logs are for inspection; full PNG screenshots remain in the emulator artifacts.

Physical-device testing, full accessibility/gesture validation and a reliable 60 FPS benchmark are not implied by a successful build or emulator run. See the current PR and verification evidence for actual results.

## Development boundaries

`dev/v0.8-simulator` and draft PR #2 build on `dev/v0.7.1-reliability` / PR #1. Both remain separate from `main`; no merge or Google Play publication is automatic. ScopeFlow is unrelated and untouched.

Further work includes per-stock histories, richer order controls and financial statements, business demand/industry modifiers, distinct property artwork, additional accessibility review and performance refinement.

# Intraday debug review

Same 64 fictional Stocks, 15 minutes daily at 11:00, 14:00 and 19:00 IST. Only earned game cash, no duplicate wallet, no paid packs or borrowed funding. Session price movement up to +/-12% vs ordinary quote, stepped every 20 seconds and independent of trades. Regular holdings and quotes are unchanged. A warning is required before buying.

Uses the actual Bank balance (existing cash field shown by Bank card), and updates immediately after durable success. Buy deducts cost. Sell and settlement credit proceeds exactly once and display realized overall profit/loss separately. Stored weighted average cost basis covers partial sales; manual and auto-close UI show loss, profit or break-even, with no double debit. Auto-close uses the historical closing price even when the app was closed. No release variant exposes the feature.

9,057 desktop logic assertions and syntax parse for three game sources. No Android build/install, visual review, localization checks, or release action. Serve the user only an independently signed review APK after Android verification.

## Isolated Android review package

Review identity: `in.gullytycoon.game.qa.intraday` (version code 37), debug signing only. The app installs separately from Live Alpha and from earlier owner-review APKs. Explicit `gullyIntradayReview=true` is required on the prelaunch QA Debug variant; the build excludes release variants and never uses the Play upload key.

The Android 36 SDK compile, resources, dex build and APK signing were verified locally using the Android SDK tools and JDK 21. Gradle dependency resolution could not retrieve the AGP marker from Google in this environment, so the QA build used the equivalent SDK compile/link/DEX/align/sign pipeline for the standalone QA flavor. On-device install and taps remain to be verified. Do not upload this test APK.

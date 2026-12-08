# Manager entry point and compact Android layout

The stock-enabled build previously exposed a second, old “Hire” action in **Business details**. It charged a one-off amount of game cash for the legacy upgrade but did not start the new daily-salary auto-refill. The revised Details and Supplies surfaces now open the same per-business manager panel. A stale callback is also redirected before any legacy spend. This does not alter the existing legacy manager state or the old hire path when the supply revamp is off. There is still no charge until a player takes a specific hire or purchase action.

- Manager buttons wrap rather than reducing translated labels to a single line. They have at least 52 dp touch height with the full accessible label.
- Store continues to use the existing quoted offer, exact SKU and per-business entitlement checks. This change does not add, activate, buy, restore, or test any real Play product.
- Local results: 169 QA-debug and 172 production-debug JUnit passes. Isolated QA APK content fingerprint `74f839735cb1b7a6f2587ae1a9196226f2c867eaf2213a04951e993edaa1011a`; no INTERNET permission, fake Store, no Play Games.
- `tools/noncity-native/run-manager-language.sh` tests the compact real Android layout and in-app manager navigation in four languages on a disposable emulator, with no existing package, Wi-Fi or mobile network route. Configure the emulator to 320 dp width and font scale at least 1.3 before running. Use `-PgullyPlaytestFixes=true` and the isolated QA debug package and matching local QA debug keystore. It never runs on the installed owner or closed-Alpha app.

Live no-charge purchase/restore and two-client cloud checks remain outstanding. Closed Alpha has not been updated.

## Native verification

API 28, 320 dp width, font scale 1.35, offline QA with fake Store and no account. Passed 261 checks through actual Android widgets across English, Telugu, Hindi and Hinglish: no truncated glyph-bearing lines or ellipses, at least 48 dp touch height, Details-to-manager sheet, salary explanation, Store link and price label, and stale callback redirected before spending. No fake or live checkout triggered. The first test run was corrected to ignore invisible trailing line whitespace in Android's layout width measurement; audited using line maximum, ellipses, and text coverage after correction. No physical or live Play result is implied.

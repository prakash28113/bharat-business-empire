# Full Mumbai review: supply earnings and compact onboarding

The playable 17-shop QA district used a 60% offline multiplier, even though stocked shops are supposed to pay 30% automatically with an optional 70% reward. It now separately accounts for both portions in integer paise with carried fractions. Sales earned before this fix are not repriced. The existing eight-hour cap, stock usage, opening/closure, license/tax holds, construction and foreground rate continue to apply. An empty/closed shop earns neither portion.

Expansion records V1–V4 still load. Old remainders are rescaled rather than discarded; V5 persists the 70% pending bonus. After a simulated rewarded ad, the bonus and updated wallet commit as the same record. Unavailable ads leave the claim intact; a stale tap, repeated callback or record that changed during the test ad is not allowed to double-credit. A failed district save no longer puts an older in-memory record over a newer one the app just read. This remains a QA-only reward path, not proof of live ads or a production launch.

Using the previous City Review app at 320 dp, 1.3× font and Android status bar enabled, the first Welcome button hit the bottom edge. The compact first-run hero and spacing now leave room for it while retaining the action size. The ordinary map and Chai build path already worked in the previous build on this emulator; onboarding changes do not alter the map artwork itself.

Local build: both QA and production debug unit suites passed, 190 and 193 tests respectively; QA APK assembly passed. Includes old record migration, repeated tiny ticks across 17 shops, 30/70 exactly, no stock/no sales, and reloading a consumed claim. The paired `MumbaiAwayReviewProbe` checks compact rendered controls and the simulated payout in an isolated offline emulator.

The full playable Mumbai QA district is still distinct from the 12-business live game. Do not enable the district for live players until starting balances, 17-shop managers, old-save transition, paid entitlements, cloud and production review have passed. This work does not add other cities to Alpha. Separate on-phone and Play gates remain open.

## Compact native result
The signed offline QA APK SHA-256 `7f9c24bea89e4ed40d7acd4d467ed5478b24639955f00884ed2bd61f67200bbc` passed all 17 instrumented checks at 320 dp and 1.3× system text on Android 9. The visible start and Chai/expand targets, failed simulated ad, successful 70% payoff, persisted balance and stale replay were verified. This binary predates the separate salaried-manager implementation; it is not a physical-phone, manager-UI or live Play verification.

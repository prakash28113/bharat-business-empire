# Owner review APK, separate from the Play Store app
The Android artifact requested December 8 contains all non-city gameplay/UI fixes from `ed67d247c875118401e564ee538f7c7697b5691d`. Build with `./gradlew :app:assembleQaDebug -PgullyPlaytestFixes=true -PgullyOwnerReview=true`. Only the owner review package uses the extra switch; the normal QA and production variants are unchanged. The review follows the staged supply/manager gameplay with developer gates disabled. It uses the offline test Store and requires no Google sign-in or money.

- App label: **Gully Tycoon Review**
- Package and version: `in.gullytycoon.game.qa.ownerreview22`; `1.0.9-owner-review` (22)
- APK: `Gully-Tycoon-Latest-Review-22.apk`, 33,592,359 bytes
- SHA-256: `a6a0077de52c912bf491d4a9caf4680baae50487fd27fd02d649c1301779daf4`
- Its local save is separate from the Play Store game and earlier test apps. Do not uninstall those apps.
- Verified signed installable QA container, with neither Internet nor Play Billing permissions. Normal Play Billing and cloud backup are not available or verified in it.

The focus is the under-map shortcuts after Kirana, spendable wallet cash below Net Worth, the refill button and displayed price, Hustles staying in place, permanent and in-game salaried manager behavior, Real Estate controls and non-overlapping map buttons. The recent save integrity changes for login rewards, missions, milestones, and Hustles are also included. Other cities remain deferred. This is an owner test APK, not a signed Play bundle or an Alpha rollout.

## Verification and a new visual issue
185 JVM checks and 57 offline native Android checks passed on the exact APK at 320 dp and 1.35× text. Native checks cover spendable cash, the map shortcut links, refill pricing/persistence, Hustles start/skip/collect, Real Estate touch targets, and salary/stock plus two separate simulated manager purchases and restore. The runner looks up the current localized Store purchase label.

After delivery, the owner noticed wide solid cream strips above/below the map in a tall fresh-game viewport. `cityCard()` leaves its solid panel background visible in the control gutters: 62 dp top, 64 dp bottom. Earlier touch-isolation assertions don't validate this painting/layout seam. This is a confirmed visual issue in the delivered APK, not a problem with the map PNG. Do not describe it as fixed or this artifact as final until an actual fresh portrait screenshot confirms continuous map rendering and usable controls. The bottom expand button and next action are also offscreen/clipped at that viewport. Keep these as separate acceptance checks and preserve the gameplay state. This snapshot has no shipping changes beyond a separate test-build switch; the staged Play AAB is not updated by this record.

# Non-city review and closed Alpha gate

Scope: keep Mumbai and Hyderabad unchanged. Other cities are post-release, not a gate. Do not run a Play upload or merge until the non-city revamp is actually complete and verified. The owner authorized closed Alpha only once those conditions are met, not general availability.

## This change

- Cloud: a device with higher XP or Prestige can no longer automatically replace a different revision. Compare the actual saved game (exclude storage timestamp and revision), not just holdings. Immediately before writing, verify that the opened remote bytes still match the reviewed bytes. A changed slot reopens reconciliation; Google SDK conflicts have an explicit two-copy picker with no preselected choice; cancellation preserves both copies. Keeping one cloud copy does not restore it onto the phone without a separate confirmation. Exclude device-local cloud acknowledgments from Android backup/transfer. Nothing here is evidence that these flows have been tested on two signed-in real phones; real server-side conflict, cancellation and resolution remain separate handset test requirements.
- Text: add persisted English, Telugu, Hindi and Hinglish choices for navigation, net worth, the primary Menu, and selected Settings. These choices do not change amount formatting, route or plot IDs, or save encoding. A Settings note explicitly says this is not whole-app translation.
- Trust copy: distinguish local reset, Android backup, Play Games backup, AdMob choices and Play purchases. This is not an account-deletion feature or a complete Play disclosure audit.

## Gate before uploading any bundle

| Area | Evidence needed |
|---|---|
| Rest of revamp | Finish the art and interaction audit outside city work; translate remaining gameplay, finance, account, errors, confirmation dialogs and notifications. Validate written Telugu/Hindi, large text, control fit and TalkBack on real phones. |
| Economy and migration | Lock the final terms for supply, offline payout, loans, taxes, closure/refunds, existing saves and paid perks. Do not import appendix sample values. Prove upgrade from the live Alpha save without losing cash, property, Founder Shares, preserved IDs, purchases or progress. |
| Play services | Use two licence-test accounts/devices for exactly-once item grants, pending/cancel/restart and two-phone restore, stale and conflicting sessions, account switching, delete controls, optional ads and no-ad recovery. Keep paid products, live accounts and test users separate. |
| Private rollout | Verify an unused code in Play Console, existing app package and accepted upload key, and that the signed store variant actually contains the scoped revamp. The previously shared `.qa.phase3travel` debug APK is not an upload candidate. Check closed **Alpha** only; verify its resulting review/availability status and leave Production untouched. |

## Reproduction

Build with `-PgullyPhase3=true -PgullyPhase2=true -PgullySupplyTrial=true :app:assembleQaDebug`, then run `tools/noncity-native/run-shell-language.sh emulator-PORT APP_QA.apk DEBUG_KEYSTORE` with the Android SDK and JDK installed. Use a disposable emulator: this test clears only the isolated `in.gullytycoon.game.qa.phase3travel` package, not the Play package, and never accepts a real phone. It tests the actual language picker, shell, Settings and Menu in all four languages. The probe deliberately has no access to live Play Games or purchase credentials.

## Play Games backup controls (draft)

The store flavor now offers Pause/Resume and an explicit removal flow for **this game's** Play Games backup. It leaves the local save, receipts, Android-managed copies and the Google account untouched. The reviewed slot, player and modification time must still match before deletion, and only the exact returned snapshot identifier counts as provider confirmation. The provider has no compare-and-delete contract across separate requests. Another device can recreate the backup unless sync is paused there too. A fresh read or credential failure does not delete anything; after an attempted removal this phone stays paused until explicitly resumed. Neither an emulator nor these host checks substitutes for an account switch, another phone writing, refusal/failure, and deletion confirmation on actual Play Games. Do not claim full account deletion or public policy compliance from this control.

## Consumable durability (draft)

The app grants a verified PURCHASED single consumable in its atomic local game save before asking Play to consume it. A failed save does not authorize consumption. A still-unconsumed purchase can be restored and safely retried; an already saved grant is not added again. The codec continues to recognize legacy literal receipt entries and keeps compact new keys. Legacy pending journals are retained for recovery. Test real Play license purchases, pending/refused orders, network loss, restart, and two-device behavior before distribution; the local receipt ledger is not a server-side cross-device authority. See [Google Play Billing purchase integration](https://developer.android.com/google/play/billing/integrate.html).

Append `receipt` to the runner command to select the offline `PurchaseReplayProbe`, which uses the isolated QA app and fake store only. It checks precisely +5 skips, repeat callbacks, a forced atomic-write failure, and a relaunch from the actual saved ledger; it does not acknowledge or consume a real receipt.

## Build 20 save replay and receipt compatibility (draft)

The build20-profile-v3.save fixture is a synthetic profile encoded by original signed build-20 commit 0ca7d36bdb73c08a4bf3e1c38e60d687ba36f49b using tools/migration/make-build20-fixture.sh, not a user's save. It exercises balances, stable business/property/stock slots, debt, Founder Shares, prestige, skips and old receipt tokens. The current codec reads and round-trips it without remapping those values. This does not prove Play reinstallation, Android device transfer, or a migration of separate entitlement preferences.

Known visible receipt histories are compared before choosing a cloud branch, replacing this phone, or overwriting a reviewed cloud backup. Raw receipt keys from older saves are recognized alongside newer digest keys. If neither save contains all known receipt entries, keep both: do not sum game balances, invent grants, or merge receipt ledgers without their awarded state. The device SDK and bounded local ledger are not proof of cross-device Play entitlement reconciliation.

## Offline package preflight

After a candidate and evidence exist, run python tools/alpha/preflight.py APP.aab VERIFIED-EVIDENCE.json --bundletool PATH_TO_BUNDLETOOL_JAR (Java 17+). It has no network/upload step. It rejects an APK, unsigned or modified content, a different upload certificate, a debug or test-only manifest, the wrong package, a version code not higher than the confirmed maximum from Play, non-Alpha destinations, and evidence not bound to the exact bundle bytes. Provide the confirmed Play version maximum and upload certificate fingerprint, exact source commit and bundle SHA-256, and real references for every verified gate enumerated by CHECKS in the script. A preflight pass only validates the package and evidence bindings; the operator still verifies the references and actual Play state. Nothing was uploaded or signed for distribution in this slice.

In-app cloud conflict/restore dialogs and consent labels now use the selected language. Play-generated auth dialogs still use Google's own locale, and other gameplay pages remain to be localized.

The disposable emulator runner also accepts migration as its final argument. It loads the synthetic Build 20 bytes with the real Android AtomicFile-backed store in the isolated QA package, reopens after a commit, and checks that a cloud restore missing a paid receipt cannot replace the old state. It requires a clean emulator profile for this QA package and does not access a tester's Play save or real receipts.

## Bank and Store language review (draft)

The shared language picker now covers storefront offer cards, fake-store notice, restore-purchase action and storage-failure message, plus the bank's main balances, loan status/terms and borrow/repay sheet in English, Telugu, Hindi and Hinglish. Display-only. Existing in-game credit limits, rates, loan mutations, SKUs, billing prices, pack quantities, and saved ledger history did not change. Some specialty lines, portfolio/tax pages, stored ledger descriptions and provider UI are not covered by this slice.

Tax's main screen, loan-adjacent status copy, per-bill controls, amount errors and paid/reopened notices now use the four selected languages. Existing 5/8/10/12% rates, deadlines and fee math are untouched. Individual bill payment still needs no ad. The Pay All button describes the actual current path for ad-free players, and auto-pay text now states that it needs a sufficient balance.

The market overview, search and filters, stock detail, and buy/sell sheet now use the four selected languages for primary copy, with the locked quote, totals, and maximum-share rules unchanged. Fictional companies and stock codes keep their identities. Portfolio summary, historical labels and some chart accessibility captions are not covered by this pass.

## Compare packaged features with reviewed Alpha scope

The verified-evidence record must include `expected_build_flags`, with explicit boolean values for `GATE_TEST_BUILD`, `SUPPLY_TRIAL_BUILD`, `MUMBAI_PHASE2_BUILD`, `MUMBAI_PHASE3_BUILD`, and `MANAGER_CHECKOUT_BUILD`, and a specific `economy_rules_and_supply` evidence reference. Gradle emits the feature markers into the bundle manifest from the same values it uses for BuildConfig. Preflight rejects absent, invalid, or mismatched markers and never accepts a QA gate. Do not derive the expected markers from the bundle being reviewed; record the approved Alpha scope independently. These checks do not substitute for playing the economy or measuring the balance.

The default store flavor still has supply and both city experiments off. Turning on QA emulator flags does not change the store bundle. A separate explicit closed Alpha build option enables supply; paid managers require a separate verified opt-in. This does not change existing player payouts, any installed app, or city scope; see the supply trial document for the build option and remaining acceptance requirements.

The offline bonus offer now keeps its original amount while an optional ad is showing. Closing an ad without earning the reward makes that offer available again, a callback cannot pay twice, and a later return can earn its own bonus. The offer-handling fix itself does not change payout amounts or the ad-free entitlement. Closing/reopening the process still does not promise recovery of an unclaimed optional offer. Real rewarded-ad lifecycle testing remains required.

The supply-enabled build now applies the agreed 30% automatic and 70% optional split to stocked business sales only. The optional offer is calculated from the same eligible stocked time, separately from rent/dividends and without extending the existing cap. See the supply economy notes for coverage and remaining device acceptance.

For paid managers, the independent review record also has a `manager_checkout` section: Console catalogue reference, Play license-test reference, exact India price micros, purchase option ID, all twelve verified product IDs, at least two different license-tested IDs, and explicit proof that restore worked and only test payment was used. The preflight format does not itself verify a real purchase. Rebuild after this manifest change; prior unsigned previews do not carry the marker.

The local signing helper accepts an optional fifth argument containing the independently reviewed manager evidence object. Without it, checkout remains off.

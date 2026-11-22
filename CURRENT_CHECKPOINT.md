# Claude continuation — 19 November 2026 (branch `claude/v0.8-r2-baseline`)

Supersedes the "no APK / not built" statements below for this branch.

## Repository reconciliation
- Remote `dev/v0.8-simulator` head is `0f0cfc5` (16 Nov), the same head the r2 handoff last verified. No newer remote work exists. r2 is a strict superset of r1.
- r2 was committed unchanged on top of `0f0cfc5` as `5cb7ada`. `main`, `dev/v0.8-simulator`, `dev/v0.7.1-reliability`, PR #1 and PR #2 are untouched. No force push, no merge.
- The Claude workspace cannot reach Google Maven/Gradle (network policy), so all Android builds run in GitHub Actions: `.github/workflows/claude-ci.yml` on `claude/**` pushes. It commits APKs, logs and screenshots to the `ci-results` branch (one folder per commit). Uses only the built-in GITHUB_TOKEN.

## Verified results (CI run 44525128758, commit a202589)
| Check | Result |
|---|---|
| Host regressions (local and CI) | 7,610 domain/display + 19 SaveStore + 9 crash cases PASS |
| Gradle unit tests, Android lint, assemble production/qa/androidTest | PASS (JDK 17, SDK 35, Gradle 8.9, AGP 8.7.3) |
| APK signatures (apksigner) | PASS |
| GameDeviceTest API 29 (Android 10) | 21/21 PASS |
| GameDeviceTest API 35 (Android 15) | 21/21 PASS |
| Save → force-stop → restart (Lifecycle seed/verify) API 29 + 35 | PASS |
| Three cold starts each API | PASS (3.1–4.1 s on CI software emulator; not a device benchmark) |

Baseline r2 (commit a1c632e) built first time; 2 device tests failed (huge-currency header, landscape large-font viewport). Both fixed. The lifecycle seed previously inherited leftover saves from GameDeviceTest (including a future-version fixture that correctly blocks writes); it now resets saves like every other device test.

## Changes
- `FinanceDisplay`: balances ≥ ₹10^16 render as `₹a×10^n` (all existing formats unchanged).
- `FigmaUi`: Figma tokens, Manrope + Bricolage Grotesque bundled (SIL OFL, licences in `assets/fonts`), outline icon set, jaali motif, composition bar.
- Shell: Figma top bar (avatar → Empire, cash, level/title, net income chip); bottom nav with icon pills. In landscape the top bar scrolls with content.
- Home 6:2 implemented with live data — see `docs/figma/screen-acceptance.csv` row 06 for deviations (wealth tier instead of leaderboard rank; offline card reports already-credited 50%/8h earnings; gems/notifications omitted until those systems exist). Daily reward and hustle restyled; button labels kept.
- Economy unchanged: 50% offline / 8 h cap, per-second storage, per-minute display. No save keys added.

## Simple game + city rebuild + 64 stocks — 22 Nov 2026 (commits d2080a7 → 584d7e3)
Decisions from Prakash: keep the bank (loans from asset value), invented stock names only (no near-spellings), Taxes highlighted, auto-pay for Premium.
- **Economy (save-compatible):** one Upgrade level (0–120, +25% each) + one Manager (+15%, 80% offline) per business. Staff/training/automation and payroll removed; old saves fold them into the level so income never drops (`Simulation.Business.migrateLevel`, `simpleModel` flag). Luxury has no upkeep. Properties 3 tiers (+⅔ base rent each), ten-tier saves migrate up. Loan limit = 50% of assets (cap ₹100 crore).
- **Screens:** 4 tabs (Home · Business · Market · Empire); Buildings is a Shops | Buildings switch inside Business. Business detail = hero + Manager + optional Details + Sell/Upgrade. Money-only unlocks. Header: initials, cash, income. Empire: Missions / Taxes / Bank / Luxury + ⚙; always open; restart card from ₹1 crore or a qualifying run.
- **Taxes:** red Tax button on the Home city whenever a bill is due (pulses when overdue); Premium auto-pay card (flag `premium`, Play Billing still to connect).
- **City:** wider roads with sidewalks, block edge, parks on the 4 free cells (all decor there), walkers own sidewalk stretches and turn back, lane-sized traffic that yields at crossings and fades at the block edge, depth by ground point, slab-free auto/bus/Munim art, smaller zoom buttons, name card first for new players, chapter card below the city.
- **Market:** 64 fictional companies in 17 sectors (original 8 unchanged), 1D/1W line chart, All / Gainers / Losers / My stocks / History, 1 / 10 / Max. Random-series ids pinned so old prices are unchanged; 8-day start-up cache (warm start ~10 ms vs ~460 ms host). Fixed a latent crash in rally news for stocks 8+.
- **UI:** in-game message strip (no system toasts), game-styled confirm/property sheets, whole rupees from ₹1,000, consistent names, scroll fades, single-line stat labels.
- **Repo is public** (Prakash, for free Actions); LICENSE all rights reserved. Make private again before launch.

## Milestones 1–8 — 22 Nov 2026 (commits 114afa8 → 0e34f3b)
- **Tax edge cases first:** per-bill Tax.Book (up to 16 bills/business, own issue date, deadline, principal, 2% fee, 0.5%/completed extra day). Oldest bill decides closure at >72 h overdue; offline income stops at that moment; settle is idempotent. 47 host checks (tools/TaxChecks.java) + 4 device tests. CI 114afa8: 39/39 on API 29/35/36.
- **M1 Living city:** pedestrians scale with businesses, customers queue at staffed shops, construction reveal. CI 84ff765: 41/41 (opacity bug found and fixed afterwards).
- **M2 Reward reveals:** rewardReveal() dialog with RewardBurst sunburst + coin/confetti and fanfare for missions, achievements, daily reward, city bonus.
- **M3 Markets:** trade log (pref tradeLog), History filter, per-stock "Your trades" with realised P/L, marquee ticker, big RALLY/CRASH banner.
- **M4 Dark mode:** Settings › Appearance (System / Light / Dark, pref theme). CI b5677f7: API 29 + 35 pass; API 36 failed, logs unavailable.
- **M5 Zoom:** pinch 1–2.4×, pan when zoomed, + / − buttons, taps mapped through the camera.
- **M6 Audio:** synthesized music loop + city ambience, separate toggles, off by default, audio focus, paused in background/silent.
- **M7 Performance:** "Battery saver graphics" (fewer people, 20 fps) — also automatic in phone power saver; full mode vsync. cityPerformanceBudget test logs QA_PERF fps/jank/heap/PSS. Not yet run on CI.
- **M8 Figma:** page "14. Implemented build v0.8 (as shipped)" — Color variables synced to FigmaDarkTheme light/dark tokens; components (Pill button, Card, Toggle row, Tax bill row, Tab bar); Home, Taxes, Reward reveal, Markets, Settings in Light and Dark; city art library (23 shipped sprites); behaviour spec panel.
- **Resolved 22 Nov:** repo made public by Prakash (LICENSE: all rights reserved), Actions free again. CI da22394: build + release AAB OK; 46/46 device tests on API 29, 35 and 36; 0 crashes. Fixed a redraw-chain bug (city drew 113-432 fps; now one paced tick per vsync / 50 ms in battery saver).
- **Earlier blocker:** GitHub Actions refused jobs ("recent account payments have failed or your spending limit needs to be increased"). Commits 6d6e848 and 0e34f3b are untested on devices. CI now runs Android 15 only unless the commit message has [full-qa], and keeps only the production APK in evidence.

## Taxes + city-first Home — 22 Nov 2026 (commit dfe4a4c)
Master prompt (Part 9) tax rules implemented: 5/8/10/12% on positive net profit by size; bills every 24 h real time per business, due 72 h; 2% late fee; 0.5%/completed extra overdue day simple interest; >72 h overdue suspends (no revenue/upgrades/expansion, interest continues); pay individually (no ad) or Pay All (one rewarded ad, re-checked after reward, in-flight guard); offline catch-up accrues tax and cuts revenue at suspension; city shutters + CLOSED tag; restoration animation; Taxes screen; tax strip on business detail; Munim-ji warnings; tax/close/restore sounds; silent mode respected.
Home: city first, stats behind "Show empire stats"; rolling cash counter; buildings rise from dust when bought.
Verified: TaxChecks 31 host assertions; 38 device tests + lifecycle on API 29/35/36.
Interpretation to confirm: interest counts completed 24 h periods after the first overdue day (so 0.5% at 48 h overdue, 1% at 72 h). A new bill while one is unpaid merges into it and keeps the older deadline.

## Property + luxury art — 21 Nov 2026 (commit ac0bf03)
5 property and 12 luxury illustrations in the city style replace the code-drawn night scenes (listings, detail headers, luxury hub/category/featured, rental hero). Sprite clean-up removes stray fragments. 34 device tests + lifecycle pass on API 29/35/36.

## Flat UI system — 21 Nov 2026 (commit 78eef04)
Prakash: the cartoon panel UI "looks too AI". Replaced with a flat, few-colour system: Khand (numbers, headings) + Mukta (text), eight colours (paper white, white cards, indigo ink, saffron actions, indigo accents, green/red), no outlines or fake 3D. Generated building art kept. 34 device tests + lifecycle pass on API 29/35/36.

## Living City + game theme — 21 Nov 2026 (commit cefdf72)
Verified: build, lint, R8 release; 34 device tests + lifecycle seed/verify on API 29, 35 and 36.
- Home hero is the Living City (CityView): generated isometric art, 12 plots with 4 growth looks each (1/10/25/50 units), coin bubbles (15 s of income), vehicles, day/night, stage-up confetti, Munim-ji tips, Boost/Gift buttons.
- Game theme on every screen: sand background, cream outlined panels, ink text, chunky saffron buttons, Baloo 2 font; business tiles and detail hero show building art.
- Fixes: animation loop pauses without focus (Espresso idle); light system-bar setup no longer crashes on API 30+.
Open: property and luxury art still code-drawn; events; Munim-ji tutorial; monetization accounts.

## Monetization + Android 16 milestone — 21 Nov 2026 (commit 147c7de, CI run 44894531959)
Verified: build, lint, unit tests, R8 release APK + AAB; 34 device tests + lifecycle seed/verify on API 29, 35 and 36; host suites incl. BoostChecks and SfxChecks.
- Rewarded boosts: 2× online income for 30 min per ad (max 4 h, 6/day) on Home and Empire; double offline earnings once per return. Production: AdMob with Google's public test IDs unless BBE_ADMOB_APP_ID / BBE_ADMOB_REWARDED_ID secrets exist. QA: deterministic fake.
- Sound effects synthesized at runtime (SoundPool, non-blocking); Settings screen (sound, haptics, rename, about).
- targetSdk/compileSdk 36, AGP 8.10.1, Gradle 8.11.1; predictive back via OnBackInvokedCallback.
- Release: R8 shrink; signed only when BBE_KEYSTORE_BASE64 / BBE_KEYSTORE_PASSWORD / BBE_KEY_ALIAS / BBE_KEY_PASSWORD secrets exist (Actions artifact only). Version 0.9-dev1 (code 10).
Open: Play Billing IAP (Ad-free / packs), Play Games cloud save, UMP consent form, privacy policy URL, Play closed test.

## "10/10" pass — 21 Nov 2026 (commit 8a763f2, CI run 44883473707)
Verified: build, lint, unit tests; 30 device tests + lifecycle seed/verify on API 29 and 35; host suites (economy 521, save 5118, simulation 2186, finance 53, Market24 2401, Luxury 51, Prestige 111, SaveStore 19).
- Prestige → "List your company": Founder Shares (+2% income each, sqrt of run earnings / ₹1 crore); resets businesses, keeps properties, stocks, luxury. Old prestige levels migrate.
- Home city skyline grows with owned businesses; tap a building to open it. Floating "+₹" feedback on taps, buys, claims.
- Onboarding: name your company, guided goal chain, gifted 10 shares, tabs unlock progressively (Markets / Properties / Empire).
- Offline clock guard: changing the device clock no longer grants offline earnings.
- Cities as chapters: Pune ₹1 lakh, Bengaluru ₹10 lakh, Delhi ₹1 crore, Across Bharat ₹10 crore; one-time city bonus (10% of mark) + XP; save key chapterClaimed.
- Taxes tile replaced by Statement.
Open: monetization (rewarded ads, IAP, cloud save), targetSdk 36, release signing, Play closed test (12 testers × 14 days).

## Empire & Luxury milestone — 20 Nov 2026 (commit 2b2e046, CI run 44712282276)
- New `Luxury` system: 12 fictional items (3 supercars, 3 mansions, 3 private jets, 3 yachts). Luxury Score → reputation +1% business and rent income per 400 score (max +25%); per-item upkeep (60% offline); 70% resale; items persist across prestige; counted in net worth at resale value. Unlocks: mansions ₹1 crore net worth, yachts ₹10 crore, jets Prestige 3, some items Prestige 2–5. Default balance values — tunable in `Luxury.java`.
- Save: new keys lux0..lux11 (0/1, default 0). Older saves load with nothing owned. 51 host assertions; save round-trip suite extended (5,024).
- Figma 11:2 Empire hub, 34:183 Luxury, 34:319/34:444/34:571 categories implemented with code-drawn flat illustrations (placeholder for final art).
- Device tests 25/25 + save/restart PASS on API 29 and API 35. `RunSaveStoreChecks` compile list now includes Luxury/FinanceDisplay.
- Next: Taxes (55:273–55:669, needs approved rates), Crypto tab, badges, monetization/cloud save.

## Properties milestone — 20 Nov 2026 (commit 7cc94d4, CI run 44680996822)
- Figma 10:2 tab, 26:215 detail, 26:428 upgrades, 26:299 sell implemented; buy uses the shared confirm sheet. Formulas unchanged; `propertyActions` dialog kept for compatibility.
- Payback time replaces annual yield: at the idle-scale economy a ₹25,000 studio earns ₹13.8/min (pays back in ~30 min), so yields read as 29,000%+. No occupancy, payout countdown, value history, install timers or city switcher (not modelled).
- Device tests 24/24 + save/restart PASS on API 29 and API 35.

## Offline rules v2 — 20 Nov 2026 (commit ae42cba, CI run 44676046374)
- Approved by the owner on 20 Nov 2026: offline efficiency 60%, 80% for businesses with a manager, 8 h cap unchanged. Property rent and dividends use 60%. Savings interest accrual unchanged.
- Rules live in `Simulation` (`OFFLINE_EFFICIENCY`, `MANAGER_OFFLINE_EFFICIENCY`, `OFFLINE_CAP_SECONDS`, `OFFLINE_RULES_VERSION=2`). No save-format change; offline time comes from the existing saved timestamp.
- Away card shows a businesses / rent / dividends breakdown. Device tests 23/23 + save/restart PASS API 29/35.

## Markets milestone — 20 Nov 2026 (commit ffc5f8f, CI run 44673446225)
- `Market24`: deterministic 24/7 market. Prices are a seeded mean-reverting random walk of wall-clock time (5-minute steps from 2026-01-01, market factor, scheduled sector rallies ~8% of days and corrections ~6%, 3 h each). Offline catch-up is exact; 1D/1W/1M/1Y/ALL history recomputed; no new save keys. Existing saved prices are replaced by the market price on load (same 0.25×–4× clamp). 2,401 host assertions (`tools/Market24Checks.java`).
- Figma 9:2 Markets, 19:143 stock detail, 19:270 order sheet implemented. Device tests 23/23 + save/restart PASS on API 29 and API 35.
- Lint caught java.util.function on minSdk 23 — replaced with own interfaces.
- Next: Properties (page 7), then Empire, banking screens 38–42, tax 76–82, luxury, monetization.

## Businesses milestone — 19 Nov 2026 evening (commit 5657f52, CI run 44544443014)
- Figma 12:2 list (×1/×10/MAX bulk buy, chips, search, sort), 15:224 detail (tabs, sticky Sell/Upgrade, back), 15:349 buy sheet. Economy formulas unchanged; actions shared via `runBusinessAction`.
- Device tests 22/22 + save/restart PASS on API 29 and API 35. New test `figmaBusinessesListDetailAndBulkBuy`.
- CI now hides system ANR dialogs (Android 15 launcher ANR stole focus once).
- Deviations: no per-business revenue history chart (breakdown instead), no tax bill card, no level-25 milestones; 37:556 filter sheet and 15:465 not built as separate screens.
- Next: Markets tab (Figma page 6), then Properties.

## Next
1. Businesses tab 12:2 + filters 37:556 + detail 15:224 + buy sheets 15:349/15:465 against Figma.
2. Markets tab (per-stock history + candlesticks, 24/7 offline catch-up — needs versioned save migration).
3. Properties, Empire, then tax screens 76–82 and the 60%/80% offline migration (needs approval).

# v0.8 recovery and Figma handoff checkpoint — 17 November 2026

## Continuation r2 — current status

- Added `FinanceDisplay`: Indian digit grouping, lakh/crore labels, the approved `cr` format above 1,000 crore, two decimal places at most, negative/zero handling and explicit invalid-value placeholders. Large finite values no longer become scientific notation or overflow during rate conversion. Actual text clipping at extreme balances is NOT TESTED.
- Converted every native income/revenue/payroll/rent rate display, including the HUD, bank statement and property confirmation, from legacy per-second calculations to numerically equivalent per-minute values. Example: 0.44/second displays as ₹26.4/min. Existing prices, elapsed-time settlement, balances, save indexes and offline earnings are unchanged. The handoff's 60%/80% offline efficiency migration remains pending; current gameplay is still 50% with an eight-hour cap.
- Added a typed unsupported-save-version error. SaveStore examines both snapshot generations before selecting a supported save; an unsupported valid generation now blocks loading/writing instead of falling back to an older backup. Writes revalidate files even when called without a prior load. The recovery dialog explains version incompatibility.
- Added 47 executed formatter/rate host assertions, expanded host SaveStore contract coverage to 19 assertions, added three JUnit methods and two Android device tests. Android tests now contain 20 GameDeviceTest methods, plus separate lifecycle seed/verify classes. Newly added JUnit/device tests are NOT TESTED under Android Gradle.
- Final executed host totals: **7,604 domain/display assertions + 19 SaveStore contract assertions + 9 crash-classifier cases**. Java syntax parsing passed for 15 Android source/test files; shell syntax passed. See `docs/verification-20261117-r2/` for commands, logs and result JSON. Host API shims do not verify Android filesystem durability.
- Fresh GitHub branch read still returned HTTP 404. No new branch, commit, push or PR update. A fresh production/QA Gradle build attempt was BLOCKED by `Network is unreachable` while downloading Gradle 8.9. No current APK, Android unit/lint results, emulator results, screenshots or performance measurements exist for r2.
- All 91 Figma screen acceptance rows remain unaccepted: functional text changes and host checks do not establish layout fidelity. Five-tab baseline APK remains the first release milestone.

This r2 section supersedes the current-result statements in the original recovery notes below; those notes remain as provenance.

This is a complete Android Studio source snapshot, not a verified APK or a completed v0.8 release. No new commit or push was possible in this session. Do not replace a newer remote checkout with this directory.

## Source provenance

Working source: `phase3/BharatBusinessEmpire` recovered from the existing workspace. It retains the previous reliability/simulator work and the pending landscape, long-list, workforce and actual v0.7.1 fixture changes. The latest Library source archive found was Iteration 4; a search did not locate Iteration 26. `docs/figma/source-comparison.json` compares all 13 files from Iteration 4 with the working source. Four are identical, four differ and five exist only in the archive. The old BankMath implementation uses a different interest model; it has been preserved as a noncompiled reference, not installed over the current bank engine.

Private GitHub default-branch README, v0.8 source fetch and PR #2 reads returned HTTP 404. The current remote head/default branch and PR state could not be verified. There is no local Git checkout. Last previously verified remote head: `0f0cfc58a596cf13829fbc3014a7c0a5b444647e`, branch `dev/v0.8-simulator`; PR https://github.com/prakash28113/bharat-business-empire/pull/2 was draft at that earlier verification. These are historical references, not verification of this snapshot. Both remote branches and PRs are untouched.

## Changes in this checkpoint

- Protect unrecoverable existing save snapshots: loading throws a recovery exception instead of normalizing defaults or stale preferences. The same SaveStore refuses subsequent writes. The Activity shows a noncancelable recovery message and does not run income ticks, resume saves or pause saves. No reset/delete action is offered.
- Add nine executed host SaveStore policy assertions. These use Android API shims and do not establish real AtomicFile durability. Add an Android instrumentation test covering blocked recovery, recreation and original-byte preservation; it is NOT TESTED here.
- Add those host checks and the nine crash-classifier cases to the existing CI workflow.
- Begin approved dark-theme implementation with exact semantic colours from live Figma Home frame `6:2`. Apply to surfaces, cards, borders, text and primary buttons. Remove the previous blue header gradient. Layout, fonts and artwork are not yet Figma implementations; visual acceptance is pending.
- Read the actual current Figma developer handoff `62:2079` rather than superseded `21:179`. Export its 91-row live inventory, economy, tax and typography specifications. Track every frame in `docs/figma/screen-acceptance.csv`; partial native predecessors are explicitly identified.

## Implementation inventory

Native Java Activity with five tabs, native dialogs, custom Canvas chart and procedural art. AGP/Gradle project, Gradle 8.9 wrapper, JDK 17, compile/target SDK 35, min SDK 23. Production and disposable `.qa` variants. JUnit, Espresso and UiAutomator are test-only dependencies. Existing modular code: Economy, Simulation, GameContent, SaveCodec and SaveStore.

Existing systems: 12 businesses and filtering, business buying/selling/upgrades, employees/training/managers/automation/payroll, eight fictional stocks with single-share trades/watch toggles/basis/dividends and one chart, five property categories with buying/selling/upgrades/maintenance, savings and loans, missions/daily rewards/achievements/city milestones/prestige milestones. These are partial native predecessors, not accepted Figma screens.

Not implemented to the approved handoff: onboarding/profile flow, full financial history/FD schedules, tax ledger/payment/ad flows, AdMob, Play Billing/restore/consent, full city map/expansion, luxury showroom, online leaderboards, complete events, per-stock interactive history/candlesticks/offline market catch-up, all screen states and approved typography/assets/layouts. Existing screens use per-second economics and 50% capped offline income; approved handoff specifies per-minute economics and 60%/80%. This conflict needs a versioned configurable migration, not a label-only or silent economic change. Sample Figma balances must not be hardcoded as live state.

## Verification and blockers

Current executed results and exact logs are in `docs/verification-20261117/`. Host regression suite: 7,555 domain assertions on the final run (the earlier run passed 7,557; byte-by-byte save coverage count varies with serialized checksum/header length); additional SaveStore contract suite: nine assertions; classifier: nine cases. Java syntax parsing is not Android compilation. The new Android corruption/lifecycle test and prior pending emulator tests remain NOT TESTED.

Android build/unit/lint command was attempted, but Gradle distribution download failed with `java.net.SocketException: Network is unreachable`. No SDK/adb/emulator is available locally. Android 10 and 15 QA: BLOCKED for this snapshot. No new emulator screenshots, performance measurements or APK were produced. No physical device was used. Previous CI success must not be attributed to these local changes.

Figma Home and economy screenshots were reviewed from actual design context; these are design references, not emulator evidence. All 91 screen acceptance rows remain unaccepted. For the screen-level weighted score (visual 30%, functional 30%, persistence 15%, navigation 10%, responsive 5%, tests 10%), verified acceptance is 0% because no current Figma screen has completed those checks. This is not a claim that existing game code has zero functionality. Overall release completion cannot be responsibly estimated while source recency and Android verification are blocked.

## Resume and build

1. Restore authorized repository/CI access. Fetch the real branch and compare this snapshot before applying changes in small commits. Never force-push this recovered directory or replace newer code. Preserve PR #1, PR #2 and v0.7.1 branch.
2. With JDK17 and SDK35 available, run `java tools/RunRegression.java`, `java tools/RunSaveStoreChecks.java`, `python3 tools/check-crashes.py --self-test`, then `./gradlew :app:testProductionDebugUnitTest :app:lintProductionDebug :app:assembleProductionDebug :app:assembleQaDebug :app:assembleQaDebugAndroidTest`. Existing reliability CI packages signed debug APKs and runs API29/API35 QA. Execute the new recovery test before release. Restore Gradle/network access rather than removing checks.
3. Deliver an installed-and-launched five-tab APK baseline first, then implement Home `6:2` from approved assets/typography and plan the per-minute/offline economy migration. Continue across the 91-frame acceptance table with screenshots and persistent gameplay verification.

Expected APK outputs after a successful build: `app/build/outputs/apk/production/debug/app-production-debug.apk` and `app/build/outputs/apk/qa/debug/app-qa-debug.apk`. They do not exist in this checkpoint. No APK download link is available for this snapshot.

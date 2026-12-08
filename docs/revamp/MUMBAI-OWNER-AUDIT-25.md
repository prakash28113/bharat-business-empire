# Mumbai-only owner review, QA 25

Build the isolated test package, never a Play upload:
```sh
./gradlew :app:assembleQaDebug -PgullyMumbaiOwnerAudit=true -PgullyPhase2=true -PgullyPlaytestFixes=true -PgullyOwnerReview=true
```
ID: `in.gullytycoon.game.qa.ownerreview25`. Version 25 / 1.0.9-mumbai-audit. QA simulated ads, checkout and cloud; no Internet permission. This cannot update the owner’s installed applications or their gameplay saves. No production version number or signing authorization is implied.

## Audit changes
- The more compact Net Worth header keeps the label, balance sheet, tappable breakdown and exact spendable Cash.
- Market filters, side-by-side actions, chart range, search and order controls use spaced, wrapping touch targets and the current button design. The same enamel styling replaced legacy flat orange action overrides elsewhere without repainting badges or city art.
- Opt-in salaried managers withhold half of positive realized daily business profit after operating and consumed-stock costs. Each business keeps its own profit ledger; unattained earnings cannot pay a manager; optional offline bonus commissions apply only if bonus is collected. There is no upfront, fixed or cross-business salary. The paid permanent-manager option is unchanged. Older save records continue to load; fixed-shift fields are not reused as editable pay.
- Mumbai remains playable, including its local district. Other city routes and progression are paused, including Hyderabad even when an old save contains it. Mumbai’s stocks, property and luxury ledgers still work; paused crypto positions remain in saves but cannot be traded. Existing regional/crypto data is not erased.
- Licence purchase and the Watch & Earn reward now commit gameplay balances and entitlement/quota together. Tax Pay All can be retried after ad dismissal, and a sold business’s bill remains individually payable. The visual progression latches clear with New Game.

## Test boundary
The source audit reviewed Home/Map, Net Worth, Profile and Settings, Businesses/Supplies/Managers, Menu, Market, Real Estate, Hustles, Missions, Bank, Licences, Taxes, Luxuries, Store, and the offline/save flows. The testable scope is Mumbai and intentionally excludes suspended features. Coverage varies by route; neither a source review nor the isolated APK proves live Play billing, real rewarded ads, cross-device cloud recovery, or every physical-device/font combination.

Before any Alpha update, verify a license-test purchase and restore without a real charge, preservation of purchased inventory and consumables across reset and restore, conflict handling across two authorized clients, the highest Play version and active public upload certificate, and owner approval. Do not publish without those gates.

## Verified phone-test build

APK SHA-256 `3b2d550e389e0a8e66801abf8200541d84231419d9b295edf53df382feecaee2`, 32,438,842 bytes. Exact installed package digest matched on disposable offline Android 9 at 320 dp portrait width and 1.3× font scale. Host QA 125 and production debug 128 passed. The six Android probes passed: Mumbai layout, four-language Market and navigation 252; atomics and tax 24; legacy playtest fixes 59; Mumbai manager 19; Mumbai away/compact start 17; save and distinct ledger recovery 32 (403 assertions). The smaller header rendered both labels without clipping. Regenerated the Market test pointer through the app-owned view, not across windows. The development-only APK was delivered for the owner's phone test; neither it nor any App Bundle was uploaded to Play. Alpha stays on hold.

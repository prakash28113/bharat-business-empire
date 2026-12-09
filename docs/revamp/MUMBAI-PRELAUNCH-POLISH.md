# Mumbai prelaunch polish

Private owner QA only; current Closed Alpha is unchanged. The previous unsigned production candidate is superseded and must not be used. Base includes the approved taxi-sign cinematic.

- Compact HUD: larger icon and bold title, spendable wallet shown with a floor-rounded Indian denomination, never a hard-coded figure. The exact wallet remains in the breakdown and screen-reader text.
- Three bottom navigation controls are icon-only with retained accessible labels and selection. Settings is the ninth tile in Menu.
- The Mumbai tag opens a localized, read-only city list. Hyderabad, Bengaluru and Delhi show Coming soon. No travel path or feature flag is enabled.
- Headquarters uses the same painted stage artwork and valuation thresholds as the Empire screen. Its ground anchor is on the existing pad directly east of the fountain. This one pad is never available to businesses. Existing businesses or constructions occupying it are moved to an unused shop pad without changing their game state, and other valid positions stay fixed. Tapping it opens existing HQ details.
- Cloud Save is the first section in Settings. Owner review clearly identifies its phone-only save; the real Play Games sign-in and Sync now are unchanged in the store flavor.
- Crypto and regional gameplay remain held. The original motion intro now fills the viewport without stretching or green letterbox bars; only Skip uses system insets. QA uses a distinct app ID, a separate save and simulated services.

Build and run the targeted regression tests:
```
./gradlew -PgullyOwnerReview=true -PgullyPlaytestFixes=true -PgullyPrelaunchReview=true :app:testQaDebugUnitTest :app:assembleQaDebug
```

Phone scan: tap Net Worth, verify the wallet against the breakdown after a purchase, use all three bottom icons and open Settings. Tap Mumbai in both map sizes and check other cities are not actionable. Pan/zoom to the dedicated pad directly east of the fountain; the HQ should stay on the island and open its details. Also check large font, dark mode, and the four display languages.

### Company listing retired

The Home goal, HQ action and confirmation, historical listing banner, and listing-triggered restart no longer exist. Help and Munim no longer direct players to the old action. Previously earned Founder Shares and legacy save migration retain their existing income multiplier. Stocks, regular business progress, and net-worth/price checks are unchanged. Luxury items no longer require a prestige action that cannot be performed.

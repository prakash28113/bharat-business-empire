# Keep the first Hustle bonus with its payout

Before this change, finishing the first eligible Hustle wrote its order payout, set a separate profile preference, then attempted a second save of the ₹3,000 Kirana starting bonus. A failed write could leave a completed order and a consumed bonus but no bonus balance. This change stages the bonus and the one-time receipt in the same save as the order completion, wallet, run earnings and XP. A failed save preserves the order's Collect action and pays neither amount; retry the same order after storage is available.

The bonus is unchanged: ₹3,000 in game money, on the first completed Hustle before Kirana is owned or under construction. Existing `seedGiven` preferences still prevent double payments; this does not retroactively pay or reclassify past Hustles. The new flag is normalized in the existing save format. Ordinary payment math, XP, tax, cities and Play remain unchanged.

Use `tools/noncity-native/run-hustle-save.sh` in the isolated offline Android QA environment. It tests the real Menu Hustles button, forced-write failures, exact separately reopened wallet and marker, stale callback replay, and preserved legacy/under-construction eligibility. It does not require or exercise Play billing, live ads or a cloud account.

**Verified:** 177/177 QA and 180/180 production host checks. Android API 28 isolated test APK SHA-256 `3087a1f2c20914b7dadbbf84da5b2e00665ea9e9b549f5ae79232b1c8b8b36a2`: 76/76 native checks at 320 dp and 1.35 system font size, with zero charges or live sign-ins. No release.

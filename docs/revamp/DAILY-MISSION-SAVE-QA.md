# Save Mission rewards before showing them

Both existing Daily Mission claim buttons now use one code path. The UTC day, the claim bit, exact game cash and the existing 50 XP are saved together before any claim animation or credit. Failed writes leave the currently open Missions view and its same claim button intact. Old or stale action callbacks cannot give extra rewards after a successful claim, across a day change or after eligibility changes. Existing progression and reward amounts stay the same; the ₹10,000 goal now says cash, matching the existing condition.

This work does not alter other modes, milestone awards, store/daily login claims, cities, or Play. Use the offline non-city QA from `tools/noncity-native/run-mission-save.sh`. The Android probe drives the real Missions page, sets a prior collected bit, forces two failed saves and checks retry, exact reload, one-time XP and rejected stale callbacks.

Verified 180/180 QA and 183/183 production checkout-debug host tests. All 43 native checks passed on offline Android API 28 at 320 dp and system text size 1.35, using isolated QA APK SHA-256 `ded76bbb1e5486b05acdd7ee48547c0eb32e13fc7c4e4f815cdf269067ad72d4`. No live account, purchase, cloud or Play release was used.

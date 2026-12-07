# Phase 3 regional districts: operational QA pass

Stacked on the four-city travel lab in draft PR #26. This remains isolated from both public Gully Tycoon and the earlier Phase 2 test install. Mumbai remains first. Treat this as an operational QA slice, not a complete art pass or a release candidate.

- Hyderabad, Bengaluru and Delhi use the 17 named businesses each from Appendix A, with distinct namespaced plots and 10 candidate levels per business. Existing Mumbai content, rules and records are unchanged.
- Lab actions open and upgrade businesses, run timed construction at levels 1, 5 and 10, sell automatically only while stocked, and support restocking and Prestige. The previous shop at level 5 opens the next plot. The end-of-city travel gate uses the current city's 17 Prestige records. Test-only funds and appendix prices are not a final economy recommendation.
- The maps are clearly labeled schematic. Their touch targets open the correct plot, with a numbered list as a second path. Final painted maps, landmarks, stage art, ambient animation and region-specific audio are deliberately not represented by the schematic.
- The enhanced QA save stores city-local business records and their dashboard rollups together in one atomic write. Existing Travel Lab records read without migration. Unsupported data is left untouched. Departure freezes the city's logical clock, so it neither earns nor completes construction while inactive. No balance, assets or settings are transferred between cities.
- The old test package fails closed on a new extended record rather than overwriting it; no destructive migration and no production format change.

## Verification and boundaries

* 86 Gradle unit tests pass (including all 510 regional levels, stock exhaustion, timer freezing, malformed saves and unchanged earlier tests).
* Default production flag is still hard-off. Local builds only; no signing-key replacement, import of Play data, paid CI, merge or release.
* Physical handset verification, complete painted assets, full localization/accessibility, final economy, city-local staff, bank/tax and services, cloud/reinstall and purchase-test gates remain open.

The owner requested to test everything together after Phase 3; do not request intermediate APK reviews.

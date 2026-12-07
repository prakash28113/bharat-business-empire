# Phase 3 regional map art: Hyderabad foreground pilot

**Scope:** the regional district screen in the disposable travel QA variant. This is an original decorative Hyderabad Old City vignette, not the full painted district. Bengaluru and Delhi still use the schematic. No Mumbai art, pricing, saves, district simulation, network calls or release settings were changed by this patch.

- The rendered board uses one proportional transform for the map and its touch inverse. The 17 plot IDs and centers are unchanged; every plot is a true 2:1 diamond regardless of view size. Letterbox space cannot activate a plot. A reserved foreground region cannot occlude a plot or intercept taps.
- Hyderabad's Charminar and adjoining Old City buildings use original generated painted artwork, not downloaded or reused game artwork. The QA-only WebP is 720 × 261 px with alpha; SHA-256 `3c5e7aade4b29bb923f3753ceeebb04c8588fdeff170efd58c0d383a87ce3d44`. It is derived from an original 2172 × 724 RGBA master (SHA-256 `9682ae28ee04ef88da5811d3c025604fd8a35245d07c1686dfbd0e8c9dcdc2d1`): crop box (174, 4) to (1998, 665), proportional Lanczos downsample, WebP quality 90. It renders proportionally and is absent from the production source set. If the file does not decode, the plots remain playable.
- Three trial Vegetable Shop stage images were inspected but not added. They did not establish the same visible 2:1 footprint and front contact point across all three stages. Do not treat those concepts as fitted business art.

The offline Gradle run passed **89 unit tests in QA Debug and 89 in Production Debug**, including 510 center/rim hit assertions at six sizes, 20,026 no-hit samples in the foreground box and invalid-coordinate cases. The actual package includes the WebP. Compared with the Phase 2 review APK, the 270 non-launcher PNG/WebP resources are byte-identical. The eight launcher resources differ in the reconstructed QA build; the patch makes no launcher changes.

## Emulator review

API 28 at 720 × 1280, 320 dp wide, 1.3× system font: **95 native checks passed** on the packaged QA app. A disposable Mumbai Prestige fixture allowed travel to Hyderabad; native Android view touch events picked all 17 expected logical plots, and tapping the painted foreground did not pick a plot. The [captured Android screen](phase3-qa/hyderabad-foreground-api28.jpg) shows the art inside the reserved region with no overlap. It also shows the long regional title ellipsized and the shared Net Worth label clipping at this narrow layout. Fix both before a combined review build. This is not a real-device result.

## Remaining acceptance gates

- Replace schematic terrain with distinct, coherent Hyderabad, Bengaluru and Delhi maps. Place landmarks outside business footprints and validate depth/road/plot margins at native phone zoom. Approve 1/5/10 art for all named regional businesses; no nonuniform scaling.
- Complete city-local staffing, finance, obligations, services, luxuries, local audio, guidance and settings under the approved plan. Provisional prices are QA fixtures only; no adoption of unapproved economy/leaderboard policy.
- Complete localization, accessibility, privacy-conscious telemetry, authentication, restore/conflict handling, and optional rewarded ad and billing validation. Real-device, Play license-test purchase and two-device cloud conflict checks are still open.
- Keep the owner handoff to one combined build after implementation and internal verification. No release, rollout or merge without their approval.

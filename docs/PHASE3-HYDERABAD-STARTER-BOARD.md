# Hyderabad starter neighborhood: grounded QA art pilot

This is the visual and touch integration for Hyderabad's first three business families, not the finished three-region art pack. Only the travel QA variant loads these assets. The standalone default/build-20 app, Mumbai and other cities' rules, plot placement and wallet behavior do not change.

- A new original daylight board replaces Hyderabad's numbered diagnostic diamonds with cream pads, lanes, border planting and a lake pocket. The existing Old City foreground remains a separate layer. The lake's central plinth and standing statue are a stylized reference to [Hussain Sagar](https://hyderabad.telangana.gov.in/tourist-place/hussain-sagar-lake/); the earlier Old City vignette references [Charminar](https://hyderabad.telangana.gov.in/tourist-place/charminar/). No site photography is embedded or used as a texture. This is not a surveyed street map or claim of street accuracy.
- Chai has a terracotta hip roof and brass tea counter; the vegetable stall has a low green single-slope roof and produce display; Kirana has a limestone terrace/parapet, stocked shelving and short blue sign bands. These are original, geometry-controlled illustrated candidates, not claimed to be the finished painterly art direction. The renderer uses the actual business level to pick 1/5/10; a vacant lot stays vacant. The original hit tests and stable 17 plot IDs are unchanged. Android accessibility still offers every business in the list.
- Every drawn building uses one proportional transform and one ground contact. Stage-10 ground width is about 44 in an 80-unit parcel and the smaller stages keep the same front point. The new assets leave the old foreground noninteractive. Existing out-of-supplies copy remains, with a small conditional board warning drawn separately from the artwork; the visual updates from the same current district state as the controls. No painted permanent numbers or plus markers.

## Reproduce

Run `tools/phase3-hyderabad/render_stages.py OUTPUT kind` for `chai`, `vegetable` and `kirana`; export the resulting SVGs at 340 px width with Inkscape. Run `render_terrain.py filename.svg` and export that SVG at 900 px width. The pad positions mirror the frozen Java coordinate contract, and the unit tests and actual view touches verify the contract. After building, `python3 tools/phase3-hyderabad/verify_pack.py qa.apk` checks the nine stage assets plus the terrain PNG against the APK, checks alpha and the shared camera envelope and confirms the earlier foreground is still present.

Both offline Gradle unit variants passed 96 tests. QA APK reproduced with both connected preview flags and no network entitlement or prices changed. Package inspection verified 10 byte-identical added assets and the previous Old City art. This is not production visual acceptance, Android 10+ or physical handset approval, and the preview must not be published.

## Still open

Finish the visual art and places for the other 14 Hyderabad businesses, deepen the landscape/landmark rendering, and build the distinct Bengaluru and Delhi districts and remaining city services. Keep longer-text, privacy/cloud/Play and buyer-flow tests on their separate acceptance gates. Do not send an interim build as if Phase 3 were complete.

## Native board replay

The exact QA APK `3742dbfc7bedd2492a3e8427c3be09b48b25376ba96eb6afcbaf94c8d28c41c8` passed **77 native Android view and Canvas assertions** on the API 28 emulator at 720×1280 / 320 dp, 1.3× font. Dispatched real `MotionEvent` sequences to the board for all 17 unchanged plot centers; the foreground lake and Old City did not select anything. Ordinary Restock committed supplies and the UI stopped reporting out-of-stock. The fixture used valid predecessor levels and did not claim production player progress. The first full-screen capture was occluded by an emulator System UI dialog, so the replay recorded the exact Android board Canvas directly; these are not physical handset or compositor gesture checks.

- [Stage one Android view](phase3-qa/hyderabad-stage-one-native.png)
- [Three active shops on the Android board](phase3-qa/hyderabad-board-native.png)

The alpha-mask proof places every ground contact inside the 90% diamond; that numeric result does not certify roof occlusion for future tall businesses.

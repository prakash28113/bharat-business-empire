# Hyderabad integrated art preview (Travel Lab QA)

This combines the painted Hussain Sagar shoreline, existing Charminar, provisional Irani Chai Stage 1 and three small Old City street props. It is an isolated candidate, not a complete map. Mumbai still opens first; live Closed Alpha and Production remain unchanged.

| Art | Runtime placement |
| --- | --- |
| Hussain Sagar waterfront | Existing optional overlay in the foreground from map draft `13615b4`. |
| Irani Chai | Plot 0, only existing Stage 1 (levels 1–4); existing proportional transform and pivot (56,55). Missing or wrong-sized art falls back to the legacy image. Candidate bytes match `19c9136`. |
| Lantern, teal bench and bougainvillea planter | Decorative-only anchors at (366,250), (385,253), (405,256), after the Old City backdrop and under business overlays. Each is optional and size-checked. Candidate bytes match `49e536b`. |

The rail study is intentionally not packaged because its angle is not aligned to the map projection. All art is in the QA source set and only requested through the established Travel Lab gate. Existing production assets, travel preferences, plot center calculations, hit logic, save and economy are not changed.

[Small board composition](phase3-qa/hyderabad-integrated-320.jpg) · [Detailed composition](phase3-qa/hyderabad-integrated-900.jpg). These are offline board composites, not Android screenshots. Widths 320, 648 and 900 passed alpha/anchor checks and whole rectangle clearance: props do not intersect one another, the existing tree positions, Old City opaque artwork, or any of the 17 plot diamonds; shadows also clear the plot diamonds. Review at actual art scale confirmed the shop sits inside its first diamond and the lantern, bench and planter sit on the Old City foreground strip. For reproducible art tests run `python3 tools/phase3-hyderabad/verify_integrated_preview.py`.

`HyderabadPreviewArtTest` ran the geometry and selection assertions against the same Java source logic using a host JShell harness (810 passing assertions), including plot centers and near-edges, scenery misses across five viewport widths, size fallback and no binding to other levels/plots. Android Gradle/native build and physical phone appearance/readability remain unverified; do not publish this candidate.

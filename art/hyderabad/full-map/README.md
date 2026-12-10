# Hyderabad painted map — revised art candidate

This design replaces the **rejected rectangular first pass** from commit 2ffd85e. Do not wire that older artwork into the game.

This second composition targets the signed-off Mumbai art language: actual reference blob f4e4690670c622e5b4b623f5d8662c594d4da8be, edge-to-edge wide composition, 2:1 diagonal road axes, a roundabout fountain, and staggered parcels. The Hyderabad art incorporates a lower-scale Charminar by the water, a garden pavilion and bazaar plaza. The [Charminar](https://hyderabad.telangana.gov.in/tourist-place/charminar/) and [Hussain Sagar](https://hyderabad.telangana.gov.in/tourist-place/hussain-sagar-lake/) motifs represent stylized in-game locations, not surveyed geography.

The 1916×821 opaque asset has **17 clean open plot interiors**, independently visually checked and found by the turf segmentation script. Two green parcels in the initial diagonal sketch were intentionally converted to recognizable scenery (upper-left terraced garden and right bazaar gate). No playable business buildings are baked onto the open lots. The numbered JPG and diagnostic centers are not game art or tap regions.

The fixed older QA board remains untouched. Candidate old IDs are a provisional minimum-distance bijection, not design or placement approval. Measure plot boundaries, preserve existing IDs, validate sprite footing, touch, camera and roads in a disposable branch before any QA integration. No Alpha or Android build change.

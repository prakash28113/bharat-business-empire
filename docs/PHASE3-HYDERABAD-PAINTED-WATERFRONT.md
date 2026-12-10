# Hyderabad painted waterfront (Travel Lab art candidate)

This reversible first map-art slice replaces only the schematic Hussain Sagar patch with an original painted foreground vignette. Its focal point is a standing white-stone Buddha on an island, with dark teal water, warm stone Tank Bund promenade, mature trees and a small docked passenger boat. The reference is the [Hyderabad District tourism description](https://hyderabad.telangana.gov.in/tourist-place/hussain-sagar-lake/), not mapped road geometry or copied photography. This tile is game-scale art, not a surveyed model.

- Reuses the existing 450 × 265 Hyderabad travel board, existing business and vacant-plot art, all 17 stable hit targets, and the currently painted Charminar/Old City layer.
- Renders below Charminar only when the Hyderabad Travel Lab QA source set provides an exact 162 × 106 tile. A missing or wrong-sized tile falls back to the old map art.
- Changes no travel gate, economy, save, interaction, production asset, build flag, city ordering or Mumbai code.
- [Composited art preview](phase3-qa/hyderabad-painted-waterfront-preview.jpg) is an offline composition at the actual board coordinates, not an Android screenshot.

The QA check proves all four two-pixel borders are exact RGB matches to the old map, and the rectangle at map coordinates (116,203)–(197,256) cannot intersect any of the 17 plot hit diamonds. The patch has an opaque replacement background, so neither the old flat oval nor a rectangular edge shows through.

Reproduce from the repository root: `python3 tools/phase3-hyderabad/compose_lakeshore.py`. To regenerate with Pillow and Inkscape, append `--write`. The source WebP under `tools/phase3-hyderabad/art` is the packed original cutout. Native QA compilation and a handset visual run remain unverified; this is not a completed Hyderabad map or release.

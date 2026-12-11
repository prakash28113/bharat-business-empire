# Hyderabad metro: full-span QA preview

12 teal painted cars (previous review: 5). Cars have 29 reference-pixel pitch, two track supports 24.8 reference pixels apart, and a 12% wider painted profile perpendicular to the wheel baseline. The unchanged visible track is 320.22 reference pixels from the map's left edge to its top edge. At 7.144 seconds, the two end bogies lie beyond opposite map edges while all cars remain on the modeled route.

Renderer expects the exact Cyber Towers reference (`cyber_source.png`, pinned SHA-256 in the report) alongside `painted_metro.py`. For the sprite use the original `Hyderabad-metro-contrast-v3.png` or tracked `Hyderabad-metro-teal-review.webp`. Run `python full-span/render.py` from `art/hyderabad`, then feed its fixture.csv to qa/TestMetro.java after compilation. 42,722 geometry checks and 116,455 Java/Python parity checks passed. Still a QA preview: no Android view wiring, release or Alpha change.

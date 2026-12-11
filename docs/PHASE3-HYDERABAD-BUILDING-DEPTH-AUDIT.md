# Hyderabad visual depth audit — QA, December 11

The 17 families and 51 exact 1/5/10 stages passed placement clearance, not visual acceptance. This audit measures silhouette bounds and fitted ground widths in the same 1200×514 map coordinates. Bounding width is neither footprint area nor door scale. Example at level 10: Clothing is 68.3×111.7, but the hospital is 60.9×49.1. The café, hotel and shops appear mostly as uprights with shallow roofs. Hospital, factory, lab and EV footprints use only 35–41% of their plot's horizontal span. The assets pop away from the map because edges and lighting do not consistently match the streetscape and some street entries end in grass.

| Building | Shape to use on next art pass |
|---|---|
| Irani Chai | Broad, low tiled café with a lower verandah |
| Vegetable Shop | Open frame, covered produce bays, shallow canopy |
| Kirana | One-storey corner store with adjoining storage wing |
| Restaurant | Courtyard, lower side kitchen and deep street canopy |
| Clothing | Low arcade, staggered wings and projecting cloth awnings |
| Salon | Shopfront awning, stepped side wing and recessed door |
| Gym | Low wide training hall and lower entrance lobby |
| Pharmacy | Small deep corner storefront, legible sign, restrained bulk |
| Hotel | Taller stepped wings around a low porte-cochère |
| Cinema | Broad low screening hall, distinct high marquee and lobby |
| Shopping Mall | Multiple connected roof volumes and visible entrance |
| Hospital | Broad central portico and two low wings with courtyard |
| Factory | Wide low sawtooth hall with loading annex |
| IT Company | Two stepped towers, low podium and recessed entrance |
| Bank | Broad masonry portico; shorter side wings |
| Pharma Lab | Low connected lab wings with roof volumes and courtyard |
| EV Manufacturing | Broad multi-bay assembly plant with clear loading apron |

Scale by building role, not identical width or image canvas. Use a consistent door/storey scale across assets, matching the painted city and map axes. Reserve landmark height and keep entrance/road clearance. Each stage should add space or a distinct wing instead of scaling the same object taller. Keep sprites separate, retain lot IDs/ground positioning and test 1/5/10 at phone and zoomed map scales. The concept paintover is directional and not a runtime map or source of geometry.

## Metro — implemented in Hyderabad QA only

Increase the train's dimension perpendicular to the rail from 1.12 to 1.68, for a 50% fuller profile with unchanged bogie centerline and train length. This improves visibility without editing the painted rail or moving cars. Desktop projection: 95,128 assertions; 157 samples spanned both edges; maximum wheel anchor error below 0.00001 map pixels. Across 994 rail positions, no raster overlap with the union of all 51 current building sprites. Re-run after changing building sprites. Android visual acceptance remains open. No Alpha change.

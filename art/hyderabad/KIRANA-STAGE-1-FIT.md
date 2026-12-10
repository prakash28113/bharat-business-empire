# Hyderabad Kirana • Stage 1 painted candidate

The Old City grocery shop pairs a flat limestone terrace and stocked grocery counter with the existing Irani Chai painterly style. It is a separate art candidate only. No runtime asset binding, Mumbai asset, Alpha or production change.

- Artwork references: the exact PR #26 Hyderabad Kirana Stage 1 geometric sprite at 7b635a89926117e042250e6069838982d103ac50 and the painted Hyderabad Irani Chai source at 19c9136284f94e52d5d34360cdc2dab25527aaac. No external image textures.
- Raw source is 1254×1254 true RGBA. The packed 340×323 PNG uses proportional scaling and transparent padding only. Measured footprint slopes +.49922/−.50078, contact x169.064/y290, width 26.734 logical units. The 3× mask check passed all 48 other plot/stage pairings with no opaque overlap. Exact hashes and technical measurements: kirana-stage-1-fit.json.
- To reproduce: stage the exact PR #26 app/src/qa/assets/phase3/hyderabad asset directory locally, then run Python 3 verify_kirana.py kirana-stage-1-painted-reference.png path/to/hyderabad kirana-stage-1-fit.png kirana-stage-1-fit.json with Pillow, NumPy and SciPy.
- Stages 5 and 10 are not painted: existing geometry filenames kirana_stage_5.png / kirana_stage_10.png; preserve 340×323 and x169.5/y290 ground point, projected widths 34.737 / 44.613, same ±0.5 projection and flat terrace. Add credible merchandising growth (wider shelf counter, second bay at the highest stage) rather than simple upscaling or a chai-style roof. 
- Not yet checked in Android, in the new Hyderabad map, or in an APK. No restaurant/salon or other business is represented by this fit.

# Hyderabad Irani Chai · Stage 1 painted art fit

This is a source-only candidate. It is not wired to any build, and neither the Hyderabad travel draft nor live Mumbai/Alpha is changed. The reference for palette and material was the existing painted Mumbai Vada Pav shop; the exact shape and layout were guided by the Hyderabad Stage 1 Chai asset on the parent. Image-generation geometry v1 was rejected for shallower ground axes. V2 includes an arched hatch, bronze tea urn, teal shutters, tiled roof, and a small painted sign.

- Raw 1254×1254, true RGBA, SHA-256 `24e8a7af42cde25f69e8bb9bc6e27d7f08e6996cd8045a10c7b7edb8f14bb03b`; footprint edge slopes 0.4933, -0.5002 against ±0.5.
- Packed without axis warping at 340×323; alpha bounds 92, 108, 249, 290, ground contact (169.911,290), logical width 26.734. Packed QA PNG SHA-256: `061241879eaa458435df6d3afa93188afc9c1dcebb9df457c80293a6bfbf37fe`.
- The plot loader uses center (56,37), ground (56,55), 80×40 parcel, one proportional transform, unchanged tappability, and a provisional Stage 1 width allowance of 25.4–27.7 logical pixels. Fitted edge slopes 0.4892, -0.4993 at 340×323 are within the sampling tolerance.
- Compared the candidate against 48 existing legal other-parcel combinations: 47 have disjoint alpha bounds; the parcel 4 Stage 10 envelope intersects but a mask comparison at 3×, alpha threshold 104, found no intersecting pixels.
- Not checked: physical Android, Android Canvas render, production art acceptability, Stage 5/10 art, actual in-game binding, or placement against future board artwork. 

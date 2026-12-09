# Gully Tycoon: single-scene motion intro

Dec 9, 2026. The approved Mumbai taxi-sign title is active in this draft. One locked original illustration of a Mumbai chai stall, with an ivory-and-mango enamel GULLY TYCOON wordmark, dark teal trim and black-and-yellow checks. Steam rises from the cup and kettle and lamps shimmer. No cuts, camera moves, music, reused game map, third-party game art or online dependency. Only the title changed from the brush-lettered option; the illustration, tagline, motion and playback timing are held.

- Backdrop `tools/art/intro/chai_scene_original.png`: SHA-256 `663030eeb2af6ec2b1ca91b6e28dca6800e8ee7adf79fc45659f3af59ed50124`.
- Approved transparent taxi-enamel wordmark `tools/art/intro/gully_taxi_wordmark_original.png`: SHA-256 `5e759bf551f7d96366dc58980a23d0d48e9daccace24850f54e634ba85a9dc78`. Original built-in image-generation asset requested in the style of vintage Mumbai taxi enamel, no additional lettering. The brush alternative remains available as source art.
- Bundled `app/src/main/res/raw/gully_intro.mp4`: 6.0 s, 720×1280 H.264, 24 fps, 144 frames, silent, 1,346,307 bytes, SHA-256 `b7a96ab6b09f69bdae17384789909d596c259de25e2a82762f280708d60717ba`.
- Render: `python3 tools/art/render_gully_motion_card.py tools/art/intro/chai_scene_original.png tools/art/intro/gully_taxi_wordmark_original.png app/src/main/res/raw/gully_intro.mp4`.

No loading bar: startup loads the save and draws the initial game screen before showing the optional local clip. Progress through the clip is not loading progress. Skip is still available, and completion, a media failure or the safety timeout returns to the existing screen. No artificial delay added. Revisit only if device testing finds a real wait that needs feedback.

All frames decoded on desktop; eight raw sampled frame pairs matched exactly outside the title area. A disposable QA28 resource test verified the exact new embedded media SHA and resource ID, unchanged 297 other archive entries and v2 signature. No new Android playback claim. First-launch, Skip and reduced-motion gates unchanged. No Alpha or production change.

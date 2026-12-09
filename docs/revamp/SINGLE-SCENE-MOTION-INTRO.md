# Gully Tycoon: single-scene motion intro

Dec 9, 2026. One locked original illustration of a Mumbai chai stall, with a fixed custom GULLY TYCOON sign-painter wordmark in coral, mango and dark teal. Steam rises from the cup and kettle and lamps shimmer. No cuts, camera moves, music, external dependency, reused game layout or third-party game art. The title redesign changes only the original typed wordmark; the scene, tagline, motion and playback timing are held.

- Original backdrop `tools/art/intro/chai_scene_original.png`: SHA-256 `663030eeb2af6ec2b1ca91b6e28dca6800e8ee7adf79fc45659f3af59ed50124`.
- Original transparent illustrated wordmark `tools/art/intro/gully_wordmark_original.png`: SHA-256 `2a56d446d9c656a966be7ac6847c90bd043899d943e6585d18ee97a60f5dd45c`. Built-in image generation prompted for hand-brushed Mumbai sign lettering, a bouncing baseline, coral and mango, petrol-teal outline and a few painted stars. Visually checked at the baked portrait size.
- Bundled `app/src/main/res/raw/gully_intro.mp4`: 6.0 s, 720×1280 H.264, 24 fps, 144 frames, silent, 1,365,362 bytes, SHA-256 `76744661e0a6cc201855e41784c4e0d60297101dfcb9f432fe1b1ed981aee52e`.
- Render: `python3 tools/art/render_gully_motion_card.py tools/art/intro/chai_scene_original.png tools/art/intro/gully_wordmark_original.png app/src/main/res/raw/gully_intro.mp4`.

Decoded all frames on desktop. Eight sampled raw frame pairs matched exactly outside the title band. A local disposable QA overlay retained all 297 other archive entries, matched the embedded MP4 hash and raw resource ID, and passed signature verification. No new device playback claim. The original first-launch, Skip and reduced-motion gates are unchanged. No Alpha or Production change.

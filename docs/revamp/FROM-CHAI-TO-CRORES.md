> Historical multi-shot concept. The active draft now uses the [single-scene motion intro](SINGLE-SCENE-MOTION-INTRO.md).

# From Chai to Crores

A six-second portrait, offline first-launch cinematic for Gully Tycoon. A chai seller raises his last cup like a trophy and suddenly faces a whole queue. Both camera views are original illustrations with their own perspective and original characters. No gameplay map, original app layout, or other game's footage, characters or branding appears in the movie. The animation uses camera movement, timing, the reaction cut and an animated wordmark. Music, kettle and horn sounds were synthesized for this intro; there is no voice-over or outside recording.

The clip is H.264 baseline, 576×1024 at 24 fps with AAC mono. The native Skip action is visible immediately, has a 48 dp minimum target and can be reached with Back. New players see it at most once. Existing empires, reduced-motion settings and touch exploration bypass it. Losing focus or an unavailable decoder returns to the normal new-player screen instead of trapping the player. Settings such as silent mode and disabled sound mute the intro. A new game does not reset this install-level flag. No download, network permission or layout change in the normal game is required.

Regenerate from this checkout with:

```sh
python3 tools/art/render_gully_intro.py . app/src/main/res/raw/gully_intro.mp4
```

Build a separately installable intro review on the QA25 base with:

```sh
./gradlew :app:assembleQaDebug -PgullyIntroReview=true -PgullyMumbaiOwnerAudit=true -PgullyPhase2=true -PgullyPlaytestFixes=true -PgullyOwnerReview=true
```

Review App ID: `in.gullytycoon.game.qa.intro28`. This app uses its own save and simulated Play integrations. Do not upload it to Play or install any same-package debug/test build over the owner’s existing game. This intro branch neither replaces nor changes the currently prepared separate Closed Alpha bundle.

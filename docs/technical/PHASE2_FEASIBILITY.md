# Phase 2 technical feasibility (Godot 4, 2D isometric)

Evidence tiers: **T1** = ran in this session (headless/software); **T2** = documented by vendor/plugin pages I read (web, Nov 2026), not run; **T3** = not researched/tested, needs verification.

## Engine decision: NOT FINAL
Recommendation: Godot 4.4 is **viable on paper and in headless tests, unproven on Android**. Select the engine only after Android export + emulator + one physical device pass.

| Area | Tier | Evidence |
|---|---|---|
| Iso ground (TileMapLayer), Y-sorted sprites, atlases (AtlasTexture) | T1 | prototype `prototypes/godot-feasibility`, 33 headless tests pass, software-GL render captured |
| Depth sorting | T1 | front-corner Y-sort alone gives ties for mixed footprints (34 violations in test). Use modular 1×1 sort objects (exact) or topological z-pass. Rule: art is built from per-tile sort objects |
| Camera pan/pinch | T1 (logic) | fixed-point pinch math unit-tested; real touch feel T3 |
| Responsive HUD | T1 (layout math) | dp-based sizing across several window sizes/landscape; real device T3 |
| Versioned atomic save | T1 | save.json/.bak/.tmp, payload_json + sha256, int64 as decimal strings; corruption fallback tested |
| On-demand city packs (PCK) | T1 | `load_resource_pack` loads a Mumbai pack in test |
| Android export (minSdk 29), APK size, emulator API 29/35, frame timing | **T3 — blocked** | GitHub Actions jobs refused to start: "recent account payments have failed or your spending limit needs to be increased". Local env cannot reach Android SDK hosts. Needs billing fix by owner or a local run |
| Traffic/pedestrian animation cost | T3 | not measured on device |

## Services (all T2 unless stated; nothing tested with real accounts)
| Need | Option | Findings | Cost |
|---|---|---|---|
| Play Billing | `godot-sdk-integrations/godot-google-play-billing` (Godot 4.2+, v3.2.0, Mar 2026) | needs Gradle build; purchases must be acknowledged within 3 days or are refunded; handle PENDING; test only via Play testing track | Play fees only |
| Rewarded ads | Poing Studios AdMob plugin (Godot 4.2+, rewarded format, editor mock ads) | official Mobile Ads SDK wrapper | AdMob free to integrate |
| Google sign-in, leaderboards, saved games | `godot-play-game-services` v3.2.0 (sign-in, leaderboards, snapshots) | Play Games v1 SDK is being removed in 2026; plugin's v2 status T3 | free |
| Cloud backup | Play Games Saved Games | max 3 MB per save; stored in player's Drive quota, not billed to developer | free |
| Leaderboard security | Cloudflare Workers Free + D1: 100k requests/day, D1 5M reads/100k writes/day, 5 GB (free limits enforced from 1 Sep 2026) | Firebase Spark has **no Cloud Functions** (needs Blaze) so not usable for server validation | free tier; account sign-up needed; no card verified |
| On-demand city assets | Play Asset Delivery on-demand packs (512 MB each, 2 GB total, 50 packs) or HTTP-downloaded PCK | Godot has no PAD plugin I could verify (T3); PCK over HTTP works (T1) | PAD free; HTTP host free tier T3 |
| Account deletion | Play policy needs an in-app path and web link where accounts are created in-app | with Play Games sign-in only, deletion = unlink + delete Saved Games; T3 verify policy text | free |

## Leaderboard security design (plausibility-bound)
Client submits score + run summary; Worker checks against the simulator's maximum plausible net worth for elapsed active time (`tools/economy_sim`), rejects outliers, rate-limits per player. Cannot stop a determined cheater on an offline game; goal is to stop trivial tampering. Not built.

## Risks
1. Android export unproven. 2. Plugin versions track Godot 4.2+; compatibility with 4.4 AAR builds T3. 3. Play Games SDK transition. 4. Free tiers can change; Workers D1 limits already changed in 2026.

## Next
Fix GitHub billing (owner) → re-run `godot-feasibility.yml` → read results from branch `godot-results`.

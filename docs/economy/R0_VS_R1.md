# R0 vs R1 — exact differences (decision E3–E5)

R0 = the blueprint rules exactly as written. R1 = the recommended rules. Source: `tools/economy_sim/params.py` (`rules_r0()` and defaults). Results: `docs/economy/summary_v2.json`, `archetypes.csv`.

| Item | R0 (blueprint) | R1 (recommended) |
|---|---|---|
| Base offline earning | 30% of income, up to 8 h | same |
| Offline rewarded ad | restores to 100% | lifts to 45% |
| Offline ads per day | unlimited | 1 |
| Daily offline pool | none | 480 min (8 h) of offline credit per calendar day |
| Max offline duration per absence | 8 h | 8 h |
| Cash rewarded ads | 5 per day, each 10 income-minutes | 3 per day, each 5 income-minutes, capped at 10% of the next unlock cost |
| Missions | 10–30 income-minutes | 8–20 income-minutes |
| Check-in frequency effect | checking in every 8 h at 100% ad credit ≈ the game earns 24/7 | check-in cadence matters less; max ~one ad boost a day |
| Progression advantage of ads | large (R0 ad user: ~35 days vs 89 days for a non-ad player in Hyderabad) | moderate (frequent ad user 57 days vs never-ads 89) |
| Players who never watch ads | finish, but far behind ad users | finish all four cities inside the target bands (Hyderabad 89, Bangalore 149, Delhi 178 days for the slowest archetype) |
| Compulsory ads | none | none |

## Why R1 is recommended
R0 makes the ad the optimal play and turns the game into a "watch every 8 hours" chore; a player who skips ads is 2.5x slower. R1 keeps ads useful (about 36% faster for a frequent ad user) without making them required.

## Limits
- Numbers come from a deterministic simulator with behavioural archetypes, not real players. They are calibrated targets, not validation.
- Seed variance is unrealistically low (simulated players are consistent). Real spread will be much wider.
- Needs owner approval before any change reaches the live game.

> **Phase 1 corrections apply:** recovery (restructure, not relief/grant), property tiers (not income-linked), markets v2 and the full R0/R1 table are in `docs/economy/PHASE1_CORRECTIONS_REPORT.md` and `docs/economy/R0_VS_R1.md`. Where they differ, those files win. Prestige never resets progress; XP removed; saves are versioned (minSdk 29).

# Economy simulation report (Phase 1)

**Verdict: the economy is NOT yet shown to be balanced.** The simulator works and is reproducible, but the targets I tuned to are my own choices, ad-assisted players beat them by large margins under the blueprint rules, and the result is highly sensitive to a few parameters. Do not describe this as balanced.

## Method
Event-driven, deterministic wall-minute simulator in `tools/economy_sim/`. Greedy human-like buyer: opens a new business as soon as affordable, otherwise levels up, then hires and upgrades staff, with a tax reserve. Ledger conservation is asserted on every run. Results are model outputs, **not player data**. Re-run: `cd tools && python3 -m economy_sim.scenarios`. Charts in `docs/economy/charts/`.

## Pass / fail
| Check | Result |
|---|---|
| Ledger conservation, idempotency, overflow, clock tests (8) | **Pass** |
| Determinism (same seed, same trajectory) | **Pass** |
| Slow player (1 session a day, no ads) finishes Hyderabad/Mumbai/Bengaluru/Delhi at 89/119/149/178 days | Pass **by construction**: I calibrated to these. Not evidence they are the right targets. |
| Second business opens in first session | Pass (minute 10), after raising start cash to ₹4,000 and halving early costs. A change from the blueprint. |
| Ad/active players stay within sensible bands under R0 | **Fail.** Casual with ads finishes Hyderabad in 35 days vs 89 for no ads. Active player 14 days, grinder 12. |
| Same under R1 | **Partial.** Casual 57, twice-daily plus ads 56, active 50, grinder 45 days. Ad players are still about 36% to 50% faster than slow players. Whether that is acceptable is an owner decision. |
| Absence of 30–180 days recovers without losing time | Pass for players who paid tax before leaving. A "never pays tax" row in `absence_recovery.csv` is **invalid** (modelling artifact: tax was disabled for the whole run) and is superseded by the ignore-tax scenarios. |
| Ignoring tax while playing is self-limiting | Pass. Completion slips from 89 to 95 (14 days ignored), 112 (30), 142 (60), 172 (90), 262 (180). No unrecoverable spiral. |
| Trapped state (all suspended, cash 0) can recover | Pass, but the choice matters: relief on **all** bills recovers in 1 day and gives about ₹194 lakh free, five times the penalties paid. Relief on the **cheapest** bill recovers in about 44 days. Relief-for-all likely rewards defaulting (not yet tested as an exploit). |
| Markets resist exploitation | **Fail for mean-reverting prices:** dip-buying on a 5%/day mean-reverting stock returns a median +48% over 180 days at 8% loss probability, vs about 0% on a random walk. Random walk passes. One-day foresight (clock peeking) returns +94% median on a 2.5%/day stock, so the clock must not drive prices. |
| Crypto not abusive | **Unresolved.** About 87% of buy-and-hold players lose over 180 days at 7%/day. Possibly too harsh for a game feature. |
| Property stays relevant | **Fail for fixed rent** (rent falls from 5.1% to 0.08% of income within 60 days). Index-linked rent passes by design, payback fixed at 98 days. |
| Luxuries are a real sink | Pass. Slow player takes 62 days after finishing a city to collect everything. |
| Paying players | Pass. Best weekly pack is 20% faster, not pay-to-win. |
| Employees | Pass. About 8% faster than none (89 vs 97 days). |
| Loans | Pass. About 7% faster (83 days) with penalties applied. |
| Robustness to parameter error | **Fail.** Changing the payback base p0 by 20% moves slow completion from 89 to 72 or 105 days; reducing growth q by 4% gives 60 days. The curve needs a documented tuning method and playtest data. |

## Owner decisions needed
1. Choose R0 or R1 (R1 recommended; it changes approved offline and ad rules).
2. Confirm target completion days (89/119/149/178 are my choice).
3. Tax: suspension timing, relief scope (recommend cheapest), 8% rate.
4. Property: index-linked rent, yes or no.
5. Crypto: keep a harsh crash-prone model, or soften.
6. Accept the ₹4,000 start and cheaper early levels.

## Not verified
Real player behaviour, retention, ad revenue, real devices. All paths use one greedy buyer model.

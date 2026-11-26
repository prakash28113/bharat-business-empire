> **Phase 1 corrections apply:** recovery (restructure, not relief/grant), property tiers (not income-linked), markets v2 and the full R0/R1 table are in `docs/economy/PHASE1_CORRECTIONS_REPORT.md` and `docs/economy/R0_VS_R1.md`. Where they differ, those files win. Prestige never resets progress; XP removed; saves are versioned (minSdk 29).

# Economy specification v1 (Phase 1 candidate)

Status: **candidate, not approved, not proven balanced.** Every number is a tuned parameter in `tools/economy_sim/params.py`. Change a parameter, rerun `cd tools && python3 -m economy_sim.scenarios` (about 7 s), and all CSVs in `docs/economy/` regenerate deterministically.

## Money
Integer paise (int64). Floor rounding on every division. Rates in basis points. Largest catalogue cost is below 1e11 paise, far from overflow. Every mutation goes through a ledger with idempotency keys (reference implementation and 8 passing tests in `tools/economy_sim/ledger.py`, `docs/economy/reference_tests.csv`).

## Catalogue (4 cities x 17 businesses x 10 levels = 680 rows, `business_catalogue_v1.csv`)
- Base cost of business i in city c: 1000 x 1.5^c x 2.0^i rupees.
- Level cost grows x1.32 per level (L2 = 0.32 x L1). Income grows x1.24 per level; +15% at L10.
- L1 payback (income-minutes) = 71 x city_scale x 1.30^i. city_scale = 1.0113, 1.3672, 1.719, 2.0839 for Hyderabad, Mumbai, Bengaluru, Delhi.
- Next business unlocks when the previous reaches level 5. First business levels 2–5 are 50% off. Start cash ₹4,000 x 1.5^c.
- Construction minutes at L1/5/10 = min(120, 2+3i). Licence fee 15% of L1 cost (Chai at L6+, others at L3+). Employee slots 1+(L-1)//3.
- Employees: hire 8% of L1 cost, upgrades 2% x 1.30^(k-2), +1% income per employee level.

## Offline and ads (rule sets, owner chooses)
| | R0 blueprint | R1 recommended |
|---|---|---|
| Offline credit | 30% up to 8 h | 30% up to 8 h, daily offline pool 480 min |
| Offline ad | 100%, unlimited | 45%, max 1/day |
| Cash ads | 5 per day x 10 income-min | 3 per day x 5 income-min, cap 10% |
| Missions | 8–30 | 8–20 |

## Tax (revised)
Per business, a bill of 8% of income credited in each 7-day cycle. 72 h grace. Then 1% of the original per day, simple, capped at 25%. If still unpaid 72 h later the business suspends (no income). Paying reopens it automatically. Pay All is free. An optional ad waives penalties (max 2 per week). A free relief grant exists for players who cannot pay, 14-day cooldown. Debt is bounded because tax scales with credited income and income stops on suspension.

## Markets
Prices follow a random walk with no exploitable mean reversion. Stock volatility tiers proposed at 1.2 / 2.5 / 5% per day. Crypto about 7%/day with crash and rally jumps. Realised-profit tax (stock 10%, crypto 20%, loss carry-forward) instead of a daily holding tax. Price must be a function of a monotonic active-time counter validated by a server or ledger, not of the device clock.

## Property and luxuries
Property rent index-linked to the player's income so it stays relevant. Luxuries priced as multiples of end-of-city daily income so they are a genuine endgame sink.

## What is not specified yet
Mission content, stock company list, luxury catalogue names and exact prices, ad frequency caps for Play policy, leaderboard rules, IAP products. These need the owner.

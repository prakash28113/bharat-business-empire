# Gully Tycoon (live game): economy proposal for approval, 28 Nov 2026

Status: PROPOSAL ONLY. No price, income, rent, tax, offline or unlock value has been changed on `claude/old-game-fixes`. Figures come from the earlier simulations (15 seeds, 90 days, medians, four player types). They are a model, not player data.

## Problem
1. Property pays back in about 5 hours at every tier, so past the fifth business a property unit beats the next business unit. Property becomes 50 to 63% of income at day 90 and the middle game is "buy property, wait".
2. Money comes easily and nothing pushes back (player feedback #4): only tax pushes back today.
3. The planned unlock gates exist but are switched off (`Progress.GATES_ENFORCED = false`).

## Decision A: property rent slope (code already built, flag off)
`Simulation.tierRent` multiplies the rent of newly bought units of tier t by 1 / k^t. Units owned before the update keep today's rent for ever (grandfathered). Prices, maintenance (8%), tax, stock and business formulas do not change.

| Option | New-unit payback, first to top tier | Days to EV Manufacturing (Daily / Casual / Engaged / Hardcore) | Property share of income, day 90 (Casual / Engaged) |
|---|---|---|---|
| Today | 5 h at every tier | 36.5 / 15.5 / 13.0 / 10.9 | 55% / 51% |
| **B 1.10** | 5 h to 9.4 h | 54.5 / 24.0 / 20.1 / 17.5 | 50% / 44% |
| B 1.15 | 5 h to about 13 h | 67.5 / 29.5 / 24.3 / 21.5 | 45% / 41% |

Your 22 Nov target was a first full run of 2 to 3 months. Even B 1.15 reaches EV in 22 to 68 days, so every option is still faster than the target. The once-a-day player at 67 days under B 1.15 is at the edge of feeling slow.
Recommendation: **B 1.10 now** (softer, existing players untouched), measure with real players, tighten to B 1.15 later if the middle game is still too fast.
Effect on existing saves: none (grandfathered). Effect on new players: slower property compounding from the second tier up.

## Decision B: hurdles (new, not built)
Fair, preventable, always warned by Munim-ji, never able to take a player below the cash needed to keep their shops running, and capped per day:
1. **Repair** (a random shop, once or twice a week): costs 30 minutes of that shop's income; a Manager removes the cost; the shop keeps running.
2. **Power cut** (random shop, 5 minutes): income halves for that shop; avoided if you own the Solar Farm.
3. **Market dip warning** is already in the game; no change.
4. **Audit** (rare): a surprise check that costs the late fee if a tax bill is unpaid, and nothing if you are up to date.
All four are small money sinks (a few percent of income). They need their own simulation before switching on. Not built until you approve the list.

## Decision C: unlock gates
The gate graph (own N business types, buy shares, own a property, finish missions) is built and tested but off. The simulation shows gated runs finish within noise of today's pace, so gates would add steps without slowing anyone. You asked for a simple game. Recommendation: **leave gates off** and keep the roadmap as a planning view.

## What I need
1. A: activate B 1.10, B 1.15, or leave as is?
2. B: approve the four hurdles as listed, edit the list, or skip hurdles?
3. C: leave gates off (recommended) or activate?

Once you decide I implement behind a flag, re-run the full simulation and host checks, and report the numbers before it ships in any build.

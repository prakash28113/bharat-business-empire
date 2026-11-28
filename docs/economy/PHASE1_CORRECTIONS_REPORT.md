# Phase 1 corrections report (supersedes the affected parts of ECONOMY_SIMULATION_REPORT.md)

Branch `claude/gully-tycoon-revamp`. Reproduce: `cd tools && python3 -m economy_sim.scenarios2` (~30 s) and `python3 -m economy_sim.markets2`.

## What is evidence and what is calibration
- **Calibrated targets (not evidence):** start cash ₹4,000, city payback scales, tax rate 8%, recovery and property parameters were tuned so simulated archetypes land in the owner's bands. Landing in a band after tuning proves the tuning worked, not that real players behave this way.
- **Validation evidence (simulator-internal only):** conservation checks (cash in = cash out + holdings), deterministic replay, absence tests, default-exploit test, sensitivity runs. No real-player data exists. **The economy must not be called balanced until real-player testing.**

## Casual-player completion (R1, 16 seeds, 1×25 min/day, missions, ads sometimes)
| City | Target | Simulated median | Result |
|---|---|---|---|
| Hyderabad | 60–90 | 67 | in band |
| Mumbai | 90–120 | 90 | in band (edge) |
| Bangalore | 120–150 | 111 | **below band** |
| Delhi | 150–180 | 134 | **below band** |
Never-ads archetype: 89 / 119 / 149 / 178 (all in band). Highly active: 46 / 62 / 79 / 94 (faster than bands; they are design targets for casual players, not caps; no artificial delay added).
Open item: Bangalore and Delhi casual medians are 9 and 16 days under their bands. One more calibration pass on `city_payback_scale` would fix it; not done because it should follow owner confirmation of which archetype defines "casual".

## Starting experience
₹4,000 start; second business bought within the first session (first_session_timeline.csv). Accepted by owner.

## Tax
Weekly tax = 8% of income credited in each 7-day cycle per business (base is explicit). 72 h grace, then 1%/day simple penalty on the original amount, capped at 25%. Suspension 72 h after grace. Average tax burden 6.3–7.9% of income across archetypes (affordability validated: no archetype is bankrupted by tax).

## Recovery (replaces ~44-day recovery and free grants)
"Restructure": penalty forgiven, principal becomes arrears repaid by 50% of that business's own income, business reopens automatically, 14-day cooldown, no free cash. Tested after 30/60/90/180 days absent (`recovery_matrix.csv`):
- Paid up before leaving: 1 active day to regain income, no delay.
- Ignored tax 10 days then absent: 1 active day, zero delay vs pure absence.
- Fully suspended and cash-trapped: no recovery = permanently stuck (12 cash left); restructure = income back in 2 active days, 3-day delay, no free cash. Meets the 1–3 day target.
Returning-player archetype (90 days away from day 25) finishes Hyderabad at day 171 and has 13 suspensions: the 90 days of absence itself is the cost.

## Deliberate-default exploit (`default_exploit_test.csv`, net worth day 60)
Pays every bill ₹57.1 cr (baseline). Never pays, restructures when suspended: ₹18.4 cr (−67.8%). Never pays, no recovery: ₹1.8 cr (−96.8%). Legacy grant-all relief: ₹19.9 cr (−65.2%, plus ₹13.6 cr of free cash). Defaulting is never profitable under any mode; restructure removes the free-cash leak of grant modes.

## Real estate (not linked to income)
Tier price = ₹8,000 × 8^tier × 1.5^city, 400 bp/day gross rent, 15% rent tax withheld, 2 slots per tier, 3 improvements (+35% cost, +25% base rent each). After tax, property adds 6–11% of gross income and uses 7.2% of spend, but delays completion slightly (Hyderabad 81→85 days). It is a passive-income and late-game alternative, not an accelerator, so it is not an exploit. Caveat: slows pure-speed players; value is optional passive income.

## Crypto and stocks (fictional markets)
Structural 87% loser rate fixed: crypto now uses a jump process with median-flat drift calibration; loss probability about 47% at 180 days, daily volatility high, rare rallies. Random-walk stocks 1.2/2.5/5%/day. Strategies tested over 400 seeds: hold, DCA, dip-buy, momentum, stop-loss, trend, yolo, foresight24. Mean-reversion exploit: trend-following loses heavily on mean-reverting series (−11%), dip-buying earns nothing; only perfect foresight (impossible) wins. Crypto mean is skewed (+168% mean vs flat median) because of rare rallies. **No position caps are proposed:** none of the eight strategies tested found a repeatable edge (only impossible perfect foresight wins), so a cap is not shown to be necessary. Revisit only if testing demonstrates a real exploit. Prices must come from a monotonic active-time counter, never the device clock (clock-change exploit).
Files: `markets_v2.csv`, `charts/markets_mid_stock.png`.

## Sensitivity
Sensitivity is high: ±10% on payback scales shifts completion by 8–15 days. Treat all day counts as ±15%.

## Honest pass/fail
Pass: no-ad players finish in band; recovery 1–3 days without free cash; deliberate default unprofitable; property not income-linked and positive after tax; crypto no longer structurally losing.
Not passed / open: Bangalore and Delhi casual below band; no real-player validation; seed variance unrealistically low; crypto skew is noted, no cap proposed (not shown to be needed).

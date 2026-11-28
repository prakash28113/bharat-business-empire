# Decision register (Phase 0)

Status legend: **Approved** = stated by the owner in the revision prompt or earlier chat. **Candidate** = in the blueprint, not independently confirmed. **Proposed** = introduced by this work, needs owner approval. **Open** = owner must choose.

## Limits of this register
- The original 338-decision register is not available in this session. Blueprint `Decisions.md` is a reconstruction; **IDs 1–106 cannot be recovered**, so "approved" status cannot be verified for them.
- The revision prompt supplied to this session was truncated at section 20. Anything after that point is unknown and not assumed.
- This register therefore does **not** claim all 338 decisions are verified. It records what could be established, grouped by topic.

## Economy
| # | Decision | Status | Source / note |
|---|---|---|---|
| E1 | Money in integer paise, floor rounding, rates in basis points | Approved | Revision prompt |
| E2 | Offline credit 30% up to 8 h | Approved (blueprint) | Replaces current 60/80% |
| E3 | Offline ad: 100% unlimited (R0) vs 45%, max 1/day, daily offline pool 480 min (R1) | **Open** | R0 lets an ad-using casual player finish a city in 35 days vs 89 for a non-ad player. R1 recommended. |
| E4 | Cash ads: 5 income-min x 10 (R0) vs 3 x 5 (R1) | **Open** | See report |
| E5 | Missions 10–30 (R0) vs 8–20 (R1) | **Open** | |
| E6 | Next business unlocks at previous level 5 | Approved (blueprint) | |
| E7 | Catalogue formula: cost = 1000 x 1.5^city x 2.0^i; level cost x1.32; income x1.24; +15% at L10 | Proposed (calibrated) | Parameters fitted to targets below, not derived from players |
| E8 | Target: slow (1 session/day, no ads) finishes cities in about 89/119/149/178 days | **Open** | Owner question 1 in the audit. I chose these; they are not an approved target. |
| E9 | Starting cash ₹4,000 (blueprint ₹2,000) and cheaper levels 2–5 on first business | Proposed | Opens second business inside first session |
| E10 | Employees: hire 8% of L1 cost, +1% income per level, ~8% completion effect | Proposed | |
| E11 | Property: index-linked rent instead of fixed | Proposed | Fixed rent is irrelevant within 2–4 weeks (see report) |
| E12 | Stock/crypto realized-profit tax with loss carry-forward instead of 1%/day holding tax | Proposed | |
| E13 | Luxuries priced as multiples of end-of-city daily income (about 55 days of collection) | Proposed | Blueprint has no prices |

## Tax
| # | Decision | Status |
|---|---|---|
| T1 | Tax is a per-business bill, free "Pay All" | Approved (revision) |
| T2 | 8% of income credited per 7-day cycle | Candidate rate |
| T3 | 72 h grace, then 1%/day simple penalty on original, capped 25% | Candidate |
| T4 | Suspension 72 h after grace | Candidate, **Open** |
| T5 | Optional ad waives penalties, max 2 per week | Candidate |
| T6 | Auto-reopen on payment | Approved |
| T7 | Free relief grant, 14-day cooldown, scope: all bills vs cheapest bill | **Open**. Scope "all" recovers in 1 day but pays the player's whole tax debt for free, which may reward defaulting. Scope "cheapest" recovers in about 44 days. Recommended: cheapest, plus waive penalties on relief (not yet simulated). |

## Platform and process
| # | Decision | Status |
|---|---|---|
| P1 | Never commit to main, use feature branch, no merges or publishing without approval | Approved |
| P2 | No paid services without approval; no passwords/secrets in chat | Approved |
| P3 | Clean break from old saves (nothing shipped publicly) | Proposed |
| P4 | minSdk 23 to 29 | **Open** |
| P5 | Engine: native Java vs Godot 4 | **Open** (Phase 2 evidence) |
| P6 | In-app account deletion plus web deletion link if sign-in exists | Required by Play policy |
| P7 | Vertical slice is a hard gate before full redevelopment | Approved (revision) |
| P8 | v1 scope: all systems in Hyderabad vs core loop first | **Open** |

## Phase 1 corrections and Phase 2 (IDs prefixed PC- are mine, Proposed; no original decision IDs invented)
| # | Decision | Status | Source |
|---|---|---|---|
| PC-1 | Recovery = restructure (penalty forgiven, 50% garnish of that business's income, 14-day cooldown, no free cash) | Proposed | Owner asked for 1–3 day free recovery, rejected ~44-day |
| PC-2 | Real estate tiers, not income-linked, validated after tax | Proposed | Owner instruction |
| PC-3 | Keep casual completion targets 60–90 / 90–120 / 120–150 / 150–180 days | Approved | Owner instruction |
| PC-4 | ₹4,000 start accepted | Approved | Owner instruction |
| PC-5 | R1 preferred for ads/offline, pending owner sign-off on the R0 vs R1 table | **Open** | `docs/economy/R0_VS_R1.md` |
| PC-6 | Tax 8% of income credited per 7-day cycle; 72 h grace; 1%/day simple penalty; 25% cap; suspension kept | Proposed | Owner instruction |
| PC-7 | minSdk 29; XP and compulsory prestige reset removed; prestige never resets progress | Approved | Owner instruction |
| PC-8 | Clean save break only after confirming no public players depend on old saves; keep legacy fixtures; versioned saves | **Open** (needs owner confirmation) | Owner instruction |
| PC-9 | Prices from a monotonic active-time counter, not the device clock. Position caps are NOT proposed (owner, 28 Nov 2026: only if a real exploit is demonstrated) | Proposed | markets v2 |
| PC-10 | Engine: Godot 4 recommended only conditionally; final choice after Android export evidence | **Open** | `docs/technical/PHASE2_FEASIBILITY.md` |
| PC-11 | Hyderabad visual direction (Figma page R1 · 01) | **Awaiting approval** | owner |

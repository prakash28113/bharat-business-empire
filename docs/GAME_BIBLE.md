# Gully Tycoon — Game Bible (revamp, v0.1 draft)

Status: draft for owner approval. Nothing here is merged, deployed or published. Live game unchanged.

## 1. Pillars
City-first idle tycoon (not a finance dashboard). Casual-friendly, no compulsory ads, no punishing defaults. Fictional markets. Indian setting, Hyderabad first.

## 2. Economy rules (corrected)
See `docs/economy/PHASE1_CORRECTIONS_REPORT.md` and `R0_VS_R1.md`. Summary: ₹4,000 start; offline 30% up to 8 h; R1 ad rules (recommended, open); weekly tax 8%; 72 h grace; 1%/day penalty capped 25%; suspension; restructure recovery; property tiers; crypto/stock caps; prestige never resets; no XP.

## 3. Technical architecture
`docs/technical/PHASE2_FEASIBILITY.md`. Godot 4 iso (conditional), versioned atomic saves, minSdk 29, services via plugins.

## 4. Artwork standards
Figma `R1 · 01 Hyderabad visual direction`: 2:1 isometric, golden-hour light upper-left, palette, materials, mascot Munna, game-style HUD. Source generator: `design/hyderabad/*.py` (original vector art).

## 5. Traceability
| Requirement (owner, Phase 1/2 prompt) | Proposed change | Implementation decision / artefact | State |
|---|---|---|---|
| Casual targets 60–180 days | PC-3 | simulator archetypes | Bangalore/Delhi casual below band |
| Start ₹4,000 | PC-4 | params.py | done in sim |
| R0/R1 documented | PC-5 | R0_VS_R1.md | awaiting owner |
| Tax 8%, 72 h, 1%, 25%, suspension | PC-6 | engine.py | simulated |
| Free 1–3 day recovery | PC-1 | restructure mode | simulated, passes |
| No default-for-wealth | PC-1 | default_exploit_test.csv | passes |
| Real estate not income-linked | PC-2 | property_tiers.csv | simulated |
| Crypto fix, no clock exploit | PC-9 | markets_v2.csv | simulated; no caps (not shown necessary) |
| minSdk 29, no XP, no prestige reset | PC-7 | Godot export_presets, spec | android untested |
| Save break after confirming no public players | PC-8 | none | **open** |
| Godot feasibility | PC-10 | prototypes/godot-feasibility | headless only |
| Visual direction before catalogue | PC-11 | Figma R1 · 01 | awaiting approval |

## 6. Multi-perspective review
- **Game design:** Strong visual progression loop (cart → shop → café, construction and upgrade states). Weak: prestige without reset needs a new long-term goal definition. Open.
- **Casual player:** No-ad players finish; recovery is gentle (1–3 days). Risk: 8% tax plus penalties may feel punishing without clear UI; tax must be shown as one simple weekly bill.
- **Financial:** Defaulting loses 65–97% net worth; property positive after tax; crypto skew is noted; no position cap unless an exploit is demonstrated. Day counts ±15% sensitivity; no real data.
- **Engineering:** Godot logic and save layer tested headless. Android export, device performance and plugin compatibility unproven; CI blocked by GitHub billing.
- **Artwork:** Direction is coherent and original; scale of the full catalogue is large. Munna is a sketch, not a rig. Needs your approval before expansion.
- **Security:** Offline game: leaderboard integrity is best-effort; no server validation possible on Firebase Spark; Workers Free option designed, untested. No credentials were handled.
- **QA:** 33 headless tests, simulator conservation checks. Missing: real-device test, touch tests, billing/ads on test track, save-migration tests from legacy fixtures.

## 7. Recommendation
Do not start Phase 3. Next: (1) owner approves or revises visual direction; (2) owner resolves GitHub billing so Android evidence can be produced; (3) owner decides R0 vs R1 and save-break confirmation; (4) one more calibration pass for Bangalore/Delhi.

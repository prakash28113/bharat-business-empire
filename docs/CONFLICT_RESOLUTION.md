> **Phase 1 corrections apply:** recovery (restructure, not relief/grant), property tiers (not income-linked), markets v2 and the full R0/R1 table are in `docs/economy/PHASE1_CORRECTIONS_REPORT.md` and `docs/economy/R0_VS_R1.md`. Where they differ, those files win. Prestige never resets progress; XP removed; saves are versioned (minSdk 29).

# Conflict resolution (Phase 0)

Rule used: the revised instructions override the blueprint. Where neither settles it, the item is listed as open. Nothing was invented to fill a gap.

| # | Conflict | Resolution | Status |
|---|---|---|---|
| 1 | Blueprint tax: daily manual payments, compounding 10%/day penalty to 90 days, suspension | Revised tax replaces it (per-business bill, weekly cycle, capped simple penalty, free Pay All, auto-reopen). Blueprint behaviour is unrecoverable debt after 60 days; revised version is bounded. | Resolved, rates still candidate |
| 2 | "Preserve save indexes / entitlements" vs redesign that changes IDs and business list | Clean break. Nothing shipped publicly, so there are no real entitlements. | Needs owner confirmation |
| 3 | "Original premium art" vs "no paid tools without approval" | Phase 2 must define a ₹0 pipeline; any paid generation needs explicit approval. | Open |
| 4 | Integer paise in Economy.md vs whole-rupee catalogue CSV | Store formula parameters, compute in paise. CSV is a generated export. | Resolved (implemented in the simulator) |
| 5 | Offline 60/80% (current game) vs 30% (blueprint) | 30%. Applies only to the revamp, not the live game. | Resolved |
| 6 | Blueprint ads: 100% offline, unlimited vs sustaining a long game | Two rule sets simulated (R0, R1). R1 recommended. | **Open, owner** |
| 7 | Tax "Pay All" behind a long ad (blueprint) vs "free Pay All" (revision) | Free. | Resolved |
| 8 | Leaderboard with paid cash | Not decided in any document available. | Open |
| 9 | minSdk 23 (current) vs 29 (blueprint) | Not decided. | Open |
| 10 | Firebase vs Play Games saved games, zero-cost hosting not guaranteed | Not decided. Defer until after vertical slice. | Open |
| 11 | Prompt truncated at section 20 | Sections 1–20 followed; unknown content not assumed. | Noted |
| 12 | "All 338 decisions verified" | Cannot be claimed. IDs 1–106 are unrecoverable. | Noted in DECISION_REGISTER |

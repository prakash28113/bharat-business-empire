# Gully Tycoon revamp implementation

Authority: owner-supplied Revamp Master Documentation (working edition 1.0,
125 pages), front change order first; Mumbai is the first city per the later
owner decision. This is implementation, not a new specification. Do not
import Appendix A's example numbers or delete/reassign old stable IDs.

## Review checkpoint 1: Mumbai shell (PDF pp. 3–4)
- Three visible destinations: Businesses / My Empire / Menu. City remains
  the central entry point. Stock and property details return through Menu.
- The HUD and enlarged map show Net Worth only; tap for a reconciled
  breakdown of cash, savings, business/property/stock values and recorded
  loan/tax debts. Excludes luxuries/powers from this display only. The
  legacy credit, progression and save rules are untouched; revaluation and
  paise-ledger migration are separate work.
- Exact nine menu slots, including an explicitly unavailable Cryptocurrency
  door. Keep current access gates, with a reason shown for each locked item.
  Existing HQ, settings and legacy Hustles/ad/gift actions remain accessible.
- Mumbai selector: current city plus three non-interactive Coming Soon rows.
  Does not create a save, change city clocks or imply the other cities work.
- Retains current assets and plot/save identifiers. Playful icons and
  screen-space map labels from the tested visual candidate are included.

## Next implementation gates
1. First-session Mumbai street with contained plots, traffic and consistent
   sheets. Prove restocking and inventory exhaustion end to end (draft #9 is
   only a starting point). Stocked sales settle automatically; no stock
   means no new sales offline or online. No economy changes in phase 1.
2. Define stable content/plot mappings and 17-business Mumbai launch slate.
   Appendix opens Mumbai with Vada Pav, but today's opening uses Chai/Kirana;
   don't convert existing progress or edit the first-session economy until
   that mapping and migration are reviewed.
3. Add 10 levels, timed 4→5/9→10, role-based workforce, licences and no-reset
   Prestige with migration fixtures. Keep valid Founder Shares and purchases.
4. Complete staged city/market/mission/power/property/luxury systems and all
   screen states. Reconcile offline R0/R1, free tax/debt recovery, paid perks,
   loan terms, and unapproved numbers before converting player state.
5. Full handset layout, localisation/audio, privacy/deletion/cloud restore,
   and Play purchase tests. No merge, rollout, or publication without
   explicit approval.

QA-only build; this document does not clear physical-phone or Play gates.
The standalone Android tap probe is in `tools/revamp-native/`.

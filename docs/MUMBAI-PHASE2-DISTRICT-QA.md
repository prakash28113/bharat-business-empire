# Mumbai Phase 2 / playable expansion district QA

All 17 Mumbai catalogue businesses can be selected from the numbered QA district and played through ten levels with their own fixed slot and stable identifier. A shop has prerequisites, a license, a first construction timer, in-stock automatic sales, pause/reopen, a closing state and one-time staff hire or upgrade. Upgrades 4→5 and 9→10 are timed. Level 10 retains the business as Prestige. The separate QA wallet tracks funding, sales and spending in integer paise.

- Build with `-PgullySupplyTrial=true -PgullyPhase2=true :app:assembleQaDebug`. Use **Menu → Mumbai expansion preview**. Sandbox funding and timer completion are only test controls.
- A former Vada Pav QA record becomes district plot 01 only if the district record does not exist. Store the new record atomically, keyed by IDs instead of positions. Bad or unrecognized data fails closed. The earlier record remains intact. Existing 12 businesses, 19 city plots, wallet, purchases and save codec remain untouched.
- Appendix pp. 74–90 supply provisional costs, rates, capacity, gates and durations. They are not release balance or policy approval. Production explicitly excludes this experimental district.
- Art is not complete. The numbered map is a navigable QA schematic, not the final painted expansion district. Vada Pav, Pav Bhaji and Fish Market have their three painted stage sprites; the other 14 need production stage art and visual placement acceptance.
- Staff slots and contribution are provisional. Outstanding Phase 2 gates: richer worker controls/workforce visuals, distinct license/tax suspensions and recovery, district banking/loan and investment screens, final economy decisions and ad-free balance validation, production map art, and device QA. No Phase 3, main, money, merge or Play action.

## Accounts and separate holds test
The QA accounts view opens up to three concurrent sample loans, restores principal and balances liabilities exactly, and repays each loan separately. The district's experimental tax invoice fixture is manual, has an explicit grace period, and stops sales at its deadline. License hold, overdue tax, closing and stock remain independent. Paying a bill does not clear an unrelated hold. Formal release tax calculation, late penalty and settlement policy, normal banking approval, loan pricing and investment screens are not established here.

Schema 2 reads the prior district record by the same stable IDs and adds test loan balances, license hold flags and invoice state. The trial approval and sample rates affect only the isolated QA wallet. No balances or financial obligations are imported to or from the Play version.

# Phase 3 starts with a separate four-city travel lab

Order: Mumbai → Hyderabad → Bengaluru → Delhi. This QA slice implements city selection and save isolation for the Phase 3 plan; no playable new city, live services, or launch permission is asserted.

## Implemented

- The first city is Mumbai. Each following city unlocks only after the preceding city's 17 businesses have Prestige. Visiting an unlocked city is free. No transfer operation exists.
- Each city has its own cash, holdings/value inputs, obligations, business/Prestige/luxury counts and active time. The read-only dashboard reconciles aggregate and city-local values without treating luxuries as net worth. The roster denominator is 68; lab counters are sample data, not a completion claim.
- An inactive city does not advance. The QA booster demonstrates a local activated effect and shared unused power inventory. Switching never transports an activated booster. Locked visits and no-op visits do not rewrite the file.
- Travel and power consumption commit the entire new lab record together using private Android atomic storage and a checked before/after record. A stale or failed write does not report success. Unsupported or unreadable saves stay untouched.
- The build flag is default-off and hard-disabled for production. The lab never reads or changes the legacy save, the separate Phase 2 district record, the real power inventory, receipt processing, pricing or existing economy.

## Build and reproduce

Stacked on exact Gully Tycoon Phase 2 Phone Polish commit `20f86373dbad8c46512dafd6cc66c5a55570a954`. Offline: `-PgullySupplyTrial=true -PgullyPhase2=true -PgullyPhase3=true :app:testQaDebugUnitTest :app:assembleQaDebug`. Use debug QA package `in.gullytycoon.game.qa.phase3travel`; the delivered review build is locally labeled **Gully Tycoon Travel QA**. It installs alongside—not over—the Play and Phase 2 apps. The label override is local QA packaging only.

Open **Menu → Four-city travel lab**. Verify Hyderabad is locked. Load the clearly labeled Mumbai Prestige example, start an example booster, visit Hyderabad, and return to check only the active city's clock ran. No real progress is loaded into the example. The native test uses an isolated package and corrupt-record fixture; do not run it against user data.

## Boundaries and next work

Phase 3 development began on the owner's instruction. That does not settle Phase 2 economy tuning, real-phone sign-off, or release readiness. A playable Hyderabad district (original map, 17 distinct businesses, local sound and independent production state) is the next expansion slice. Later Bengaluru/Delhi, lifecycle and cloud integration, accessible localized production screens, real devices, billing/ads verification and Play review remain separate. No branch merge, production data action, sale, ad change or publishing.

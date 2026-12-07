# Phase 3: freeze Mumbai whenever another district is active

This change applies only to the combined Phase 2/3 QA package. It does not migrate or rewrite the older Phase 2 save as part of travel. It uses the existing epoch-style timestamps by subtracting the recorded active time of Hyderabad, Bengaluru and Delhi from the travel wall timestamp. While no other city has been visited, that is identical to the previous Mumbai clock. Deadlines therefore remain in the same save fields and no new preference is required.

On departure, the ordinary Mumbai expansion is settled and committed before the travel transaction. If that write or the subsequent travel save fails, the player stays in Mumbai. While away, the Mumbai expansion is read-only, with a link back to Travel. The wall clock still controls the write throttle; logical time drives stock, sales, rent, market changes where already implemented, construction, sample taxes and the Mumbai mission day display. This does not change real-money rules, add loans/deadlines that do not yet exist or change the legacy 19-plot area's clock.

The packaged QA build and 94 tests each in QA and Production passed locally. No paid CI, Play or main changes. Refer to the connected travel milestone for the independently verified unlock and 320 dp typography checks.


Android API 28, exact signed QA APK SHA-256 `348f504af6ce2007080eb3ae05000affbcbd614e0e432d349d19be98366ec148`: **9 departure and 15 force-stop/restart assertions passed**. The disposable Mumbai fixture had stocked sales, rentable property and a real QA tax deadline. It was left inactive while the app was killed, relaunched and left running past the write heartbeat. Android confirmed the saved Mumbai bytes had not changed, its management actions were blocked while away, and only freshly active time consumed stock or earned rent after returning. The tax due retained its logical deadline. Phase 3 remains under development; this is not physical phone or release acceptance.

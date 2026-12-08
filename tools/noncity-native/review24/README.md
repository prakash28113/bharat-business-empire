# Review 24 offline Android checks

Build QA24 using the explicit flags in docs/revamp/OWNER-COMBINED-REVIEW-GATE.md. On a fresh disposable AOSP emulator, run this suite with GULLY_DISPOSABLE_QA=1, the emulator ID, exact QA24 APK, and the development-only debug key. It sets compact portrait sizing and 1.3× text, requires the test package and zero network route, checks installed bytes, and clears only its own isolated test package between fixtures. Never point it at an owner phone, a Google-authenticated emulator or Play production app.

The independent checks cover Hyderabad preview and Mumbai map, Chai/Kirana legacy recovery alongside district progress, explicit chosen district and preserved prior record, refill/Hustles/Real Estate/fake checkout, daily manager funding, and offline reward payout. This is not a real Play Billing or cloud test. The owner APK is withheld until exact-build QA passes.

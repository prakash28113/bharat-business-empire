# Gully Tycoon: supply-dependent business sales trial

The supply prototype covers all twelve businesses. It does not change the installed closed Alpha or production app, nor their current balances or saves. The opt-in trial APK is isolated as `in.gullytycoon.game.qa.supply`; it does not replace the shell QA app or the Play installation.

The city still records normal automatic sales, but each open business now needs its own stock for both foreground and away sales. The trial treats a supply bundle as a pool of operating seconds per owned unit. Chai's bundle contains tea leaves, milk and sugar; Kirana refills groceries; a Fleet refills fuel and packing supplies; each other business has its own equivalent bundle. One first-use starter supply supports ten minutes. One paid refill tops up to thirty minutes for the units you currently own. Current consumption scales with owned units. Starter supplies are not granted again after refilling, selling and reopening the same business, or restarting.

A business with no stock earns zero from operations. Offline settlement earns only for the supplied part of the actual eligible time; it never refills by itself. The existing offline rates still apply to the supplied window. Tax accrues only on the operations settled; offline-cap, grants and boosts still follow their existing rules. Properties, stocks and banks are separate and unchanged. City tip bubbles are disabled in this trial to avoid a second source of unstocked business cash. Existing Hustles provide an alternative way to raise refill cash, not automatic business sales.

Tap an owned building to open a single popup with its level, units, current income, remaining stock, named inputs and one-tap refill. The popup stays open after refilling and updates while the business uses stock. The existing detailed page remains available from the popup. Chai also shows that action during onboarding before Kirana. Supplies and cash use the same save snapshot. Different businesses' supplies cannot fund one another. Provisional quantities and prices are deliberately not final balance. This does not yet implement separate ingredient inventories, supplier trade chains, active orders, or automatic refills.

## QA

Build and run host checks: `./gradlew -PgullySupplyTrial=true :app:testQaDebugUnitTest :app:assembleQaDebug`. A normal QA APK can alternatively opt into the trial via its launcher intent extra `supplyTrial=true`; Play builds ignore both switches.

Host checks cover all twelve types, bankruptcy-safe nonnegative stock, zero after depletion, separate inventory, split settlement and persistence of zero stock. `SupplyTrialDeviceTest` covers the actual Activity foreground and offline earnings paths on a disposable QA save. A real-device run is still required. Play billing, cloud merge and production rollout are outside this prototype.


## Closed Alpha build option (not a rollout)

The store package can opt in using `-PgullyClosedAlphaSupply=true -PgullyClosedAlphaVersionCode=<unused_Play_code>`. Without both an explicit opt-in and a valid new code, the normal store build is unchanged or Gradle rejects the configuration. This sets the packaged supply flag only; both city experiments and the QA gate stay off, and launcher extras cannot turn on supply in the store package. Choose the version after checking Play Console and verify it independently with the offline Alpha preflight. Never use a locally invented test code for an upload. The option carries the existing prototype tuning unchanged; it is not economy acceptance, device QA, signing approval or permission to upload.

The production-debug supply probe can be built with `-PgullyClosedAlphaSupply=true -PgullyClosedAlphaVersionCode=<local-check-code> :app:assembleProductionDebug` and run with `tools/noncity-native/run-alpha-supply.sh emulator-PORT APP_PRODUCTION_DEBUG.apk DEBUG_KEYSTORE`. This runner is for a fresh disposable emulator: it refuses an installed game, disconnects the emulator before launch, never clears a save, and does not request Play sign-in or purchases. It checks the actual store variant's twelve businesses, stock depletion and refill, and the saved stock balance with synthetic progress. Do not substitute this for physical-device, economy acceptance, or Play billing/cloud checks.

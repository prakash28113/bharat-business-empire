# Existing game audit (Phase 0)

Date: 2026-11-27. Branch: `claude/gully-tycoon-revamp`. Scope: read-only look at the current Android code to decide what the revamp can reuse. Nothing here changes the live game.

## What was examined
`app/build.gradle`, the manifest, `GameContent`, `Economy`, `Simulation`, `Tax`, `Luxury`, `Progress`, `Market24`, `Construction`, `Prestige`, `SaveStore`, fonts and raw resources. Not examined: every UI class, the test suite line by line, Play Console state. Findings below are from reading code, not from running the game on devices.

## Facts
| Area | Current game | Consequence for the revamp |
|---|---|---|
| UI / rendering | Native Java Views plus a Canvas `CityView` | A pannable city with ambient animation is a poor fit. Expect most UI to be replaced (engine decision is Phase 2). |
| Money | `double` | Blueprint requires integer paise. Rounding drift and overflow risk. Must be rewritten. |
| Progression | XP plus a prestige-reset loop | Blueprint removes XP and prestige-reset. Different game model. |
| Tax | Legacy tax logic in `Tax` | Revised tax (see ECONOMY_SPECIFICATION) replaces it. |
| Market | `Market24`, wall-clock based, mean-reverting | Wall-clock prices are clock-manipulable and the simulation shows mean-reversion is exploitable (see report). Replace. |
| Offline | 60% (80% with manager), 8 h cap | Blueprint sets 30%. Changing it is an owner decision. |
| Save | `SaveStore` using `AtomicFile` | Atomic write pattern is reusable. Clean break from old saves is proposed (nothing shipped publicly). |
| Android target | `minSdk 23` | Blueprint says 29. Owner decision, affects device reach. |
| Business count | 12 | Blueprint: 17 per city, 4 cities. |
| CI / tests | GitHub Actions build, unit tests, emulator runs on Android 10 and 15 | Reusable. |

## Reusable
CI workflow, atomic save approach, test habits, fonts and raw audio already in the repo (licences to be re-checked before release), the privacy page.

## Not reusable (likely)
Double-based economy, XP and prestige-reset, wall-clock market, Views-based city rendering, the 12-business catalogue.

## Not verified
Real-device performance, battery use, crash rates, anything about real players. The physical-device test script exists (`docs/physical-device-test.md`) and has not been run.

## Open
- Whether to keep shipping the current game as an internal test while the revamp is built (blueprint question 7). Evidence from real phones would be useful and costs ₹0, but needs the signing secrets the owner has not yet provided.

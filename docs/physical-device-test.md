# Physical-device test script (QA build)

Status: NOT YET RUN on a physical phone. Nothing in this file is a result. Fill in the Result column and send it back.

The QA build installs next to the normal game (`in.bharatempire.game.qa`; it has the same name and icon as the normal game, so you may see two "Gully Tycoon" apps; the QA one is the one with a TEST BUILD card in the Empire tab). Only the QA build has the TEST BUILD card (gate switch, x2 milestone prototype). Release builds have both OFF and no way to turn them on.

## 1. Install
1. Get the file `app-qa-debug.apk` (sent in chat, or GitHub > Actions > latest `claude-ci` run on `claude/v0.8-r2-baseline` > artifact `results-build` > `apk/`; artifacts are kept 7 days).
2. Copy it to the phone. Open it with Files. Android asks to allow "Install unknown apps" for that app: allow for this one install, then turn it off again.
3. If Play Protect warns about an unrecognised developer, choose "Install anyway" (it is a debug build signed with a debug key).
4. Optional, with a USB cable and USB debugging on: `adb install -r app-qa-debug.apk`.
5. To start clean at any time: Settings > Apps > Gully Tycoon (the QA entry) > Storage > Clear storage.
6. Uninstall afterwards. The QA build never touches a production install's data.

## 2. Before you start
Note: phone model, Android version, screen size, navigation mode (3-button or gesture), and Settings > Display > Font size.
Turn on Developer options > Profile GPU rendering > "On screen as bars" if you can (optional, for the FPS rows).

## 3. Test script
Mark each row PASS / FAIL / NOTE.

| # | Step | Expected | Result |
|---|---|---|---|
| 1 | Clear storage, open the game. | Intro/onboarding appears. Cash is exactly **₹1,000**. Header shows an illustrated face, not initials. | |
| 2 | Name the company and pick a face. | Face appears in the header and stays after restarting. | |
| 3 | Follow the tutorial. Open Business > Shops. Tap **Chai Stall**. | Purchase sheet: large building art, chips for Income / Build time / Pays back, button "Open for business · ₹500". | |
| 4 | Confirm the purchase. | "NEW BUSINESS" celebration card, cash drops by exactly ₹500, construction starts (about 1 min). | |
| 5 | Wait for construction, tap Speed up once. | Chai Stall opens and earns; Net/min in the header goes above 0. | |
| 6 | Empire tab > TEST BUILD card > turn **Gate test mode ON**. | Roadmap shows locks with plain requirements. | |
| 7 | Walk the roadmap in order: Chai, Kirana, Food Truck, Restaurant, Delivery Fleet, Textile, IT Startup, Mall, Solar, Conglomerate, Pharma, EV. For each locked one use "Next step". Note anything unclear or any dead end. | Every business becomes reachable. Write the first one that feels frustrating. | |
| 8 | Restaurant: buy 5 shares in 2 companies in Market. | Requirement ticks off on the roadmap. | |
| 9 | Textile: own a property, activate a rental agreement, claim first rent, run the factory mission. | Each requirement ticks off. | |
| 10 | Start 2 missions. Close the app, return after the timer, claim. | +50 XP once. A second tap cannot claim again. | |
| 11 | Force-stop (Settings > Apps > Gully Tycoon (the QA entry) > Force stop). Reopen. | Cash, businesses, XP, mission claims and avatar are all unchanged. | |
| 12 | Note cash and Net/min. Leave the app 1 to 2 hours (phone locked). Reopen. | "While you were away" shows about 60% of the online rate (80% with a manager), never more than 8 hours. | |
| 13 | Turn **Milestones x2** ON only for a few minutes, then OFF. | Only a prototype; must be OFF at the end. | |
| 14 | Scroll the roadmap, a business list and the property screen quickly. | Smooth. Note stutter, if any. If you enabled GPU bars, note whether bars stay below the green line. | |
| 15 | Tap buttons quickly while an animation plays (purchase, rent coins, celebration). | Each tap responds immediately; no double purchase. | |
| 16 | Small screen / large text: Settings > Display > Font size > Largest, then Display size > Largest. Open all four tabs and the purchase sheet. | Nothing cut off, bottom navigation never covers the last card, everything reachable by scrolling. | |
| 17 | Rotate to landscape on Business > Buildings. | Rental cards visible and scrollable; navigation does not hide content. | |
| 18 | Switch between 3-button and gesture navigation (Settings > System > Gestures > System navigation). Repeat tab scrolling. | Bottom navigation sits above the system bar, no overlap. | |
| 19 | Memory: Settings > Developer options > Running services (or `adb shell dumpsys meminfo in.bharatempire.game.qa`) after 10 minutes of play. | Record the PSS figure. Emulator reading was 88 MB. | |
| 20 | Ask Munim Ji "cloud save", "backup", "new phone". | Says cloud save is NOT available yet. No claim of Google sign-in or sync. | |

## 4. What to send back
The table above, phone model and Android version, the first moment that felt slow, confusing or frustrating, any crash, and the lock-tap counts shown on the TEST BUILD card. A screen recording of rows 3, 4, 14 and 16 helps most.

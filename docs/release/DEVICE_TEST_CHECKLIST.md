# Gully Tycoon: real-phone test checklist (about 30 minutes)

Why: every result so far is from software emulators. A real phone is the only proof of speed, touch feel, sound, notifications and battery. Report results as PASS / FAIL / NOT TESTED per line, with the phone model and Android version. Keep this separate from emulator results.

Build to install: the `production` debug APK from the latest green CI run (debug builds show Google test ads, so tapping ads cannot hurt your AdMob account).

## A. First run (fresh install, no old save)
- [ ] App opens in under 5 s; no crash; icon and name are "Gully Tycoon"
- [ ] Name card, tutorial first coin, first hustle, seed money from Munim-ji
- [ ] Buy second business; the reminders question appears once (Yes / Not now)
- [ ] Say Yes: Android asks for notification permission (Android 13+); grant it

## B. Core loop
- [ ] Cash, income per second and header update smoothly; city animates without stutter
- [ ] Buy and upgrade a business; build timer shows; construction finishes
- [ ] Manager hire works; income rises
- [ ] Pinch zoom and pan the city; tap a shop; tap a person (tip)
- [ ] Market: buy and sell a stock; chart opens; History shows the trade
- [ ] Property: buy one; rent shows in the breakdown
- [ ] Empire tab: Missions, Taxes, Bank (take a small loan, repay), Luxury

## C. Taxes
- [ ] Red Tax button appears when a bill is due
- [ ] Pay one bill; Pay All (rewarded ad flow works, with a test ad)
- [ ] A shop that is closed shows CLOSED and reopens after payment

## D. Notifications (the reported problem)
- [ ] Settings > Reminders is ON
- [ ] Leave the app, lock the phone, wait. Tijori reminder arrives near the 8 h mark (or set the phone clock forward and reopen to test the tax path)
- [ ] Tax due reminder arrives about 12 h before a bill is due
- [ ] Tapping a notification opens the game
- [ ] Turn Reminders OFF: no further notifications
- [ ] Battery saver on: note whether reminders still arrive and how late (record minutes)

## E. Offline and saves
- [ ] Leave for 10 min: Welcome back shows earnings (60%, 80% with Manager)
- [ ] Force-stop, reopen: all progress is intact
- [ ] Rotate the phone; switch dark/light theme; big font size (Settings > Appearance)
- [ ] Airplane mode: game fully playable

## F. Ads and purchases (test accounts only)
- [ ] Rewarded video: loads, plays, pays 10 minutes of income, 5 per day, 3 min cooldown
- [ ] Shop opens; real Play prices appear (needs products in Play Console); test purchase with a license-tester account; Restore purchases works

## G. Performance and battery (10 minutes of play)
- [ ] No visible frame drops while zoomed and panning
- [ ] Phone does not get hot; battery use in Android settings is reasonable (record %)
- [ ] Battery saver graphics toggle works

## H. Report back
Phone model, Android version, build commit, list of FAIL items with a screenshot or short description.

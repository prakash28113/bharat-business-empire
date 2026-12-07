# Gully Tycoon: private Alpha phone checks

These checks protect player saves and purchased items. The emulator probe cannot replace them. Use two spare Android phones or separate disposable Android user profiles with no existing Gully Tycoon install or personal game data. Do not uninstall the live game from a player's phone. Use a synthetic empire and test accounts only.

## Prepare the exact build

- Record the commit, APK SHA-256, version code, app signing fingerprint and package `in.gullytycoon.game`. Use the store-flavor Debug build with supply enabled and both city experiments off. Check the SHA-256 on both devices; a different APK is a separate test.
- Use the same Google test account on both phones for cloud sync. It must be a Play license tester for billing and a Play Games Services tester if the game services configuration is not published. The two tester permissions are separate.
- A properly enrolled license tester can sideload the same-package Debug APK without a new track upload. For Google Play Games, verify that the linked Android credential covers the same package and the certificate actually used by the APK, including a separate Debug SHA-1 where appropriate. Do not replace the existing production credential or share private keys. [Billing integration testing](https://developer.android.com/google/play/billing/test) · [Play Games Services credentials](https://developer.android.com/games/pgs/console/setup) · [Play Games tester setup](https://developer.android.com/games/pgs/test)

## Test purchase: exactly five construction skips

1. Record the starting skip inventory on phone A with the store test account. Open the five-skip pack. Confirm that Play displays a test instrument, not a real payment method; stop if it does not.
2. Cancel once without earning anything. Repeat with the no-charge approving instrument. Expect exactly five more skips, not five after each reopen.
3. Force-stop and restart three times. Repeat the app's purchase restore action once. Verify that the inventory remains exactly five above the baseline, with no failure notice. If no other construction skip is used, any difference fails.
4. Separately check a pending or declined test order. It must not advance inventory unless and until Play reports a successful completed purchase; it must never award a second time.

## Test cloud save: stale phone cannot undo a newer save

1. On both phones sign into the same **test** Play Games account; verify that both load the synthetic backup. Record property count and history before doing anything destructive. Make sure a harmless test property is present.
2. Close A. On B sell the test property and wait for confirmed sync, then reopen B to confirm the sale and balance persisted. Wait at least 61 seconds before reopening A.
3. On A, verify a conflict asks which copy to keep before any overwrite. First cancel and verify that B still sees the sale. Reopen the conflict, explicitly restore the B/cloud copy on A, and recheck both phones after restart. Neither action should add construction skips.
4. Test signing out or switching away using another **test** account only. It must not overwrite the original account's test save. Keep redacted screenshots of the status and state changes, not receipts, test account identifiers, or credentials.

Record pass/fail separately for each check, date, Android versions, commit and APK SHA-256. Mismatched signing or a missing test method is a setup blocker, not a pass. After phone checks, the release operator must compare the signed candidate to the exact reviewed source and run closed-Alpha package preflight. Completing this checklist does not authorize a public rollout.

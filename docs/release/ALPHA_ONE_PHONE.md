# One-phone alternatives for the Play checks

Keep the existing Play install and the separate supply QA install. A same-package Play-check APK with a Debug signature cannot update a Play-signed app. A second Android user separates app data; it is not a second signed copy of an installed package. Never delete the existing game, change its signing key, or clear its progress to make room for testing. [Android app updates](https://developer.android.com/google/play/app-updates) · [Android user profiles](https://support.google.com/android/answer/2865483)

## Pick a safe setup

- **A tester and clean devices:** Preferred if the main phone has the live install. Use disposable Android profiles on clean devices and the same approved test account, without sending passwords to anyone. The no-charge Play billing instrument must be visible before checking the pack. [Google Play Billing tests](https://developer.android.com/google/play/billing/test)
- **One clean phone and a Play-enabled emulator:** Can verify independent save clients using real Play services; not hardware/performance validation on a second phone. Use a [Google Play system image](https://developer.android.com/studio/run/managing-avds), not the isolated offline QA emulator.
- **One phone and no computer:** Two Android profiles can provide preliminary restore and stale-save evidence. If the Play-signed app is already installed, do not try to sideload the differently signed APK. A Play-signed internal testing build is a different distribution path and requires explicit approval before any upload. An internal update still changes the installed app binary; do not assume the normal profile was never upgraded. Retain the real two-client cloud and hardware checks as distinct gates.

## Reporting actual Play results

Before testing, use the exact local licensed-test APK and the commit used to
build it (not the current draft head unless they match). The command prints a
blank report with the APK fingerprint; it never fills in results.

```sh
python tools/alpha/check_play_test.py TEST.apk --blank-report --source-commit ACTUAL_BUILD_COMMIT --require-managers > REAL-RESULTS.json
```

Enter only outcomes actually seen on the authorized setup. Use
`phone_and_play_emulator` or `two_phones` for the cloud setup and enter the skip
counts after each of at least three restarts as a list. Leave an unrun check
blank; a blank report cannot pass. Then run:

```sh
python tools/alpha/check_play_test.py TEST.apk REAL-RESULTS.json --require-managers
```

The verifier rejects a different APK, missing checks, non-test payment, incorrect skip amounts, short wait, or single-device-only report. It cannot prove the supplied results are genuine, and does not sign or upload anything. Record the observed app states without passwords, account identifiers, receipts or private save files. See [full real-phone QA](ALPHA_REAL_PHONE_GATES.md) and the [release gate](../revamp/ALPHA-LAUNCH-PREFLIGHT.md).


## Permanent manager billing gate

For builds with permanent manager checkout enabled, use a clean, authorized
Google Play **license tester** in India (not only a closed-track tester), on a
separate device or Play-enabled emulator. Confirm that the payment sheet offers
a Play test instrument for each transaction. If it offers a real payment method
only, stop. Use a disposable game save; preserve the normal phone's installs.

1. With no permanent managers, cancel the first checkout and confirm no manager
   unlocks. Confirm the product is the expected permanent ₹199 option.
2. Complete a no-charge test checkout for Chai Stall. Only Chai Stall unlocks.
3. Complete a separate no-charge test checkout for Kirana Shop. Both managers
   should now be unlocked, with no additional businesses receiving the benefit.
4. Restart and verify both. On the disposable setup, verify restore also shows
   exactly those two perks. Do not clear the owner's normal game data.

Add `managers` to the same report with `no_charge_test_instrument`,
`purchase_option_id`, `currency`, `price_micros`, and `tested_product_ids`
in the recorded purchase order. Record arrays of actual entitled product IDs at
`before_purchase`, `after_cancel`, `after_first_purchase`,
`after_second_purchase`, `after_restart`, and `after_restore`. Include
`--require-managers` when running the verifier for this APK. Never enter raw Play
tokens, receipts, account identifiers or credentials in the report. These fields
capture observations, not proof by themselves.


For a fresh Google Play emulator, run the read-only device check before any
install (use the exact serial from `adb devices`):

```sh
python tools/alpha/check_licensed_test_device.py --serial emulator-5554
```

This refuses physical devices, emulators with extra Android profiles or a
disabled Play Store/Play services, and any existing or retained Gully Tycoon
package. Use a fresh single-profile emulator instead of deleting anything. It checks prerequisite
signals, not Play account eligibility, pricing, or cloud sync. It never installs
or deletes an app and does not read account details.

### Choose the emulator host before the billing session

The cloud QA machine's existing API 28 AOSP image does not include the
Play Store. Android SDK Manager could not retrieve the Google image
index in that environment, even with its available proxy configured.
A direct, read-only lookup of Google's official API 28 Play archive
reported 1,037,659,724 download bytes and about 2.88 GB expanded before
any emulator data, SDK tools, or test APK. That only confirms image
availability, not a ready Play emulator. Nothing was installed or signed
in on a Play image.

Use a fresh, Play-marked Android Studio virtual device on an authorized
computer where the SDK installer works and the account owner can sign in
privately. Run the device check above first. Keep both existing installs
and their saves on the owner's phone; do not replace either with the debug
billing APK. If no eligible emulator is available, the purchase and cloud
checks both remain open. An SDK listing, an offline test, or a closed
Alpha install alone cannot satisfy those checks.

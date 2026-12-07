# One-phone alternatives for the Play checks

Keep the existing Play install and the separate supply QA install. A same-package Play-check APK with a Debug signature cannot update a Play-signed app. A second Android user separates app data; it is not a second signed copy of an installed package. Never delete the existing game, change its signing key, or clear its progress to make room for testing. [Android app updates](https://developer.android.com/google/play/app-updates) · [Android user profiles](https://support.google.com/android/answer/2865483)

## Pick a safe setup

- **A tester and clean devices:** Preferred if the main phone has the live install. Use disposable Android profiles on clean devices and the same approved test account, without sending passwords to anyone. The no-charge Play billing instrument must be visible before checking the pack. [Google Play Billing tests](https://developer.android.com/google/play/billing/test)
- **One clean phone and a Play-enabled emulator:** Can verify independent save clients using real Play services; not hardware/performance validation on a second phone. Use a [Google Play system image](https://developer.android.com/studio/run/managing-avds), not the isolated offline QA emulator.
- **One phone and no computer:** Two Android profiles can provide preliminary restore and stale-save evidence. If the Play-signed app is already installed, do not try to sideload the differently signed APK. A Play-signed internal testing build is a different distribution path and requires explicit approval before any upload. An internal update still changes the installed app binary; do not assume the normal profile was never upgraded. Retain the real two-client cloud and hardware checks as distinct gates.

## Reporting actual Play results

Only after using a verified test APK and approved test profiles, the operator can copy the empty template below, report the actual values and run:

```sh
python tools/alpha/check_play_test.py TEST.apk REAL-RESULTS.json
```

```json
{
  "apk_sha256": "",
  "source_commit": "",
  "purchase": {
    "no_charge_test_instrument": null,
    "before_skips": null,
    "after_cancel_skips": null,
    "after_purchase_skips": null,
    "after_restart_skips": [],
    "after_restore_skips": null
  },
  "cloud": {
    "client_setup": "",
    "wait_after_sync_seconds": null,
    "same_disposable_test_account": null,
    "newer_sale_persisted_after_restart": null,
    "older_client_prompted_before_upload": null,
    "cancel_preserved_newer_sale": null,
    "explicit_restore_kept_newer_sale": null,
    "other_test_account_did_not_overwrite": null
  }
}
```

The verifier rejects a different APK, missing checks, non-test payment, incorrect skip amounts, short wait, or single-device-only report. It cannot prove the supplied results are genuine, and does not sign or upload anything. Record the observed app states without passwords, account identifiers, receipts or private save files. See [full real-phone QA](ALPHA_REAL_PHONE_GATES.md) and the [release gate](../revamp/ALPHA-LAUNCH-PREFLIGHT.md).

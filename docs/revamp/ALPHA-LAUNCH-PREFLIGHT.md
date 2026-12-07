# Closed Alpha preparation, 7 December 2026

The owner reported that the separately installed phone-test APK worked. That APK did not connect to Play. The isolated Android runtime checks and 154 unit tests per Debug variant are evidence for gameplay and save handling, not real Play Billing or Play Games.

## Verified in the store build

- Code source `a4c6fde33be979776eb91390eb9d5adc6e9013ab`. Bundle validation, release lint and R8 succeeded. The unsigned local AAB had SHA-256 `ac1c79af1d362168a243bcfcfcc2ebe6768a2010ed050125018c5560bee76896`.
- Package `in.gullytycoon.game`, target API 36, Billing Library 8.0.0 metadata and permission present. No native shared libraries in the AAB or Debug test APK. Both city experiments are off; supply is on and the general QA gate is off. Local code 21 is a build check only and does not establish the next unused Play code. [Target API policy](https://support.google.com/googleplay/android-developer/answer/11926878) · [Billing versions](https://developer.android.com/google/play/billing/deprecation-faq) · [16 KB compatibility](https://developer.android.com/guide/practices/page-sizes)
- Offline preflight also rejects a target below API 36 and missing or obsolete Billing metadata. Signed-bundle verification still requires the Play maximum, exact current signing certificate and evidence for every gate. This check never submits or uploads.

## Remaining gates

1. **Dated policy and declarations.** The old repository policy said progress stayed only on the phone; the revised [draft](../privacy.html) covers Play Games backup, separate Android backup and removal controls. Verify or update the actual Play listing's public privacy-policy URL and compare the live Data safety answers with the production build. Do not describe removing a game backup as deleting a Google account. If the app's production flow enables account creation, verify that in-app and web deletion requests satisfy the applicable Play requirement. [Google Play User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311) · [Account deletion](https://support.google.com/googleplay/android-developer/answer/13327111)
2. **Real SDKs on two test devices.** Same-package Debug APK SHA-256 `ef19cb9eb3488225e25c5c7faa0150dd33bb8bc2d2b722fbcc6b1064858e0eb0` uses actual Play Billing and Games clients, with test ads. Its Debug signing SHA-1 is `29:9B:19:49:2F:7A:03:A8:C9:54:E8:8D:D5:C0:EE:B5:8C:B3:7E:C7`. Match that credential and the package in the permitted Play Games test configuration before cloud testing. Do not install it over a live Play installation or remove an existing save. Follow the [real-phone gates](../release/ALPHA_REAL_PHONE_GATES.md) using the no-charge Play test instrument only.
3. **Sign and release:** verify visual/device acceptance, Play version and track, then build and sign the exact approved bundle with the existing upload key. Run full preflight with real evidence. Only then use the owner's launch approval for closed Alpha; never change Production for this request.

No account configuration, public privacy page, signed bundle, submission or release was changed while preparing these artifacts.

## Build-only signed handoff

After verifying the actual Play version maximum and upload certificate, use `tools/alpha/build_signed_candidate.sh` in a clean checkout with the already approved signing environment. The helper takes the pinned source commit, verified current maximum, intended unused code and registered upload certificate fingerprint. It builds with supply enabled and both city pilots disabled, verifies the signed artifact and exact package metadata, and saves it locally. It does not invoke GitHub Actions, upload, publish, or mark outstanding Play tests as passed.

The owner expressed interest in using closed Alpha for tester feedback before a broader release. Keep that scope distinct from public production, and report purchase/cloud results as unverified until the tests are actually run. A response count of zero is not a test result.

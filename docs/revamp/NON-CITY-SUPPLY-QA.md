# Gully Tycoon supply runtime verification

**7 December 2026.** First verified isolated Android runtime check: **178 passed** on an Android 9 emulator. The test app was the `in.gullytycoon.game.qa.supply` Debug variant, APK SHA-256 `55c17fa909b00a3dc96787893ae6164a8fb99825af190077e5efcbe06d0d40a9`, built from game sources at `6a04a5b0ab6adc8aaeec822ca800078e46f92111`. The corrected non-app probe is in `3e48940c6bbaac916548b540db7d0bfe882ef8db`. The variant's manifest has no Internet permission, its purchase and ad adapters are fakes, there is no Play Games client, and both city experiment flags were false. Only a synthetic disposable profile was used.

- All twelve businesses earned 30% of eligible stocked sales automatically and offered only their 70% remainder. Empty stock generated neither regular nor rewarded sales.
- A synthetic returned session claimed the exact remainder once through the test ad callback. A repeat action gave no further reward.
- The device rejected a forced refill save failure for each business without changing cash or stock. Successful refills debited the correct amount, resumed sales, and wrote stock to the actual Android save.
- The Chai supply popup displayed the correct localized out-of-stock status and ingredients in English, Telugu, Hindi and Hinglish.

Both QA Debug and production Debug also passed 154 host unit tests per variant, and production Release Java compiled. The emulator log ended with `QA_SUPPLY_RUNTIME passed 178 checks` and `INSTRUMENTATION_CODE: -1`.

This is an Android runtime proof for the isolated supply variant, not Play Billing, real rewarded ads, cloud transfer, physical-device layout or performance acceptance. It is not the signed closed Alpha artifact. No Play upload or release was performed. Follow the [real-phone gates](../release/ALPHA_REAL_PHONE_GATES.md) before any closed Alpha upload.

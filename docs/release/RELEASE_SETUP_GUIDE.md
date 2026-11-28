# Gully Tycoon: release setup guide (owner steps, nothing here is done for you)

Rule: never paste keys, passwords or tokens in chat. Secrets go only into GitHub Actions secrets.

## 1. Upload key and signed bundle
1. On your own computer (needs Java): `keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`
2. Back up `upload.jks` and its passwords offline (two places).
3. GitHub repo > Settings > Secrets and variables > Actions > New repository secret, four times: `BBE_KEYSTORE_BASE64` (output of `base64 -w0 upload.jks`), `BBE_KEYSTORE_PASSWORD`, `BBE_KEY_ALIAS`, `BBE_KEY_PASSWORD`.
4. Re-run CI: the release log must say `signed=yes`. I then verify the bundle (signature, SHA-256, version code) before anything is uploaded.
5. In Play Console use Play App Signing (default). Never lose the upload key.

## 2. GitHub Actions and the repository
Actions refuses jobs on the private repository ("recent account payments have failed or your spending limit needs to be increased"). Choose one:
- make the repo public again for builds (free Actions, as you did on 22 Nov), then private before launch; or
- add a payment method / spending limit in GitHub Billing.
I will not change repository visibility myself.

## 3. Play Console: products (names must match exactly)
| Product ID | Type | Name | Price in code |
|---|---|---|---|
| starter_pack | one-time | Starter Pack | ₹49 |
| remove_ads | one-time | Remove Ads | ₹149 |
| income_x2 | one-time | 2x Income Forever | ₹299 |
| seth_pass_monthly | subscription (monthly) | Seth Pass | ₹99/month |
| tijori_small | consumable | Small Tijori | ₹29 |
| tijori_medium | consumable | Big Tijori | ₹99 |
| tijori_large | consumable | Royal Tijori | ₹299 |
| build_skips_5 | consumable | 5 Construction Skips | ₹49 |
| festival_bundle | consumable | Festival Bundle | ₹199 |
Add your Google account under Setup > License testing, install from an internal test track, buy each product once, check restore, refund the test orders.

## 4. AdMob
Real app id and rewarded unit are in the release build; debug builds use Google test ads. For testing release builds register your phone as an AdMob test device. Never tap your own live ads. Add `app-ads.txt` on your developer website if you list one.

## 5. Crash and ANR reporting (no code needed)
Android vitals in Play Console reports crashes and ANRs from real installs for free once the app is published to any track. That replaces adding Firebase Crashlytics, which needs a Firebase project and a config file from your account. Add Crashlytics later only if you want stack traces with custom keys.

## 6. Privacy policy URL
`docs/privacy.html` is ready. It needs a public address. Options: GitHub Pages (needs the repo public or a paid plan on a private repo, and your approval), or any free static host you own. Paste the URL in Play Console > App content.

## 7. Play account and testing rule
Personal accounts created after 13 Nov 2023 need a closed test with at least 12 testers opted in for 14 continuous days before production access. Organization accounts do not. Tell me which you have. Internal testing does not count toward the 14 days.

## 8. Release-build smoke test (R8 shrink)
CI builds the shrunk release but device tests only run on the QA build. After step 1 gives a signed bundle, install it from the internal track on a real phone and run checklist sections A, C, F. Report any crash. Rules in `app/proguard-rules.pro` keep only MainActivity; AdMob and Billing ship their own rules.

## 9. Before the public launch
Make the repo private; keep `ci-results` out of public view; fill the Data safety form (advertising ID shared with AdMob, purchase history via Play); content rating; store listing and 4 to 8 real screenshots.

# Firebase Analytics setup (owner steps)

The code is ready on branch `claude/firebase-analytics`. It stays off until the config file is added.

1. console.firebase.google.com > Add project (name: Gully Tycoon). Google Analytics: enable.
2. Add an Android app with package `in.gullytycoon.game`. Then add a second Android app with package `in.gullytycoon.game.qa` (the QA flavour needs its own entry or the build fails).
3. Download `google-services.json` (it now holds both apps).
4. GitHub repo > Settings > Secrets and variables > Actions > new secret `GOOGLE_SERVICES_JSON_BASE64` = output of `base64 -w0 google-services.json`. Do not paste the file in chat.
5. Re-run CI. The log shows `firebase=yes`. Events appear in Firebase > Analytics > DebugView (use a debug device) and in Events within about 24 hours.
6. Play Console > App content > Data safety: add "App activity" and "Device or other IDs" collected for analytics (not shared for ads); privacy page already updated in `docs/privacy.html` (re-publish it).

Events logged: level_up, business_first_open, business_buy, property_buy, luxury_buy, daily_claim, ad_rewarded, ad_unavailable, purchase_granted, tutorial_step, tutorial_complete. Firebase also logs sessions, retention and crashes-free users automatically.

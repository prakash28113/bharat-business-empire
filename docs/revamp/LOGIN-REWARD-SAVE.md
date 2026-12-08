# Daily login reward save
The existing seven-day login streak, amounts and +20 XP are unchanged. The wallet, XP, claim date and streak now save in one local snapshot before the claim succeeds. A failed write leaves the original claim available and changes no money, XP or stored streak. A duplicate or prior-day button cannot pay. The day boundary remains UTC.

The added `dailyStreak` field is optional. Older valid saves retain their prior streak if the legacy preference date matches the saved claim date; a preference from a failed write or another save cannot carry a streak forward. Existing localization is restored byte-for-byte from its last intact revision apart from the two added error labels; no locale or tax/loan logic has been changed.

The offline native probe exercises a real Daily Reward button, older save migration, a failed write, a repeat click, retry and reload. `tools/noncity-native/run-login-save.sh` refuses a non-isolated installation. No promotion, paid purchases, live Play tests, city changes, or cloud-save verification are part of this change.

## Verified December 8

- 185 QA and 188 production-variant host tests passed.
- 40 native checks on isolated Android API 28, compact screen with 1.35× font. The exact offline QA APK SHA-256 is `34bb43ffd7fa640ee39bdecc07ba99a44b640193975580b765c7a33e9aa4ff62`. Two forced failed writes neither credit nor advance the reward; the actual button retries and grants exactly one day-four credit and 20 XP. A fresh disk read preserves both and the streak advances for tomorrow only.
- Closed Alpha is unchanged. A genuine Play purchase and cloud-save check are still required before release.

# Licensed manager verification package (not a release)

Built exact draft source `540ab12961dd70446c1bf7b19cd2937a122b1c32` with production debug billing, review supply and manager checkout enabled, both Mumbai phase flags off, test ads, and provisional version code 22. The app ID is the same as Play, so this APK is **not** a side-by-side install for the owner's device. It is for a disposable, isolated licensed test setup only. Play release and signing gates are unchanged.

- APK fingerprint: `045c61fc39390d2477f2415bcc73d51c6a800ceb09f959a97019a8fe517d101e`. Signature and manifest checks passed; 172/172 production-debug unit tests passed.
- The blank report is bound to the APK SHA-256 and source commit by `tools/alpha/check_play_test.py`. All 25 observations are deliberately empty, so validation rejects it. This is not genuine Play evidence.
- A Closed Alpha tester is not necessarily a Play license tester. Use an approved disposable test account and an authorized Google Play device; do not proceed unless Play offers a clearly labeled no-charge test instrument. If Play Games rejects the test certificate, stop and use a separately approved Play-signed testing path instead.
- Test a canceled +5 Skip purchase, successful grant and three restarts, then two distinct `permanent` manager products at the displayed INR 199 price using **test payment only**. Observe entitlements through cancel, purchase, restart, and restore.
- For cloud verification, use two independent clients (phone plus Play-enabled emulator, or two phones) with a disposable account. Wait at least 61 seconds after the newer save; verify stale-client prompt, cancel, explicit restore, and account isolation. Do not record purchase tokens, logins, save files or credentials in the report.

Closed Alpha remains on build 19; no release action was taken.

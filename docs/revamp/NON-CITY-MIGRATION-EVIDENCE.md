# Non-city migration and packaging evidence

Runtime draft commit: e24abe3cdb5eeafb2a24480e11f0307b0351317f. No city work or Play Console change.

- The synthetic Build 20 fixture was encoded from source commit `0ca7d36bdb73c08a4bf3e1c38e60d687ba36f49b`; fixture checksum `a061d6646f75d75341317ab3558f3a6df5b440cc5bddba303df713d1cb149160`. No real account or player save was accessed.
- 132 unit tests passed per debug variant; complete host regression and production-release Java compilation passed.
- Exact isolated QA APK `ad952e9df09501cf533f6b861ce22e2d6fe6d79ac71799fe7421634c69e07cd9` passed 20 Android API 28 emulator checks, including reopen of the real AtomicFile after writing the old save and refusal to replace it with a cloud copy missing a known paid receipt.
- Offline packaging: 6 policy tests and 3 synthetic JAR signature checks passed. The actual QA APK was rejected as an AAB. A store-capable **debug** APK for a disposable Play license-tester device compiled at `7cce100c0fa4e7a63d1fbeaba713f523d2ddf93ac956b4a66708ff3a2f40200d` (Play package ID, development version code 20). It is not a signed closed Alpha bundle and does not clear actual Billing, Play Games, or city packaging gates. No tester device installed it and nothing was uploaded.

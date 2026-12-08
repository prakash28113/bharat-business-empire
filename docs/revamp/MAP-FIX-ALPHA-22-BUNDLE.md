# Unsigned Closed Alpha replacement with the Mumbai map fix

December 8: production-variant release bundle from exact draft `39c4c34eac9c6c4ab5903745600ff313f627d510`, which incorporates the owner's cream-gutter fix and measured portrait layout. It includes the latest non-city revisions, not the separate Owner City Review APK's Hyderabad test route. Production's Mumbai Phase 2, Mumbai Phase 3, owner review and test-gate flags are false; the QA-only district assets are absent. Staged supply and manager controls remain enabled. The original package `in.gullytycoon.game` is unchanged.

| Field | Verified value |
| --- | --- |
| Artifact | Gully-Tycoon-Map-Fix-Provisional-Alpha-22-unsigned.aab |
| Version | 1.0.9, proposed code 22 |
| Bytes | 33,017,823 |
| SHA-256 | 506be75b915541bf3caafa721dd5925d435057a82dc26cf5e972cc853dba61f8 |
| Verification | 189 production host tests, release lint and R8, BundleTool validate, ZIP/manifest and unsigned-state checks |

This replaces only the earlier *staged unsigned bundle*. Nothing has been signed with the owner's upload key or uploaded. Code 22 must be checked against the real Play maximum when access and the key are confirmed. Owner's phone playtest, actual license-test purchase/restore using only Play test instruments and the cross-client cloud protection checks remain open. See [the test checklist](NO-CHARGE-PLAY-VERIFICATION.md). Do not touch Production or upload an older bundle. Last owner-confirmed existing Closed Alpha is code 19.

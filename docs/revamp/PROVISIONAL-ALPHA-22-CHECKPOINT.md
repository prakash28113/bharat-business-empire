# Unsigned Closed Alpha replacement checkpoint

**Superseded. Do not use this bundle.** See [the map-fix checkpoint](MAP-FIX-ALPHA-22-BUNDLE.md).
December 8: built and verified an unsigned, minified Android App Bundle from exact non-city draft source `bf2af9c477414eea5d25490915640199ac517529`. This supersedes build 21 for staged testing, not the currently published Alpha (19). Nothing was signed with an upload certificate, uploaded or rolled out.

| Check | Verified |
| --- | --- |
| Android app | `in.gullytycoon.game`, 1.0.9, proposed version code 22 |
| Variant | Supply economy and manager checkout enabled; gate-test and new-city flags disabled |
| Release build | 188 production-variant host tests, release lint, R8/minification and BundleTool validation passed |
| Signature | Unsigned; no Android upload key accessed |
| Exact bundle | 33,017,302 bytes; SHA-256 `765e05199a3108925aef701f861267ad94a076c91648639b1fc1d6a599661ed2` |

Code 22 is provisional: verify the highest code in the app's Play Console first. If already used, rebuild with a verified unused higher code. Before any upload, verify the reset upload key active and the exact public certificate, retain the user's key on their phone, and obtain release approval. Only the existing Closed Alpha path is in scope; public Production is not. The earlier interactive Console check verified the twelve one-time manager products active in India at ₹199 each. No real-money payment or Play license-test purchase was made here. The actual no-charge license-test purchase/restore and the cloud-save conflict check remain required. Do not upload the previously signed build 21.

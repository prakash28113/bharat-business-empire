# Exact spendable cash in the Net Worth panel

The header already shows actual cash. Tapping Net Worth used to show the Cash row rounded or abbreviated (for example, 1.23 crore). The breakdown now uses the same exact-format balance as the header, with a wrapping value column for compact screens. The headline total and other asset/liability rows retain their existing formats. No changes to balances, quotes, purchases, property rules, save data, language choices, city flags, or release gates.

- Offline local tests: QA-debug 169/169; production-debug with Closed Alpha supply and manager opt-in 172/172. Eight data and transaction entry points were unchanged.
- Isolated Android 9: 320 dp width and 1.35 font scale; no network or live Play. First invocation reached the real Net Worth panel and found both the Cash label and the exact visible amount ₹12,345,678.91. The accessibility probe did not reach the offscreen Done action. The second invocation used Android Back to dismiss the panel and supported scrolling confirmation sheets, but the active-window selector timed out finding Cash. Full four-language/repeated wallet review and buy/upgrade/sell replay are not verified from this probe.
- Test package SHA-256 `002091db41d9fc9635c2e0188fe7e8d40316746d8b3c7b82d20150d926f62e4e`. It is an isolated QA package, not the Play application or a replacement for the previous licensed test package.
- Next: use a stable per-dialog view reference in the instrumentation and collect exact per-language results, rather than repeating the active-window polling. A physical device and the real no-charge Play and cloud checks remain separate. Nothing uploaded to the Closed Alpha or Production.

## Follow-up: successful compact wallet and property replay

The original probe's accessibility root could point at a dismissed sheet. The updated probe verifies each live dialog through its own Android view tree. It scrolls the actual confirmation controls into view before activating them. The app methods now return the Dialog they already open, with no UI text, quote, transaction, save, or economy behavior changes.

On offline Android 9 at 320 dp / font scale 1.35, all **89 native checks** passed. The complete visible cash line was verified without ellipsis in English, Telugu, Hindi, and Hinglish. The Real Estate Buy and Sell controls stayed separate at 48 dp or larger. Cancel did not change the wallet. Buying, installing an upgrade, and selling reconciled to the exact quotes, including last-unit upgrade reset and the refreshed breakdown. Host suites passed again: 169 QA and 172 production-debug tests.

Isolated test APK SHA-256 `ee7ee1f6596cbe883d37d73bc4be645e882473e183e969a5897df0e805793c88`. No physical-device, real Play purchase, cloud or Closed Alpha rollout claims.

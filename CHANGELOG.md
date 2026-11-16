# Changelog

## 0.7.1-rc1 — reliability candidate (not release gated)

- Add versioned checksummed snapshots with atomic primary and previous files.
- Migrate legacy preferences without deleting them; repair malformed preference types.
- Save durably at transactions and pause, with periodic foreground checkpoints every 15 seconds.
- Expose save failures to the player and log save duration for measurement.
- Add a separate disposable QA application ID, instrumented device tests and force-stop checks.
- Add host migration, corruption, truncation and round-trip regression coverage.
- Apply navy/gold/saffron palette; BSX heading, transaction confirmations and Home-first back navigation.
- Prepare read-only emulator CI and performance evidence collection.

0.7.1 remains a candidate until expanded-source CI, emulator lifecycle tests and performance evidence pass.
Advanced 0.8 business systems remain gated on 0.7.1 reliability.

# v0.8-dev1 — development candidate

- Added append-only game content and Android-independent simulation modules.
- Added business/property selling, upgrades, operating costs and valuations.
- Added employees, training, managers, payroll and automation bonuses.
- Added fictional savings, deposits, withdrawals, loans, interest and repayment.
- Expanded stocks to eight companies with watchlist persistence, basis, dividends and quote freshness checks.
- Added daily missions, regional milestones and non-reset prestige bonuses.
- Added v3 migration without clearing legacy holdings, plus persisted chart history.
- Removed the large game-name header; added compact currency formatting, requested navigation names and solid cards.
- Reused the existing stock view tree on market updates and removed duplicate startup saving.
- Added small/large/landscape and large-font device scenarios, sustained-navigation sampling, actual screenshot previews and failure capture.
- Added premium pharma and EV businesses with industry filtering.

This is an incremental candidate. Follow the PR and CI artifacts for verified Android/device results; physical testing and commercial-release approval remain pending.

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

# Intraday simulation, private debug review

Stocks → Intraday uses the existing 64 fictional companies and exact regular Stocks quotes. No new tickers, leverage, shorts, paid stakes, cash-out or external prices. Daily window opens 11:00, 14:00, 19:00 IST, each start-inclusive and close-exclusive for 15 minutes. Positions settle once at the historical closing quote even when reopened after the session. Regular holdings are untouched.

Funding is opt-in: move 5% of new positive online operating earnings into an earned-only pool as they are generated, rather than permitting potentially purchased game cash to enter from the mixed wallet. Money not invested can move back to cash; Store grants do not flow the other way. Trade and settlement use one game snapshot for cash and positions. Release builds hide the screen and ignore funding/ticks.

Verification: 218 host assertions with the actual Market24 and GameContent classes for IST boundaries, buy/sell constraints, persistence, no double settlement, loss, and historical quotes across all 64 companies. Java syntax parsed for the three modified/new game sources. Android SDK/full Android build, layout/device testing, production localization, broad save/restore and clock lifecycle verification still required. No Alpha/Play changes.

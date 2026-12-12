# Intraday debug review

Same 64 fictional Gully Tycoon stocks; 11:00, 14:00 and 19:00 IST for 15 minutes. Intraday quotes step every 20 seconds and can deviate up to +/-12% from the equivalent ordinary quote. The per-stock/session variation is order-independent. Regular stock prices, positions and preferences do not change. At session close, only intraday positions settle, exactly once at the historical simulated close even if reopening later. The buy confirmation warns of substantial gains and losses, identifies in-game cash, and asks again if the quote moves against the player.

No extra wallet or funding switch. The single existing cash balance pays for purchases and receives sales/settlement. An internal eligibility bound counts positive operating earnings, never paid currency topups or borrowed cash, and never exceeds the available cash. Release builds do not expose this debug-only review.

9,054 host assertions, three Java sources parsed. No Android SDK build, phone visual/touch validation, final localization, or Play submission. Check all three windows and clock/lifecycle on device before launch.

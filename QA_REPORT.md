# Bharat Business Empire v0.7 — QA report

Date: 16 November 2026. Source: supplied v0.6 archive (8 files).

## Completed locally

- 519 assertions passed using the actual Java Economy implementation and JDK compiler.
- Added four JUnit regression tests for CI (not yet executed locally).
- Fixed Java lambda capture of loop variable in property purchase (used final index).
- Reject non-finite or non-positive transaction costs and prevent exponential-cost overflow from corrupting cash.
- Clamp corrupted legacy cash, XP, ownership, upgrade levels and stock prices.
- Foreground income uses monotonic elapsed time, settles before purchases and pause.
- Offline income remains 50% for up to eight hours; negative elapsed time pays zero.
- Prevent repeated daily bonus claims when clock is moved backward across a claimed day.
- Prevent integer overflow in next-level XP display.
- Chart now includes the latest market price and supports drag inspection.
- Market refresh preserves scroll position; root handles system-bar insets.
- Retained native skyline artwork and branding; added saffron accents, card borders,
  differentiated enterprise/storefront illustrations, tap earnings pulse and tab fades.
- Removed forced software rendering; skyline respects disabled system animations.

## Pending evidence

Android SDK, Gradle executable, adb and emulator are absent locally. Network downloads
of Android tooling did not complete. Therefore local Android compilation, Android lint,
UI crash tests, save/restart lifecycle testing, emulator rendering, cold-start latency,
frame timing and physical-device testing have not been performed.

GitHub Actions is configured for unit tests, lint, APK compilation, signature verification
and SHA-256 output. Only a confirmed green run establishes those results.

## Remaining work

1. Obtain a green CI build and inspect lint and JUnit output.
2. Run emulator and physical phone checks at 320dp, 360dp and 411dp widths, landscape,
   display cutouts, gesture navigation and large fonts. Check all five tabs and chart drag.
3. Verify process death, force-stop, background/resume and upgrade from v0.6 using real preferences.
4. Measure cold start with `adb shell am start -W` and rendering with `dumpsys gfxinfo`.
5. Test long sessions and rapid purchase input. Offline clock cheating remains possible;
   a server clock would be needed for authoritative time.
6. SharedPreferences is not a transactional database or a corrupt-file backup system.
   Add redundant save snapshots and migration instrumentation before production release.
7. Premium visuals remain procedural native artwork, not a verified high-end 3D cinematic scene.
   Art direction and device visual QA remain necessary.
8. Add a checked-in official Gradle wrapper, production signing and release review.

No Google Play publication. No ScopeFlow repository access or changes.

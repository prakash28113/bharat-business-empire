# Save one-time milestones with their cash and XP

The five existing achievements still pay the same in-game cash and 75 XP. Both Milestone actions now check current eligibility and atomically persist the award mask, wallet and XP before displaying success. A failed write does not consume the claim or credit the wallet, and a stale card cannot award a duplicate or pay an achievement the player no longer meets. Prior milestones, daily mission state and the existing save format remain intact.

The device probe uses the actual Missions & awards screen. It forces two failed saves and verifies a successful retry for First Entrepreneur; it then tests the 25-share condition for Rising Investor and rereads the real save. It runs only in the isolated offline QA package and does not interact with Play, billing, cloud, cities or rollout.

Verified 182/182 isolated QA and 185/185 production checkout-debug host tests. All 46 native Android 9 assertions at 320 dp / 1.35 system text passed. QA APK: SHA-256 `305fa48005aee10879c5fa5eb2a50150f728c7545b0eb3ad4cfd29bd1b676be3`. No live account, purchase or release.

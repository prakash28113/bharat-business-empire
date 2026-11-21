package in.bharatempire.game;

/**
 * Prestige reset loop: "List on the Bharat Exchange" (approved 21 Nov 2026).
 * Listing resets businesses, staff and cash for permanent Founder Shares worth +2% income each.
 * Shares per listing = floor(sqrt(earnings this run / ₹1 crore)). Properties, stocks, luxury,
 * savings, XP and achievements are kept. Old milestone prestige (+1% per level) migrates to
 * ceil(level / 2) shares, so no player loses income.
 */
final class Prestige {
    private Prestige() {}

    static final double SHARE_UNIT = 1e7;          // ₹1 crore
    static final double BONUS_PER_SHARE = .02;     // +2% income per Founder Share
    static final int MAX_SHARES = 1_000_000_000;
    static final double RESTART_CASH = 1000;

    static int sharesFor(double runEarned) {
        if (!(runEarned > 0) || !Double.isFinite(runEarned)) return runEarned == Double.POSITIVE_INFINITY ? MAX_SHARES : 0;
        return (int) Math.min(MAX_SHARES, Math.floor(Math.sqrt(runEarned / SHARE_UNIT)));
    }
    static double multiplier(int shares) { return 1 + BONUS_PER_SHARE * Math.max(0, shares); }
    /** Earnings this run needed for one more share than {@code sharesFor(runEarned)}. */
    static double nextShareAt(double runEarned) { double s = sharesFor(runEarned) + 1.0; return s * s * SHARE_UNIT; }
    static int migrateShares(int oldPrestigeLevel) { return Math.max(0, (oldPrestigeLevel + 1) / 2); }
    static boolean canList(double runEarned, double debt) { return sharesFor(runEarned) >= 1 && debt <= 0; }
}

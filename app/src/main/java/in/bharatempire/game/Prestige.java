package in.bharatempire.game;

/** Keeps previously earned Founder Shares and older save migrations compatible. */
final class Prestige {
    private Prestige() {}

    static final double BONUS_PER_SHARE = .02;
    static final int MAX_SHARES = 1_000_000_000;

    static double multiplier(int shares) { return 1 + BONUS_PER_SHARE * Math.max(0, shares); }
    static int migrateShares(int oldPrestigeLevel) { return Math.max(0, (oldPrestigeLevel + 1) / 2); }
}

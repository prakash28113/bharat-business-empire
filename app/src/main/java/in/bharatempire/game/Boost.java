package in.bharatempire.game;

/** Rewarded income boost: each watched ad adds 30 minutes of 2× online income, up to 4 hours, 6 per day. */
final class Boost {
    static final double STEP_SECONDS = 1800, CAP_SECONDS = 14400, MULTIPLIER = 2;
    static final int PER_DAY = 6;
    private Boost() {}
    static double factor(double secondsLeft) { return secondsLeft > 0 ? MULTIPLIER : 1; }
    static int usedToday(int boostDay, int boostCount, int today) { return boostDay == today ? Math.max(0, boostCount) : 0; }
    static boolean canGrant(double secondsLeft, int boostDay, int boostCount, int today) {
        return usedToday(boostDay, boostCount, today) < PER_DAY && clean(secondsLeft) + 1 <= CAP_SECONDS;
    }
    /** New seconds left after one grant, capped. */
    static double grant(double secondsLeft) { return Math.min(CAP_SECONDS, clean(secondsLeft) + STEP_SECONDS); }
    static double consume(double secondsLeft, double elapsed) { return Math.max(0, clean(secondsLeft) - Math.max(0, Double.isNaN(elapsed) ? 0 : elapsed)); }
    static double clean(double s) { return Double.isNaN(s) || s < 0 ? 0 : Math.min(CAP_SECONDS, s); }
}

package in.bharatempire.game;

/** Host checks for the listing (prestige reset) rules. */
public class PrestigeChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError(m); pass++; }
    public static void main(String[] args) {
        ok(Prestige.sharesFor(0) == 0 && Prestige.sharesFor(-5) == 0 && Prestige.sharesFor(Double.NaN) == 0, "No earnings, no shares");
        ok(Prestige.sharesFor(9_999_999) == 0, "Below ₹1 crore gives no share");
        ok(Prestige.sharesFor(1e7) == 1, "₹1 crore gives 1 share");
        ok(Prestige.sharesFor(4e7) == 2 && Prestige.sharesFor(1e9) == 10 && Prestige.sharesFor(1e12) == 316, "Square-root scaling");
        ok(Prestige.sharesFor(Double.MAX_VALUE) == Prestige.MAX_SHARES && Prestige.sharesFor(Double.POSITIVE_INFINITY) == Prestige.MAX_SHARES, "Capped");
        ok(Prestige.multiplier(0) == 1 && Math.abs(Prestige.multiplier(10) - 1.2) < 1e-12 && Prestige.multiplier(-3) == 1, "+2% per share");
        ok(Prestige.nextShareAt(0) == 1e7 && Prestige.nextShareAt(1e7) == 4e7 && Prestige.nextShareAt(5e7) == 9e7, "Next share threshold");
        for (int p = 0; p <= 100; p++) ok(Prestige.multiplier(Prestige.migrateShares(p)) >= 1 + .01 * p - 1e-12, "Migration never lowers income, level " + p);
        ok(Prestige.migrateShares(0) == 0 && Prestige.migrateShares(1) == 1 && Prestige.migrateShares(4) == 2, "Migration rounding");
        ok(Prestige.canList(1e7, 0) && !Prestige.canList(1e7, 1) && !Prestige.canList(5e6, 0), "Listing needs a share and no debt");
        // Pacing sanity: the second share needs 4× the first run's earnings.
        ok(Prestige.nextShareAt(Prestige.nextShareAt(0)) / Prestige.nextShareAt(0) == 4, "Diminishing returns");
        System.out.println("PrestigeChecks PASS: " + pass);
    }
}

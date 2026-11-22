package in.bharatempire.game;

/** Host checks for luxury rules. */
public class LuxuryChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError(m); pass++; }
    public static void main(String[] args) {
        int n = Luxury.COUNT;
        ok(Luxury.KIND.length == n && Luxury.SUBTITLE.length == n && Luxury.STAT.length == n && Luxury.STAT_LABEL.length == n && Luxury.PRICE.length == n && Luxury.SCORE.length == n && Luxury.UPKEEP_PER_MIN.length == n && Luxury.ITEM_PRESTIGE.length == n && Luxury.COLOR.length == n, "Parallel arrays aligned");
        for (int i = 0; i < n; i++) {
            ok(Luxury.PRICE[i] > 0 && Luxury.SCORE[i] > 0 && Luxury.UPKEEP_PER_MIN[i] > 0, "Positive values " + i);
            ok(Luxury.SUBTITLE[i].startsWith("Fictional"), "Item labelled fictional " + i);
            ok(Math.abs(Luxury.saleValue(i) - Luxury.RESALE[i] * .7) < 1e-6, "Resale at 70% of the v0.8 price");
            ok(Math.abs(Luxury.PRICE[i] - Luxury.RESALE[i] * 100) < 1, "v0.9 price is 100x v0.8");
        }
        int[] none = new int[n];
        ok(Luxury.score(none) == 0 && Luxury.multiplier(none) == 1 && Luxury.upkeepPerSecond(none) == 0, "No items, no effect");
        int[] car = new int[n]; car[0] = 1;
        ok(Luxury.score(car) == 180, "Score adds");
        ok(Math.abs(Luxury.reputationPct(1250) - 3.125) < 1e-9, "1,250 score gives ~3% reputation (Figma example)");
        ok(Luxury.upkeepPerSecond(car) == 0, "Simple model: luxury has no upkeep");
        int[] all = new int[n]; for (int i = 0; i < n; i++) all[i] = 1;
        ok(Luxury.reputationPct(Luxury.score(all)) == 25, "Reputation capped at 25%");
        ok(Luxury.ownedIn(all, Luxury.JETS) == 3 && Luxury.ownedIn(car, Luxury.CARS) == 1, "Owned per category");
        // Unlock rules.
        ok(Luxury.blocker(0, none, 0, 0, 1e9) == null, "Starter car buyable with cash");
        ok(Luxury.blocker(0, none, 0, 0, 1e8).startsWith("Need "), "Insufficient cash reported");
        ok(Luxury.blocker(0, car, 0, 0, 1e9).equals("Owned"), "Owned reported");
        ok(Luxury.blocker(2, none, 2, 1e12, 1e12).equals("Unlocks at Prestige 3"), "Item prestige gate");
        ok(Luxury.blocker(3, none, 0, 5e6, 1e12).startsWith("Unlocks at ₹1 cr"), "Mansion category net worth gate: " + Luxury.blocker(3, none, 0, 5e6, 1e12));
        ok(Luxury.blocker(6, none, 2, 1e15, 1e15).equals("Unlocks at Prestige 3"), "Jets category prestige gate");
        ok(Luxury.blocker(9, none, 0, 2e8, 1e11) == null, "Yacht buyable after ₹10 crore net worth");
        // Balance sanity: starter car's reputation pays its upkeep once business income passes ~₹2 lakh/min.
        double breakEvenPerMin = Luxury.UPKEEP_PER_MIN[0] / (Luxury.reputationPct(180) / 100);
        ok(breakEvenPerMin > 1e5 && breakEvenPerMin < 3e5, "Starter car break-even income " + breakEvenPerMin);
        System.out.println("LuxuryChecks PASS: " + pass);
    }
}

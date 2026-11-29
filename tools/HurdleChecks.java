package in.bharatempire.game;

public class HurdleChecks {
    static int pass;
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError("FAIL: " + what); pass++; }

    public static void main(String[] a) {
        int N = Simulation.BUSINESSES;
        check(!Hurdles.ACTIVE, "hurdles are not active in the shipped game");
        int[] owned = new int[N]; owned[0] = owned[1] = owned[2] = 1; owned[3] = 1;
        boolean[] mgr = new boolean[N]; double[] inc = new double[N]; inc[0] = 0.5; inc[1] = 3; inc[2] = 12; inc[3] = 55;
        // grace and minimum types
        int events = 0;
        for (long d = 0; d < 3; d++) check(Hurdles.roll(7, d, (int) d, owned, mgr, inc, 1e6, 0) == null, "no event during the first three days");
        int[] two = new int[N]; two[0] = two[1] = 1;
        for (long d = 10; d < 400; d++) check(Hurdles.roll(7, d, 50, two, mgr, inc, 1e6, 0) == null, "no event with fewer than three business types");
        // determinism and frequency over 20,000 days
        int rep = 0, pc = 0, au = 0, days = 20000; double maxFrac = 0;
        for (long d = 10; d < 10 + days; d++) {
            Hurdles.Event e = Hurdles.roll(7, d, 50, owned, mgr, inc, 1e6, 500);
            Hurdles.Event e2 = Hurdles.roll(7, d, 50, owned, mgr, inc, 1e6, 500);
            check((e == null) == (e2 == null) && (e == null || (e.kind == e2.kind && e.business == e2.business && e.cost == e2.cost)), "same day, same save, same event");
            if (e == null) continue;
            events++;
            if (e.kind == Hurdles.REPAIR) rep++; else if (e.kind == Hurdles.POWER_CUT) pc++; else au++;
            check(e.cost >= 0 && e.cost <= Hurdles.CASH_CAP * 1e6 + 1e-9, "cost never above 25% of cash");
            check(e.kind == Hurdles.AUDIT || (e.business >= 0 && owned[e.business] > 0), "targets an owned business");
        }
        double fr = rep / (double) days, fp = pc / (double) days, fa = au / (double) days;
        check(Math.abs(fr - Hurdles.P_REPAIR) < .02 && Math.abs(fp - Hurdles.P_POWER_CUT) < .015 && Math.abs(fa - Hurdles.P_AUDIT) < .01, "event rates match the design (repair " + fr + ", power " + fp + ", audit " + fa + ")");
        check(events <= days, "at most one event per day");
        // prevention
        boolean[] allMgr = new boolean[N]; java.util.Arrays.fill(allMgr, true);
        for (long d = 10; d < 3000; d++) { Hurdles.Event e = Hurdles.roll(7, d, 50, owned, allMgr, inc, 1e6, 0); if (e != null && e.kind == Hurdles.REPAIR) { check(e.prevented && e.cost == 0, "a Manager prevents the repair cost"); } }
        int[] solar = owned.clone(); solar[Hurdles.SOLAR_FARM] = 1; double[] inc2 = inc.clone(); inc2[Hurdles.SOLAR_FARM] = 100;
        for (long d = 10; d < 3000; d++) { Hurdles.Event e = Hurdles.roll(7, d, 50, solar, mgr, inc2, 1e6, 0); if (e != null && e.kind == Hurdles.POWER_CUT) check(e.prevented && e.cost == 0, "the Solar Farm prevents the power cut"); }
        for (long d = 10; d < 3000; d++) check(Hurdles.roll(7, d, 50, owned, mgr, inc, 1e6, 0) == null || Hurdles.roll(7, d, 50, owned, mgr, inc, 1e6, 0).kind != Hurdles.AUDIT, "no audit when no bill is overdue");
        // low cash cap
        for (long d = 10; d < 3000; d++) { Hurdles.Event e = Hurdles.roll(7, d, 50, owned, mgr, inc, 1000, 5e6); if (e != null) check(e.cost <= 250 + 1e-9, "cost capped at 25% of a small cash balance"); }
        // different saves differ
        int diff = 0; for (long d = 10; d < 500; d++) { Hurdles.Event x = Hurdles.roll(1, d, 50, owned, mgr, inc, 1e6, 0), y = Hurdles.roll(2, d, 50, owned, mgr, inc, 1e6, 0); if ((x == null) != (y == null)) diff++; }
        check(diff > 20, "different saves get different days");

        // Expected cost as a share of total income (the honest size of the setback), mid-game portfolio
        double total = 0; for (int j = 0; j < N; j++) total += inc[j];
        double expectedRepair = 0, expectedPower = 0;
        int cnt = 0; for (int j = 0; j < N; j++) if (owned[j] > 0 && inc[j] > 0) cnt++;
        for (int j = 0; j < N; j++) if (owned[j] > 0 && inc[j] > 0) { expectedRepair += Hurdles.P_REPAIR / cnt * Hurdles.REPAIR_MINUTES * 60 * inc[j]; expectedPower += Hurdles.P_POWER_CUT / cnt * Hurdles.POWER_CUT_LOSS * Hurdles.POWER_CUT_SECONDS * inc[j]; }
        double dayIncome = total * 86400, share = (expectedRepair + expectedPower) / dayIncome;
        System.out.printf("Hurdles expected cost: repair %.3f%% + power cut %.3f%% = %.3f%% of daily income (mid-game, 4 businesses)%n", expectedRepair / dayIncome * 100, expectedPower / dayIncome * 100, share * 100);
        check(share < .02, "as listed, hurdles cost under 2% of income (honest note: tiny)");
        System.out.println("HurdleChecks PASS: " + pass);
    }
}

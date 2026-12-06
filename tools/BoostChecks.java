package in.bharatempire.game;

/** Host checks for rewarded income boosts. */
public class BoostChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError(m); pass++; }
    public static void main(String[] args) {
        ok(Boost.factor(0) == 1 && Boost.factor(-1) == 1 && Boost.factor(1) == 2, "2× only while time is left");
        ok(Boost.grant(0) == 1800 && Boost.grant(13000) == 14400 && Boost.grant(Double.NaN) == 1800, "30 min per grant, 4 h cap");
        ok(Boost.consume(1800, 60) == 1740 && Boost.consume(10, 60) == 0 && Boost.consume(100, -5) == 100, "Time drains, never negative");
        ok(Boost.canGrant(0, -1, 0, 100) && Boost.canGrant(0, 99, 6, 100), "New day resets the count");
        ok(!Boost.canGrant(0, 100, 6, 100) && Boost.canGrant(0, 100, 5, 100), "6 per day");
        ok(!Boost.canGrant(14400, 100, 0, 100) && Boost.canGrant(14000, 100, 0, 100), "No grant at the cap");
        double s = 0; int used = 0;
        for (int i = 0; i < 20; i++) if (Boost.canGrant(s, 7, used, 7)) { s = Boost.grant(s); used++; }
        ok(used == 6 && s == 10800, "Six grants fill 3 h");
        System.out.println("BoostChecks PASS: " + pass);
    }
}

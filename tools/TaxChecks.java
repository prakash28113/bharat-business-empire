package in.bharatempire.game;

/** Host checks for the approved tax rules. */
public class TaxChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError(m); pass++; }
    static void near(double a, double b, String m) { ok(Math.abs(a - b) < 1e-6 * Math.max(1, Math.abs(b)), m + " expected " + b + " got " + a); }
    public static void main(String[] args) {
        long H = Tax.HOUR, D = Tax.DAY, t0 = 1_800_000_000_000L;
        ok(Tax.rate(0) == .05 && Tax.rate(2) == .05 && Tax.rate(3) == .08 && Tax.rate(6) == .10 && Tax.rate(9) == .12 && Tax.rate(11) == .12, "Rates by size");
        double T = 1000;
        ok(Tax.status(0, t0, t0) == Tax.NONE && Tax.status(T, 0, t0) == Tax.NONE, "No bill");
        ok(Tax.status(T, t0, t0) == Tax.DUE && Tax.status(T, t0, t0 + 72 * H) == Tax.DUE, "Due for 72 h");
        near(Tax.owed(T, t0, t0 + 72 * H), 1000, "No penalty at deadline");
        ok(Tax.status(T, t0, t0 + 72 * H + 1) == Tax.OVERDUE, "Overdue after deadline");
        near(Tax.owed(T, t0, t0 + 72 * H + 1), 1020, "2% late fee once overdue");
        near(Tax.owed(T, t0, t0 + 96 * H), 1020, "First overdue day: fee only");
        near(Tax.owed(T, t0, t0 + 120 * H - 1), 1020, "Before the first completed extra day");
        near(Tax.owed(T, t0, t0 + 120 * H), 1025, "0.5% after one completed extra day");
        near(Tax.owed(T, t0, t0 + 144 * H), 1030, "1% after two extra days");
        ok(Tax.status(T, t0, t0 + 144 * H) == Tax.OVERDUE, "Exactly 72 h overdue is not yet suspended");
        ok(Tax.status(T, t0, t0 + 144 * H + 1) == Tax.SUSPENDED, "Suspended beyond 72 h overdue");
        near(Tax.owed(T, t0, t0 + 168 * H), 1035, "Interest keeps accruing while suspended, simple not compound");
        near(Tax.owed(T, t0, t0 + 72 * H + 10 * D), 1000 + 20 + 45, "Ten overdue days: fee + 9 x 0.5%");

        Tax.Book b = new Tax.Book(12); int[] owned = new int[12]; owned[0] = 1; owned[9] = 1;
        ok(!b.issue(owned, t0)[0] && b.next[0] == t0 + D, "First call starts the 24 h cycle");
        b.accrue(0, 10, 3600); b.accrue(0, -50, 3600); b.accrue(9, 100, 3600);
        near(b.accrued[0], 36000, "Only positive profit accrues");
        boolean[] billed = b.issue(owned, t0 + D);
        ok(billed[0] && billed[9], "Bills at 24 h");
        near(b.bill[0], 1800, "Small business: 5% of profit"); near(b.bill[9], 43200, "Corporate: 12% of profit");
        ok(b.issued[0] == t0 + D && b.accrued[0] == 0, "Issue time is the cycle boundary; accrual resets");
        b.accrue(0, 10, 3600); b.issue(owned, t0 + 2 * D + 5 * H);
        near(b.bill[0], 3600, "Second bill merges into the unpaid one"); ok(b.issued[0] == t0 + D, "Merged bill keeps the older issue time");
        b.issue(owned, t0 + 2 * D + 6 * H); near(b.bill[0], 3600, "No double billing in the same cycle");
        b.accrue(9, 0.0001, 1); b.issue(owned, t0 + 3 * D); ok(b.bill[9] == 43200, "Bills under ₹1 are skipped");
        long late = t0 + D + 145 * H;
        ok(b.suspended(0, late), "Unpaid bill suspends");
        near(b.activeFraction(0, late - 2 * H, late), (b.issued[0] + 144 * H - (late - 2 * H)) / (double) (2 * H), "Offline income cut at suspension");
        ok(b.activeFraction(0, late + H, late + 2 * H) == 0, "No income while suspended");
        double o = b.owed(0, late); double paid = b.settle(0, late);
        near(paid, o, "Settle returns full owed"); ok(b.status(0, late) == Tax.NONE && !b.suspended(0, late), "Paid in full restores");
        ok(b.settle(0, late) == 0, "Second settle charges nothing (idempotent)");
        long far = t0 + 400 * D; b.issue(owned, far); ok(b.next[0] > far, "Long gaps issue at most one bill and move on");
        System.out.println("TaxChecks PASS: " + pass);
    }
}

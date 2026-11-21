package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;

/** Host checks for the approved tax rules and ledger edge cases. */
public class TaxChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError(m); pass++; }
    static void near(double a, double b, String m) { ok(Math.abs(a - b) < 1e-6 * Math.max(1, Math.abs(b)), m + " expected " + b + " got " + a); }

    /** Save -> SaveCodec.normalize -> load, as the game does on restart. */
    static Tax.Book roundTrip(Tax.Book b) {
        Map<String, Object> raw = new HashMap<>(); b.write(raw); raw.put("cash", Double.doubleToRawLongBits(1000));
        Map<String, String> norm = SaveCodec.normalize(raw, 1);
        Tax.Book r = new Tax.Book(b.businesses()); r.read(norm); return r;
    }

    public static void main(String[] args) {
        long H = Tax.HOUR, D = Tax.DAY, t0 = 1_800_000_000_000L;
        // Rates and single-bill timeline (approved interpretation).
        ok(Tax.rate(0) == .05 && Tax.rate(2) == .05 && Tax.rate(3) == .08 && Tax.rate(6) == .10 && Tax.rate(9) == .12 && Tax.rate(11) == .12, "Rates by size");
        double T = 1000;
        ok(Tax.status(T, t0, t0 + 72 * H) == Tax.DUE, "Due for 72 h");
        near(Tax.owed(T, t0, t0 + 72 * H), 1000, "No penalty at the deadline");
        near(Tax.owed(T, t0, t0 + 72 * H + 1), 1020, "2% one-time late fee once overdue");
        near(Tax.owed(T, t0, t0 + 120 * H - 1), 1020, "No interest during the first overdue day");
        near(Tax.owed(T, t0, t0 + 120 * H), 1025, "0.5% after the first completed additional day");
        near(Tax.owed(T, t0, t0 + 144 * H), 1030, "1% after two");
        ok(Tax.status(T, t0, t0 + 144 * H) == Tax.OVERDUE && Tax.status(T, t0, t0 + 144 * H + 1) == Tax.SUSPENDED, "Suspended only when more than 72 h overdue");
        near(Tax.owed(T, t0, t0 + 72 * H + 10 * D), 1000 + 20 + 45, "Simple interest, no compounding");

        // Billing cycle.
        Tax.Book b = new Tax.Book(12); int[] owned = new int[12]; owned[0] = 1; owned[9] = 1;
        b.issue(owned, t0); ok(b.next[0] == t0 + D && b.count(0) == 0, "First call starts the cycle");
        b.accrue(0, 10, 3600); b.accrue(0, -50, 3600); b.accrue(9, 100, 3600);
        near(b.accrued[0], 36000, "Only positive profit accrues");
        b.issue(owned, t0 + D);
        ok(b.count(0) == 1 && b.count(9) == 1, "One bill each at 24 h");
        near(b.principal[0][0], 1800, "Small 5%"); near(b.principal[9][0], 43200, "Corporate 12%");
        ok(b.issuedAt[0][0] == t0 + D, "Issued at the cycle boundary");

        // Overlapping bills keep their own dates, deadlines and penalties.
        b.accrue(0, 20, 3600); b.issue(owned, t0 + 2 * D + 5 * H);
        ok(b.count(0) == 2, "Second bill kept separately");
        ok(b.issuedAt[0][0] == t0 + D && b.issuedAt[0][1] == t0 + 2 * D, "New bill never moves the first deadline");
        near(b.principal[0][1], 3600, "Second principal on its own");
        long now = t0 + D + 72 * H + 30 * H; // first bill 30 h overdue, second 6 h overdue
        near(b.billFee(0, 0, now), 36, "Bill 1 fee"); near(b.billInterest(0, 0, now), 0, "Bill 1: first overdue day, no interest yet");
        near(b.billFee(0, 1, now), 72, "Bill 2 has its own fee");
        now = t0 + D + 72 * H + 50 * H; // bill 1: 50 h overdue, bill 2: 26 h
        near(b.billInterest(0, 0, now), 9, "Bill 1: one completed extra day = 0.5%");
        near(b.billInterest(0, 1, now), 0, "Bill 2: still in its first extra day");
        near(b.owed(0, now), 1800 * 1.025 + 3600 * 1.02, "Business total = sum of bills");
        b.issue(owned, t0 + 2 * D + 6 * H); ok(b.count(0) == 2, "No double billing in one cycle");
        b.accrue(9, 0.0001, 1); b.issue(owned, t0 + 3 * D); ok(b.count(9) == 1, "Bills under ₹1 are skipped");

        // Oldest overdue bill decides suspension; partial payments.
        long late = t0 + D + 145 * H; // bill 1 is 73 h overdue, bill 2 is 49 h overdue
        ok(b.suspended(0, late), "Oldest bill > 72 h overdue suspends");
        ok(b.billStatus(0, 1, late) == Tax.OVERDUE, "Newer bill only overdue");
        double o1 = b.billOwed(0, 0, late), o2 = b.billOwed(0, 1, late);
        double paid1 = b.settleBill(0, 0, late);
        near(paid1, o1, "Partial payment charges exactly the oldest bill");
        ok(b.count(0) == 1 && !b.suspended(0, late), "Paying the oldest bill reopens when the rest are not > 72 h overdue");
        near(b.owed(0, late), o2, "Remaining bill untouched");
        ok(b.issuedAt[0][0] == t0 + 2 * D, "Remaining bill keeps its original date");
        ok(b.settleBill(0, 5, late) == 0, "Paying a bill that does not exist charges nothing");

        Tax.Book c = new Tax.Book(12);
        c.addBill(3, 500, t0); c.addBill(3, 700, t0 + D);
        long both = t0 + D + 145 * H; // both > 72 h overdue
        ok(c.suspended(3, both), "Two overdue bills suspend");
        c.settleBill(3, 0, both); ok(c.suspended(3, both), "Still closed while another bill is > 72 h overdue");
        double rest = c.settle(3, both); ok(rest > 700 && !c.suspended(3, both) && c.count(3) == 0, "Paying everything reopens");
        ok(c.settle(3, both) == 0 && c.owed(3, both) == 0, "Repeat payment is idempotent");

        // Offline suspension cut-off uses the oldest bill.
        Tax.Book d = new Tax.Book(12); d.addBill(1, 100, t0); d.addBill(1, 100, t0 + 3 * D);
        long s = Tax.suspendAt(t0);
        near(d.activeFraction(1, s - 2 * H, s + 2 * H), .5, "Offline income stops at the oldest bill's suspension");
        ok(d.activeFraction(1, s + H, s + 2 * H) == 0 && d.activeFraction(1, s - 3 * H, s - H) == 1, "Fully closed / fully open windows");

        // Restart recovery: bills, dates and cycle survive the real save path.
        Tax.Book e = new Tax.Book(12); e.addBill(0, 1234.5, t0); e.addBill(0, 99.25, t0 + D); e.addBill(11, 5e9, t0 + 2 * D); e.accrued[4] = 77; e.next[4] = t0 + 9 * D;
        Tax.Book r = roundTrip(e);
        ok(r.count(0) == 2 && r.count(11) == 1, "Bill counts survive restart");
        ok(r.principal[0][0] == 1234.5 && r.issuedAt[0][0] == t0 && r.principal[0][1] == 99.25 && r.issuedAt[0][1] == t0 + D, "Principal and dates survive");
        ok(r.accrued[4] == 77 && r.next[4] == t0 + 9 * D, "Accrual and cycle survive");
        near(r.owed(0, t0 + 6 * D), e.owed(0, t0 + 6 * D), "Same penalties after restart");
        // Old single-bill saves migrate as one bill with the original date.
        Map<String, Object> legacy = new HashMap<>(); legacy.put("txb2", Double.doubleToRawLongBits(800)); legacy.put("txi2", t0); legacy.put("txn2", t0 + D);
        Tax.Book m = new Tax.Book(12); m.read(SaveCodec.normalize(legacy, 1));
        ok(m.count(2) == 1 && m.principal[2][0] == 800 && m.issuedAt[2][0] == t0 && m.next[2] == t0 + D, "Legacy bill migrates with its date");
        // Cap never resets deadlines.
        Tax.Book f = new Tax.Book(12); for (int k = 0; k < Tax.Book.MAX_BILLS + 3; k++) f.addBill(5, 10, t0 + k * D);
        ok(f.count(5) == Tax.Book.MAX_BILLS && f.issuedAt[5][0] == t0, "Cap keeps the oldest deadline");
        near(f.principal[5][Tax.Book.MAX_BILLS - 1], 40, "Overflow joins the newest bill");
        long far = t0 + 400 * D; f.next[5] = t0; int[] o5 = new int[12]; o5[5] = 1; f.issue(o5, far); ok(f.next[5] > far, "Long gaps move the cycle on");
        System.out.println("TaxChecks PASS: " + pass);
    }
}

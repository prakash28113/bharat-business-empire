package in.bharatempire.game;

/**
 * Approved tax rules (Prakash, 21 Nov 2026).
 * Tax is charged on positive net profit: Small 5%, Medium 8%, Large 10%, Corporate 12%.
 * A bill is issued every 24 h of real time per business and is due 72 h after issue.
 * Overdue 0–24 h: one-time 2% late fee. Beyond that: 0.5% simple interest on the original tax
 * for each completed additional 24 h period (no compounding). More than 72 h overdue: the
 * business is suspended (no revenue, no upgrades or expansion) until the full amount is paid.
 * If a new bill arrives while one is unpaid, its tax is added to the open bill, which keeps the
 * older (stricter) issue time.
 */
final class Tax {
    static final long HOUR = 3_600_000L, DAY = 24 * HOUR, DUE_AFTER = 72 * HOUR, SUSPEND_AFTER_OVERDUE = 72 * HOUR;
    static final double[] RATE = {.05, .08, .10, .12};
    static final String[] CATEGORY = {"Small", "Medium", "Large", "Corporate"};
    static final double LATE_FEE = .02, DAILY_INTEREST = .005;
    static final int NONE = 0, DUE = 1, OVERDUE = 2, SUSPENDED = 3;
    private Tax() {}

    /** Businesses are grouped by size in price order: 0–2 Small, 3–5 Medium, 6–8 Large, 9–11 Corporate. */
    static int category(int business) { return Math.max(0, Math.min(3, business / 3)); }
    static double rate(int business) { return RATE[category(business)]; }

    static boolean open(double bill, long issued) { return bill > 0 && issued > 0; }
    static long dueAt(long issued) { return issued + DUE_AFTER; }
    static long suspendAt(long issued) { return dueAt(issued) + SUSPEND_AFTER_OVERDUE; }
    static long overdueBy(long issued, long now) { return now - dueAt(issued); }

    static int status(double bill, long issued, long now) {
        if (!open(bill, issued)) return NONE;
        long o = overdueBy(issued, now);
        if (o <= 0) return DUE;
        if (o > SUSPEND_AFTER_OVERDUE) return SUSPENDED;
        return OVERDUE;
    }
    static double lateFee(double bill, long issued, long now) { return open(bill, issued) && overdueBy(issued, now) > 0 ? bill * LATE_FEE : 0; }
    /** Completed 24 h periods after the first overdue day. */
    static int interestDays(long issued, long now) {
        long o = overdueBy(issued, now);
        return o <= DAY ? 0 : (int) Math.min(100_000, o / DAY - 1);
    }
    static double interest(double bill, long issued, long now) { return open(bill, issued) ? bill * DAILY_INTEREST * interestDays(issued, now) : 0; }
    static double owed(double bill, long issued, long now) { return open(bill, issued) ? bill + lateFee(bill, issued, now) + interest(bill, issued, now) : 0; }

    /** Per-business tax ledger, persisted in the save. */
    static final class Book {
        final double[] accrued, bill;
        final long[] issued, next;
        Book(int n) { accrued = new double[n]; bill = new double[n]; issued = new long[n]; next = new long[n]; }

        /** Taxable profit accrues only from positive net profit. */
        void accrue(int j, double netPerSecond, double seconds) {
            if (netPerSecond > 0 && seconds > 0 && !Double.isNaN(netPerSecond) && !Double.isInfinite(netPerSecond)) accrued[j] = Math.min(Double.MAX_VALUE / 4, accrued[j] + netPerSecond * seconds);
        }

        /** Starts each owned business's 24 h cycle and issues a bill for every completed cycle. Returns the businesses newly billed. */
        boolean[] issue(int[] owned, long now) {
            boolean[] billed = new boolean[bill.length];
            for (int j = 0; j < bill.length && j < owned.length; j++) {
                if (owned[j] <= 0) continue;
                if (next[j] <= 0) { next[j] = now + DAY; continue; }
                int guard = 0;
                while (now >= next[j] && guard++ < 400) {
                    double t = accrued[j] * rate(j);
                    accrued[j] = 0;
                    if (t >= 1) {
                        if (!open(bill[j], issued[j])) { bill[j] = t; issued[j] = next[j]; } else bill[j] += t;
                        billed[j] = true;
                    }
                    next[j] += DAY;
                }
                if (now >= next[j]) next[j] = now + DAY;
            }
            return billed;
        }
        int status(int j, long now) { return Tax.status(bill[j], issued[j], now); }
        boolean suspended(int j, long now) { return status(j, now) == SUSPENDED; }
        double owed(int j, long now) { return Tax.owed(bill[j], issued[j], now); }
        double totalOwed(long now) { double t = 0; for (int j = 0; j < bill.length; j++) t += owed(j, now); return t; }
        /** Clears business j's bill; returns the amount that was owed (caller deducts it). */
        double settle(int j, long now) { double o = owed(j, now); bill[j] = 0; issued[j] = 0; return o; }
        /** Share of [start, end] during which business j was still open (for offline catch-up). */
        double activeFraction(int j, long start, long end) {
            if (end <= start || !open(bill[j], issued[j])) return 1;
            long s = suspendAt(issued[j]);
            if (s >= end) return 1;
            if (s <= start) return 0;
            return (s - start) / (double) (end - start);
        }
    }
}

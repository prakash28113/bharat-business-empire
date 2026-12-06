package in.bharatempire.game;

/**
 * Approved tax rules (Prakash, 21 Nov 2026).
 * Tax is charged on positive net profit: Small 5%, Medium 8%, Large 10%, Corporate 12%.
 * A bill is issued every 24 h of real time per business and is due 72 h after issue.
 * Overdue 0–24 h: one-time 2% late fee. Beyond that: 0.5% simple interest on the original tax
 * for each completed additional 24 h period (no compounding). More than 72 h overdue: the
 * business is suspended (no revenue, no upgrades or expansion) until the full amount is paid.
 * Every bill is kept separately with its own issue time, deadline, principal, late fee and interest;
 * a new bill never changes an existing deadline. The oldest overdue bill decides suspension, and a
 * business reopens once no remaining bill is more than 72 h overdue. Bills are only cleared in full.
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

    /** Per-business tax ledger: separate bills per business, persisted in the save. */
    static final class Book {
        static final int MAX_BILLS = 16;
        final double[] accrued;
        final long[] next;
        final int[] count;
        final double[][] principal;
        final long[][] issuedAt;
        Book(int n) { accrued = new double[n]; next = new long[n]; count = new int[n]; principal = new double[n][MAX_BILLS]; issuedAt = new long[n][MAX_BILLS]; }

        int businesses() { return accrued.length; }
        int count(int j) { return count[j]; }

        /** Taxable profit accrues only from positive net profit. */
        void accrue(int j, double netPerSecond, double seconds) {
            if (netPerSecond > 0 && seconds > 0 && !Double.isNaN(netPerSecond) && !Double.isInfinite(netPerSecond)) accrued[j] = Math.min(Double.MAX_VALUE / 4, accrued[j] + netPerSecond * seconds);
        }

        /** Appends a bill (issue order is kept, so index 0 is always the oldest). At the cap, tax joins the newest bill without touching any deadline. */
        void addBill(int j, double amount, long issued) {
            if (!(amount > 0) || issued <= 0) return;
            if (count[j] >= MAX_BILLS) { principal[j][MAX_BILLS - 1] += amount; return; }
            principal[j][count[j]] = amount; issuedAt[j][count[j]] = issued; count[j]++;
        }

        /** Starts each owned business's 24 h cycle and issues a separate bill for every completed cycle. Returns the businesses newly billed. */
        boolean[] issue(int[] owned, long now) {
            boolean[] billed = new boolean[accrued.length];
            for (int j = 0; j < accrued.length && j < owned.length; j++) {
                if (owned[j] <= 0) continue;
                if (next[j] <= 0) { next[j] = now + DAY; continue; }
                int guard = 0;
                while (now >= next[j] && guard++ < 400) {
                    double t = accrued[j] * rate(j);
                    accrued[j] = 0;
                    if (t >= 1) { addBill(j, t, next[j]); billed[j] = true; }
                    next[j] += DAY;
                }
                if (now >= next[j]) next[j] = now + DAY;
            }
            return billed;
        }

        double billOwed(int j, int k, long now) { return k >= 0 && k < count[j] ? Tax.owed(principal[j][k], issuedAt[j][k], now) : 0; }
        double billFee(int j, int k, long now) { return k >= 0 && k < count[j] ? lateFee(principal[j][k], issuedAt[j][k], now) : 0; }
        double billInterest(int j, int k, long now) { return k >= 0 && k < count[j] ? interest(principal[j][k], issuedAt[j][k], now) : 0; }
        /** Open bills of business j that are not yet past their due date (paying them counts as on time). */
        int onTimeBills(int j, long now) { int n = 0; for (int k = 0; k < count[j]; k++) if (billStatus(j, k, now) == DUE) n++; return n; }
        int billStatus(int j, int k, long now) { return k >= 0 && k < count[j] ? Tax.status(principal[j][k], issuedAt[j][k], now) : NONE; }
        /** Worst status across this business's bills. */
        int status(int j, long now) { int w = NONE; for (int k = 0; k < count[j]; k++) w = Math.max(w, billStatus(j, k, now)); return w; }
        boolean suspended(int j, long now) { return count[j] > 0 && billStatus(j, 0, now) == SUSPENDED; }
        double owed(int j, long now) { double t = 0; for (int k = 0; k < count[j]; k++) t += billOwed(j, k, now); return t; }
        double totalOwed(long now) { double t = 0; for (int j = 0; j < accrued.length; j++) t += owed(j, now); return t; }
        /** Earliest deadline among open bills, or 0. */
        long firstDue(int j) { return count[j] > 0 ? dueAt(issuedAt[j][0]) : 0; }

        /** Pays one bill in full; returns what it cost (0 if there is no such bill, so repeats charge nothing). */
        double settleBill(int j, int k, long now) {
            if (k < 0 || k >= count[j]) return 0;
            double o = billOwed(j, k, now);
            for (int m = k; m < count[j] - 1; m++) { principal[j][m] = principal[j][m + 1]; issuedAt[j][m] = issuedAt[j][m + 1]; }
            count[j]--; principal[j][count[j]] = 0; issuedAt[j][count[j]] = 0;
            return o;
        }
        /** Pays every bill of business j; returns the total. */
        double settle(int j, long now) { double t = 0; while (count[j] > 0) t += settleBill(j, 0, now); return t; }

        /** Share of [start, end] during which business j was still open (for offline catch-up). */
        double activeFraction(int j, long start, long end) {
            if (end <= start || count[j] == 0) return 1;
            long s = suspendAt(issuedAt[j][0]);
            if (s >= end) return 1;
            if (s <= start) return 0;
            return (s - start) / (double) (end - start);
        }

        void write(java.util.Map<String, Object> map) {
            for (int i = 0; i < accrued.length; i++) {
                map.put("txa" + i, Double.doubleToRawLongBits(accrued[i])); map.put("txn" + i, next[i]); map.put("txc" + i, count[i]);
                for (int k = 0; k < count[i]; k++) { map.put("txp" + i + "_" + k, Double.doubleToRawLongBits(principal[i][k])); map.put("txt" + i + "_" + k, issuedAt[i][k]); }
            }
        }
        /** Reads the ledger; a save from the single-bill version (txb/txi) becomes one bill with its original date. */
        void read(java.util.Map<String, String> map) {
            for (int i = 0; i < accrued.length; i++) {
                accrued[i] = Math.max(0, bitsOf(map, "txa" + i)); next[i] = longOf(map, "txn" + i); count[i] = 0;
                int c = (int) Math.min(MAX_BILLS, longOf(map, "txc" + i));
                if (map.containsKey("txc" + i)) {
                    for (int k = 0; k < c; k++) addBill(i, bitsOf(map, "txp" + i + "_" + k), longOf(map, "txt" + i + "_" + k));
                } else addBill(i, bitsOf(map, "txb" + i), longOf(map, "txi" + i));
            }
        }
        static long longOf(java.util.Map<String, String> map, String key) { try { return Math.max(0, Long.parseLong(map.get(key))); } catch (RuntimeException e) { return 0; } }
        static double bitsOf(java.util.Map<String, String> map, String key) { try { double v = Double.longBitsToDouble(Long.parseLong(map.get(key))); return Double.isNaN(v) || Double.isInfinite(v) ? 0 : v; } catch (RuntimeException e) { return 0; } }
    }
}

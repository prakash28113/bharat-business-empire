package in.bharatempire.game;

/**
 * Small, fair, preventable setbacks (owner approved the list on 28 Nov 2026): repair, power cut, audit.
 * Pure logic, deterministic per save and day (no device clock input beyond the day number), so a restart cannot re-roll an event.
 * NOT wired into the game yet: {@link #ACTIVE} is false and nothing calls this class from the app. It is checked on the host and
 * its expected cost is measured in HurdleChecks. Switching it on needs the save keys, the warning message and a CI-verified build.
 *
 * Fairness rules: nothing before day {@link #GRACE_DAYS} or with fewer than {@link #MIN_TYPES} business types; at most one event a day;
 * a Manager prevents a repair, the Solar Farm prevents a power cut, paying tax on time prevents an audit; no cost may exceed
 * {@link #CASH_CAP} of the player's cash; a shop is never closed.
 */
final class Hurdles {
    static final boolean ACTIVE = false;
    static final int NONE = -1, REPAIR = 0, POWER_CUT = 1, AUDIT = 2;
    static final int SOLAR_FARM = 8, GRACE_DAYS = 3, MIN_TYPES = 3;
    static final double P_REPAIR = .20, P_POWER_CUT = .10, P_AUDIT = .03;
    static final double REPAIR_MINUTES = 30, POWER_CUT_SECONDS = 300, POWER_CUT_LOSS = .5, AUDIT_FEE = .02, CASH_CAP = .25;
    static final long WARN_MS = 10 * 60_000L;
    private Hurdles() {}

    static final class Event {
        final int kind, business; final double cost; final boolean prevented;
        Event(int kind, int business, double cost, boolean prevented) { this.kind = kind; this.business = business; this.cost = cost; this.prevented = prevented; }
    }

    static long mix(long x) { x += 0x9E3779B97F4A7C15L; x = (x ^ (x >>> 30)) * 0xBF58476D1CE4E5B9L; x = (x ^ (x >>> 27)) * 0x94D049BB133111EBL; return x ^ (x >>> 31); }
    /** Uniform value in [0,1) from the save's salt, the day and a lane. */
    static double unit(long salt, long day, int lane) { return (mix(salt * 31 + day * 1_000_003L + lane) >>> 11) / (double) (1L << 53); }

    /**
     * The event for one day, or null. {@code income} is net income per second per business, {@code overdue} the principal of bills already past due.
     * A prevented event is still returned (so the player can be told "your Manager fixed it") with cost 0.
     */
    static Event roll(long salt, long day, int dayOfPlay, int[] owned, boolean[] manager, double[] income, double cash, double overdue) {
        if (dayOfPlay < GRACE_DAYS) return null;
        int types = 0; for (int n : owned) if (n > 0) types++;
        if (types < MIN_TYPES) return null;
        double r = unit(salt, day, 0);
        int kind = r < P_REPAIR ? REPAIR : r < P_REPAIR + P_POWER_CUT ? POWER_CUT : r < P_REPAIR + P_POWER_CUT + P_AUDIT ? AUDIT : NONE;
        if (kind == NONE) return null;
        if (kind == AUDIT) {
            if (!(overdue > 0)) return null;
            return new Event(AUDIT, -1, Math.min(AUDIT_FEE * overdue, CASH_CAP * Math.max(0, cash)), false);
        }
        int n = Math.min(owned.length, income.length), pick = -1, seen = 0;
        for (int j = 0; j < n; j++) if (owned[j] > 0 && income[j] > 0) seen++;
        if (seen == 0) return null;
        int target = (int) (unit(salt, day, 1) * seen);
        for (int j = 0; j < n; j++) if (owned[j] > 0 && income[j] > 0) { if (target-- == 0) { pick = j; break; } }
        if (kind == REPAIR) {
            boolean prevented = pick < manager.length && manager[pick];
            double cost = prevented ? 0 : Math.min(REPAIR_MINUTES * 60 * income[pick], CASH_CAP * Math.max(0, cash));
            return new Event(REPAIR, pick, cost, prevented);
        }
        boolean solar = SOLAR_FARM < owned.length && owned[SOLAR_FARM] > 0;
        double lost = solar ? 0 : POWER_CUT_LOSS * POWER_CUT_SECONDS * income[pick];
        return new Event(POWER_CUT, pick, Math.min(lost, CASH_CAP * Math.max(0, cash)), solar);
    }
}

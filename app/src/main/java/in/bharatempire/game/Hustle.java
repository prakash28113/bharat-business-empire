package in.bharatempire.game;

import java.util.Map;
import java.util.Random;

/**
 * Hustles: a board of short orders and contracts tied to the shops you own (22 Nov 2026).
 * Pick a job, pay a small start-up cost, come back when it is done and collect. Late collection
 * pays less; a small chance of things going wrong (rain, a no-show) pays part. Upgraded shops are
 * safer. Finished hustles build reputation, which raises future payouts. All amounts are fictional.
 * Android-independent so it can be checked on the host.
 */
final class Hustle {
    static final double MIN_START_COST=10;
    /** Three order slots; the Starter Pack and the Seth Pass each add one (up to four). */
    static final int SLOTS = 3, MAX_SLOTS = 4;
    static final int[] MINUTES = {2, 5, 15, 30, 60};
    static final long OFFER_LIFE_MS = 30 * 60_000L;
    /** Share of the shop's income over the job's duration that the job pays (before reputation). */
    static final double PAY_MIN = .4, PAY_SPREAD = .3, START_COST = .15, LATE_PAY = .7, SPOILED_PAY = .4;
    static final double RISK_BASE = .10, RISK_MIN = .02;

    /** Job names per business (same order as GameContent.BUSINESS_NAMES). */
    static final String[][] JOBS = {
            {"Chai for a gully cricket match", "Morning chai for an office", "Tea stall at a wedding"},
            {"Ration order for a housing society", "Festival sweets stock-up", "School stationery rush"},
            {"Office lunch order", "Food at a college fest", "Late-night biryani run"},
            {"Wedding catering", "Corporate dinner", "Birthday party buffet"},
            {"Festival parcel rush", "Same-day medicine deliveries", "Mall stock transfer"},
            {"School uniform order", "Export shipment of kurtas", "Festival saree batch"},
            {"Bug-fix sprint for a client", "App for a local bank", "Website for a temple trust"},
            {"Weekend sale event", "Big shopping festival", "Brand pop-up"},
            {"Rooftop panels for a school", "Village micro-grid", "Factory power deal"},
            {"Merger paperwork", "Investor roadshow", "New-market launch"},
            {"Vaccine batch for a district", "Clinical trial supplies", "Generic medicine order"},
            {"Fleet of e-rickshaws", "Electric bus order", "Delivery scooters for a startup"},
    };

    final int[] biz = new int[MAX_SLOTS], job = new int[MAX_SLOTS], minutes = new int[MAX_SLOTS];
    final long[] startedAt = new long[MAX_SLOTS], offeredAt = new long[MAX_SLOTS];
    final double[] payout = new double[MAX_SLOTS], cost = new double[MAX_SLOTS];
    /** Slots that receive new offers (3 or 4); jobs already running in a higher slot still finish. */
    int slots = SLOTS;
    /** New player before the first job: the first offer is a quick 2-minute job so the tutorial flows. */
    boolean beginner;
    int reputation, done;
    /** One-time Kirana seed bonus; serialized with the wallet in the same transaction. */
    boolean starterBonusPaid;

    boolean claimStarterBonus(boolean kiranaStarted, boolean priorVersionPaid) {
        if(done!=1||kiranaStarted||priorVersionPaid||starterBonusPaid)return false;
        starterBonusPaid=true;
        return true;
    }
    long seed = 1;

    boolean hasOffer(int k) { return payout[k] > 0 && startedAt[k] == 0; }
    boolean active(int k) { return payout[k] > 0 && startedAt[k] > 0; }
    long endsAt(int k) { return startedAt[k] + minutes[k] * 60_000L; }
    long remaining(int k, long now) { return active(k) ? Math.max(0, endsAt(k) - now) : 0; }
    boolean ready(int k, long now) { return active(k) && now >= endsAt(k); }
    /** Grace period after a job ends before the customer pays less: the job's length, at least 10 minutes. */
    long graceMs(int k) { return Math.max(10 * 60_000L, minutes[k] * 60_000L); }
    boolean late(int k, long now) { return ready(k, now) && now > endsAt(k) + graceMs(k); }
    double reputationBonus() { return Math.min(.5, reputation * .01); }
    /** Chance of a spoiled job: 10%, one point lower per five upgrade levels, at least 2%. */
    static double risk(int upgradeLevel) { return Math.max(RISK_MIN, RISK_BASE - .01 * (Math.max(0, upgradeLevel) / 5)); }
    /** What collecting now would pay, before the spoil roll. */
    double collectValue(int k, long now) { return payout[k] * (1 + reputationBonus()) * (late(k, now) ? LATE_PAY : 1); }

    void clear(int k) { biz[k] = 0; job[k] = 0; minutes[k] = 0; startedAt[k] = 0; offeredAt[k] = 0; payout[k] = 0; cost[k] = 0; }

    /**
     * Fills empty or expired offer slots from the shops owned. netPerSecond[i] is shop i's current
     * net income per second (all units). Active jobs are never touched.
     */
    void refill(int[] owned, double[] netPerSecond, long now) {
        int count = 0;
        for (int i = 0; i < owned.length; i++) if (owned[i] > 0 && netPerSecond[i] > 0) count++;
        for (int k = 0; k < MAX_SLOTS; k++) {
            if (active(k)) continue;
            if (k >= Math.max(1, Math.min(MAX_SLOTS, slots))) { clear(k); continue; }
            boolean expired = hasOffer(k) && (now - offeredAt[k] > OFFER_LIFE_MS || owned[biz[k]] <= 0);
            if (hasOffer(k) && !expired) continue;
            clear(k);
            if (count == 0) continue;
            Random r = new Random(seed * 0x9E3779B97F4A7C15L + k);
            seed++;
            int pick = r.nextInt(count), b = -1;
            for (int i = 0; i < owned.length; i++) if (owned[i] > 0 && netPerSecond[i] > 0 && pick-- == 0) { b = i; break; }
            if (b < 0) continue;
            int m = beginner && done == 0 && k == 0 ? MINUTES[0] : MINUTES[r.nextInt(MINUTES.length)];
            double pay = Math.max(50, netPerSecond[b] * m * 60 * (PAY_MIN + PAY_SPREAD * r.nextDouble()));
            pay = Math.round(pay / 10) * 10.0;
            biz[k] = b; job[k] = r.nextInt(JOBS[b % JOBS.length].length); minutes[k] = m;
            payout[k] = pay; cost[k] = Math.max(MIN_START_COST, Math.round(pay * START_COST / 10) * 10.0); offeredAt[k] = now;
        }
    }

    /** Starts slot k if affordable; returns the start-up cost charged, or -1. */
    double start(int k, long now, double cash) {
        if (!hasOffer(k) || !Economy.canSpend(cash, cost[k])) return -1;
        startedAt[k] = Math.max(1, now);
        return cost[k];
    }

    /** Result of collecting: amount paid and what happened (0 = on time, 1 = late, 2 = spoiled). */
    static final class Result { final double paid; final int outcome; Result(double p, int o) { paid = p; outcome = o; } }

    /** Collects a finished job. roll is a uniform [0,1) draw for the spoil chance. */
    Result collect(int k, long now, int upgradeLevel, double roll) {
        if (!ready(k, now)) return null;
        boolean wasLate = late(k, now);
        double value = collectValue(k, now);
        boolean spoiled = roll < risk(upgradeLevel);
        if (spoiled) value *= SPOILED_PAY;
        reputation = Math.min(1000, reputation + (spoiled ? 0 : 1));
        done++;
        clear(k);
        return new Result(Math.round(value), spoiled ? 2 : wasLate ? 1 : 0);
    }

    /** Throws an offer away so a new one can come in. */
    void skip(int k) { if (hasOffer(k)) clear(k); }

    Hustle draft() {
        Hustle next=new Hustle();
        next.apply(this);
        return next;
    }

    void apply(Hustle next) {
        System.arraycopy(next.biz,0,biz,0,MAX_SLOTS);
        System.arraycopy(next.job,0,job,0,MAX_SLOTS);
        System.arraycopy(next.minutes,0,minutes,0,MAX_SLOTS);
        System.arraycopy(next.startedAt,0,startedAt,0,MAX_SLOTS);
        System.arraycopy(next.offeredAt,0,offeredAt,0,MAX_SLOTS);
        System.arraycopy(next.payout,0,payout,0,MAX_SLOTS);
        System.arraycopy(next.cost,0,cost,0,MAX_SLOTS);
        slots=next.slots;beginner=next.beginner;reputation=next.reputation;done=next.done;seed=next.seed;starterBonusPaid=next.starterBonusPaid;
    }

    void write(Map<String, Object> map) {
        for (int k = 0; k < MAX_SLOTS; k++) {
            map.put("hub" + k, biz[k]); map.put("huj" + k, job[k]); map.put("hum" + k, minutes[k]);
            map.put("hus" + k, Long.toString(startedAt[k])); map.put("huo" + k, Long.toString(offeredAt[k]));
            map.put("hup" + k, Double.doubleToRawLongBits(payout[k])); map.put("huc" + k, Double.doubleToRawLongBits(cost[k]));
        }
        map.put("huRep", reputation); map.put("huDone", done); map.put("huStarterPaid", starterBonusPaid ? 1 : 0); map.put("huSeed", Long.toString(seed));
    }

    void read(Map<String, String> map) {
        for (int k = 0; k < MAX_SLOTS; k++) {
            clear(k);
            int b = Simulation.integer(map, "hub" + k), j = Simulation.integer(map, "huj" + k), m = Simulation.integer(map, "hum" + k);
            double p = Simulation.bits(map, "hup" + k), c = Simulation.bits(map, "huc" + k);
            if (b < 0 || b >= JOBS.length || p <= 0 || m <= 0 || m > 60) continue;
            biz[k] = b; job[k] = Math.max(0, Math.min(JOBS[b].length - 1, j)); minutes[k] = m;
            payout[k] = p; cost[k] = Math.max(0, c);
            startedAt[k] = Simulation.longOf(map, "hus" + k); offeredAt[k] = Simulation.longOf(map, "huo" + k);
        }
        reputation = Math.max(0, Math.min(1000, Simulation.integer(map, "huRep")));
        done = Math.max(0, Simulation.integer(map, "huDone"));
        starterBonusPaid = "1".equals(map.get("huStarterPaid"));
        long s = Simulation.longOf(map, "huSeed"); seed = s > 0 ? s : 1;
    }
}

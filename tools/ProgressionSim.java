package in.bharatempire.game;

import java.util.*;

/**
 * Progression simulator (Phase B pre-work). Runs the game's OWN rule classes (Economy, Simulation.Business,
 * Simulation.Property, Construction, Hustle, Tax, GameContent) with a scripted player. It changes no prices,
 * rates, taxes, offline rules or save keys. Everything else (decision policy, session pattern, the proposed
 * gate tasks) is modelling and is labelled as such in the report.
 *
 * Usage: java tools/ProgressionSim.java  (see run script in docs)  -> prints a text report.
 */
public class ProgressionSim {
    static final int N = Simulation.BUSINESSES, P = Simulation.PROPERTIES;
    static final double[] COST = GameContent.BUSINESS_COST, RATE = GameContent.BUSINESS_RATE, RES = GameContent.BUSINESS_RESALE;
    static final double[] PCOST = GameContent.PROPERTY_COST, PRENT = GameContent.PROPERTY_RENT;
    static final long DAY = 86_400_000L, HOUR = 3_600_000L, MIN = 60_000L, T0 = 1_700_000_000_000L - (1_700_000_000_000L % DAY);
    static final double[] STREAK = {1, 1.2, 1.5, 1.8, 2.2, 2.6, 3.5};
    static double TAP_SCALE = 1;
    static boolean PROPS = true;
    static double[] RM = {1,1,1,1,1,1,1,1};   // what-if rent multipliers per property tier (never applied in the game)
    static double MAINT = .08;               // game value 8%; what-if only
    static boolean ADJ = false;         // proposed softer early gates (analysis only)
    static double PROP_GROWTH = 1.22;   // game value; only changed for what-if runs, never in the game
    static final String[] SNAP_NAMES = {"15m", "1h", "1d", "7d", "30d", "90d"};
    static final long[] SNAP_AT = {15 * MIN, HOUR, DAY, 7 * DAY, 30 * DAY, 90 * DAY};

    static final class Profile {
        final String name; final int[] hours; final int sessionMin, videos, tapsPerMin;
        Profile(String n, int[] h, int m, int v, int t) { name = n; hours = h; sessionMin = m; videos = v; tapsPerMin = t; }
    }
    static final Profile[] PROFILES = {
        new Profile("Daily (1 visit, 6 min)", new int[]{20}, 6, 0, 30),
        new Profile("Casual (3 visits, 5 min)", new int[]{9, 13, 20}, 5, 1, 40),
        new Profile("Engaged (5 visits, 8 min)", new int[]{8, 12, 16, 20, 22}, 8, 3, 60),
        new Profile("Hardcore (9 visits, 8 min)", new int[]{7, 9, 11, 13, 15, 17, 19, 21, 23}, 8, 5, 60),
    };

    /** A timed gate task from the proposed design (contract / mission / rental milestone). */
    static final class Task {
        final String name; final double minutes; final java.util.function.BooleanSupplier canStart;
        long end = -1; boolean started, done;
        Task(String n, double m, java.util.function.BooleanSupplier c) { name = n; minutes = m; canStart = c; }
    }

    final boolean gated, push; final Profile pf; final Random rnd;
    double cash = 1000; long now;
    final int[] owned = new int[N], bld = new int[N], up = new int[N], mgr = new int[N], prop = new int[P], pup = new int[P];
    final long[] bldUntil = new long[N];
    final Hustle h = new Hustle(); final Tax.Book tax = new Tax.Book(N);
    int taxOnTime, licMask, streak, lastStreakDay = -9, daily = -1, missionDay = -1, missionMask, videosToday, videoDay = -1, sharesBought, stockCompanies, suspendedChecks;
    boolean pharmaHeld, motorsHeld, stockHeld;
    final int[] hdone = new int[N];
    final double[] spent = new double[9]; int tapLevel; double tapIncome;            // 0 new biz, 1 units, 2 upgrades, 3 managers, 4 prop units, 5 prop upgrades, 6 licences, 7 taxes
    static final String[] SPENT_NAMES = {"new business", "extra units", "upgrades", "managers", "property units", "property upgrades", "licence fees", "tax paid", "tap upgrades"};
    final double[] income = new double[N];            // cumulative income by business tier (online+offline)
    double propIncome;
    final long[] tBuy = new long[N], tOpen = new long[N], tAfford = new long[N], tRep = new long[N], tGate = new long[N];
    final double[][] snap = new double[SNAP_AT.length][];
    List<Task> tasks = new ArrayList<>();
    Task agree1, rentClaim, agree2;

    ProgressionSim(Profile p, boolean gated, boolean push, long seed) {
        pf = p; this.gated = gated; this.push = push; rnd = new Random(seed); h.seed = seed * 7919 + 1;
        Arrays.fill(tBuy, -1); Arrays.fill(tOpen, -1); Arrays.fill(tAfford, -1); Arrays.fill(tRep, -1); Arrays.fill(tGate, -1);
        if (gated) buildTasks();
    }

    // ---------------- economy (real classes) ----------------
    static double MSF = 1, SYN = 0, GROW = 1.16;
    static final int[] MS_AT = {25, 50, 100, 200};
    static final int[][] DEPS = {{}, {0}, {0, 1}, {0, 1, 2}, {}, {4}, {1, 3, 4}, {1, 4, 5}, {5}, {}, {5}, {4, 8}};
    /** What-if only (analysis): income multiplier from unit milestones and from connected businesses. */
    double whatIf(int i) { double m = 1; for (int s : MS_AT) if (owned[i] >= s) m *= MSF; int c = 0; for (int d : DEPS[i]) if (owned[d] > 0) c++; return m * (1 + SYN * c); }
    double netBiz(int i) { return Simulation.Business.revenue(RATE[i], owned[i], up[i], 0, 0, mgr[i], 0) * (1 - .12) * whatIf(i); }
    double netProp(int j) { double g = Simulation.Property.rent(PRENT[j] * RM[j], prop[j], pup[j]); return g * (1 - MAINT); }
    double onlineRate() { double r = 0; for (int i = 0; i < N; i++) if (owned[i] > 0) r += netBiz(i); for (int j = 0; j < P; j++) r += netProp(j); return r; }
    double worth() { double w = cash; for (int i = 0; i < N; i++) w += Simulation.Business.saleValue(RES[i], owned[i], up[i]); for (int j = 0; j < P; j++) w += prop[j] * Simulation.Property.sale(PCOST[j], pup[j]); return w; }
    int types() { int n = 0; for (int o : owned) if (o > 0) n++; return n; }
    int units() { int n = 0; for (int o : owned) n += o; return n; }
    int props() { int n = 0; for (int o : prop) n += o; return n; }
    int industries() { boolean[] s = new boolean[GameContent.INDUSTRIES.length]; int n = 0; for (int i = 0; i < N; i++) if (owned[i] > 0 && !s[GameContent.BUSINESS_INDUSTRY[i]]) { s[GameContent.BUSINESS_INDUSTRY[i]] = true; n++; } return n; }
    int rep() { return Construction.reputation(h.done, taxOnTime); }
    double unitPrice(int j) { return Economy.price(COST[j], GROW, owned[j]); }
    double fee(int j) { return Math.ceil(COST[j] * .1); }
    boolean licOk(int j) { return Construction.licenceNeed(j) <= 0 || owned[j] > 0 || bld[j] > 0 || (licMask & (1 << j)) != 0 || rep() >= Construction.licenceNeed(j); }
    boolean building(int j) { return bld[j] > 0; }

    /** Moves the clock to {@code to}. Income is earned only in [earnFrom, to]; builds finish on time either way. */
    void advance(long to, boolean offline, long earnFrom) {
        while (now < to) {
            for (int j = 0; j < N; j++) if (bld[j] > 0 && bldUntil[j] <= now) { owned[j] += bld[j]; bld[j] = 0; if (tOpen[j] < 0) tOpen[j] = now - startAt; }
            long seg = to;
            for (int j = 0; j < N; j++) if (bld[j] > 0 && bldUntil[j] > now && bldUntil[j] < seg) seg = bldUntil[j];
            if (now < earnFrom && earnFrom < seg) seg = earnFrom;
            if (now >= earnFrom) earn(seg - now, offline);
            now = seg;
        }
        for (int j = 0; j < N; j++) if (bld[j] > 0 && bldUntil[j] <= now) { owned[j] += bld[j]; bld[j] = 0; if (tOpen[j] < 0) tOpen[j] = now - startAt; }
        tax.issue(owned, now);
    }
    void earn(long ms, boolean offline) {
        double s = ms / 1000.0, gain = 0;
        for (int i = 0; i < N; i++) if (owned[i] > 0) {
            double f = offline ? Simulation.offlineEfficiency(mgr[i] > 0) : 1, v = netBiz(i) * f;
            gain += v * s; income[i] += v * s; tax.accrue(i, v, s);
        }
        for (int j = 0; j < P; j++) { double v = netProp(j) * (offline ? Simulation.OFFLINE_EFFICIENCY : 1); gain += v * s; propIncome += v * s; }
        cash += gain;
    }
    long startAt;

    // ---------------- proposed gates (design under review) ----------------
    void buildTasks() {
        agree1 = new Task("rental agreement 1", 0, () -> props() >= 1);
        rentClaim = new Task("first rent claim", 30, () -> agree1.done);
        agree2 = new Task("rental agreement 2", 0, () -> props() >= 2 && agree1.done);
        tasks.add(agree1); tasks.add(rentClaim); tasks.add(agree2);
        if (ADJ) tasks.add(new Task("industrial mission 1", 60, () -> owned[4] > 0));
        tasks.add(new Task("supply contract 1 (Kirana->Restaurant)", 60, () -> owned[1] > 0 && owned[3] > 0));
        tasks.add(new Task("supply contract 2 (Delivery->Kirana)", 60, () -> owned[1] > 0 && owned[4] > 0));
        for (int k = 1; k <= 3; k++) tasks.add(new Task("textile contract " + k, 90, () -> owned[5] > 0 && owned[1] > 0));
        tasks.add(new Task("retail supply-chain mission", 60, () -> owned[5] > 0 && owned[1] > 0 && owned[4] > 0));
        tasks.add(new Task("industrial mission 2", 90, () -> owned[5] > 0 && agree2.done));
        tasks.add(new Task("corporate expansion mission", 120, () -> industries() >= 4));
        tasks.add(new Task("advanced industrial mission", 120, () -> owned[4] > 0 && owned[8] > 0));
    }
    Task task(String n) { for (Task t : tasks) if (t.name.startsWith(n)) return t; throw new IllegalStateException(n); }
    int tasksDone(String prefix) { int c = 0; for (Task t : tasks) if (t.name.startsWith(prefix) && t.done) c++; return c; }
    /** Casual-player model (analysis only): objectives for business j are ignored until j is affordable but locked, plus a notice delay in days. LAZY<0 means eager (default). */
    static double LAZY = -1;
    /** A casual player starts caring about business j once they hold 20% of its price (the roadmap shows the price), then needs LAZY days to act. */
    long tCare[] = new long[N];
    boolean noticed(int j) { if (LAZY < 0) return true; if (tCare[j] == 0 && cash >= .2 * unitPrice(j)) tCare[j] = now - startAt + 1; return tCare[j] > 0 && now - startAt >= tCare[j] + (long) (LAZY * DAY); }
    static int forBiz(String n) {
        if (n.startsWith("rental agreement 1") || n.startsWith("first rent") || n.startsWith("industrial mission 1")) return 5;
        if (n.startsWith("rental agreement 2") || n.startsWith("industrial mission 2")) return 8;
        if (n.startsWith("supply")) return 6; if (n.startsWith("textile") || n.startsWith("retail")) return 7;
        if (n.startsWith("corporate")) return 9; if (n.startsWith("advanced")) return 11; return 5;
    }
    boolean gate(int j) {
        if (!gated) return true;
        switch (j) {
            case 0: return true;
            case 1: return h.done >= 1;
            case 2: return owned[0] > 0 && owned[1] > 0 && (ADJ ? h.done >= 2 : hdone[1] >= 1);
            case 3: return types() >= 3 && sharesBought >= 5 && stockCompanies >= 2;
            case 4: return types() >= 4 && (ADJ ? h.done >= 3 : hdone[1] + hdone[2] + hdone[3] >= 3);
            case 5: return types() >= 5 && props() >= 1 && agree1.done && rentClaim.done && (ADJ ? task("industrial mission 1").done : hdone[4] >= 3);
            case 6: return types() >= 6 && tasksDone("supply contract") >= 2;
            case 7: return owned[5] > 0 && owned[1] > 0 && owned[4] > 0 && tasksDone("textile contract") >= 3 && task("retail").done;
            case 8: return owned[5] > 0 && props() >= 2 && agree2.done && task("industrial mission 2").done;
            case 9: return industries() >= 4 && worth() >= 1e10 && task("corporate").done;
            case 10: return owned[5] > 0 && pharmaHeld;
            case 11: return owned[4] > 0 && owned[8] > 0 && task("advanced").done && motorsHeld;
        }
        return true;
    }
    /** Hustle types the player should prefer because a pending gate needs them. */
    boolean[] neededHustle() {
        boolean[] n = new boolean[N]; if (!gated) return n;
        if (h.done == 0 && owned[1] == 0) Arrays.fill(n, true);
        if (ADJ) { if (h.done < 3) Arrays.fill(n, true); return n; }
        if (owned[2] == 0 && hdone[1] < 1) n[1] = true;
        if (owned[4] == 0 && hdone[1] + hdone[2] + hdone[3] < 3) { n[1] = true; n[2] = true; n[3] = true; }
        if (owned[5] == 0 && owned[4] > 0 && hdone[4] < 3) n[4] = true;
        return n;
    }
    void runTasks() {
        if (!gated) return;
        // stock holdings are plain purchases (cash) made as soon as they matter
        if (!stockHeld && types() >= 2 && cash >= 700 && noticed(3)) { cash -= 300; sharesBought = 5; stockCompanies = 2; stockHeld = true; spent[0] += 0; }
        if (!pharmaHeld && owned[5] > 0 && cash >= 2e5 && noticed(10)) { cash -= 1e5; pharmaHeld = true; }
        if (!motorsHeld && owned[4] > 0 && owned[8] > 0 && cash >= 2e5 && noticed(11)) { cash -= 1e5; motorsHeld = true; }
        if (!PROPS && props() < 2 && types() >= 4 && noticed(props() < 1 ? 5 : 8)) { double c0 = Economy.price(PCOST[0], PROP_GROWTH, prop[0]); if (cash >= c0 * 2) { cash -= c0; prop[0]++; spent[4] += c0; } }
        int active = 0;
        for (Task t : tasks) { if (t.started && !t.done) { if (now >= t.end) t.done = true; else active++; } }
        for (Task t : tasks) if (!t.started && t.canStart.getAsBoolean() && noticed(forBiz(t.name)) && (t.minutes == 0 || active < 2)) {
            t.started = true; t.end = now + (long) (t.minutes * MIN); if (t.minutes == 0) t.done = true; else active++;
        }
    }

    // ---------------- player actions ----------------
    void payTaxes() {
        for (int j = 0; j < N; j++) {
            if (tax.count(j) == 0) continue;
            if (tax.suspended(j, now)) suspendedChecks++;
            double owe = tax.owed(j, now);
            if (owe <= 0 || cash < owe) continue;
            taxOnTime += tax.onTimeBills(j, now); cash -= tax.settle(j, now); spent[7] += owe;
        }
    }
    int today() { return (int) (now / DAY); }
    double scaled(double minutes, double floor) { return Math.max(floor, Math.round(onlineRate() * 60 * minutes / 10) * 10.0); }
    void dailyAndMissions() {
        int d = today();
        if (daily < d) {
            daily = d; int sd = lastStreakDay == d - 1 ? streak % 7 + 1 : 1; streak = sd; lastStreakDay = d;
            cash += scaled(15, 300) * STREAK[sd - 1];
        }
        if (missionDay < d) { missionDay = d; missionMask = 0; }
        int maxUp = 0; for (int u : up) maxUp = Math.max(maxUp, u);
        boolean[] met = {units() >= 5, maxUp >= 3, now - T0 > DAY / 2};
        for (int i = 0; i < 3; i++) if (met[i] && (missionMask & (1 << i)) == 0) { missionMask |= 1 << i; cash += scaled(10, 200); }
    }
    void video(int allowed) {
        int d = today(); if (videoDay != d) { videoDay = d; videosToday = 0; }
        while (videosToday < Math.min(allowed, 5) && units() > 0) { videosToday++; cash += Math.max(200, Math.floor(onlineRate() * 60 * 10)); }
    }
    void hustleStep(double minsLeft, boolean last) {
        for (int k = 0; k < Hustle.MAX_SLOTS; k++) if (h.ready(k, now)) {
            int b = h.biz[k]; Hustle.Result r = h.collect(k, now, up[b], rnd.nextDouble()); cash += r.paid; hdone[b]++;
        }
        h.slots = Hustle.SLOTS; h.beginner = owned[1] == 0 && bld[1] == 0 && h.done == 0;
        double[] net = new double[N]; for (int i = 0; i < N; i++) net[i] = owned[i] > 0 ? Math.max(0, netBiz(i)) : 0;
        h.refill(owned, net, now);
        boolean[] need = neededHustle(); boolean anyNeed = false; for (boolean b : need) anyNeed |= b;
        for (int k = 0; k < Hustle.SLOTS; k++) if (h.hasOffer(k)) {
            boolean useful = need[h.biz[k]], fits = h.minutes[k] <= minsLeft - 0.5;
            boolean take = useful || fits || last;
            if (take && h.collectValue(k, now + h.minutes[k] * MIN) * (fits ? 1 : .7) > h.cost[k]) { double c = h.start(k, now, cash); if (c >= 0) cash -= c; }
            else if (anyNeed && !useful) { h.skip(k); }
        }
    }

    // ---------------- spending policy ----------------
    static final class Item { int kind, idx; double cost, d, delay; double payback() { return cost / Math.max(d, 1e-12) + delay; } }
    double taxKeep(int i) { return 1 - Tax.rate(i); }
    List<Item> items() {
        List<Item> L = new ArrayList<>(); boolean propsOpen = worth() >= 1e5 || props() > 0;
        for (int i = 0; i < N; i++) {
            if (owned[i] > 0) {
                Item u = new Item(); u.kind = 1; u.idx = i; u.cost = unitPrice(i); u.d = RATE[i] * (1 + .25 * up[i]) * (1 + .15 * mgr[i]) * .88 * taxKeep(i) * whatIf(i); L.add(u);
                if (up[i] < Simulation.Business.MAX_LEVEL) { Item g = new Item(); g.kind = 2; g.idx = i; g.cost = Simulation.Business.upgradeCost(COST[i], up[i], owned[i]); g.d = RATE[i] * owned[i] * .25 * (1 + .15 * mgr[i]) * .88 * taxKeep(i) * whatIf(i); L.add(g); }
                if (mgr[i] == 0) { Item m = new Item(); m.kind = 3; m.idx = i; m.cost = COST[i] * .8; m.d = RATE[i] * owned[i] * (1 + .25 * up[i]) * .15 * .88 * taxKeep(i) * whatIf(i); L.add(m); }
            } else if (bld[i] == 0 && licOk(i) && gate(i)) {
                Item n = new Item(); n.kind = 0; n.idx = i; n.cost = unitPrice(i) + (Construction.licenceNeed(i) > 0 && (licMask & (1 << i)) == 0 ? fee(i) : 0);
                n.d = RATE[i] * .88 * taxKeep(i) * whatIf(i); n.delay = Construction.SECONDS[i]; L.add(n);
            }
        }
        if (TAP_SCALE > 0 && tapLevel < 200) { double share = pf.sessionMin * pf.hours.length / 1440.0; Item t = new Item(); t.kind = 6; t.idx = 0; t.cost = Economy.price(250, 1.8, tapLevel); t.d = 10 * pf.tapsPerMin * TAP_SCALE / 60.0 * share; L.add(t); }
        if (propsOpen && PROPS) for (int j = 0; j < P; j++) {
            Item u = new Item(); u.kind = 4; u.idx = j; u.cost = Economy.price(PCOST[j], PROP_GROWTH, prop[j]); u.d = PRENT[j] * RM[j] * (1 + (2.0 / 3) * pup[j]) * (1 - MAINT); L.add(u);
            if (prop[j] > 0 && pup[j] < Simulation.Property.MAX_LEVEL) { Item g = new Item(); g.kind = 5; g.idx = j; g.cost = Simulation.Property.upgradeCost(PCOST[j], pup[j]); g.d = PRENT[j] * RM[j] * prop[j] * (2.0 / 3) * (1 - MAINT); L.add(g); }
        }
        return L;
    }
    void buy(Item it) {
        cash -= it.cost; spent[it.kind == 6 ? 8 : it.kind] += it.cost;
        switch (it.kind) {
            case 0: { int j = it.idx; if (Construction.licenceNeed(j) > 0 && (licMask & (1 << j)) == 0) { licMask |= 1 << j; spent[6] += fee(j); spent[0] -= fee(j); }
                bld[j] = 1; bldUntil[j] = now + Construction.SECONDS[j] * 1000L; tBuy[j] = now - startAt; break; }
            case 1: owned[it.idx]++; break;
            case 2: up[it.idx]++; break;
            case 3: mgr[it.idx] = 1; break;
            case 4: prop[it.idx]++; break;
            case 5: pup[it.idx]++; break;
            case 6: tapLevel++; spent[8] += 0; break;
        }
    }
    void track() {
        for (int j = 0; j < N; j++) if (owned[j] == 0 && bld[j] == 0) {
            if (tAfford[j] < 0 && cash >= unitPrice(j) + (Construction.licenceNeed(j) > 0 ? fee(j) : 0)) tAfford[j] = now - startAt;
            if (tRep[j] < 0 && rep() >= Construction.licenceNeed(j)) tRep[j] = now - startAt;
            if (tGate[j] < 0 && gate(j)) tGate[j] = now - startAt;
        }
    }
    void spend() {
        for (int guard = 0; guard < 1500; guard++) {
            List<Item> L = items(); if (L.isEmpty()) return;
            Item best = null;
            if (push) {
                Item target = null;
                for (int j = 0; j < N; j++) if (owned[j] == 0 && bld[j] == 0) { for (Item it : L) if (it.kind == 0 && it.idx == j) target = it; break; }
                if (target != null) {
                    if (cash >= target.cost) { buy(target); continue; }
                    double rem = (target.cost - cash) / Math.max(onlineRate(), 1e-9);
                    for (Item it : L) if (it.kind != 0 && it.cost <= cash && it.payback() < .8 * rem && (best == null || it.payback() < best.payback())) best = it;
                    if (best == null) return; buy(best); continue;
                }
            }
            for (Item it : L) if (it.cost <= cash && (best == null || it.payback() < best.payback())) best = it;
            if (best == null) return; buy(best);
        }
    }

    // ---------------- main loop ----------------
    void decide(double minsLeft, boolean last, boolean first) {
        advance(now, false, now);
        double taps = pf.tapsPerMin * TAP_SCALE * (10 + 10 * tapLevel); cash += taps; tapIncome += taps;
        payTaxes(); hustleStep(minsLeft, last); if (first) { dailyAndMissions(); video(pf.videos); }
        runTasks(); track(); spend(); runTasks(); track();
    }
    void run(long days) {
        long end = T0 + days * DAY + 9 * HOUR; now = T0 + 9 * HOUR; startAt = now; long lastEnd = now; boolean firstEver = true;
        int nextSnap = 0; long installAt = now;
        for (long day = 0; T0 + day * DAY < end; day++) {
            for (int s = 0; s < pf.hours.length || (firstEver && s == 0); s++) {
                long at; int mins;
                if (firstEver) { at = installAt; mins = 30; }
                else { at = T0 + day * DAY + pf.hours[s] * HOUR; mins = pf.sessionMin; if (at <= now) continue; }
                if (at >= end) break;
                // away time since the last visit: income only for the last 8 hours (offline cap)
                long gap = at - lastEnd;
                if (gap > 0) { long earnFrom = Math.max(lastEnd, at - Simulation.OFFLINE_CAP_SECONDS * 1000L); snapUntil(lastEnd, at, true, earnFrom, installAt); }
                for (int m = 0; m < mins; m++) {
                    now = at + m * MIN; boolean last = m == mins - 1;
                    decide(mins - m, last, m == 0);
                    snapCheck(installAt);
                    advance(now + MIN, false, now);
                }
                lastEnd = now; firstEver = false;
                snapCheck(installAt);
            }
            if (firstEver) firstEver = false;
        }
        if (now < end) { long earnFrom = Math.max(now, end - Simulation.OFFLINE_CAP_SECONDS * 1000L); snapUntil(now, end + MIN, true, earnFrom, installAt); }
    }
    int snapIdx;
    void snapUntil(long from, long to, boolean offline, long earnFrom, long installAt) {
        // advance in chunks so snapshots inside long gaps are taken at the right moment
        long t = from;
        while (t < to) {
            long chunkEnd = to;
            if (snapIdx < SNAP_AT.length) chunkEnd = Math.min(chunkEnd, Math.max(t + 1, installAt + SNAP_AT[snapIdx]));
            advance(chunkEnd, offline, Math.max(earnFrom, t)); t = chunkEnd; snapCheck(installAt);
        }
    }
    void snapCheck(long installAt) {
        while (snapIdx < SNAP_AT.length && now - installAt >= SNAP_AT[snapIdx]) {
            snap[snapIdx] = new double[]{onlineRate(), cash, worth(), types(), units(), props(), rep(), h.done};
            snapIdx++;
        }
    }

    // ---------------- reporting ----------------
    static String dur(long ms) {
        if (ms < 0) return "never";
        double m = ms / 60000.0;
        if (m < 90) return String.format("%.0fm", m);
        double hh = m / 60; if (hh < 48) return String.format("%.1fh", hh);
        return String.format("%.1fd", hh / 24);
    }
    static String money(double v) {
        if (v >= 1e7) return String.format("₹%.2f cr", v / 1e7);
        if (v >= 1e5) return String.format("₹%.2f L", v / 1e5);
        return String.format("₹%,.0f", v);
    }
    static long median(long[] a) { long[] b = a.clone(); Arrays.sort(b); return b[b.length / 2]; }

    public static void main(String[] args) {
        long days = args.length > 0 ? Long.parseLong(args[0]) : 90; int seeds = args.length > 1 ? Integer.parseInt(args[1]) : 5; if (args.length > 2) TAP_SCALE = Double.parseDouble(args[2]); if (args.length > 3) PROPS = !args[3].equals("noprop"); if (args.length > 4) PROP_GROWTH = Double.parseDouble(args[4]); if (args.length > 5) ADJ = args[5].equals("adj");
        if (args.length > 6) { String o = args[6]; if (o.startsWith("B")) { double k = Double.parseDouble(o.substring(1)); for (int t = 0; t < 8; t++) RM[t] = 1 / Math.pow(k, t); } else if (o.startsWith("C")) MAINT = Double.parseDouble(o.substring(1)); else if (o.startsWith("L")) LAZY = Double.parseDouble(o.substring(1)); else if (o.startsWith("M")) MSF = Double.parseDouble(o.substring(1)); else if (o.startsWith("S")) SYN = Double.parseDouble(o.substring(1)); else if (o.startsWith("G")) GROW = Double.parseDouble(o.substring(1)); }
        StringBuilder out = new StringBuilder();
        for (Profile pf : PROFILES) for (int mode = 0; mode < 4; mode++) {
            boolean gated = (mode & 1) == 1, push = (mode & 2) == 2;
            ProgressionSim[] runs = new ProgressionSim[seeds];
            for (int s = 0; s < seeds; s++) { runs[s] = new ProgressionSim(pf, gated, push, s + 1); runs[s].run(days); }
            out.append("### ").append(pf.name).append(" | ").append(gated ? "GATED" : "BASELINE").append(" | ").append(push ? "push" : "opt").append('\n');
            out.append("biz\tbuy\topen\tafford\trep\tgate\n");
            for (int j = 0; j < N; j++) {
                long[] buy = new long[seeds], open = new long[seeds], aff = new long[seeds], rp = new long[seeds], gt = new long[seeds];
                for (int s = 0; s < seeds; s++) { buy[s] = runs[s].tBuy[j] < 0 ? Long.MAX_VALUE : runs[s].tBuy[j]; open[s] = runs[s].tOpen[j] < 0 ? Long.MAX_VALUE : runs[s].tOpen[j]; aff[s] = runs[s].tAfford[j] < 0 ? Long.MAX_VALUE : runs[s].tAfford[j]; rp[s] = runs[s].tRep[j] < 0 ? Long.MAX_VALUE : runs[s].tRep[j]; gt[s] = runs[s].tGate[j] < 0 ? Long.MAX_VALUE : runs[s].tGate[j]; }
                out.append(j).append('\t').append(d(median(buy))).append('\t').append(d(median(open))).append('\t').append(d(median(aff))).append('\t').append(d(median(rp))).append('\t').append(d(median(gt))).append('\n');
            }
            out.append("snap\tnet/s\tcash\tworth\ttypes\tunits\tprops\trep\thustles\n");
            for (int k = 0; k < SNAP_AT.length; k++) {
                double[] a = new double[8]; int c = 0;
                for (int s = 0; s < seeds; s++) if (runs[s].snap[k] != null) { for (int q = 0; q < 8; q++) a[q] += runs[s].snap[k][q]; c++; }
                out.append(SNAP_NAMES[k]).append('\t');
                if (c == 0) { out.append("n/a\n"); continue; }
                out.append(money(a[0] / c)).append('\t').append(money(a[1] / c)).append('\t').append(money(a[2] / c)).append('\t').append(String.format("%.1f", a[3] / c)).append('\t').append(String.format("%.0f", a[4] / c)).append('\t').append(String.format("%.1f", a[5] / c)).append('\t').append(String.format("%.0f", a[6] / c)).append('\t').append(String.format("%.0f", a[7] / c)).append('\n');
            }
            double[] sp = new double[9]; double[] inc = new double[N + 1];
            for (ProgressionSim r : runs) { for (int q = 0; q < 9; q++) sp[q] += r.spent[q] / seeds; for (int i = 0; i < N; i++) inc[i] += r.income[i] / seeds; inc[N] += r.propIncome / seeds; }
            double ts = 0; for (double v : sp) ts += v; out.append("spend share:");
            for (int q = 0; q < 9; q++) out.append(String.format(" %s %.1f%%;", SPENT_NAMES[q], 100 * sp[q] / Math.max(ts, 1)));
            double ti = 0; for (double v : inc) ti += v; out.append("\nincome share by tier (90d):");
            for (int i = 0; i <= N; i++) out.append(String.format(" %s %.1f%%;", i < N ? "b" + i : "property", 100 * inc[i] / Math.max(ti, 1)));
            int susp = 0; for (ProgressionSim r : runs) susp += r.suspendedChecks; out.append("\ntax-suspended checks (all seeds): ").append(susp).append("\n\n");
        }
        System.out.print(out);
    }
    static String d(long ms) { return ms == Long.MAX_VALUE ? "not reached" : dur(ms); }
}

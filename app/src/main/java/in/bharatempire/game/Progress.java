package in.bharatempire.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Connected-empire progression (Phase B infrastructure, approved 25 Nov 2026).
 *
 * THE GATES ARE NOT ACTIVE. {@link #GATES_ENFORCED} is false, so {@link #canBuild} always returns true and
 * no business unlock, price, income, tax or offline rule changes. This class only (1) stores new save state,
 * (2) evaluates the proposed requirements so the Roadmap can preview them, (3) tracks timed missions, and
 * (4) migrates old saves ("owning business N counts as completing every milestone below N").
 * Android-independent so it is host-tested over all 4,096 owned-business combinations.
 *
 * Save keys (all optional, all clamped in SaveCodec): pgv, pgMig, pgGate, pgSh, pgShc, pgShd, pgAg, pgAgAt,
 * pgRent, pgTd, pgTs0..pgTsN, pgClaim.
 */
final class Progress {
    /** Master switch. Flipping it is a separate approval; nothing reads it for behaviour today. */
    static final boolean GATES_ENFORCED = false;
    static final int VERSION = 1, BUSINESSES = GameContent.BUSINESS_NAMES.length, MAX_ACTIVE_TASKS = 2;
    static final long MIN = 60_000L, FIRST_RENT_DELAY_MS = 30 * MIN;
    /** Provisional thresholds (tunable, not gameplay-tested for fun). */
    static final double NET_WORTH_CONGLOMERATE = 1e10, HOLD_RUPEES = 1e5;
    static final int SHARES_FOR_RESTAURANT = 5, COMPANIES_FOR_RESTAURANT = 2;
    static final int STOCK_PHARMA = 5, STOCK_MOTORS = 1, STOCK_ENERGY = 2;   // Arogya Pharma, Desi Motors, Naya Energy

    /** A timed contract or mission. Starts only when its businesses are owned; completes by the clock, never by cash. */
    static final class Task {
        final int id, minutes, forBusiness, needOwned; final String name;
        Task(int id, String name, int minutes, int forBusiness, int needOwned) { this.id = id; this.name = name; this.minutes = minutes; this.forBusiness = forBusiness; this.needOwned = needOwned; }
    }
    static final int T_FACTORY = 0, T_SUPPLY1 = 1, T_SUPPLY2 = 2, T_TEXTILE1 = 3, T_TEXTILE2 = 4, T_TEXTILE3 = 5, T_RETAIL = 6, T_INDUSTRIAL2 = 7, T_CORPORATE = 8, T_ADVANCED = 9;
    static final Task[] TASKS = {
        new Task(T_FACTORY, "Factory delivery", 60, 5, 1 << 4),
        new Task(T_SUPPLY1, "Supply contract: Kirana to Restaurant", 60, 6, 1 << 1 | 1 << 3),
        new Task(T_SUPPLY2, "Supply contract: Delivery Fleet to Kirana", 60, 6, 1 << 1 | 1 << 4),
        new Task(T_TEXTILE1, "Textile contract 1", 90, 7, 1 << 5 | 1 << 1),
        new Task(T_TEXTILE2, "Textile contract 2", 90, 7, 1 << 5 | 1 << 1),
        new Task(T_TEXTILE3, "Textile contract 3", 90, 7, 1 << 5 | 1 << 1),
        new Task(T_RETAIL, "Retail supply-chain mission", 60, 7, 1 << 5 | 1 << 1 | 1 << 4),
        new Task(T_INDUSTRIAL2, "Industrial mission 2", 90, 8, 1 << 5),
        new Task(T_CORPORATE, "Corporate expansion mission", 120, 9, 0),
        new Task(T_ADVANCED, "Advanced industrial mission", 120, 11, 1 << 4 | 1 << 8),
    };

    /** Static dependency design (one row per business). Every hard prerequisite is a LOWER business ID. */
    static final int[] HARD = {0, 1 << 0, 1 << 0 | 1 << 1, 1 << 0 | 1 << 1 | 1 << 2, 0, 1 << 4, 1 << 1 | 1 << 3 | 1 << 4, 1 << 1 | 1 << 4 | 1 << 5, 1 << 5, 0, 1 << 5, 1 << 4 | 1 << 8};
    static final int[] TYPES = {0, 0, 0, 3, 4, 5, 6, 0, 0, 0, 0, 0};
    static final int[] HUSTLES = {0, 1, 2, 0, 3, 0, 0, 0, 0, 0, 0, 0};
    static final int[][] NEED_TASKS = {{}, {}, {}, {}, {}, {T_FACTORY}, {T_SUPPLY1, T_SUPPLY2}, {T_TEXTILE1, T_TEXTILE2, T_TEXTILE3, T_RETAIL}, {T_INDUSTRIAL2}, {T_CORPORATE}, {}, {T_ADVANCED}};

    /** Per-instance switch, defaults to the master flag. Tests turn it on for a throwaway instance to prove the gates work before they are ever activated. */
    boolean enforce = GATES_ENFORCED;
    static final int MISSION_XP = 50;

    // ---- persistent state ----
    int version = VERSION, migrated;
    /** Bit j set = business j's requirements were met once (never cleared). */
    int gateMask;
    /** Only shares bought by the player count; the free gift shares never do. */
    int sharesBought, companiesLow, companiesHigh;
    int agreementMask, rentClaimed, taskDoneMask;
    long agreementAt, claimMask;
    final long[] taskStart = new long[TASKS.length];

    /** Everything the requirements read from the rest of the game. */
    static final class Facts {
        int[] owned = new int[BUSINESSES]; int hustlesDone, properties; double netWorth; double[] holdingValue = new double[GameContent.STOCK_NAMES.length];
        Facts() {}
        Facts(int[] owned, int hustlesDone, int properties, double netWorth, double[] holdingValue) {
            this.owned = owned; this.hustlesDone = hustlesDone; this.properties = properties; this.netWorth = netWorth; if (holdingValue != null) this.holdingValue = holdingValue;
        }
    }

    /** One line of a business's requirement checklist, for the Roadmap. */
    static final class Req {
        final String label; final boolean met; final String progress;
        Req(String label, boolean met, String progress) { this.label = label; this.met = met; this.progress = progress; }
    }

    static int types(int[] owned) { int n = 0; for (int o : owned) if (o > 0) n++; return n; }
    static int industries(int[] owned) { boolean[] s = new boolean[GameContent.INDUSTRIES.length]; int n = 0; for (int i = 0; i < owned.length && i < BUSINESSES; i++) if (owned[i] > 0 && !s[GameContent.BUSINESS_INDUSTRY[i]]) { s[GameContent.BUSINESS_INDUSTRY[i]] = true; n++; } return n; }
    static int highestOwned(int[] owned) { int h = -1; for (int i = 0; i < owned.length && i < BUSINESSES; i++) if (owned[i] > 0) h = i; return h; }
    static int ownedMask(int[] owned) { int m = 0; for (int i = 0; i < owned.length && i < BUSINESSES; i++) if (owned[i] > 0) m |= 1 << i; return m; }
    boolean taskDone(int id) { return (taskDoneMask >> id & 1) != 0; }
    boolean taskStarted(int id) { return taskStart[id] > 0 || taskDone(id); }
    int agreements() { return Integer.bitCount(agreementMask); }
    int companies() { return Integer.bitCount(companiesLow) + Integer.bitCount(companiesHigh); }

    // ---- requirement evaluation ----
    /** The checklist for business j (empty for Chai Stall). Order is the order shown to the player. */
    List<Req> requirements(int j, Facts f) {
        List<Req> r = new ArrayList<>();
        if (j < 0 || j >= BUSINESSES) return r;
        for (int p = 0; p < BUSINESSES; p++) if ((HARD[j] >> p & 1) != 0)
            r.add(new Req("Own " + GameContent.BUSINESS_NAMES[p], f.owned[p] > 0, f.owned[p] > 0 ? "done" : "not yet"));
        if (TYPES[j] > 0) r.add(new Req("Own " + TYPES[j] + " kinds of business", types(f.owned) >= TYPES[j], types(f.owned) + " / " + TYPES[j]));
        if (j == 9) r.add(new Req("Own businesses in 4 industries", industries(f.owned) >= 4, industries(f.owned) + " / 4"));
        if (HUSTLES[j] > 0) r.add(new Req(HUSTLES[j] == 1 ? "Finish a hustle" : "Finish " + HUSTLES[j] + " hustles", f.hustlesDone >= HUSTLES[j], Math.min(f.hustlesDone, HUSTLES[j]) + " / " + HUSTLES[j]));
        if (j == 3) {
            r.add(new Req("Buy " + SHARES_FOR_RESTAURANT + " shares", sharesBought >= SHARES_FOR_RESTAURANT, Math.min(sharesBought, SHARES_FOR_RESTAURANT) + " / " + SHARES_FOR_RESTAURANT));
            r.add(new Req("In " + COMPANIES_FOR_RESTAURANT + " different companies", companies() >= COMPANIES_FOR_RESTAURANT, Math.min(companies(), COMPANIES_FOR_RESTAURANT) + " / " + COMPANIES_FOR_RESTAURANT));
        }
        if (j == 5) {
            r.add(new Req("Own a property", f.properties >= 1, f.properties >= 1 ? "done" : "not yet"));
            r.add(new Req("Activate a rental agreement", agreements() >= 1, agreements() >= 1 ? "done" : "not yet"));
            r.add(new Req("Claim your first rent", rentClaimed != 0, rentClaimed != 0 ? "done" : "not yet"));
        }
        if (j == 8) {
            r.add(new Req("Own 2 properties", f.properties >= 2, Math.min(f.properties, 2) + " / 2"));
            r.add(new Req("2 active rental agreements", agreements() >= 2, Math.min(agreements(), 2) + " / 2"));
        }
        if (j == 9) r.add(new Req("Net worth of " + FinanceDisplay.money(NET_WORTH_CONGLOMERATE), f.netWorth >= NET_WORTH_CONGLOMERATE, ""));
        if (j == 10) r.add(new Req("Hold " + FinanceDisplay.money(HOLD_RUPEES) + " of Arogya Pharma", f.holdingValue[STOCK_PHARMA] >= HOLD_RUPEES, ""));
        if (j == 11) r.add(new Req("Hold " + FinanceDisplay.money(HOLD_RUPEES) + " of Desi Motors or Naya Energy", Math.max(f.holdingValue[STOCK_MOTORS], f.holdingValue[STOCK_ENERGY]) >= HOLD_RUPEES, ""));
        for (int id : NEED_TASKS[j]) r.add(new Req(TASKS[id].name, taskDone(id), taskDone(id) ? "done" : taskStarted(id) ? "running" : "not started"));
        return r;
    }

    /** True when every proposed requirement for business j is met right now. */
    boolean requirementsMet(int j, Facts f) {
        for (Req q : requirements(j, f)) if (!q.met) return false;
        return true;
    }

    /** True once the requirements were met at any time (latched, so nothing ever relocks). */
    boolean gateCleared(int j, Facts f) { return (gateMask >> j & 1) != 0 || requirementsMet(j, f); }

    /** The only question the buy flow may ask. Today it always answers true. */
    boolean canBuild(int j, Facts f) { return !enforce || gateCleared(j, f); }

    /** Latches every gate whose requirements are currently met. Call after state changes; it never clears a bit. */
    void refresh(Facts f) { for (int j = 0; j < BUSINESSES; j++) if (requirementsMet(j, f)) gateMask |= 1 << j; }

    // ---- migration ----
    /**
     * Old save (no Progress keys): owning business N counts as completing everything below N. The gate of every
     * business up to the highest one owned is latched, and tasks that belong to those gates are marked done.
     */
    void migrate(int[] owned, int[] building) {
        if (migrated != 0) return;
        int hi = highestOwned(owned);
        for (int j = 0; j < building.length && j < BUSINESSES; j++) if (building[j] > 0) hi = Math.max(hi, j);
        for (int j = 0; j <= hi; j++) gateMask |= 1 << j;
        for (Task t : TASKS) if (t.forBusiness <= hi) taskDoneMask |= 1 << t.id;
        if (hi >= 5) { agreementMask |= 1; rentClaimed = 1; }
        if (hi >= 8) agreementMask |= 2;
        claimMask |= taskDoneMask;   // grandfathered missions pay no reward
        migrated = 1;
    }

    // ---- tracking hooks (no behaviour change) ----
    /** Only purchased shares count; sold shares never reduce the totals. */
    void onShareBought(int stock, int qty) {
        if (qty <= 0 || stock < 0 || stock >= GameContent.STOCK_NAMES.length) return;
        sharesBought = (int) Math.min(1_000_000L, (long) sharesBought + qty);
        if (stock < 32) companiesLow |= 1 << stock; else companiesHigh |= 1 << (stock - 32);
    }
    /** Activates the rental agreement of an owned property type. Returns true the first time. */
    boolean activateAgreement(int property, int propertiesOwned, long now) {
        if (property < 0 || property >= GameContent.PROPERTY_NAMES.length || propertiesOwned <= 0 || (agreementMask >> property & 1) != 0) return false;
        if (agreementMask == 0) agreementAt = Math.max(1, now);
        agreementMask |= 1 << property; return true;
    }
    /** First rent claim: needs an agreement that is at least {@link #FIRST_RENT_DELAY_MS} old. Pays nothing (rent is automatic). */
    boolean claimFirstRent(long now) {
        if (rentClaimed != 0 || agreementMask == 0 || agreementAt <= 0 || now < agreementAt + FIRST_RENT_DELAY_MS) return false;
        rentClaimed = 1; return true;
    }
    /** Reward ids are written BEFORE the payout, so a restart or restore can never pay twice. */
    boolean claim(int id) {
        if (id < 0 || id > 62 || (claimMask >> id & 1) != 0) return false;
        claimMask |= 1L << id; return true;
    }

    /** Pays a finished mission's reward once. The claim bit is set first, so a restart, restore or double tap cannot pay twice. Returns the XP to grant (0 when nothing is owed). */
    int claimMissionReward(int id) {
        if (id < 0 || id >= TASKS.length || !taskDone(id)) return 0;
        return claim(id) ? MISSION_XP : 0;
    }
    boolean rewardClaimed(int id) { return id >= 0 && id < 63 && (claimMask >> id & 1) != 0; }

    // ---- mission tracking ----
    int activeTasks(long now) { int n = 0; for (Task t : TASKS) if (taskStart[t.id] > 0 && !taskDone(t.id) && now < taskStart[t.id] + t.minutes * MIN) n++; return n; }
    boolean canStartTask(int id, int[] owned, long now) {
        if (id < 0 || id >= TASKS.length || taskStarted(id)) return false;
        int need = TASKS[id].needOwned;
        return (ownedMask(owned) & need) == need && activeTasks(now) < MAX_ACTIVE_TASKS;
    }
    boolean startTask(int id, int[] owned, long now) {
        if (!canStartTask(id, owned, now)) return false;
        taskStart[id] = Math.max(1, now); return true;
    }
    /** Marks missions whose time is up. A mission that finished while the app was closed completes on the next call. */
    int tickTasks(long now) {
        int n = 0;
        for (Task t : TASKS) if (taskStart[t.id] > 0 && !taskDone(t.id) && now >= taskStart[t.id] + t.minutes * MIN) { taskDoneMask |= 1 << t.id; n++; }
        return n;
    }
    long taskRemainingMs(int id, long now) { return taskStart[id] > 0 && !taskDone(id) ? Math.max(0, taskStart[id] + TASKS[id].minutes * MIN - now) : 0; }

    // ---- design validation (host test and a startup self-check) ----
    /** Returns an empty string when the dependency design is sound, otherwise a description of the first problem. */
    static String validate() {
        for (int j = 0; j < BUSINESSES; j++) {
            if ((HARD[j] >> j) != 0) return "business " + j + " requires itself or a higher business";
            for (int id : NEED_TASKS[j]) {
                if (id < 0 || id >= TASKS.length) return "unknown task " + id;
                if (TASKS[id].forBusiness != j) return "task " + id + " is not assigned to business " + j;
                if ((TASKS[id].needOwned >> j) != 0) return "task " + id + " needs business " + j + " which it unlocks";
            }
        }
        for (Task t : TASKS) { if (t.id != java.util.Arrays.asList(TASKS).indexOf(t)) return "task ids out of order"; if (t.minutes <= 0) return "task " + t.id + " has no duration"; }
        // reachability from nothing: keep owning any business whose ownership requirements are met
        int owned = 0; boolean moved = true;
        while (moved) { moved = false; for (int j = 0; j < BUSINESSES; j++) if ((owned >> j & 1) == 0 && ownershipOk(owned, j)) { owned |= 1 << j; moved = true; } }
        if (owned != (1 << BUSINESSES) - 1) return "not every business is reachable from a new game";
        return "";
    }
    /** Ownership part of the gate only; the rest (hustles, shares, missions, property) is doable with time and cash. */
    static boolean ownershipOk(int mask, int j) {
        if ((mask & HARD[j]) != HARD[j] || Integer.bitCount(mask) < TYPES[j]) return false;
        for (int id : NEED_TASKS[j]) if ((mask & TASKS[id].needOwned) != TASKS[id].needOwned) return false;
        if (j == 9) { int ind = 0; for (int i = 0; i < BUSINESSES; i++) if ((mask >> i & 1) != 0) ind |= 1 << GameContent.BUSINESS_INDUSTRY[i]; return Integer.bitCount(ind) >= 4; }
        return true;
    }

    // ---- save ----
    void write(Map<String, Object> map) {
        map.put("pgv", VERSION); map.put("pgMig", migrated); map.put("pgGate", gateMask);
        map.put("pgSh", sharesBought); map.put("pgShc", companiesLow); map.put("pgShd", companiesHigh);
        map.put("pgAg", agreementMask); map.put("pgAgAt", Long.toString(agreementAt)); map.put("pgRent", rentClaimed);
        map.put("pgTd", taskDoneMask); map.put("pgClaim", Long.toString(claimMask));
        for (int i = 0; i < TASKS.length; i++) map.put("pgTs" + i, Long.toString(taskStart[i]));
    }
    /** Missing or damaged keys fall back to defaults, so a save from before Phase B loads unchanged. */
    void read(Map<String, String> map) {
        version = Math.max(0, Simulation.integer(map, "pgv"));
        migrated = Simulation.integer(map, "pgMig") != 0 ? 1 : 0;
        gateMask = Simulation.integer(map, "pgGate") & ((1 << BUSINESSES) - 1);
        sharesBought = Math.max(0, Math.min(1_000_000, Simulation.integer(map, "pgSh")));
        companiesLow = Simulation.integer(map, "pgShc"); companiesHigh = Simulation.integer(map, "pgShd");
        agreementMask = Simulation.integer(map, "pgAg") & ((1 << GameContent.PROPERTY_NAMES.length) - 1);
        agreementAt = Simulation.longOf(map, "pgAgAt"); rentClaimed = Simulation.integer(map, "pgRent") != 0 ? 1 : 0;
        taskDoneMask = Simulation.integer(map, "pgTd") & ((1 << TASKS.length) - 1);
        claimMask = Simulation.longOf(map, "pgClaim") & Long.MAX_VALUE;
        for (int i = 0; i < TASKS.length; i++) taskStart[i] = Simulation.longOf(map, "pgTs" + i);
    }
}

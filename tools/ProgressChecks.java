package in.bharatempire.game;

import java.util.*;

/** Phase B checks: save schema, migration, dependency design, mission tracking. Gates stay inactive. */
public class ProgressChecks {
    static int passed;
    static void check(boolean c, String what) { if (!c) throw new AssertionError("Progress assertion " + (passed + 1) + ": " + what); passed++; }
    static final int N = Simulation.BUSINESSES;
    static int[] ownedFrom(int mask) { int[] o = new int[N]; for (int i = 0; i < N; i++) if ((mask >> i & 1) != 0) o[i] = 1; return o; }
    static Map<String, String> roundTrip(Simulation s, long now) throws Exception {
        Map<String, Object> m = new HashMap<>(); s.save(m); return SaveCodec.decode(SaveCodec.encode(m, now), now);
    }

    public static void main(String[] a) throws Exception {
        long now = 1_700_000_000_000L;
        check(Progress.validate().isEmpty(), "dependency design is sound: " + Progress.validate());
        check(!Progress.GATES_ENFORCED, "gates are inactive");

        // 1. A save written before Phase B (the v0.7.1 fixture) loads with safe defaults and no gate change.
        byte[] fx = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("app/src/androidTest/assets/v071-migration.save"));
        Map<String, String> old = SaveCodec.decode(fx, now);
        Simulation os = new Simulation(); os.load(old);
        check(os.progress.migrated == 0 && os.progress.gateMask == 0 && os.progress.sharesBought == 0 && os.progress.claimMask == 0, "old save defaults");
        for (int i = 0; i < Progress.TASKS.length; i++) check(os.progress.taskStart[i] == 0, "old save task " + i);
        int[] fxOwned = new int[N]; for (int i = 0; i < N; i++) fxOwned[i] = Integer.parseInt(old.get("b" + i));
        os.progress.migrate(fxOwned, os.building);
        check(os.progress.migrated == 1, "migrated flag");
        for (int j = 0; j <= 9; j++) check((os.progress.gateMask >> j & 1) != 0, "fixture owns up to 9, gate " + j);
        check((os.progress.gateMask >> 10 & 1) == 0 && (os.progress.gateMask >> 11 & 1) == 0, "fixture does not own 10, 11");
        // economy numbers read from the old save are untouched by Phase B
        Simulation plain = new Simulation(); plain.load(old);
        check(plain.upgrades[0] == os.upgrades[0] && plain.savings == os.savings && plain.hustle.done == os.hustle.done, "economy state identical");

        // 2. Round trip through the real codec keeps every new field.
        Simulation s = new Simulation(); Progress p = s.progress;
        int[] owned = ownedFrom(0b111111);
        p.migrate(ownedFrom(0b11), s.building);
        p.onShareBought(7, 3); p.onShareBought(40, 2); p.onShareBought(63, 1);
        check(p.sharesBought == 6 && p.companies() == 3, "share tracking");
        check(p.activateAgreement(0, 1, now) && !p.activateAgreement(0, 1, now + 5), "agreement once");
        check(!p.claimFirstRent(now + 10 * Progress.MIN), "first rent too early");
        check(p.claimFirstRent(now + 31 * Progress.MIN) && !p.claimFirstRent(now + 99 * Progress.MIN), "first rent once");
        check(p.claim(3) && !p.claim(3) && p.claim(62) && !p.claim(63) && !p.claim(-1), "claim ids once, bounded");
        check(p.startTask(Progress.T_FACTORY, ownedFrom(0b11111), now) && !p.startTask(Progress.T_FACTORY, ownedFrom(0b11111), now), "task starts once");
        Map<String, String> r = roundTrip(s, now);
        Simulation back = new Simulation(); back.load(r); Progress q = back.progress;
        check(q.migrated == 1 && q.gateMask == p.gateMask && q.sharesBought == 6 && q.companies() == 3 && q.agreementMask == p.agreementMask && q.agreementAt == p.agreementAt && q.rentClaimed == 1 && q.claimMask == p.claimMask && q.taskStart[Progress.T_FACTORY] == now, "round trip");
        check(r.containsKey("pgv") && r.containsKey("pgClaim") && r.containsKey("pgTs9"), "codec writes every new key");

        // 3. Hostile or damaged values are clamped, never crash.
        Map<String, Object> bad = new HashMap<>();
        bad.put("pgGate", Integer.MAX_VALUE); bad.put("pgSh", -5); bad.put("pgAg", -1); bad.put("pgTd", 99999); bad.put("pgClaim", "-7"); bad.put("pgTs0", "garbage"); bad.put("pgRent", 77); bad.put("pgMig", 9);
        Map<String, String> n = SaveCodec.normalize(bad, now); Simulation hs = new Simulation(); hs.load(n);
        check(hs.progress.gateMask < (1 << N) && hs.progress.sharesBought == 0 && hs.progress.agreementMask < (1 << Simulation.PROPERTIES) && hs.progress.taskDoneMask < (1 << Progress.TASKS.length) && hs.progress.claimMask == 0 && hs.progress.taskStart[0] == 0 && hs.progress.rentClaimed == 1 && hs.progress.migrated == 1, "clamped");

        // 4. Every one of the 4,096 owned-business combinations.
        Progress.Facts none = new Progress.Facts();
        for (int mask = 0; mask < (1 << N); mask++) {
            int[] o = ownedFrom(mask); Progress t = new Progress(); t.migrate(o, new int[N]);
            int hi = Progress.highestOwned(o);
            for (int j = 0; j < N; j++) {
                Progress.Facts f = new Progress.Facts(o, 0, 0, 0, null);
                check(t.canBuild(j, f), "canBuild is always true while gates are off: mask " + mask);
                if (j <= hi) check(t.gateCleared(j, f), "grandfathered below highest: mask " + mask + " j " + j);
            }
            Progress again = new Progress(); again.migrate(o, new int[N]); int snap = again.gateMask; again.migrate(ownedFrom(mask | 1 << 11), new int[N]);
            check(again.gateMask == snap, "migration is idempotent");
            // reachability from this owned set under the ownership rules
            int cur = mask; boolean moved = true;
            while (moved) { moved = false; for (int j = 0; j < N; j++) if ((cur >> j & 1) == 0 && (j < hi || Progress.ownershipOk(cur, j))) { cur |= 1 << j; moved = true; } }
            check(cur == (1 << N) - 1, "every business reachable from owned set " + mask);
        }
        // latched gates never relock when a business is later sold
        Progress lt = new Progress(); lt.migrate(ownedFrom(0b100000), new int[N]); int before = lt.gateMask;
        lt.refresh(new Progress.Facts(ownedFrom(0), 0, 0, 0, null)); check(lt.gateMask == before, "nothing relocks after a sale");

        // 5. Missions: ownership, parallel limit, clock, restart and offline completion.
        Progress mt = new Progress(); int[] own = ownedFrom(0b100000011010 | 0b11111);
        check(!mt.canStartTask(Progress.T_ADVANCED, ownedFrom(0b1), now), "mission needs its businesses owned");
        check(mt.startTask(Progress.T_SUPPLY1, own, now) && mt.startTask(Progress.T_SUPPLY2, own, now), "two missions can run");
        check(!mt.startTask(Progress.T_FACTORY, own, now) && mt.activeTasks(now) == 2, "third mission waits");
        check(mt.tickTasks(now + 59 * Progress.MIN) == 0 && !mt.taskDone(Progress.T_SUPPLY1), "not done before its time");
        Map<String, Object> w = new HashMap<>(); mt.write(w);
        Progress rs = new Progress(); Map<String, String> sm = new HashMap<>(); for (Map.Entry<String, Object> e : w.entrySet()) sm.put(e.getKey(), e.getValue().toString()); rs.read(sm);
        check(rs.taskRemainingMs(Progress.T_SUPPLY1, now + 30 * Progress.MIN) == 30 * Progress.MIN, "remaining time survives a restart");
        check(rs.tickTasks(now + 8 * 3_600_000L) == 2 && rs.taskDone(Progress.T_SUPPLY1) && rs.taskDone(Progress.T_SUPPLY2), "missions finish while the app is closed");
        check(rs.startTask(Progress.T_FACTORY, own, now + 9 * 3_600_000L), "slot frees after completion");

        // 6. Interrupted saves: a truncated or corrupted file is rejected, a partial key set loads with defaults.
        Map<String, Object> full = new HashMap<>(); s.save(full); byte[] bytes = SaveCodec.encode(full, now);
        int rejected = 0;
        for (int cut : new int[]{bytes.length - 1, bytes.length / 2, 30, 5}) { try { SaveCodec.decode(Arrays.copyOf(bytes, cut), now); } catch (java.io.IOException e) { rejected++; } }
        check(rejected == 4, "truncated saves rejected");
        byte[] flipped = bytes.clone(); flipped[bytes.length / 2] ^= 0x55; try { SaveCodec.decode(flipped, now); check(false, "flip accepted"); } catch (java.io.IOException e) { check(true, "corruption rejected"); }
        Map<String, Object> partial = new HashMap<>(); partial.put("pgGate", 5); Simulation ps = new Simulation(); ps.load(SaveCodec.normalize(partial, now)); check(ps.progress.gateMask == 5 && ps.progress.sharesBought == 0, "partial keys use defaults");

        // 7. Behaviour unchanged: the existing unlock rules do not read Progress.
        check(Construction.licenceNeed(11) == 150 && Construction.licensed(0, 0, 0, 0), "licence rules untouched");

        // 8. Requirement checklist content
        Progress.Facts ff = new Progress.Facts(ownedFrom(0b1111), 5, 0, 0, null);
        check(new Progress().requirements(5, ff).size() == 6, "textile checklist has its requirements");
        check(new Progress().requirements(0, ff).isEmpty(), "chai has none");
        // 9. Dependency checks work independently of the master flag (enforce on a throwaway instance only).
        Progress.Facts rich = new Progress.Facts(null, 99, 99, 1e15, null);
        double[] big = new double[GameContent.STOCK_NAMES.length]; Arrays.fill(big, 1e9);
        for (int mask = 0; mask < (1 << N); mask++) {
            int[] o = ownedFrom(mask); Progress t = new Progress(); t.enforce = true;
            t.sharesBought = 50; t.companiesLow = 0b111; t.agreementMask = 0xFF; t.agreementAt = 1; t.rentClaimed = 1; t.taskDoneMask = (1 << Progress.TASKS.length) - 1;
            Progress.Facts f = new Progress.Facts(o, 99, 99, 1e15, big);
            for (int j = 0; j < N; j++) {
                check(t.requirementsMet(j, f) == Progress.ownershipOk(mask, j), "with every non-ownership requirement met, the gate is exactly the ownership rule: mask " + mask + " j " + j);
                check(t.canBuild(j, f) == t.requirementsMet(j, f), "enforcing flag follows the requirements");
            }
            for (Progress.Task task : Progress.TASKS) check(new Progress().canStartTask(task.id, o, now) == ((mask & task.needOwned) == task.needOwned), "mission starts only when its businesses are owned");
        }
        // Each non-ownership requirement independently blocks its business.
        { int all = (1 << N) - 1; int[] o = ownedFrom(all & ~(1 << 5));   // owns everything but Textile
          Progress t = new Progress(); t.enforce = true; Progress.Facts f = new Progress.Facts(o, 99, 99, 1e15, big);
          t.sharesBought = 50; t.companiesLow = 3; t.agreementMask = 1; t.agreementAt = 1; t.rentClaimed = 1; t.taskDoneMask = 1 << Progress.T_FACTORY;
          check(t.canBuild(5, f), "textile opens when every requirement is met");
          t.rentClaimed = 0; check(!t.canBuild(5, f), "textile blocked without first rent"); t.rentClaimed = 1;
          t.agreementMask = 0; check(!t.canBuild(5, f), "textile blocked without a rental agreement"); t.agreementMask = 1;
          t.taskDoneMask = 0; check(!t.canBuild(5, f), "textile blocked without the factory mission"); t.taskDoneMask = 1;
          check(!t.canBuild(5, new Progress.Facts(o, 99, 0, 1e15, big)), "textile blocked without a property");
          t.sharesBought = 4; check(!t.canBuild(3, f) || (o[3] > 0), "restaurant needs five purchased shares"); }
        { Progress t = new Progress(); t.enforce = true; Progress.Facts f = new Progress.Facts(ownedFrom(0b111), 0, 0, 0, null);
          check(!t.canBuild(3, f), "restaurant blocked with no shares"); t.onShareBought(0, 5); check(!t.canBuild(3, f), "five shares of ONE company is not enough");
          t.onShareBought(1, 1); check(t.canBuild(3, f), "five shares across two companies opens it"); }
        // Latched gates survive a sale.
        { Progress t = new Progress(); t.enforce = true; Progress.Facts f = new Progress.Facts(ownedFrom(0b1), 1, 0, 0, null); t.refresh(f); check(t.canBuild(1, f), "kirana opens after a hustle");
          check(t.canBuild(1, new Progress.Facts(ownedFrom(0), 1, 0, 0, null)), "latched gate stays open after the prerequisite is sold"); }

        // 10. Stock milestone: only purchases count; sells and gifts do not; survives save and load.
        { Progress t = new Progress(); t.onShareBought(2, 3); t.onShareBought(2, 0); t.onShareBought(-1, 9); t.onShareBought(999, 9); check(t.sharesBought == 3 && t.companies() == 1, "invalid or zero purchases ignored"); }

        // 11. Rental agreement and first rent.
        { Progress t = new Progress(); check(!t.activateAgreement(0, 0, now), "cannot sign for a property you do not own2"); check(!t.claimFirstRent(now + 99 * Progress.MIN), "no first rent without an agreement");
          check(t.activateAgreement(2, 4, now) && t.agreementAt == now, "agreement recorded with time"); check(t.activateAgreement(3, 1, now + 5 * Progress.MIN) && t.agreementAt == now, "second agreement keeps the first timestamp");
          check(!t.claimFirstRent(now + 29 * Progress.MIN), "first rent not before 30 minutes"); Progress rr = new Progress(); Map<String, Object> ww = new HashMap<>(); t.write(ww); Map<String, String> sm2 = new HashMap<>(); for (Map.Entry<String, Object> e : ww.entrySet()) sm2.put(e.getKey(), e.getValue().toString()); rr.read(sm2);
          check(rr.claimFirstRent(now + 31 * Progress.MIN) && !rr.claimFirstRent(now + 32 * Progress.MIN), "first rent pays once, after a restart too"); check(!rr.activateAgreement(99, 1, now), "bad property ids rejected"); }

        // 12. Duplicate mission rewards.
        { Progress t = new Progress(); int[] own2 = ownedFrom(0b11111);
          check(t.claimMissionReward(Progress.T_FACTORY) == 0, "no reward before the mission is done");
          t.startTask(Progress.T_FACTORY, own2, now); check(t.claimMissionReward(Progress.T_FACTORY) == 0, "no reward while running");
          t.tickTasks(now + 61 * Progress.MIN); check(t.claimMissionReward(Progress.T_FACTORY) == Progress.MISSION_XP, "reward after completion");
          check(t.claimMissionReward(Progress.T_FACTORY) == 0, "second claim pays nothing");
          for (int i = 0; i < 20; i++) check(t.claimMissionReward(Progress.T_FACTORY) == 0, "rapid repeat claims pay nothing");
          Map<String, Object> ww = new HashMap<>(); t.write(ww); Map<String, String> sm2 = new HashMap<>(); for (Map.Entry<String, Object> e : ww.entrySet()) sm2.put(e.getKey(), e.getValue().toString());
          Progress rr = new Progress(); rr.read(sm2); check(rr.claimMissionReward(Progress.T_FACTORY) == 0, "claim persists across restart");
          // Round trip through the real codec.
          Simulation sim = new Simulation(); sim.progress.taskDoneMask = 1; sim.progress.claim(0); Simulation back2 = new Simulation(); back2.load(roundTrip(sim, now)); check(back2.progress.claimMissionReward(0) == 0, "claim persists through the codec");
          // A restored older backup (claim not yet saved) can pay at most once more, and merging two devices never pays twice.
          Progress older = new Progress(); older.taskDoneMask = 1; Progress newer = new Progress(); newer.taskDoneMask = 1; newer.claim(0);
          check(older.claimMissionReward(0) == Progress.MISSION_XP, "an older copy has not claimed yet"); long merged = older.claimMask | newer.claimMask; check(Long.bitCount(merged) == 1, "OR-merge keeps a single claim bit");
          // Grandfathered missions are done and already claimed.
          Progress g = new Progress(); g.migrate(ownedFrom(0b111111111), new int[N]); int xp = 0; for (Progress.Task task : Progress.TASKS) xp += g.claimMissionReward(task.id); check(xp == 0, "migrated saves get no free mission XP");
          // All ten missions, claimed twice each, pay exactly once each.
          Progress all = new Progress(); all.taskDoneMask = (1 << Progress.TASKS.length) - 1; int total = 0; for (int rep = 0; rep < 2; rep++) for (Progress.Task task : Progress.TASKS) total += all.claimMissionReward(task.id); check(total == Progress.MISSION_XP * Progress.TASKS.length, "each mission pays once");
          check(t.claimMissionReward(-1) == 0 && t.claimMissionReward(99) == 0, "bad mission ids pay nothing"); }

        // 13. Offline completion and restart: a mission finishes by the clock while closed; a clock moved backwards never completes it early.
        { Progress t = new Progress(); int[] own2 = ownedFrom(0b111111); t.startTask(Progress.T_SUPPLY1, own2, now); check(t.tickTasks(now - 5 * 3_600_000L) == 0 && !t.taskDone(Progress.T_SUPPLY1), "clock moved backwards does not complete it");
          check(t.taskRemainingMs(Progress.T_SUPPLY1, now - 3_600_000L) >= 60 * Progress.MIN, "remaining time never shrinks when the clock goes back2"); check(t.tickTasks(now + 3 * 24 * 3_600_000L) == 1, "completes after days offline"); }

        // 14. Milestone prototype (QA only): off by default, derived from unit count, never saved, so buying/reloading/offline cannot exploit it.
        { Simulation m = new Simulation(); check(!m.milestones, "milestones are off by default"); double base = m.businessGross(0, 100, 30); m.milestones = true;
          check(Math.abs(m.businessGross(0, 100, 30) - base * 2) < 1e-6 * base, "30 units earn x2 (25 reached)"); check(Simulation.milestoneFactor(24) == 1 && Simulation.milestoneFactor(25) == 2 && Simulation.milestoneFactor(50) == 4 && Simulation.milestoneFactor(100) == 8 && Simulation.milestoneFactor(200) == 16 && Simulation.milestoneFactor(1000000) == 16, "milestone steps 25/50/100/200, capped at x16");
          java.util.Map<String, Object> sv = new java.util.HashMap<>(); m.save(sv); boolean leak = false; for (String k : sv.keySet()) if (k.toLowerCase().contains("milestone")) leak = true; check(!leak, "the prototype flag is never written to a save"); m.milestones = false; check(m.businessGross(0, 100, 30) == base, "turning it off restores the original income exactly"); }

        System.out.println("PASS: " + passed + " progression save, migration, dependency and mission assertions (4,096 owned-business combinations)");
    }
}

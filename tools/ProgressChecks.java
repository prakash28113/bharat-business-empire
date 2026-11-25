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
        System.out.println("PASS: " + passed + " progression save, migration, dependency and mission assertions (4,096 owned-business combinations)");
    }
}

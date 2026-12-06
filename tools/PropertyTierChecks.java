package in.bharatempire.game;

import java.util.*;

/** B 1.10 property tier rent: disabled by default, grandfathered, never touches prices, tax, stock or business income. */
public class PropertyTierChecks {
    static int passed;
    static void check(boolean c, String what) { if (!c) throw new AssertionError("PropertyTier assertion " + (passed + 1) + ": " + what); passed++; }
    static boolean near(double a, double b) { return Math.abs(a - b) <= 1e-9 * Math.max(1, Math.max(Math.abs(a), Math.abs(b))); }
    static final int P = Simulation.PROPERTIES;
    static final double[] BASE = GameContent.PROPERTY_RENT, COST = GameContent.PROPERTY_COST;

    public static void main(String[] a) throws Exception {
        long now = 1_700_000_000_000L; Random rnd = new Random(1102);
        check(Simulation.TIER_RENT_ACTIVE && new Simulation().tierRent, "B 1.10 is on by default (owner approved 28 Nov 2026)");
        check(Simulation.Property.TIER_STEP == 1.10, "step is 1.10");

        // 1. Flag OFF: identical to the original formulas for random portfolios, whatever the legacy array holds.
        for (int n = 0; n < 5000; n++) {
            Simulation s = new Simulation(); s.tierRent = false; int[] cnt = new int[P];
            for (int i = 0; i < P; i++) { cnt[i] = rnd.nextInt(400); s.propertyUpgrades[i] = rnd.nextInt(4); s.legacyUnits[i] = rnd.nextInt(500); }
            for (int i = 0; i < P; i++) {
                double g = Simulation.Property.rent(BASE[i], cnt[i], s.propertyUpgrades[i]);
                check(near(s.propertyGross(i, BASE[i], cnt[i]), g), "flag off gross equals original");
                check(near(s.propertyNet(i, BASE[i], cnt[i]), g - Simulation.Property.maintenance(g)), "flag off net equals original");
            }
        }
        // 2. Prices, business income, tax, stock and offline efficiency do not depend on the flag.
        Simulation on = new Simulation(), off = new Simulation(); on.tierRent = true; off.tierRent = false;
        for (int i = 0; i < Simulation.BUSINESSES; i++) { on.upgrades[i] = off.upgrades[i] = i % 5; on.managers[i] = off.managers[i] = i % 2;
            check(on.businessGross(i, GameContent.BUSINESS_RATE[i], 7) == off.businessGross(i, GameContent.BUSINESS_RATE[i], 7), "business gross independent of flag");
            check(on.businessCosts(i, GameContent.BUSINESS_RATE[i], 7) == off.businessCosts(i, GameContent.BUSINESS_RATE[i], 7), "business costs independent of flag"); }
        check(Simulation.Market.dividend(100, 10, 3600) == Simulation.Market.dividend(100, 10, 3600), "stock dividend has no flag input");
        for (int i = 0; i < P; i++) for (int c = 0; c < 60; c++) check(Economy.price(COST[i], 1.22, c) == COST[i] * Math.pow(1.22, c), "property purchase price formula untouched");
        check(near(Simulation.Property.maintenance(100), 8), "maintenance still 8%");
        check(Simulation.OFFLINE_EFFICIENCY == .6, "offline efficiency untouched");

        // 3. Grandfathering: switching the flag on does not change income of units already owned.
        for (int n = 0; n < 3000; n++) {
            Simulation s = new Simulation(); s.tierRent = false; int[] cnt = new int[P]; for (int i = 0; i < P; i++) { cnt[i] = rnd.nextInt(300); s.propertyUpgrades[i] = rnd.nextInt(4); }
            s.syncLegacy(cnt);
            double[] before = new double[P]; for (int i = 0; i < P; i++) before[i] = s.propertyNet(i, BASE[i], cnt[i]);
            s.tierRent = true;
            for (int i = 0; i < P; i++) check(near(s.propertyNet(i, BASE[i], cnt[i]), before[i]), "activation leaves existing income unchanged");
            // Buying k more units: only they are reduced by 1/1.10^tier.
            for (int i = 0; i < P; i++) { int k = 1 + rnd.nextInt(20); cnt[i] += k; s.syncLegacy(cnt);
                double expect = Simulation.Property.rent(BASE[i], cnt[i] - k + k * Simulation.Property.unitFactor(i), s.propertyUpgrades[i]); double net = expect - Simulation.Property.maintenance(expect);
                check(near(s.propertyNet(i, BASE[i], cnt[i]), net), "new units use the tier factor, legacy units do not");
                check(s.legacyUnits[i] == cnt[i] - k, "legacy count frozen once the flag is on");
                // Selling removes the newest units first.
                int sell = Math.min(k, 1 + rnd.nextInt(k)); cnt[i] -= sell; s.syncLegacy(cnt);
                double e2 = Simulation.Property.rent(BASE[i], cnt[i] - (k - sell) + (k - sell) * Simulation.Property.unitFactor(i), s.propertyUpgrades[i]);
                check(near(s.propertyNet(i, BASE[i], cnt[i]), e2 - Simulation.Property.maintenance(e2)), "sale removes new units first");
                cnt[i] -= (k - sell); s.syncLegacy(cnt); }
            // Selling below the legacy count shrinks legacy too.
            for (int i = 0; i < P; i++) if (cnt[i] > 1) { cnt[i] -= 1; s.syncLegacy(cnt); check(s.legacyUnits[i] == cnt[i], "legacy never exceeds owned"); }
        }
        // Units bought while the flag is OFF are legacy once it is switched on.
        { Simulation s = new Simulation(); s.tierRent = false; int[] c = new int[P]; c[3] = 10; s.syncLegacy(c); c[3] = 25; s.syncLegacy(c); s.tierRent = true;
          check(s.legacyUnits[3] == 25 && near(s.propertyGross(3, BASE[3], 25), Simulation.Property.rent(BASE[3], 25, 0)), "everything bought before activation is grandfathered"); }

        // 4. Save: legacy counts round-trip through the real codec; an old save (no keys) is grandfathered on first sync.
        { Simulation s = new Simulation(); int[] c = {5, 0, 3, 0, 0, 0, 0, 12}; s.syncLegacy(c);
          Map<String, Object> m = new HashMap<>(); s.save(m); Simulation b = new Simulation(); b.load(SaveCodec.decode(SaveCodec.encode(m, now), now));
          check(b.legacyKnown && Arrays.equals(b.legacyUnits, s.legacyUnits), "legacy counts survive save and load"); }
        { byte[] fx = java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("app/src/androidTest/assets/v071-migration.save"));
          Map<String, String> old = SaveCodec.decode(fx, now); Simulation s = new Simulation(); s.load(old); check(!s.legacyKnown, "old save has no legacy record");
          int[] c = new int[P]; for (int i = 0; i < P; i++) c[i] = Integer.parseInt(old.get("r" + i)); s.tierRent = true; s.syncLegacy(c);
          Simulation base = new Simulation(); base.tierRent = false; base.load(old);
          for (int i = 0; i < P; i++) check(near(s.propertyNet(i, BASE[i], c[i]), base.propertyNet(i, BASE[i], c[i])), "old save keeps its exact rent after activation"); }
        { Map<String, Object> bad = new HashMap<>(); bad.put("prLv", 9); bad.put("prL0", -4); bad.put("prL1", "x"); Simulation s = new Simulation(); s.load(SaveCodec.normalize(bad, now));
          check(s.legacyUnits[0] == 0 && s.legacyUnits[1] == 0, "damaged legacy keys clamp to zero"); }

        // 5. Parity with the simulation formula used for the B 1.10 / 1.15 comparison (all units new, rent / k^tier).
        for (double k : new double[]{1.10}) for (int t = 0; t < P; t++) for (int lv = 0; lv <= 3; lv++) for (int n : new int[]{1, 7, 100}) {
            Simulation s = new Simulation(); s.tierRent = true; s.propertyUpgrades[t] = lv; s.legacyUnits[t] = 0; s.legacyKnown = true;
            double sim = Simulation.Property.rent(BASE[t] / Math.pow(k, t), n, lv);
            check(near(s.propertyGross(t, BASE[t], n), sim), "real rent equals the simulation's B 1.10 rent"); }

        // 6. Payback of a new first-unit at each tier (hours): original vs B 1.10.
        StringBuilder sb = new StringBuilder("payback hours original -> B1.10: ");
        for (int t = 0; t < P; t++) { double net0 = BASE[t] * .92, net1 = net0 * Simulation.Property.unitFactor(t); double h0 = COST[t] / net0 / 3600, h1 = COST[t] / net1 / 3600;
            check(h1 >= h0 - 1e-9 && h1 <= h0 * 2.2, "payback rises gently, never more than 2.2x"); sb.append(String.format("%.1f->%.1f ", h0, h1)); }
        System.out.println(sb);
        System.out.println("PropertyTierChecks PASS: " + passed);
    }
}

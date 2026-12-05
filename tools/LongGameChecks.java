package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;

/** Host checks for v0.9: long-game prices, construction timers, licences, shop catalog and their save keys. */
public class LongGameChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError("LongGameChecks: " + m); pass++; }
    public static void main(String[] a) {
        long now = 1_800_000_000_000L;
        // Prices: never cheaper than v0.8, resale on v0.8 prices, income rates untouched.
        for (int i = 0; i < 12; i++) {
            ok(GameContent.BUSINESS_COST[i] >= GameContent.BUSINESS_RESALE[i], "Cost not below v0.8 " + i);
            if (i > 0) ok(GameContent.BUSINESS_COST[i] / GameContent.BUSINESS_RATE[i] > GameContent.BUSINESS_COST[i - 1] / GameContent.BUSINESS_RATE[i - 1], "Each tier pays back slower " + i);
        }
        ok(GameContent.BUSINESS_RATE[0] == .5 && GameContent.BUSINESS_RATE[11] == 16000000, "Income rates unchanged");
        ok(Simulation.Business.saleValue(GameContent.BUSINESS_RESALE[11], 1, 0) == GameContent.BUSINESS_RESALE[11] * .7, "Resale uses v0.8 price");
        // Construction.
        ok(Construction.SECONDS.length == 12 && Construction.LICENCE_REP.length == 12, "One timer and licence per business");
        ok(Construction.seconds(0) <= 60 && Construction.seconds(11) == 86400, "Chai quick, EV plant a day");
        for (int i = 1; i < 12; i++) { ok(Construction.seconds(i) > Construction.seconds(i - 1), "Build time grows " + i); ok(Construction.licenceNeed(i) >= Construction.licenceNeed(i - 1), "Licence grows " + i); }
        ok(Construction.underConstruction(1, now + 1000, now) && !Construction.underConstruction(1, now, now) && !Construction.underConstruction(0, now + 1000, now), "Under construction");
        ok(Construction.remainingMs(1, now + 5000, now) == 5000 && Construction.remainingMs(0, now + 5000, now) == 0, "Remaining time");
        ok(Construction.speedUpMs(11) == 86400L * 1000 / 4 && Construction.speedUpMs(0) == 60_000L, "Video takes a quarter off, at least a minute");
        ok(Construction.afterVideo(now + 1000, 11, now) == now, "Video never sets the timer in the past");
        long until = now + Construction.seconds(11) * 1000; for (int v = 0; v < 4; v++) until = Construction.afterVideo(until, 11, now); ok(until == now, "Four videos finish any build");
        Construction.timeScale = 0; ok(Construction.buildMs(5) == 0, "Test scale"); Construction.timeScale = 1; ok(Construction.buildMs(5) == 7_200_000L, "Normal build time");
        // Licences.
        ok(Construction.licenceNeed(0) == 0 && Construction.licenceNeed(2) == 0 && Construction.licenceNeed(3) > 0, "First three businesses need no licence");
        ok(Construction.reputation(5, 3) == 11, "Hustle +1, tax on time +2");
        ok(!Construction.licensed(3, 0, 0, 2) && Construction.licensed(3, 0, 0, 3), "Licence at the threshold");
        ok(Construction.licensed(11, 1, 0, 0) && Construction.licensed(11, 0, 1, 0), "Owned or building keeps the licence (old saves)");
        Construction.licencesOn = false; ok(Construction.licensed(11, 0, 0, 0), "Test switch"); Construction.licencesOn = true;
        // Shop catalog.
        ok(Shop.IDS.length == Shop.TYPE.length && Shop.IDS.length == Shop.NAME.length && Shop.IDS.length == Shop.FALLBACK_PRICE.length && Shop.IDS.length == Shop.DESC.length && Shop.IDS.length == Shop.ICON.length, "Catalog arrays aligned");
        ok(Shop.IDS.length == 9 && Shop.type(Shop.PASS) == Shop.SUBSCRIPTION && Shop.type(Shop.INCOME_X2) == Shop.ONE_TIME && Shop.type(Shop.TIJORI_M) == Shop.CONSUMABLE && Shop.type(Shop.SKIPS) == Shop.CONSUMABLE, "Product types");
        for (String id : Shop.IDS) ok(id.matches("[a-z0-9_]+"), "Play product id format " + id);
        ok(Shop.cash(24, 30000, 0) == 30000 && Shop.cash(24, 30000, 100) == 8640000, "Tijori = hours of income, with a floor");
        ok(Shop.cash(4, 5000, Double.NaN) == 5000, "Bad income gives the floor");
        { java.util.Map<String,Object> old = new java.util.HashMap<>(); old.put("city", "2"); old.put("chapterClaimed", "2"); java.util.Map<String,String> m = SaveCodec.normalize(old, 0); ok("3".equals(m.get("city")) && "3".equals(m.get("chapterClaimed")), "Old 5-city saves map Bengaluru to the new index"); java.util.Map<String,Object> again = new java.util.HashMap<>(m); ok("3".equals(SaveCodec.normalize(again, 0).get("city")), "City migration runs only once"); }
        { java.util.Map<String,String> m = SaveCodec.normalize(new java.util.HashMap<String,Object>(), 0); boolean all = true; for (int i = 0; i < Simulation.PROPERTIES; i++) all &= m.get("r" + i) != null && m.get("pu" + i) != null; for (int i = 0; i < Simulation.BUSINESSES; i++) all &= m.get("b" + i) != null; ok(all, "Every property and business has a save slot"); }
        ok(Shop.festival(11, 22) == 4 && Shop.festival(10, 20) == -1 && Shop.festival(7, 1) == -1 && Shop.festival(4, 15) == 2 && Shop.festival(9, 1) == 8 && Shop.festival(12, 25) == 10 && Shop.festival(7, 15) == -1, "Festival seasons");
        // Save round trip of the new state and four hustle slots.
        Simulation s = new Simulation();
        s.building[4] = 2; s.buildUntil[4] = now + 3_600_000L; s.skips = 7; s.taxOnTime = 9; s.shopBoostUntil = now + 86_400_000L;
        s.hustle.slots = 4; int[] owned = new int[12]; double[] net = new double[12]; owned[0] = 1; net[0] = 5; s.hustle.refill(owned, net, now);
        ok(s.hustle.hasOffer(3), "Fourth hustle slot gets an offer");
        Map<String, Object> m = new HashMap<>(); s.save(m);
        Simulation t = new Simulation(); t.load(SaveCodec.normalize(m, now));
        ok(t.building[4] == 2 && t.buildUntil[4] == now + 3_600_000L && t.skips == 7 && t.taxOnTime == 9 && t.shopBoostUntil == now + 86_400_000L, "Construction and shop state saved");
        ok(t.hustle.hasOffer(3) && t.hustle.payout[3] == s.hustle.payout[3], "Fourth slot saved");
        t.hustle.slots = 3; t.hustle.refill(owned, net, now); ok(!t.hustle.hasOffer(3), "Offer in slot 4 cleared when the 4th slot goes away");
        Simulation old = new Simulation(); old.load(SaveCodec.normalize(new HashMap<>(), now));
        ok(old.skips == 0 && old.taxOnTime == 0 && old.building[0] == 0 && old.buildUntil[0] == 0, "Old saves start with nothing pending");
        System.out.println("LongGameChecks PASS: " + pass);
    }
}

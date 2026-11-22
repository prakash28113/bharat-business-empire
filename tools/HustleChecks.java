package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;

/** Host checks for the Hustles board and the Bharat Bank credit score / late-loan rules. */
public class HustleChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError("HustleChecks: " + m); pass++; }
    public static void main(String[] a) throws Exception {
        long now = 1_800_000_000_000L;
        int[] owned = new int[12]; double[] net = new double[12];
        Hustle h = new Hustle();
        h.refill(owned, net, now);
        for (int k = 0; k < Hustle.SLOTS; k++) ok(!h.hasOffer(k) && !h.active(k), "No shops, no hustles");
        owned[0] = 3; net[0] = 1.5; owned[3] = 1; net[3] = 50;
        h.refill(owned, net, now);
        for (int k = 0; k < Hustle.SLOTS; k++) {
            ok(h.hasOffer(k), "Offer in slot " + k);
            ok(owned[h.biz[k]] > 0, "Offer comes from an owned shop");
            double perJob = net[h.biz[k]] * h.minutes[k] * 60;
            ok(h.payout[k] >= Math.min(50, perJob) && h.payout[k] <= Math.max(50, perJob * .71) + 10, "Payout is 40-70% of the shop's income over the job: " + h.payout[k] + " vs " + perJob);
            ok(h.cost[k] >= 10 && h.cost[k] < h.payout[k], "Start-up cost below payout");
        }
        // Start needs cash; collect only when done; on-time collect pays in full plus reputation.
        ok(h.start(0, now, 0) < 0 || h.cost[0] <= 0, "Cannot start without cash");
        double c = h.start(0, now, 1e9); ok(c == h.cost[0] && h.active(0), "Start charges the cost");
        ok(h.collect(0, now + 1000, 0, .99) == null, "Not ready yet");
        double pay = h.payout[0]; long end = h.endsAt(0);
        Hustle.Result r = h.collect(0, end + 1000, 0, .99);
        ok(r != null && r.outcome == 0 && Math.abs(r.paid - Math.round(pay)) < 1, "On-time pays in full");
        ok(h.reputation == 1 && h.done == 1 && !h.active(0) && !h.hasOffer(0), "Reputation +1, slot freed");
        // Late collection pays 70%; spoiled pays 40% and gives no reputation.
        h.refill(owned, net, now); h.start(0, now, 1e9); pay = h.payout[0] * (1 + h.reputationBonus()); end = h.endsAt(0);
        r = h.collect(0, end + h.graceMs(0) + 60_000, 0, .99); ok(r.outcome == 1 && Math.abs(r.paid - Math.round(pay * .7)) < 1, "Late pays 70%");
        h.refill(owned, net, now); h.start(0, now, 1e9); pay = h.payout[0] * (1 + h.reputationBonus()); end = h.endsAt(0); int rep = h.reputation;
        r = h.collect(0, end + 1, 0, 0.0); ok(r.outcome == 2 && Math.abs(r.paid - Math.round(pay * .4)) < 1 && h.reputation == rep, "Spoiled pays 40%, no reputation");
        ok(Hustle.risk(0) == .10 && Hustle.risk(25) < Hustle.risk(0) && Hustle.risk(200) == Hustle.RISK_MIN, "Upgrades lower the risk to a 2% floor");
        // Active jobs survive refills; expired offers are replaced.
        h.refill(owned, net, now); h.start(1, now, 1e9); long st = h.startedAt[1]; h.refill(owned, net, now + Hustle.OFFER_LIFE_MS * 3);
        ok(h.active(1) && h.startedAt[1] == st, "Refill never touches an active job");
        long offered = h.offeredAt[2]; h.refill(owned, net, now + Hustle.OFFER_LIFE_MS * 3); ok(h.offeredAt[2] != offered || h.hasOffer(2), "Expired offer refreshed");
        // Save round trip through the codec.
        Map<String, Object> state = new HashMap<>(); h.write(state);
        Hustle back = new Hustle(); back.read(SaveCodec.normalize(state, now));
        for (int k = 0; k < Hustle.SLOTS; k++) ok(back.biz[k] == h.biz[k] && back.minutes[k] == h.minutes[k] && back.startedAt[k] == h.startedAt[k] && back.payout[k] == h.payout[k] && back.cost[k] == h.cost[k], "Round trip slot " + k);
        ok(back.reputation == h.reputation && back.done == h.done && back.seed == h.seed, "Round trip counters");

        // Credit score and overdue loans.
        Simulation s = new Simulation();
        ok(s.creditScore == 650 && Math.abs(s.creditLimit(10000, 1) - 10000 * Simulation.Bank.creditShare(650)) < 1e-9, "Start score 650");
        ok(Simulation.Bank.creditShare(300) == .3 && Math.abs(Simulation.Bank.creditShare(900) - .7) < 1e-12, "Share 30%..70%");
        ok(s.borrow(5000, 20000, 1), "Borrow within limit");
        s.repay(5000, 1e9); ok(s.debt == 0 && s.creditScore == 680, "On-time repayment +30");
        ok(s.borrow(5000, 20000, 1), "Borrow again");
        s.accrue(28800); s.accrue(28800); s.accrue(28800 + 60);   // past the 24 h term
        ok(s.loanLate == 1 && s.creditScore == 620, "Late: score -60");
        ok(s.debt > 5000 * 1.05, "Late fee 5% plus interest: " + s.debt);
        double before = s.debt; s.accrue(3600); double lateGrowth = s.debt - before;
        ok(lateGrowth > before * .06 / 24 * .99, "Late interest 6% a day");
        double taken = s.garnish(1000); ok(Math.abs(taken - 500) < 1e-9, "Bank takes half of income while overdue");
        ok(s.garnish(-5) == 0, "Nothing taken from losses");
        s.repay(s.debt, 1e9); ok(s.debt == 0 && s.loanLate == 0 && s.creditScore == 620, "Clearing a late loan gives no bonus");
        Map<String, Object> m = new HashMap<>(); s.save(m); Simulation t = new Simulation(); t.load(SaveCodec.normalize(m, now)); ok(t.creditScore == 620 && t.loanLate == 0, "Score saved");
        System.out.println("HustleChecks PASS: " + pass);
    }
}

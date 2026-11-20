package in.bharatempire.game;

/** Host checks for the deterministic 24/7 market. */
public class Market24Checks {
    static int pass;
    static void ok(boolean condition, String message) { if (!condition) throw new AssertionError(message); pass++; }

    public static void main(String[] args) {
        double[] base = GameContent.STOCK_BASE;
        long now = 1795150000000L; // 20 Nov 2026
        long t0 = System.nanoTime();
        Market24 a = new Market24(base); a.advanceTo(now);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        ok(ms < 3000, "Full history from epoch computes quickly on host: " + ms + " ms");

        // Determinism: same time → same prices, regardless of how we got there.
        Market24 b = new Market24(base);
        for (long t = Market24.EPOCH; t < now; t += 7 * 86_400_000L) b.advanceTo(t);
        b.advanceTo(now);
        for (int i = 0; i < base.length; i++) {
            ok(a.livePrice(i, now) == b.livePrice(i, now), "Deterministic price " + i);
            ok(a.closeStepsAgo(i, 100) == b.closeStepsAgo(i, 100), "Deterministic history " + i);
        }
        // Offline catch-up: a fresh market at a later time equals continuing the old one.
        long later = now + 3 * 3_600_000L + 123_456;
        Market24 c = new Market24(base); c.advanceTo(later); a.advanceTo(later);
        for (int i = 0; i < base.length; i++) ok(a.livePrice(i, later) == c.livePrice(i, later), "Offline catch-up exact " + i);

        // Bounds, finiteness and movement.
        int moved = 0;
        for (int i = 0; i < base.length; i++) {
            double p = a.livePrice(i, later);
            ok(Double.isFinite(p) && p >= base[i] * .25 && p <= base[i] * 4, "Price within clamp " + i + " = " + p);
            double[][] day = a.series(i, Market24.RANGE_1D, 400);
            ok(day[0].length == Market24.FINE, "1D series has 288 five-minute closes");
            for (int k = 1; k < day[1].length; k++) ok(day[1][k] - day[1][k - 1] == Market24.STEP, "1D timestamps contiguous");
            double[] r = a.range24h(i);
            ok(r[0] <= r[1] && r[0] > 0, "24h range ordered");
            if (Math.abs(a.change24h(i, later)) > 0) moved++;
            double[][] all = a.series(i, Market24.RANGE_ALL, 120);
            ok(all[0].length <= 120 && all[0].length > 100, "ALL series downsampled to <=120");
            double[][] yr = a.series(i, Market24.RANGE_1Y, 1000);
            ok(yr[0].length > 300, "1Y daily series available: " + yr[0].length);
            ok(a.series(i, Market24.RANGE_1W, 1000)[0].length == 168, "1W hourly series has 168 points");
        }
        ok(moved >= 6, "Most stocks moved over 24h");
        // Live interpolation: price changes within a 5-minute step.
        long stepStart = Market24.timeOf(Market24.stepAt(later));
        ok(a.livePrice(0, stepStart + 10_000) != a.livePrice(0, stepStart + 250_000) || a.livePrice(1, stepStart + 10_000) != a.livePrice(1, stepStart + 250_000), "Live quote moves within a step");
        // Volatility sanity over a year of daily closes.
        double[] closes = a.series(0, Market24.RANGE_1Y, 1000)[0];
        double sum = 0, sq = 0; int k = 0;
        for (int d = 1; d < closes.length; d++) { double r = Math.log(closes[d] / closes[d - 1]); sum += r; sq += r * r; k++; }
        double sd = Math.sqrt(sq / k - (sum / k) * (sum / k));
        ok(sd > 0.01 && sd < 0.08, "Daily volatility plausible: " + sd);
        // Index and candles.
        double idx = a.liveIndex(later);
        ok(idx > 6000 && idx < 96000, "Index plausible: " + idx);
        double[][] candles = Market24.candles(a.series(0, Market24.RANGE_1D, 400)[0], 24);
        ok(candles.length == 24, "24 candles from 1D");
        for (double[] cd : candles) ok(cd[1] >= Math.max(cd[0], cd[3]) && cd[2] <= Math.min(cd[0], cd[3]), "Candle high/low bound open/close");
        // Events are scheduled deterministically and only inside their window.
        int rallies = 0, crashes = 0;
        for (long day = 0; day < 365; day++) { long[] e = Market24.eventForDay(day, 8); if (e[0] == Market24.EVENT_RALLY) rallies++; if (e[0] == Market24.EVENT_CRASH) crashes++; }
        ok(rallies > 10 && rallies < 60 && crashes > 5 && crashes < 45, "Event frequency rallies=" + rallies + " crashes=" + crashes);
        long[] e = Market24.eventForDay(10, 8);
        ok(Market24.eventAt(e[2] - 1, 8)[0] == Market24.EVENT_NONE, "No event before window");
        ok(Market24.eventAt(e[2] + Market24.EVENT_STEPS, 8)[0] == Market24.EVENT_NONE, "No event after window");
        System.out.println("Market24Checks PASS: " + pass + " (history " + ms + " ms)");
    }
}

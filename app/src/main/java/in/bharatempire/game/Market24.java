package in.bharatempire.game;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic 24/7 fictional stock market.
 *
 * Every price is a pure function of wall-clock time: a mean-reverting random walk in 5-minute
 * steps from a fixed epoch, driven by a seeded hash. The market therefore keeps moving while the
 * app is closed, offline catch-up is exact, and 1D/1W/1M/1Y/ALL history is recomputed instead of
 * stored (no save keys). Player trades never move prices. All companies and events are fictional.
 */
final class Market24 {
    static final long EPOCH = 1767225600000L;          // 2026-01-01T00:00:00Z
    static final long STEP = 300_000L;                 // 5 minutes
    static final int STEPS_PER_DAY = 288, FINE = STEPS_PER_DAY, HOURLY = 24 * 30;
    static final long SEED = 0x5EED_BBE0_2026L;
    static final int RANGE_1D = 0, RANGE_1W = 1, RANGE_1M = 2, RANGE_1Y = 3, RANGE_ALL = 4;
    static final double INDEX_SCALE = 24000;

    // Model parameters (per 5-minute step).
    static final double THETA = 0.0003, SIGMA = 0.0021, MARKET_THETA = 0.00025, MARKET_SIGMA = 0.0010;
    static final int EVENT_STEPS = 36;                 // 3 hours
    static final int EVENT_NONE = 0, EVENT_RALLY = 1, EVENT_CRASH = 2;

    final double[] base;
    final int n;
    private long step = -1;                            // last committed step index
    private final double[] x;
    private double y;
    // History of closes (stock i in 0..n-1, index at n).
    private final float[][] fine, hourly;
    private final List<float[]> daily = new ArrayList<>();
    private int fineCount, hourlyCount;

    Market24(double[] base) {
        this.base = base.clone(); n = base.length; x = new double[n];
        fine = new float[n + 1][FINE]; hourly = new float[n + 1][HOURLY];
    }

    static long stepAt(long millis) { return Math.max(0, (millis - EPOCH) / STEP); }
    static long timeOf(long stepIndex) { return EPOCH + stepIndex * STEP; }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L; z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL; return z ^ (z >>> 31);
    }
    private static double uniform(long a, long b) { return ((mix(SEED ^ mix(a * 0x9E3779B97F4A7C15L + b)) >>> 11) + 0.5) * 0x1.0p-53; }
    /** Standard normal from two seeded uniforms (Box-Muller). */
    static double gauss(int series, long stepIndex) {
        double u1 = uniform(series * 2L + 1, stepIndex), u2 = uniform(series * 2L + 2, stepIndex);
        return Math.sqrt(-2 * Math.log(u1)) * Math.cos(2 * Math.PI * u2);
    }

    /** Daily scheduled event: {type, affected stock (rally), first step}. About 1 in 12 days each. */
    static long[] eventForDay(long day, int stocks) {
        double roll = uniform(901, day);
        long start = day * STEPS_PER_DAY + 96 + (long) (uniform(902, day) * 120);   // 08:00–18:00 UTC window
        if (roll < 0.08) return new long[]{EVENT_RALLY, (long) (uniform(903, day) * stocks), start};
        if (roll < 0.14) return new long[]{EVENT_CRASH, -1, start};
        return new long[]{EVENT_NONE, -1, start};
    }
    static long[] eventAt(long stepIndex, int stocks) {
        long[] e = eventForDay(stepIndex / STEPS_PER_DAY, stocks);
        if (e[0] == EVENT_NONE || stepIndex < e[2] || stepIndex >= e[2] + EVENT_STEPS) return new long[]{EVENT_NONE, -1, e[2]};
        return e;
    }

    /** Random-series ids are pinned so adding companies never changes existing prices:
     *  the market factor keeps id 8 (where it sat with the original 8 stocks); stocks 8+ skip it. */
    static final int MARKET_SERIES = 8;
    static int stockSeries(int i) { return i < MARKET_SERIES ? i : i + 1; }

    private void evolve(long s, double[] xs, double[] ys) {
        long[] event = eventAt(s, n);
        double shock = event[0] == EVENT_CRASH ? -0.0011 : 0;
        ys[0] = ys[0] * (1 - MARKET_THETA) + MARKET_SIGMA * gauss(MARKET_SERIES, s) + shock;
        for (int i = 0; i < n; i++) {
            double kick = event[0] == EVENT_RALLY && event[1] == i ? 0.0016 : 0;
            xs[i] = xs[i] * (1 - THETA) + SIGMA * gauss(stockSeries(i), s) + kick;
        }
    }

    private double priceOf(int i, double xi, double yi) {
        double beta = 0.6 + 0.1 * (i % 5);
        return Economy.stock(base[i] * Math.exp(xi + beta * yi), base[i]);
    }
    private double indexOf(double[] xs, double yi) {
        double sum = 0; for (int i = 0; i < n; i++) sum += priceOf(i, xs[i], yi) / base[i];
        return INDEX_SCALE * sum / n;
    }

    /** Commits all whole steps up to {@code millis}. Cheap when called repeatedly. Records the exact state at the
     *  start of the day eight days back, so callers can cache it and skip most of the replay next launch. */
    synchronized void advanceTo(long millis) {
        long target = stepAt(millis);
        if (target <= step) return;
        long mark = (target / STEPS_PER_DAY - CHECKPOINT_DAYS) * STEPS_PER_DAY;
        if (mark >= 0 && step == mark) captureCheckpoint();
        double[] ys = {y};
        while (step < target) {
            step++;
            evolve(step, x, ys);
            y = ys[0];
            record();
            if (step == mark) captureCheckpoint();
        }
    }

    static final int CHECKPOINT_DAYS = 8;
    private long ckptStep = -1; private double[] ckptX; private double ckptY;
    private void captureCheckpoint() { ckptStep = step; ckptX = x.clone(); ckptY = y; }
    synchronized long checkpointStep() { return ckptStep; }
    synchronized double[] checkpointX() { return ckptX == null ? null : ckptX.clone(); }
    synchronized double checkpointY() { return ckptY; }
    /** Resumes from a cached state (committed step, stock states, market state). History restarts from there. */
    synchronized void restore(long atStep, double[] xs, double ys) {
        if (xs == null || xs.length != n || atStep < 0 || atStep < step) return;
        step = atStep; System.arraycopy(xs, 0, x, 0, n); y = ys;
        fineCount = 0; hourlyCount = 0; daily.clear();
        captureCheckpoint();
    }

    private void record() {
        int slot = (int) (step % FINE);
        for (int i = 0; i < n; i++) fine[i][slot] = (float) priceOf(i, x[i], y);
        fine[n][slot] = (float) indexOf(x, y);
        fineCount = (int) Math.min(FINE, fineCount + 1);
        if (step % 12 == 0) {
            int h = (int) ((step / 12) % HOURLY);
            for (int k = 0; k <= n; k++) hourly[k][h] = fine[k][slot];
            hourlyCount = Math.min(HOURLY, hourlyCount + 1);
        }
        if (step % STEPS_PER_DAY == 0) {
            float[] d = new float[n + 1];
            for (int k = 0; k <= n; k++) d[k] = fine[k][slot];
            daily.add(d);
        }
    }

    long currentStep() { return step; }

    /** Live price: interpolates toward the next step close, so quotes move between 5-minute steps. */
    synchronized double livePrice(int i, long millis) {
        advanceTo(millis);
        double now = priceOf(i, x[i], y);
        double[] xs = x.clone(), ys = {y};
        evolve(step + 1, xs, ys);
        double next = priceOf(i, xs[i], ys[0]);
        double frac = Math.max(0, Math.min(1, (millis - timeOf(step)) / (double) STEP));
        return Economy.stock(Math.round((now + (next - now) * frac) * 100) / 100.0, base[i]);
    }
    synchronized double liveIndex(long millis) {
        double sum = 0; for (int i = 0; i < n; i++) sum += livePrice(i, millis) / base[i];
        return INDEX_SCALE * sum / n;
    }

    /** Close {@code back} steps ago (0 = latest committed). Series n is the index. */
    synchronized double closeStepsAgo(int series, int back) {
        int b = Math.min(back, Math.max(0, fineCount - 1));
        return fine[series][(int) (((step - b) % FINE + FINE) % FINE)];
    }
    double change24h(int series, long millis) {
        double live = series == n ? liveIndex(millis) : livePrice(series, millis);
        return live - closeStepsAgo(series, FINE - 1);
    }
    synchronized double[] range24h(int series) {
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (int b = 0; b < fineCount; b++) { double v = closeStepsAgo(series, b); lo = Math.min(lo, v); hi = Math.max(hi, v); }
        return new double[]{lo, hi};
    }

    /** Chart series {values, epochMillis} oldest first, at most {@code maxPoints} points. */
    synchronized double[][] series(int s, int range, int maxPoints) {
        double[] values; long[] times;
        if (range == RANGE_1D) {
            int count = fineCount; values = new double[count]; times = new long[count];
            for (int k = 0; k < count; k++) { int back = count - 1 - k; values[k] = closeStepsAgo(s, back); times[k] = timeOf(step - back); }
        } else if (range == RANGE_1W || range == RANGE_1M) {
            int want = range == RANGE_1W ? 24 * 7 : HOURLY, count = Math.min(want, hourlyCount);
            long lastHour = step / 12; values = new double[count]; times = new long[count];
            for (int k = 0; k < count; k++) { long h = lastHour - (count - 1 - k); values[k] = hourly[s][(int) (h % HOURLY)]; times[k] = timeOf(h * 12); }
        } else {
            int count = range == RANGE_1Y ? Math.min(365, daily.size()) : daily.size(), start = daily.size() - count;
            values = new double[count]; times = new long[count];
            long firstDay = step / STEPS_PER_DAY - (daily.size() - 1);
            for (int k = 0; k < count; k++) { values[k] = daily.get(start + k)[s]; times[k] = timeOf((firstDay + start + k) * STEPS_PER_DAY); }
        }
        return downsample(values, times, maxPoints);
    }

    static double[][] downsample(double[] values, long[] times, int maxPoints) {
        int count = values.length;
        if (count <= maxPoints || maxPoints < 2) {
            double[] t = new double[count]; for (int k = 0; k < count; k++) t[k] = times[k];
            return new double[][]{values, t};
        }
        double[] v = new double[maxPoints], t = new double[maxPoints];
        for (int k = 0; k < maxPoints; k++) { int idx = (int) Math.round(k * (count - 1) / (double) (maxPoints - 1)); v[k] = values[idx]; t[k] = times[idx]; }
        return new double[][]{v, t};
    }

    /** OHLC candles from a close series, grouping {@code per} closes; rows are {open, high, low, close}. */
    static double[][] candles(double[] closes, int candleCount) {
        if (closes.length < 2 || candleCount < 1) return new double[0][];
        int per = Math.max(1, (closes.length - 1) / candleCount), count = Math.min(candleCount, (closes.length - 1) / per);
        double[][] out = new double[count][4];
        int first = closes.length - 1 - count * per;
        for (int c = 0; c < count; c++) {
            int from = first + c * per; double open = closes[from], hi = open, lo = open, close = open;
            for (int k = from + 1; k <= from + per; k++) { close = closes[k]; hi = Math.max(hi, close); lo = Math.min(lo, close); }
            out[c] = new double[]{open, hi, lo, close};
        }
        return out;
    }

    /** Current scheduled event (EVENT_NONE when quiet) and its affected stock. */
    long[] eventNow(long millis) { return eventAt(stepAt(millis), n); }
}

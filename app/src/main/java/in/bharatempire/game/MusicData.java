package in.bharatempire.game;

import java.util.Random;

/**
 * Original background audio, synthesized (no third-party assets).
 * Music: tanpura-style drone (Sa–Pa) with a slow bansuri-style melody in Raag Bhupali
 * (Sa Re Ga Pa Dha), 72 BPM, 24 s seamless loop. Ambience: soft city hum with distant
 * auto horns, 16 s seamless loop. Both are kept quiet by design.
 */
final class MusicData {
    static final int RATE = 22050;
    static final double MUSIC_SECONDS = 24, AMBIENCE_SECONDS = 24;
    private MusicData() {}

    static short[] music() {
        int n = (int) (RATE * MUSIC_SECONDS);
        double[] out = new double[n];
        double sa = 130.81, beat = 60.0 / 72;
        // Tanpura: Pa, Sa', Sa', Sa plucked in a 4-beat cycle, with rich harmonics and long decay.
        double[] pluck = {sa * 1.5, sa * 2, sa * 2, sa};
        for (double t0 = 0; t0 < MUSIC_SECONDS; t0 += beat) {
            int k = (int) Math.round(t0 / beat) % 4; double f = pluck[k];
            int s0 = (int) (t0 * RATE);
            for (int i = 0; i < RATE * 4 && s0 + i < n + RATE * 4; i++) {
                double t = i / (double) RATE, env = Math.exp(-t * .9) * Math.min(1, t / .01);
                double v = 0;
                for (int h = 1; h <= 6; h++) v += Math.sin(2 * Math.PI * f * h * t + h * .3) / (h * 1.4);
                out[(s0 + i) % n] += v * env * .07;   // wraps so the loop seam is continuous
            }
        }
        // Bansuri melody: Bhupali swaras (Sa Re Ga Pa Dha Sa') in two 8-beat phrases repeated.
        double[] scale = {1, 9 / 8.0, 5 / 4.0, 3 / 2.0, 5 / 3.0, 2};
        int[] phrase = {0, 1, 2, 3, 4, 3, 2, 1, 2, 3, 4, 5, 4, 2, 1, 0};
        double[] lengths = {1, 1, 1, 1, 2, 1, 1, 2, 1, 1, 1, 1, 2, 1, 1, 3};
        double t0 = beat * 2;
        for (int rep = 0; rep < 2; rep++) {
            for (int p = 0; p < phrase.length; p++) {
                double f = sa * 2 * scale[phrase[p]], dur = lengths[p] * beat;
                int s0 = (int) (t0 * RATE);
                for (int i = 0; i < dur * RATE * 1.15; i++) {
                    double t = i / (double) RATE, env = Math.min(1, t / .08) * Math.exp(-Math.max(0, t - dur * .7) * 4);
                    double vib = 1 + .004 * Math.sin(2 * Math.PI * 5.2 * t) * Math.min(1, t / .3);
                    double v = Math.sin(2 * Math.PI * f * vib * t) + .18 * Math.sin(4 * Math.PI * f * vib * t);
                    out[(s0 + i) % n] += v * env * .11;
                }
                t0 += dur;
            }
            t0 += beat * 2;
            if (t0 > MUSIC_SECONDS - beat * 2) break;
        }
        return toPcm(out, .6);
    }

    /** Gully street ambience: soft crowd murmur, sparrows, a cycle bell, a distant auto horn, chai glasses and a far temple bell.
     *  No hiss or rumble; every event wraps so the loop is seamless. */
    static short[] ambience() {
        int n = (int) (RATE * AMBIENCE_SECONDS), fade = RATE;
        double[] raw = new double[n + fade];
        Random r = new Random(11);
        // Crowd murmur: band-limited noise shaped by several overlapping "voices" talking at syllable rate.
        double lp1 = 0, lp2 = 0;
        double[] vf = {4.1, 5.3, 3.7, 4.8, 6.1}, vp = new double[5]; for (int k = 0; k < 5; k++) vp[k] = r.nextDouble() * 6.28;
        for (int i = 0; i < raw.length; i++) {
            double w = r.nextDouble() - .5;
            lp1 += (w - lp1) * .33; lp2 += (w - lp2) * .06;
            double band = lp1 - lp2, t = i / (double) RATE, voices = 0;
            for (int k = 0; k < 5; k++) { double talk = Math.max(0, Math.sin(2 * Math.PI * vf[k] * t + vp[k])); double phrase = .5 + .5 * Math.sin(2 * Math.PI * t / (3.3 + k) + k); voices += talk * talk * phrase; }
            raw[i] = band * (.35 + .25 * voices);
        }
        double[] out = new double[n];
        for (int i = 0; i < n; i++) out[i] = i < fade ? raw[i] * (i / (double) fade) + raw[n + i] * (1 - i / (double) fade) : raw[i];
        double bed = 0; for (double v : out) bed = Math.max(bed, Math.abs(v)); for (int i = 0; i < n; i++) out[i] *= .22 / bed;
        // Sparrows: quick falling chirps in little groups.
        for (double t0 : new double[]{1.2, 6.8, 11.5, 17.9, 21.4}) for (int c = 0; c < 3; c++) {
            double f0 = 3600 + r.nextDouble() * 900, len = .07; int s0 = (int) ((t0 + c * .13) * RATE);
            for (int i = 0; i < RATE * len; i++) { double t = i / (double) RATE, f = f0 - 1400 * t / len, env = Math.sin(Math.PI * t / len); out[(s0 + i) % n] += Math.sin(2 * Math.PI * f * t) * env * env * .06; }
        }
        // Cycle bell: two bright dings.
        for (double t0 : new double[]{4.4, 15.2}) for (int d = 0; d < 2; d++) { int s0 = (int) ((t0 + d * .18) * RATE);
            for (int i = 0; i < RATE * .9; i++) { double t = i / (double) RATE, env = Math.exp(-t * 6); out[(s0 + i) % n] += (Math.sin(2 * Math.PI * 2350 * t) + .5 * Math.sin(2 * Math.PI * 5580 * t)) * env * .07; } }
        // Distant auto-rickshaw squeeze horn: soft and nasal, two pips.
        for (double t0 : new double[]{9.3, 19.6}) for (int pip = 0; pip < 2; pip++) { int s0 = (int) ((t0 + pip * .2) * RATE);
            for (int i = 0; i < RATE * .13; i++) { double t = i / (double) RATE, env = Math.sin(Math.PI * t / .13), v = 0; for (int h = 1; h <= 5; h++) v += Math.sin(2 * Math.PI * 410 * h * t) / h; out[(s0 + i) % n] += v * env * .035; } }
        // Chai glasses clinking at the stall.
        for (double t0 : new double[]{2.9, 8.1, 13.4, 20.7}) { int s0 = (int) (t0 * RATE);
            for (int i = 0; i < RATE * .25; i++) { double t = i / (double) RATE, env = Math.exp(-t * 22); out[(s0 + i) % n] += (Math.sin(2 * Math.PI * 3150 * t) + .6 * Math.sin(2 * Math.PI * 4720 * t)) * env * .05; } }
        // Far temple bell, once per loop.
        { int s0 = (int) (12.2 * RATE);
            for (int i = 0; i < RATE * 3.5; i++) { double t = i / (double) RATE, env = Math.exp(-t * 1.3); out[(s0 + i) % n] += (Math.sin(2 * Math.PI * 660 * t) + .4 * Math.sin(2 * Math.PI * 1590 * t) + .2 * Math.sin(2 * Math.PI * 2710 * t)) * env * .045; } }
        return toPcm(out, .45);
    }

    /** Normalises to the given peak and converts to 16-bit PCM. */
    static short[] toPcm(double[] x, double peak) {
        double m = 1e-9; for (double v : x) m = Math.max(m, Math.abs(v));
        short[] pcm = new short[x.length];
        for (int i = 0; i < x.length; i++) pcm[i] = (short) Math.round(x[i] / m * peak * 32767);
        return pcm;
    }
}

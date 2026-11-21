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
    static final double MUSIC_SECONDS = 24, AMBIENCE_SECONDS = 16;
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

    static short[] ambience() {
        int n = (int) (RATE * AMBIENCE_SECONDS);
        int fade = RATE / 2;
        double[] raw = new double[n + fade];
        Random r = new Random(7);
        double brown = 0;
        for (int i = 0; i < raw.length; i++) {
            brown = brown * .995 + (r.nextDouble() - .5) * .08;
            double t = i / (double) RATE, swell = .75 + .25 * Math.sin(2 * Math.PI * t / AMBIENCE_SECONDS * 2);
            raw[i] = brown * swell * .9;
        }
        // Seamless loop: blend the start with the noise that would follow the end.
        double[] out = new double[n];
        for (int i = 0; i < n; i++) out[i] = i < fade ? raw[i] * (i / (double) fade) + raw[n + i] * (1 - i / (double) fade) : raw[i];
        // Distant auto-rickshaw horns: two short pips.
        double[] at = {2.3, 7.9, 12.6};
        for (double t0 : at) for (int pip = 0; pip < 2; pip++) {
            int s0 = (int) ((t0 + pip * .22) * RATE);
            for (int i = 0; i < RATE * .14; i++) {
                double t = i / (double) RATE, env = Math.sin(Math.PI * t / .14);
                double v = Math.signum(Math.sin(2 * Math.PI * 520 * t)) * .5 + Math.sin(2 * Math.PI * 780 * t) * .5;
                out[(s0 + i) % n] += v * env * .05;
            }
        }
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

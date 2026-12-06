package in.bharatempire.game;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** Pure-Java sound synthesis for Sfx (host-testable). */
final class SfxData {
    static final int RATE = 22050;
    private SfxData() {}
    /** Notes played back to back with a fast attack and exponential decay, plus a soft octave harmonic. */
    static short[] tones(double[] freqs, double noteSeconds, double volume) {
        int per = (int) (RATE * noteSeconds), n = per * freqs.length;
        short[] pcm = new short[n];
        for (int k = 0; k < freqs.length; k++) for (int i = 0; i < per; i++) {
            double t = i / (double) RATE, env = Math.min(1, i / (RATE * .004)) * Math.exp(-t * 5 / noteSeconds * (k == freqs.length - 1 ? .6 : 1));
            double v = Math.sin(2 * Math.PI * freqs[k] * t) * .8 + Math.sin(4 * Math.PI * freqs[k] * t) * .2;
            pcm[k * per + i] = (short) Math.round(Math.max(-1, Math.min(1, v * env * volume)) * 32767);
        }
        return pcm;
    }

    /** 16-bit mono PCM WAV. */
    static byte[] wav(short[] pcm) {
        int data = pcm.length * 2; byte[] b = new byte[44 + data];
        String[] tags = {"RIFF", "WAVE", "fmt ", "data"}; int[] at = {0, 8, 12, 36};
        for (int t = 0; t < 4; t++) for (int c = 0; c < 4; c++) b[at[t] + c] = (byte) tags[t].charAt(c);
        le(b, 4, 36 + data, 4); le(b, 16, 16, 4); le(b, 20, 1, 2); le(b, 22, 1, 2); le(b, 24, RATE, 4); le(b, 28, RATE * 2, 4); le(b, 32, 2, 2); le(b, 34, 16, 2); le(b, 40, data, 4);
        for (int i = 0; i < pcm.length; i++) { b[44 + 2 * i] = (byte) pcm[i]; b[45 + 2 * i] = (byte) (pcm[i] >> 8); }
        return b;
    }
    private static void le(byte[] b, int at, int v, int n) { for (int i = 0; i < n; i++) b[at + i] = (byte) (v >> (8 * i)); }
    static void writeWavAt(File f, short[] pcm, int rate) throws IOException { byte[] b = wav(pcm); le(b, 24, rate, 4); le(b, 28, rate * 2, 4); try (FileOutputStream o = new FileOutputStream(f)) { o.write(b); } }
    static void writeWav(File f, short[] pcm) throws IOException { try (FileOutputStream o = new FileOutputStream(f)) { o.write(wav(pcm)); } }
}

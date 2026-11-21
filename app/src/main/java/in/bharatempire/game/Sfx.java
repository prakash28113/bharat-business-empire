package in.bharatempire.game;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/** Tiny synthesized sound effects (no audio assets): coin, buy and fanfare. */
final class Sfx {
    static final int COIN = 0, BUY = 1, FANFARE = 2;
    private static final int RATE = 22050;
    private static AudioTrack[] tracks;
    static boolean enabled = true;
    private Sfx() {}

    static void init() {
        if (tracks != null) return;
        tracks = new AudioTrack[3];
        try {
            tracks[COIN] = track(tones(new double[]{1318.5, 1760}, .055, .30));
            tracks[BUY] = track(tones(new double[]{1046.5, 1318.5, 1568}, .05, .28));
            tracks[FANFARE] = track(tones(new double[]{523.3, 659.3, 784, 1046.5}, .11, .30));
        } catch (RuntimeException e) { tracks = null; }
    }

    static void play(int id) {
        if (!enabled || tracks == null || id < 0 || id >= tracks.length || tracks[id] == null) return;
        try { AudioTrack t = tracks[id]; t.pause(); t.stop(); t.reloadStaticData(); t.play(); } catch (RuntimeException ignored) {}
    }

    static void release() {
        if (tracks == null) return;
        for (AudioTrack t : tracks) if (t != null) try { t.release(); } catch (RuntimeException ignored) {}
        tracks = null;
    }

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

    private static AudioTrack track(short[] pcm) {
        AudioTrack t = new AudioTrack.Builder()
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(pcm.length * 2).setTransferMode(AudioTrack.MODE_STATIC).build();
        t.write(pcm, 0, pcm.length);
        return t;
    }
}

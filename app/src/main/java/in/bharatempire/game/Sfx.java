package in.bharatempire.game;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.io.File;
import java.io.IOException;

/** Tiny synthesized sound effects (no audio assets): coin, buy and fanfare. SoundPool playback never blocks the UI thread. */
final class Sfx {
    static final int COIN = 0, BUY = 1, FANFARE = 2, TAX = 3, CLOSE = 4, RESTORE = 5;
    private static SoundPool pool;
    private static final int[] ids = {0, 0, 0, 0, 0, 0};
    private static final boolean[] loaded = new boolean[6];
    private static android.media.AudioManager audio;
    static volatile boolean enabled = true;
    private Sfx() {}

    static void init(Context context) {
        if (pool != null) return;
        try {
            pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        } catch (RuntimeException e) { pool = null; return; }
        final SoundPool p = pool;
        p.setOnLoadCompleteListener((sp, sampleId, status) -> { for (int i = 0; i < ids.length; i++) if (ids[i] == sampleId && status == 0) loaded[i] = true; });
        audio = (android.media.AudioManager) context.getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
        final File dir = context.getApplicationContext().getCacheDir();
        new Thread(() -> {
            short[][] pcm = {SfxData.tones(new double[]{1318.5, 1760}, .055, .30), SfxData.tones(new double[]{1046.5, 1318.5, 1568}, .05, .28), SfxData.tones(new double[]{523.3, 659.3, 784, 1046.5}, .11, .30),
                    SfxData.tones(new double[]{392, 329.6}, .13, .26), SfxData.tones(new double[]{523.3, 392, 261.6}, .11, .26), SfxData.tones(new double[]{392, 523.3, 659.3, 784}, .08, .28)};
            for (int i = 0; i < pcm.length; i++) {
                try { File f = new File(dir, "sfx" + i + ".wav"); SfxData.writeWav(f, pcm[i]); ids[i] = p.load(f.getAbsolutePath(), 1); } catch (IOException | RuntimeException ignored) {}
            }
        }, "sfx-init").start();
    }

    static void play(int id) {
        SoundPool p = pool;
        if (!enabled || p == null || id < 0 || id >= ids.length || !loaded[id]) return;
        try { if (audio != null && audio.getRingerMode() != android.media.AudioManager.RINGER_MODE_NORMAL) return; } catch (RuntimeException ignored) {}
        try { p.play(ids[id], 1f, 1f, 1, 0, 1f); } catch (RuntimeException ignored) {}
    }

    static void release() {
        SoundPool p = pool; pool = null;
        for (int i = 0; i < loaded.length; i++) loaded[i] = false;
        if (p != null) try { p.release(); } catch (RuntimeException ignored) {}
    }

}

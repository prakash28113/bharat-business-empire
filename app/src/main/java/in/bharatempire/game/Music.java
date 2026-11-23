package in.bharatempire.game;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import java.io.File;

/** Optional background music and city ambience: off by default, quiet, paused in the background and on silent. */
final class Music {
    static volatile boolean musicOn, ambienceOn;
    private static MediaPlayer music, ambience;
    private static boolean resumed, prepared;
    private static AudioManager audio;
    private static Object focusRequest;
    private Music() {}

    static void init(Context context, boolean wantMusic, boolean wantAmbience) {
        musicOn = wantMusic; ambienceOn = wantAmbience;
        audio = (AudioManager) context.getApplicationContext().getSystemService(Context.AUDIO_SERVICE);
        if (prepared || !(wantMusic || wantAmbience)) return;
        prepared = true;
        final File dir = context.getApplicationContext().getCacheDir();
        new Thread(() -> {
            try {
                File m = new File(dir, "music_v1.wav");
                if (!m.exists()) SfxData.writeWavAt(m, MusicData.music(), MusicData.RATE);
                // City ambience is a real-sounding street recording (crowd, horns, bells, vendors), looped seamlessly.
                MediaPlayer mp = player(m, .32f), ap = rawPlayer(context.getApplicationContext(), R.raw.city_ambience, .6f);
                synchronized (Music.class) { music = mp; ambience = ap; }
                update();
            } catch (Exception ignored) { prepared = false; }
        }, "music-init").start();
    }

    private static MediaPlayer rawPlayer(Context c, int res, float volume) throws Exception {
        MediaPlayer p = new MediaPlayer();
        p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        android.content.res.AssetFileDescriptor fd = c.getResources().openRawResourceFd(res);
        p.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength()); fd.close();
        p.setLooping(true);
        p.setVolume(volume, volume);
        p.prepare();
        return p;
    }

    private static MediaPlayer player(File f, float volume) throws Exception {
        MediaPlayer p = new MediaPlayer();
        p.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
        p.setDataSource(f.getAbsolutePath());
        p.setLooping(true);
        p.setVolume(volume, volume);
        p.prepare();
        return p;
    }

    static void onResume() { resumed = true; update(); }
    static void onPause() { resumed = false; update(); }
    static void set(Context context, boolean wantMusic, boolean wantAmbience) { if (!prepared && (wantMusic || wantAmbience)) init(context, wantMusic, wantAmbience); musicOn = wantMusic; ambienceOn = wantAmbience; update(); }

    private static boolean silent() { try { return audio != null && audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL; } catch (RuntimeException e) { return false; } }

    static synchronized void update() {
        boolean allowed = resumed && !silent();
        boolean any = allowed && ((musicOn && music != null) || (ambienceOn && ambience != null));
        if (any) requestFocus(); else abandonFocus();
        apply(music, allowed && musicOn);
        apply(ambience, allowed && ambienceOn);
    }

    private static void apply(MediaPlayer p, boolean play) {
        if (p == null) return;
        try { if (play && !p.isPlaying()) p.start(); else if (!play && p.isPlaying()) p.pause(); } catch (RuntimeException ignored) {}
    }

    static boolean playingMusic() { try { return music != null && music.isPlaying(); } catch (RuntimeException e) { return false; } }

    private static final AudioManager.OnAudioFocusChangeListener focus = change -> {
        if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) { apply(music, false); apply(ambience, false); }
        else if (change == AudioManager.AUDIOFOCUS_GAIN) update();
    };

    @SuppressWarnings("deprecation")
    private static void requestFocus() {
        if (audio == null) return;
        try {
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                if (focusRequest == null) focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build()).setOnAudioFocusChangeListener(focus).build();
                audio.requestAudioFocus((AudioFocusRequest) focusRequest);
            } else audio.requestAudioFocus(focus, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        } catch (RuntimeException ignored) {}
    }

    @SuppressWarnings("deprecation")
    private static void abandonFocus() {
        if (audio == null) return;
        try { if (android.os.Build.VERSION.SDK_INT >= 26) { if (focusRequest != null) audio.abandonAudioFocusRequest((AudioFocusRequest) focusRequest); } else audio.abandonAudioFocus(focus); } catch (RuntimeException ignored) {}
    }
}

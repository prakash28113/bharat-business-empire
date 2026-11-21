package in.bharatempire.game;

/** Host checks for the synthesized music and ambience loops. */
public class MusicChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError(m); pass++; }
    static void check(short[] pcm, double seconds, double peak, String name) {
        ok(pcm.length == (int) (MusicData.RATE * seconds), name + " length");
        int max = 0; for (short s : pcm) max = Math.max(max, Math.abs(s));
        ok(max <= Math.round(peak * 32767) + 1 && max > 32767 * peak * .9, name + " normalised to its quiet peak, never clips");
        ok(Math.abs(pcm[0] - pcm[pcm.length - 1]) < 32767 * .08, name + " loops without a click at the seam");
        long silent = 0; for (short s : pcm) if (Math.abs(s) < 30) silent++;
        ok(silent < pcm.length * .5, name + " is not mostly silence");
    }
    public static void main(String[] args) {
        long t = System.nanoTime();
        check(MusicData.music(), MusicData.MUSIC_SECONDS, .6, "Music");
        check(MusicData.ambience(), MusicData.AMBIENCE_SECONDS, .45, "Ambience");
        ok((System.nanoTime() - t) / 1e9 < 20, "Synthesis is quick enough to run once in the background");
        System.out.println("MusicChecks PASS: " + pass);
    }
}

package in.bharatempire.game;

/** Host checks for the synthesized sound data (no Android audio needed). */
public class SfxChecks {
    static int pass;
    static void ok(boolean c, String m) { if (!c) throw new AssertionError(m); pass++; }
    public static void main(String[] args) {
        short[] pcm = SfxData.tones(new double[]{440, 880}, .05, .3);
        ok(pcm.length == 2 * (int) (22050 * .05), "Length matches notes");
        int peak = 0; for (short s : pcm) peak = Math.max(peak, Math.abs(s));
        ok(peak > 3000 && peak <= 32767 * .31, "Audible, never clips, respects volume");
        ok(Math.abs(pcm[pcm.length - 1]) < peak / 4, "Decays at the end");
        byte[] w = SfxData.wav(pcm);
        ok(w.length == 44 + pcm.length * 2 && w[0] == 'R' && w[8] == 'W' && w[36] == 'd', "WAV header");
        ok((w[24] & 255 | (w[25] & 255) << 8) == 22050 && w[22] == 1 && w[34] == 16, "22.05 kHz mono 16-bit");
        System.out.println("SfxChecks PASS: " + pass);
    }
}

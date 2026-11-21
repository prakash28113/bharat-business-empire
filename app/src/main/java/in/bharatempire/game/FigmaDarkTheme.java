package in.bharatempire.game;

/** Flat game theme with light and dark palettes (Settings: System / Light / Dark).
 * Light: paper white, white cards, indigo ink, saffron actions. Dark: deep indigo night, raised slate cards,
 * warm white text, the same saffron. No outlines or fake 3D; text meets 4.5:1 in both.
 * Kept under its original name so every screen picks it up; apply() runs before any UI is built. */
final class FigmaDarkTheme {
    private FigmaDarkTheme() {}
    static int BASE, SURFACE, RAISED, BORDER, PRIMARY, PRIMARY_TEXT, TEXT, SECONDARY_TEXT, GAIN, LOSS;
    static boolean dark;
    static { apply(false); }

    static void apply(boolean useDark) {
        dark = useDark;
        if (useDark) {
            BASE = 0xff12141f; SURFACE = 0xff1c1f2e; RAISED = 0xff262a3b; BORDER = 0xff31364a;
            PRIMARY = 0xfff2a71b; PRIMARY_TEXT = 0xfff5b947; TEXT = 0xfff2f0ea; SECONDARY_TEXT = 0xffaeb2c6;
            GAIN = 0xff3dd68c; LOSS = 0xffff7a6e;
        } else {
            BASE = 0xfff4f1ea; SURFACE = 0xffffffff; RAISED = 0xfff4f1ea; BORDER = 0xffe6e0d4;
            PRIMARY = 0xfff29f05; PRIMARY_TEXT = 0xff9a5b00; TEXT = 0xff1e2240; SECONDARY_TEXT = 0xff5e6178;
            GAIN = 0xff0b7a53; LOSS = 0xffc33a33;
        }
        FigmaUi.applyTheme(useDark);
    }
}

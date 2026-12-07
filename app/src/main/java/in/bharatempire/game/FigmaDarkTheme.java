package in.bharatempire.game;

/** Shared text/background palette; IvoryEnamel supplies the raised gameplay action faces.
 * Both light and dark settings remain supported. */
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
            BASE = 0xfff6efe2; SURFACE = 0xfffffbf1; RAISED = 0xfff6ead7; BORDER = 0xffe1cdb2;
            PRIMARY = 0xfff29f05; PRIMARY_TEXT = 0xff86500a; TEXT = IvoryEnamel.COCOA; SECONDARY_TEXT = IvoryEnamel.COCOA_SOFT;
            GAIN = 0xff096b48; LOSS = 0xffc33a33;
        }
        FigmaUi.applyTheme(useDark);
    }
}

package in.bharatempire.game;

/** Safe painted-Mumbai sidewalk routes. Coordinates refer to the artwork, not the lot grid. */
final class MumbaiPedestrians {
    private MumbaiPedestrians() {}

    private static final float SURVEY_W = 1200f, SURVEY_H = 756f;
    // Survey coordinates on a normalized 1200x756 copy of the exact painted map.
    // The first six cover sidewalks near the starting plot and the Gateway. These
    // routes are populated before the player owns a business, even in low-power mode.
    private static final int LEGACY_ROUTES=14;
    private static final int[][] ROUTES = {
        {768, 305, 796, 325}, // storefront-side sidewalk east of the starter plot
        {678, 300, 690, 290}, // opposite corner of the starter junction
        {659, 512, 671, 512}, // south curb of the planted island
        {766, 518, 794, 538}, // sidewalk southeast of the starter plot
        {450, 191, 480, 197}, // Gateway’s flat landing, not the steps
        {355, 148, 382, 169}, // Gateway west flare
        {635, 116, 655, 108}, // promenade, between the lamps
        {612, 349, 650, 320}, // central junction, interior sidewalk
        {796, 143, 813, 158}, // northeast storefront sidewalk
        {263, 79, 294, 99},   // west promenade
        {695, 91, 712, 81},   // east promenade, before the palm
        {1014, 160, 1038, 177}, // north market storefronts
        {548, 629, 572, 607}, // southern block curb
        {274, 404, 300, 383}, // western block curb
        {935, 153, 889, 193}, // northeast block upper-left sidewalk
        {110, 392, 72, 424},  // southwestern western curb
        {208, 506, 174, 535}, // southern residences footway
        {683, 158, 671, 168}, // northeast of the Gateway flare
        {1045, 257, 999, 297}, // distinct east storefront sidewalk
        {359, 207, 313, 247}, // western inner avenue sidewalk
    };

    static boolean decorativeRoute(int route) { return route>=LEGACY_ROUTES; }
    static int routeForWalker(int k,int ownedTypes,boolean lowPower){
        int regular=Math.min(lowPower?6:LEGACY_ROUTES,8+Math.max(0,ownedTypes));
        return k<regular?k:LEGACY_ROUTES+k-regular;
    }

    // Center of the lowest opaque sole measured on the unmirrored asset, not the
    // center of its entire opaque silhouette. The feet vary across the seven people.
    private static final float[] FOOT_X = {
        30f / 100, 90.5f / 172, 85.5f / 160, 96f / 168,
        77f / 150, 74.5f / 149, 80.5f / 143
    };
    private static final float[] FOOT_Y = {
        178f / 180, 178f / 180, 178f / 180, 177f / 180,
        178f / 180, 178f / 180, 178f / 180
    };

    // Alpha-measured head rows for the legacy walking sprites (180px canvases).
    private static final int[] CROWN = {19,12,5,8,29,19,29};
    static float crownY(int sprite) { return CROWN[sprite] / 180f; }

    /** Expand the transparent canvas just enough to reach the shared visible height. */
    static float canvasHeight(float visibleHeight, float crown, float sole) {
        return visibleHeight / (sole - crown);
    }

    static float footX(int sprite) { return FOOT_X[sprite]; }
    static float footY(int sprite) { return FOOT_Y[sprite]; }

    static int visiblePopulation(int ownedTypes, boolean lowPower) {
        return Math.min(routeCount(), Math.min(lowPower?6:LEGACY_ROUTES,8+Math.max(0,ownedTypes))+(lowPower?1:Math.min(6,4+Math.max(0,ownedTypes)/3)));
    }

    // In the standard map card the old proportional height drops to 12dp or less.
    // Keep the silhouette readable without scaling up its ground location or shadow pivot.
    static float figureHeight(float proportional, float density, float zoom) {
        return Math.max(proportional, 18f * density / Math.max(1f, zoom));
    }

    static int routeCount() { return ROUTES.length; }

    /** {normalized x, normalized y, mirror}. Even at a turn, the sole stays on the same point. */
    static void sample(int route, float seconds, boolean animated, float[] out) {
        int[] p = ROUTES[route];
        float shift = (route * .618034f + .19f) % 1f;
        float distance = (float) Math.hypot(p[2] - p[0], (p[3] - p[1]) * .6802721f);
        double cycle = (animated ? seconds / (4.0 + distance / 3.4) : 0d) + shift;
        cycle -= Math.floor(cycle);
        // Ease to a stop at each endpoint before facing changes: no snap turns at speed.
        float pos = (float) ((1 - Math.cos(2 * Math.PI * cycle)) * .5);
        out[0] = (p[0] + (p[2] - p[0]) * pos) / SURVEY_W;
        out[1] = (p[1] + (p[3] - p[1]) * pos) / SURVEY_H;
        out[2] = ((p[2] > p[0]) == (cycle < .5)) ? 1f : 0f;
    }
}

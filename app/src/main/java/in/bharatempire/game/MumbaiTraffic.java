package in.bharatempire.game;

/** Ambient street decoration on the painted Mumbai map; no game state, rewards or plot IDs. */
final class MumbaiTraffic {
    static final float SURVEY_W = 1200f, SURVEY_H = 514f;
    static final int AUTORICKSHAW = 0, BUS = 1, TAXI = 2;
    private static final float[] WIDTH = {.110f, .166f, .144f};
    private static final float[] MAX_WIDTH = {.166f, .236f, .204f};
    private static final float[] PERSON_RATIO = {1.02f, 1.32f, 1.08f};
    // Opaque painted height (not the padded canvas), measured in source pixels.
    private static final int[][] VISIBLE_HEIGHT = {{254,245}, {195,205}, {192,179}};
    // Sprite canvas width is 232 px; support-plane midpoint measured from each pose.
    private static final int[][] ANCHOR_X = {{120,115}, {114,117}, {117,116}};
    private static final int[][] ANCHOR_Y = {{213,214}, {177,172}, {157,155}};
    private static final int[] SPRITE_H = {265,215,202};
    // Front/rear + opposite-side supports, measured against the six shipped sprites.
    private static final int[][][] SUPPORT = {
        {{32,252,195,190,55,245,213,175},{28,239,124,251,208,173,146,228}},
        {{32,197,137,197,197,155,82,179},{45,196,121,197,194,145,75,185}},
        {{31,175,123,188,204,126,146,165},{26,177,123,185,204,129,144,161}}
    };
    static float width(int kind) { return WIDTH[kind]; }
    static float displayWidth(int kind,boolean rear,float tile,float standingHeight){
        float desired=standingHeight*PERSON_RATIO[kind]*232f/VISIBLE_HEIGHT[kind][rear?1:0];
        return Math.min(MAX_WIDTH[kind]*tile,Math.max(width(kind)*tile,desired));
    }
    /** A few curb bends are narrower than the open carriageway. Cap the drawn footprint
     * there without moving its surveyed ground pin or changing the sprite proportions. */
    static float roadWidth(int kind,boolean rear,float tile,float standingHeight,float x,float y){
        float width=displayWidth(kind,rear,tile,standingHeight);
        float sx=x*SURVEY_W, sy=y*SURVEY_H;
        float pinch=Math.max(curbBlend(sx,sy,463,282,7,7),
            Math.max(curbBlend(sx,sy,310,98,5,5),curbBlend(sx,sy,1052,397,6,6)));
        float safe=tile*(kind==AUTORICKSHAW?.124f:kind==BUS?.171f:.137f);
        return width+(Math.min(width,safe)-width)*pinch;
    }
    private static float curbBlend(float x,float y,float cx,float cy,float halfX,float halfY){
        float d=Math.max(Math.abs(x-cx)-halfX,Math.abs(y-cy)-halfY);
        float t=Math.max(0f,Math.min(1f,d/8f));
        return 1f-t*t*(3f-2f*t);
    }
    static float anchorX(int kind, boolean rear) { return ANCHOR_X[kind][rear ? 1 : 0] / 232f; }
    static float anchorY(int kind, boolean rear) { return ANCHOR_Y[kind][rear ? 1 : 0] / (float)SPRITE_H[kind]; }
    static float supportX(int kind, boolean rear, int wheel) { return SUPPORT[kind][rear ? 1 : 0][wheel * 2] / 232f; }
    static float supportY(int kind, boolean rear, int wheel) { return SUPPORT[kind][rear ? 1 : 0][wheel * 2 + 1] / (float)SPRITE_H[kind]; }
    static final float POLICE_X = 517f / SURVEY_W, POLICE_Y = 211f / SURVEY_H;
    private static final float PERIOD = 15f, HOLD_BEGIN = 7f, HOLD_END = 9.6f;
    // Clockwise around the fountain. Other paths are non-intersecting block circuits.
    private static final float[][] PATH = {
        {526,229,541,231,557,232,581,243,594,259,598,279,591,297,577,306,555,315,529,317,502,314,478,307,466,288,459,271,464,253,477,240,497,231,512,229},
        {257,72,281,82,303,94,325,106,348,116,360,126,350,136,330,147,310,158,290,169,273,180,254,171,244,159,231,149,208,143,187,133,165,123,175,114,195,104,216,94,236,83},
        {236,303,255,311,277,320,291,324,304,329,320,336,334,346,350,357,367,370,356,385,336,396,317,408,297,419,278,432,260,445,240,457,226,468,207,457,186,442,165,428,143,413,121,398,99,385,97,376,108,368,129,356,151,345,173,334,195,323,217,312},
        {943,85,962,97,984,108,1005,119,1026,132,1047,144,1057,151,1049,162,1029,173,1009,185,990,196,972,207,955,207,936,196,916,185,896,174,876,163,857,152,844,144,844,135,861,120,880,108,902,101,923,93},
        {1074,279,1093,292,1114,304,1135,315,1156,326,1177,338,1184,349,1177,353,1159,367,1140,380,1120,392,1101,405,1082,416,1070,407,1048,394,1026,380,1003,367,981,354,978,347,987,340,1010,326,1031,310,1053,294}
    };
    private static final int[][] FLEET = {{AUTORICKSHAW,TAXI,AUTORICKSHAW},
        {AUTORICKSHAW,BUS},{AUTORICKSHAW,TAXI},{BUS,AUTORICKSHAW},{AUTORICKSHAW,BUS}};
    private static final float[] SPEED = {19f, 20f, 22f, 21f, 22f};
    // Arc distances over the exact painted plate, surveyed against the swept support/sprite masks.
    // Hide before entering a foreground occluder; motion and spacing continue with no teleport.
    // The fountain's upward water jet overlays the narrow road behind it; its span wraps the loop.
    private static final float[][] HIDES = {
        {355,382}, {247,286}, {72,104,520,538}, {}, {132,164}
    };
    private static final float FADE = 7f;
    private static final float[][] LENGTHS = new float[PATH.length][];
    private static final float[] TOTAL = new float[PATH.length];
    static final int COUNT;
    static {
        int count = 0;
        for (int i = 0; i < PATH.length; i++) {
            float[] q = PATH[i];
            float[] length = LENGTHS[i] = new float[q.length / 2];
            for (int e = 0; e < length.length; e++) {
                int p = e * 2, n = (p + 2) % q.length;
                length[e] = (float)Math.hypot(q[n] - q[p], q[n+1] - q[p+1]);
                TOTAL[i] += length[e];
            }
            count += FLEET[i].length;
        }
        COUNT = count;
    }

    static final class Pose {
        float x, y, alpha;
        boolean right, rear;
        int kind;
    }

    static boolean policeHolding(float time) {
        float phase = time % PERIOD;
        return phase >= HOLD_BEGIN && phase < HOLD_END;
    }

    private static float fountainTravel(float time) {
        float phase = time % PERIOD;
        float elapsedInHold = Math.max(0, Math.min(HOLD_END - HOLD_BEGIN, phase - HOLD_BEGIN));
        return time - (float)Math.floor(time / PERIOD) * (HOLD_END - HOLD_BEGIN) - elapsedInHold;
    }

    static void sample(int vehicle, float time, Pose out) {
        int route = 0;
        int car = vehicle;
        while (car >= FLEET[route].length) car -= FLEET[route++].length;
        float phase = .12f + car / (float)FLEET[route].length;
        float clock = route == 0 ? fountainTravel(time) : time;
        float position = (TOTAL[route] * phase + SPEED[route] * clock) % TOTAL[route];
        float alpha = visibility(route, position);
        float[] length = LENGTHS[route], q = PATH[route];
        int edge = 0;
        while (edge < length.length - 1 && position >= length[edge]) position -= length[edge++];
        float mix = position / length[edge];
        int p = edge * 2, n = (p + 2) % q.length;
        float dx = q[n] - q[p], dy = q[n+1] - q[p+1];
        float x = q[p] + dx * mix, y = q[p+1] + dy * mix;
        out.x = x / SURVEY_W; out.y = y / SURVEY_H;
        out.right = dx > 0; out.rear = dy < 0;
        out.kind = FLEET[route][car];
        out.alpha = alpha;
    }

    private static float visibility(int route, float position) {
        float[] spans = HIDES[route];
        float alpha = 1f;
        for (int i = 0; i < spans.length; i += 2) {
            for (int wrap = -1; wrap <= 1; wrap++) {
                float point = position + wrap * TOTAL[route];
                float distance = Math.max(spans[i] - point, point - spans[i+1]);
                float mix = Math.max(0f, Math.min(1f, distance / FADE));
                alpha = Math.min(alpha, mix * mix * (3f - 2f * mix));
            }
        }
        return alpha;
    }
}

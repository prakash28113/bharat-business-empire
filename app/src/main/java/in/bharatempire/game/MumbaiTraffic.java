package in.bharatempire.game;

/** Ambient street decoration on the painted Mumbai map; no game state, rewards or plot IDs. */
final class MumbaiTraffic {
    static final float SURVEY_W = 1200f, SURVEY_H = 514f;
    static final int AUTORICKSHAW = 0, BUS = 1, TAXI = 2;
    static final float POLICE_X = 517f / SURVEY_W, POLICE_Y = 211f / SURVEY_H;
    private static final float PERIOD = 15f, HOLD_BEGIN = 7f, HOLD_END = 9.6f;
    // Clockwise around the fountain. Other paths are non-intersecting block circuits.
    private static final float[][] PATH = {
        {526,227,557,231,581,243,594,259,598,279,591,297,577,306,555,315,529,317,502,314,478,307,466,288,459,271,464,253,477,240,497,231},
        {257,69,360,122,272,181,166,121},
        {236,304,290,328,309,338,330,349,362,371,226,469,93,378},
        {945,90,1054,153,968,211,842,143},
        {1075,283,1188,348,1081,414,977,348}
    };
    private static final int[][] FLEET = {{AUTORICKSHAW,TAXI,AUTORICKSHAW},
        {AUTORICKSHAW,BUS},{AUTORICKSHAW,TAXI},{BUS,AUTORICKSHAW},{AUTORICKSHAW,BUS}};
    private static final float[] SPEED = {19f, 20f, 22f, 21f, 22f};
    // Occlusion spans under painted near trees, so they can't appear to drive over leaves.
    private static final float[][] HIDES = {
        {}, {220,237,150,165}, {309,329,337,351}, {873,890,117,130}, {}
    };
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
        float[] o = HIDES[route];
        if (o.length != 0 && y >= o[2] && y <= o[3]) {
            float distance = Math.max(o[0] - x, x - o[1]);
            out.alpha = Math.max(0f, Math.min(1f, distance / 4f));
        } else out.alpha = 1;
    }
}

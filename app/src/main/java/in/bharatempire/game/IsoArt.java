package in.bharatempire.game;

/**
 * Living City business buildings drawn in code on the map's own isometric grid (no painted plinth, so they sit on the plot's grass).
 * Pure Java over a tiny {@link Sink}, so the same drawing runs on an Android Canvas in the game and on AWT in tools/IsoPreview.
 * One design per business and growth stage (12 x 4). Units: u,v in 0..1 across the plot, z in 1/100 of the plot width.
 */
final class IsoArt {
    interface Sink {
        void poly(int argb, float[] xy);
        void line(int argb, float w, float x1, float y1, float x2, float y2);
        void oval(int argb, float cx, float cy, float rx, float ry);
    }

    /** Bitmap size the art is drawn into; the plot diamond is W wide and sits W*.27 above the bottom. */
    static final int W = 256, H = 530;
    /** Share of the bitmap width the 2:1 footprint diamond takes (the building never reaches the plot edge). */
    static final float FP = .80f, STR = 1.10f;
    private static final float K = W / 100f;

    static final int TERRA = 0xffc65a3a, TERRA2 = 0xffa8452d, SAND = 0xffe6c88f, CREAM = 0xfff2e2bd, BRICK = 0xffb5573c, GLASS = 0xff79b3d8, GLASS2 = 0xff4f8fbd,
            WHITE = 0xfff4efe4, GREY = 0xffa6a39b, DARK = 0xff45444c, WOOD = 0xff8a5a33, GREEN = 0xff3f9b55, ORANGE = 0xfff08a24, RED = 0xffd8433b,
            BLUE = 0xff3a6fd0, YELLOW = 0xfff2c230, THATCH = 0xffd8b258, PAVE = 0xffd9c9a5, LEAF = 0xff4d9a45, LEAF2 = 0xff6bb255, SOLAR = 0xff25408f;

    private final Sink s;
    private final float cy = H - W * .27f;

    private IsoArt(Sink s) { this.s = s; }

    static void draw(Sink s, int biz, int stage) {
        IsoArt a = new IsoArt(s);
        a.pad(biz);
        switch (biz) {
            case 0: a.chai(stage); break;
            case 1: a.kirana(stage); break;
            case 2: a.streetFood(stage); break;
            case 3: a.dhaba(stage); break;
            case 4: a.courier(stage); break;
            case 5: a.textile(stage); break;
            case 6: a.tech(stage); break;
            case 7: a.mall(stage); break;
            case 8: a.solarBiz(stage); break;
            case 9: a.office(stage); break;
            case 10: a.pharma(stage); break;
            default: a.ev(stage); break;
        }
    }

    // ---- projection and primitives -------------------------------------------------------------------------------------------------------------
    private float X(float u, float v) { return W / 2f + (u - v) * W * FP / 2f; }
    private float Y(float u, float v, float z) { return cy + (u + v - 1f) * W * FP / 4f * STR - z * K; }
    static int sh(int c, float f) {
        return (c & 0xff000000) | (Math.min(255, Math.round(((c >> 16) & 255) * f)) << 16) | (Math.min(255, Math.round(((c >> 8) & 255) * f)) << 8) | Math.min(255, Math.round((c & 255) * f));
    }
    private static int alpha(int c, int a) { return (a << 24) | (c & 0xffffff); }

    private void q(int col, float... p) {
        int n = p.length / 3; float[] xy = new float[n * 2];
        for (int i = 0; i < n; i++) { xy[2 * i] = X(p[3 * i], p[3 * i + 1]); xy[2 * i + 1] = Y(p[3 * i], p[3 * i + 1], p[3 * i + 2]); }
        s.poly(col, xy);
    }
    private void ln(int col, float w, float u1, float v1, float z1, float u2, float v2, float z2) { s.line(col, w, X(u1, v1), Y(u1, v1, z1), X(u2, v2), Y(u2, v2, z2)); }

    /** Soft paved patch and contact shadow so the building is grounded on the plot instead of floating on a slab. */
    private void pad(int biz) {
        int pave = biz == 8 || biz == 5 ? 0xffb7b077 : PAVE;
        q(alpha(pave, 70), -.02f, -.02f, 0, 1.02f, -.02f, 0, 1.02f, 1.02f, 0, -.02f, 1.02f, 0);
        q(alpha(pave, 150), .05f, .05f, 0, .95f, .05f, 0, .95f, .95f, 0, .05f, .95f, 0);
        q(alpha(0xff000000, 38), .16f, .16f, 0, 1.02f, .24f, 0, 1.02f, 1.0f, 0, .24f, 1.0f, 0);
    }

    private void box(float u0, float v0, float u1, float v1, float z0, float z1, int c) {
        q(sh(c, .97f), u0, v1, z0, u1, v1, z0, u1, v1, z1, u0, v1, z1);
        q(sh(c, .70f), u1, v1, z0, u1, v0, z0, u1, v0, z1, u1, v1, z1);
        q(sh(c, 1.08f), u0, v0, z1, u1, v0, z1, u1, v1, z1, u0, v1, z1);
        ln(sh(c, .55f), 1f, u1, v1, z0, u1, v1, z1);
    }
    /** A flat feature on a wall: right=true is the wall u=c (a runs along v), else the wall v=c (a runs along u). */
    private void wall(boolean right, float c, float a0, float a1, float z0, float z1, int col) {
        if (right) q(sh(col, .72f), c, a0, z0, c, a1, z0, c, a1, z1, c, a0, z1);
        else q(sh(col, .97f), a0, c, z0, a1, c, z0, a1, c, z1, a0, c, z1);
    }
    private void grid(boolean right, float c, float a0, float a1, float z0, float z1, int rows, int cols, int col) {
        float dw = (a1 - a0) / cols, dz = (z1 - z0) / rows;
        for (int r = 0; r < rows; r++) for (int k = 0; k < cols; k++) wall(right, c, a0 + dw * (k + .18f), a0 + dw * (k + .82f), z0 + dz * (r + .2f), z0 + dz * (r + .8f), col);
    }
    private void bothGrid(float u0, float v0, float u1, float v1, float z0, float z1, int rows, int cols, int col) {
        grid(false, v1 + .002f, u0 + .03f, u1 - .03f, z0, z1, rows, cols, col);
        grid(true, u1 + .002f, v0 + .03f, v1 - .03f, z0, z1, rows, cols, col);
    }
    /** Gable roof, ridge along u (alongU) or along v. */
    private void gable(float u0, float v0, float u1, float v1, float z, float r, int roof, int wallCol, boolean alongU) {
        if (alongU) {
            float vm = (v0 + v1) / 2;
            q(sh(wallCol, .72f), u1, v0, z, u1, v1, z, u1, vm, z + r);
            q(sh(roof, .98f), u0, v1, z, u1, v1, z, u1, vm, z + r, u0, vm, z + r);
            ln(sh(roof, .6f), 1.2f, u0, vm, z + r, u1, vm, z + r);
        } else {
            float um = (u0 + u1) / 2;
            q(sh(wallCol, .97f), u0, v1, z, u1, v1, z, um, v1, z + r);
            q(sh(roof, .76f), u1, v0, z, u1, v1, z, um, v1, z + r, um, v0, z + r);
            ln(sh(roof, .6f), 1.2f, um, v0, z + r, um, v1, z + r);
        }
    }
    /** Hip roof (pyramid when inset is half the width); ridge along u. */
    private void hip(float u0, float v0, float u1, float v1, float z, float r, int roof, float inset) {
        float vm = (v0 + v1) / 2;
        q(sh(roof, .98f), u0, v1, z, u1, v1, z, u1 - inset, vm, z + r, u0 + inset, vm, z + r);
        q(sh(roof, .74f), u1, v0, z, u1, v1, z, u1 - inset, vm, z + r);
        q(sh(roof, 1.1f), u0, v0, z, u0, v1, z, u0 + inset, vm, z + r);
    }
    private void sawtooth(float u0, float v0, float u1, float v1, float z, int teeth, int roof, int glass) {
        float dv = (v1 - v0) / teeth;
        for (int i = 0; i < teeth; i++) {
            float a = v0 + dv * i, b = a + dv;
            q(sh(roof, .78f), u1, a, z, u1, b, z, u1, b, z + 7, u1, a, z);
            q(sh(roof, 1.05f), u0, b, z, u1, b, z, u1, a, z + 7, u0, a, z + 7);
            q(glass, u0, b, z, u1, b, z, u1, b, z + 7, u0, b, z + 7);
        }
    }
    private void cyl(float u, float v, float r, float z0, float z1, int c) {
        float x = X(u, v), rx = r * W * FP / 2f, ry = rx * .5f * STR, yb = Y(u, v, z0), yt = Y(u, v, z1);
        s.oval(sh(c, .7f), x, yb, rx, ry);
        s.poly(sh(c, .98f), new float[]{x - rx, yb, x - rx, yt, x + rx, yt, x + rx, yb});
        s.poly(sh(c, .68f), new float[]{x + rx * .1f, yb + ry * .9f, x + rx * .1f, yt + ry * .9f, x + rx, yt, x + rx, yb});
        s.oval(sh(c, 1.12f), x, yt, rx, ry);
    }
    private void dome(float u, float v, float r, float z, int c) {
        float x = X(u, v), rx = r * W * FP / 2f, yb = Y(u, v, z);
        s.oval(sh(c, .74f), x, yb, rx, rx * .5f * STR);
        s.oval(sh(c, 1.0f), x - rx * .18f, yb - rx * .45f, rx * .82f, rx * .78f);
        s.oval(alpha(0xffffffff, 90), x - rx * .38f, yb - rx * .72f, rx * .22f, rx * .16f);
    }
    private void tree(float u, float v, float h) {
        float x = X(u, v), y = Y(u, v, 0), t = h * K;
        s.oval(alpha(0xff000000, 40), x + t * .12f, y, t * .5f, t * .2f);
        s.line(0xff6b4a2c, 2.2f, x, y, x, y - t * .45f);
        s.oval(LEAF, x - t * .1f, y - t * .66f, t * .36f, t * .34f);
        s.oval(LEAF2, x + t * .12f, y - t * .8f, t * .32f, t * .3f);
        s.oval(sh(LEAF, 1.18f), x - t * .05f, y - t * .98f, t * .27f, t * .25f);
    }
    private void bush(float u, float v, int c) { float x = X(u, v), y = Y(u, v, 0); s.oval(sh(c, .8f), x, y, 7, 4); s.oval(c, x - 1, y - 3, 6, 4.5f); }
    private void awning(boolean right, float c, float a0, float a1, float z, float depth, int c1, int c2, int stripes) {
        float d = (a1 - a0) / stripes;
        for (int i = 0; i < stripes; i++) {
            float a = a0 + d * i, b = a + d;
            int col = i % 2 == 0 ? c1 : c2;
            if (right) q(sh(col, .8f), c, a, z, c, b, z, c + depth, b, z - 3, c + depth, a, z - 3);
            else q(sh(col, 1.0f), a, c, z, b, c, z, b, c + depth, z - 3, a, c + depth, z - 3);
        }
    }
    private void solar(float u0, float v0, float u1, float v1, float z, float lift) {
        q(SOLAR, u0, v0, z + lift, u1, v0, z + lift, u1, v1, z, u0, v1, z);
        int n = 4;
        for (int i = 1; i < n; i++) { float f = i / (float) n; ln(alpha(0xffb5cdf0, 150), .8f, u0 + (u1 - u0) * f, v0, z + lift, u0 + (u1 - u0) * f, v1, z); }
        ln(alpha(0xffb5cdf0, 150), .8f, u0, (v0 + v1) / 2, z + lift / 2, u1, (v0 + v1) / 2, z + lift / 2);
        ln(sh(GREY, .9f), 1f, u0, v1, z, u1, v1, z);
    }
    private void car(float u, float v, int c) { box(u - .05f, v - .03f, u + .05f, v + .03f, 0, 3.5f, c); box(u - .03f, v - .02f, u + .03f, v + .02f, 3.5f, 6, sh(GLASS, .9f)); }
    private void sign(float u, float v, float z0, float z1, float w, int col) { box(u, v, u + w, v + .04f, z0, z1, col); }
    private void post(float u, float v, float z0, float z1, int c) { ln(c, 2.2f, u, v, z0, u, v, z1); }
    private void parking(float u0, float v0, float u1, float v1) {
        q(0xff6f6d75, u0, v0, 0, u1, v0, 0, u1, v1, 0, u0, v1, 0);
        for (float t = u0 + .08f; t < u1 - .02f; t += .1f) ln(alpha(0xffffffff, 190), 1f, t, v0 + .03f, 0, t, v1 - .03f, 0);
    }
    private void stall(float u, float v, int c1, int c2) {
        box(u, v, u + .17f, v + .17f, 0, 8, WOOD);
        q(sh(c1, 1f), u - .02f, v - .02f, 17, u + .19f, v - .02f, 17, u + .19f, v + .19f, 12, u - .02f, v + .19f, 12);
        awning(false, v + .185f, u, u + .17f, 14, .03f, c1, c2, 4);
    }

    // ---- 0 Chai: cart, stall, cafe, chain --------------------------------------------------------------------------------------------------
    private void chai(int st) {
        if (st == 1) {
            tree(.18f, .22f, 26); tree(.84f, .16f, 20);
            box(.33f, .38f, .67f, .62f, 7, 15, WOOD); box(.3f, .35f, .7f, .65f, 15, 17, SAND);
            cyl(.58f, .5f, .07f, 17, 25, GREY); cyl(.58f, .5f, .03f, 25, 28, DARK);
            post(.5f, .5f, 17, 44, WOOD);
            hip(.22f, .28f, .78f, .72f, 42, 9, RED, .28f);
            s.oval(sh(0xff2b2b2b, 1), X(.34f, .64f), Y(.34f, .64f, 6), 6.5f, 6.5f); s.oval(WHITE, X(.34f, .64f), Y(.34f, .64f, 6), 2.6f, 2.6f);
            s.oval(sh(0xff2b2b2b, 1), X(.66f, .64f), Y(.66f, .64f, 6), 6.5f, 6.5f); s.oval(WHITE, X(.66f, .64f), Y(.66f, .64f, 6), 2.6f, 2.6f);
            bush(.2f, .8f, LEAF);
        } else if (st == 2) {
            tree(.14f, .2f, 28);
            box(.2f, .3f, .8f, .5f, 0, 10, WOOD); grid(false, .502f, .22f, .78f, 2, 8, 1, 7, sh(CREAM, .9f));
            for (float[] p : new float[][]{{.22f, .32f}, {.78f, .32f}, {.22f, .48f}, {.78f, .48f}}) post(p[0], p[1], 0, 26, sh(WOOD, 1.1f));
            q(GREY, .12f, .22f, 32, .88f, .22f, 32, .88f, .62f, 25, .12f, .62f, 25);
            for (float t = .18f; t < .88f; t += .1f) ln(sh(GREY, .7f), 1f, t, .22f, 32, t, .62f, 25);
            box(.25f, .7f, .55f, .8f, 0, 6, WOOD); box(.6f, .7f, .85f, .8f, 0, 6, WOOD);
            cyl(.4f, .4f, .06f, 10, 17, GREY); bush(.85f, .86f, LEAF);
        } else if (st == 3) {
            tree(.12f, .16f, 34); tree(.9f, .82f, 22);
            box(.2f, .2f, .8f, .8f, 0, 22, SAND); box(.24f, .24f, .76f, .76f, 22, 34, CREAM);
            bothGrid(.24f, .24f, .76f, .76f, 24, 32, 1, 4, GLASS2);
            grid(false, .802f, .26f, .74f, 6, 18, 1, 3, GLASS); wall(false, .802f, .46f, .54f, 0, 14, WOOD);
            awning(false, .8f, .22f, .78f, 21, .09f, ORANGE, WHITE, 8);
            hip(.19f, .19f, .81f, .81f, 34, 14, TERRA, .24f);
            cyl(.7f, .3f, .035f, 34, 46, BRICK);
            box(.1f, .84f, .24f, .9f, 0, 7, WOOD); bush(.5f, .9f, LEAF); bush(.86f, .9f, LEAF2);
        } else {
            tree(.1f, .12f, 30); tree(.92f, .2f, 26); tree(.1f, .9f, 22);
            box(.16f, .18f, .84f, .84f, 0, 40, WHITE);
            bothGrid(.16f, .18f, .84f, .84f, 6, 36, 3, 5, GLASS2);
            wall(false, .842f, .4f, .6f, 0, 12, DARK);
            box(.13f, .15f, .87f, .87f, 40, 43, GREY);
            box(.6f, .5f, .8f, .8f, 43, 52, SAND); grid(false, .802f, .62f, .78f, 44, 51, 1, 2, GLASS);
            tree(.3f, .35f, 14); tree(.4f, .7f, 14);
            box(.62f, .02f, .68f, .12f, 0, 40, BRICK); wall(false, .122f, .62f, .68f, 14, 34, WOOD);
            s.oval(0xffffffff, X(.65f, .12f), Y(.65f, .12f, 28), 7, 5); s.oval(0xff7a4a2a, X(.65f, .12f), Y(.65f, .12f, 27), 4, 3);
            awning(false, .842f, .18f, .38f, 14, .07f, GREEN, WHITE, 4); awning(false, .842f, .62f, .82f, 14, .07f, GREEN, WHITE, 4);
        }
    }

    // ---- 1 Kirana: stall, shop, supermarket, hypermarket -----------------------------------------------------------------------------------
    private void kirana(int st) {
        if (st == 1) {
            tree(.84f, .16f, 24);
            box(.22f, .25f, .78f, .72f, 0, 17, SAND);
            q(BLUE, .16f, .2f, 28, .86f, .2f, 28, .86f, .8f, 20, .16f, .8f, 20);
            ln(sh(BLUE, .7f), 1.2f, .16f, .8f, 20, .86f, .8f, 20);
            wall(false, .722f, .28f, .72f, 3, 14, DARK);
            for (float t = .3f; t < .7f; t += .13f) { box(t, .74f, t + .09f, .83f, 0, 7, 0xffd8c6a0); box(t + .01f, .75f, t + .08f, .82f, 7, 9, 0xffefe0b8); }
            bush(.14f, .85f, LEAF);
        } else if (st == 2) {
            tree(.9f, .14f, 28);
            box(.2f, .22f, .8f, .78f, 0, 26, 0xffd7b27c);
            wall(false, .782f, .26f, .74f, 3, 17, DARK); wall(false, .782f, .3f, .7f, 13, 17, CREAM);
            awning(false, .78f, .2f, .8f, 20, .1f, RED, WHITE, 10);
            grid(true, .802f, .3f, .7f, 8, 20, 1, 2, sh(GLASS, .9f)); box(.17f, .19f, .83f, .81f, 26, 29, TERRA2);
            box(.4f, .84f, .6f, .9f, 0, 6, 0xffd8c6a0); bush(.2f, .9f, LEAF);
        } else if (st == 3) {
            tree(.1f, .12f, 28); tree(.9f, .86f, 22);
            box(.14f, .18f, .86f, .78f, 0, 36, WHITE);
            bothGrid(.14f, .18f, .86f, .78f, 5, 32, 2, 6, GLASS);
            wall(false, .782f, .14f, .86f, 24, 34, GREEN); wall(false, .782f, .4f, .6f, 0, 12, DARK);
            box(.11f, .15f, .89f, .81f, 36, 39, GREEN);
            for (float t = .2f; t < .8f; t += .12f) box(t, .84f, t + .07f, .9f, 0, 3, GREY);
        } else {
            tree(.08f, .1f, 26);
            box(.1f, .1f, .9f, .58f, 0, 24, 0xffe9e2d0);
            wall(false, .582f, .1f, .9f, 14, 24, GREEN); grid(false, .582f, .14f, .86f, 3, 12, 1, 7, GLASS);
            grid(true, .902f, .12f, .56f, 3, 20, 1, 4, GLASS);
            box(.08f, .08f, .92f, .6f, 24, 27, GREEN);
            box(.62f, .14f, .86f, .22f, 27, 38, GREEN); sign(.64f, .15f, 28, 37, .2f, WHITE);
            parking(.1f, .64f, .9f, .98f);
            car(.25f, .78f, RED); car(.45f, .86f, BLUE); car(.65f, .76f, YELLOW); car(.8f, .9f, WHITE);
        }
    }

    // ---- 2 Street food: pani puri cart, food truck, food court, plaza ----------------------------------------------------------------------
    private void streetFood(int st) {
        if (st == 1) {
            tree(.15f, .2f, 28);
            box(.32f, .4f, .68f, .62f, 8, 16, YELLOW); box(.3f, .38f, .7f, .64f, 16, 18, WOOD);
            cyl(.5f, .5f, .09f, 18, 25, ORANGE); cyl(.5f, .5f, .075f, 25, 26, 0xff7ac36a);
            post(.34f, .42f, 18, 40, WOOD); post(.66f, .42f, 18, 40, WOOD);
            q(RED, .22f, .3f, 42, .78f, .3f, 42, .78f, .72f, 34, .22f, .72f, 34);
            for (float t = .22f; t < .78f; t += .14f) q(WHITE, t + .07f, .3f, 42, t + .14f, .3f, 42, t + .14f, .72f, 34, t + .07f, .72f, 34);
            s.oval(0xff2b2b2b, X(.35f, .64f), Y(.35f, .64f, 6), 7, 7); s.oval(0xff2b2b2b, X(.65f, .64f), Y(.65f, .64f, 6), 7, 7);
            bush(.84f, .84f, LEAF2);
        } else if (st == 2) {
            tree(.9f, .16f, 24);
            box(.14f, .34f, .86f, .66f, 5, 26, 0xff5fb8a8);
            box(.64f, .34f, .86f, .66f, 26, 30, 0xff5fb8a8); box(.14f, .34f, .36f, .66f, 26, 33, 0xff5fb8a8);
            wall(false, .662f, .18f, .6f, 12, 22, 0xff2f2f3a);
            awning(false, .66f, .18f, .6f, 22, .1f, RED, WHITE, 8);
            grid(true, .862f, .38f, .62f, 14, 24, 1, 2, GLASS);
            s.oval(0xff222222, X(.3f, .66f), Y(.3f, .66f, 4), 8, 8); s.oval(0xff222222, X(.78f, .66f), Y(.78f, .66f, 4), 8, 8);
            s.oval(0xffcccccc, X(.3f, .66f), Y(.3f, .66f, 4), 3, 3);
            bush(.2f, .86f, LEAF); box(.4f, .78f, .6f, .86f, 0, 5, WOOD);
        } else if (st == 3) {
            tree(.5f, .5f, 30);
            stall(.1f, .1f, RED, WHITE); stall(.7f, .1f, BLUE, WHITE); stall(.1f, .7f, GREEN, WHITE); stall(.7f, .7f, ORANGE, WHITE);
            for (float t = .3f; t < .65f; t += .17f) { box(t, .38f, t + .1f, .42f, 0, 4, WOOD); box(t, .6f, t + .1f, .64f, 0, 4, WOOD); }
            ln(sh(YELLOW, 1), 1f, .2f, .2f, 40, .8f, .8f, 40);
            for (float t = .25f; t < .8f; t += .1f) { s.oval(t * 3 % 2 > 1 ? RED : YELLOW, X(t, t), Y(t, t, 38), 2.4f, 2.4f); }
        } else {
            box(.1f, .06f, .9f, .14f, 0, 22, SAND); q(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
            wall(false, .142f, .4f, .6f, 0, 16, DARK); box(.08f, .04f, .92f, .16f, 22, 27, TERRA); hip(.4f, .04f, .6f, .16f, 27, 7, RED, .1f);
            stall(.1f, .24f, RED, WHITE); stall(.38f, .24f, ORANGE, YELLOW); stall(.66f, .24f, BLUE, WHITE);
            stall(.1f, .74f, GREEN, WHITE); stall(.66f, .74f, RED, YELLOW);
            q(0xfff0b030, .34f, .5f, 30, .66f, .5f, 30, .66f, .7f, 26, .34f, .7f, 26);
            post(.36f, .52f, 0, 29, WOOD); post(.64f, .52f, 0, 29, WOOD); post(.64f, .68f, 0, 26, WOOD); post(.36f, .68f, 0, 26, WOOD);
            tree(.14f, .6f, 24); tree(.88f, .56f, 22);
        }
    }

    // ---- 3 Dhaba: open shed, family restaurant, fine dining, restaurant tower --------------------------------------------------------------
    private void dhaba(int st) {
        if (st == 1) {
            tree(.84f, .2f, 32); tree(.14f, .85f, 22);
            for (float[] p : new float[][]{{.2f, .2f}, {.8f, .2f}, {.2f, .6f}, {.8f, .6f}}) post(p[0], p[1], 0, 24, WOOD);
            box(.22f, .22f, .5f, .38f, 0, 8, SAND); q(GREY, .12f, .12f, 30, .88f, .12f, 30, .88f, .72f, 22, .12f, .72f, 22);
            for (float t = .18f; t < .9f; t += .09f) ln(sh(GREY, .7f), 1f, t, .12f, 30, t, .72f, 22);
            for (float v : new float[]{.5f, .66f}) { q(0xffc89a5a, .3f, v, 6, .6f, v, 6, .6f, v + .1f, 6, .3f, v + .1f, 6); post(.32f, v + .08f, 0, 6, WOOD); post(.58f, v + .08f, 0, 6, WOOD); }
        } else if (st == 2) {
            tree(.12f, .14f, 30); tree(.9f, .86f, 22);
            box(.2f, .2f, .8f, .64f, 0, 20, 0xffe9c98f);
            grid(false, .642f, .24f, .76f, 5, 15, 1, 4, GLASS2); wall(false, .642f, .45f, .55f, 0, 15, WOOD);
            hip(.17f, .17f, .83f, .67f, 20, 14, TERRA, .2f);
            q(sh(SAND, 1), .2f, .68f, 12, .8f, .68f, 12, .8f, .86f, 12, .2f, .86f, 12);
            for (float t = .26f; t < .8f; t += .17f) post(t, .84f, 0, 12, WOOD);
            q(RED, .18f, .64f, 14, .82f, .64f, 14, .82f, .9f, 11, .18f, .9f, 11);
            for (float t = .3f; t < .75f; t += .2f) { box(t, .74f, t + .08f, .8f, 0, 4, WOOD); }
        } else if (st == 3) {
            tree(.08f, .5f, 28); tree(.92f, .5f, 28);
            box(.16f, .2f, .84f, .74f, 0, 24, 0xffe8cf9d);
            box(.12f, .16f, .88f, .78f, 24, 27, SAND);
            for (float t = .22f; t < .8f; t += .13f) { wall(false, .742f, t, t + .08f, 2, 17, GLASS2); s.oval(GLASS2, X(t + .04f, .742f), Y(t + .04f, .742f, 17), 3.2f, 3.2f); }
            grid(true, .842f, .26f, .7f, 5, 18, 1, 3, GLASS2);
            dome(.5f, .47f, .2f, 27, 0xffe9d9b0); post(.5f, .47f, 40, 52, GREY); s.oval(YELLOW, X(.5f, .47f), Y(.5f, .47f, 52), 2.4f, 2.4f);
            for (float[] p : new float[][]{{.16f, .2f}, {.84f, .2f}, {.84f, .74f}, {.16f, .74f}}) { cyl(p[0], p[1], .035f, 27, 36, CREAM); dome(p[0], p[1], .045f, 36, YELLOW); }
            q(0xff4d9bd6, .28f, .84f, 0, .72f, .84f, 0, .72f, .96f, 0, .28f, .96f, 0);
        } else {
            tree(.1f, .14f, 26); tree(.9f, .88f, 22);
            box(.22f, .22f, .78f, .78f, 0, 30, 0xffd9a07c);
            box(.26f, .26f, .74f, .74f, 30, 52, 0xffe6b894);
            box(.3f, .3f, .7f, .7f, 52, 66, 0xffd9a07c);
            bothGrid(.22f, .22f, .78f, .78f, 5, 28, 2, 4, GLASS2); bothGrid(.26f, .26f, .74f, .74f, 32, 50, 2, 4, GLASS2); bothGrid(.3f, .3f, .7f, .7f, 54, 64, 1, 3, GLASS);
            hip(.28f, .28f, .72f, .72f, 66, 14, TERRA, .22f);
            awning(false, .78f, .3f, .7f, 12, .06f, RED, YELLOW, 8);
        }
    }

    // ---- 4 Courier: corner, scooter depot, van depot, hub ----------------------------------------------------------------------------------
    private void courier(int st) {
        if (st == 1) {
            tree(.86f, .16f, 26);
            box(.26f, .2f, .74f, .62f, 0, 18, 0xffdac39a); gable(.22f, .16f, .78f, .66f, 18, 10, TERRA, 0xffdac39a, true);
            wall(false, .622f, .32f, .68f, 3, 14, DARK); awning(false, .62f, .3f, .7f, 15, .07f, ORANGE, WHITE, 6);
            box(.3f, .72f, .42f, .84f, 0, 6, 0xffc9a36b); box(.44f, .74f, .56f, .84f, 0, 9, 0xffd7b27c); box(.34f, .73f, .4f, .8f, 6, 10, 0xffd7b27c);
            ln(DARK, 1.6f, .7f, .78f, 0, .7f, .9f, 0); s.oval(DARK, X(.7f, .8f), Y(.7f, .8f, 3), 4, 4); s.oval(DARK, X(.7f, .92f), Y(.7f, .92f, 3), 4, 4);
        } else if (st == 2) {
            tree(.9f, .12f, 26);
            box(.4f, .16f, .84f, .6f, 0, 20, 0xffd8c3a0); gable(.36f, .12f, .88f, .64f, 20, 10, TERRA, 0xffd8c3a0, false);
            wall(true, .842f, .26f, .5f, 2, 14, DARK);
            q(0xff3c78c8, .1f, .5f, 20, .4f, .5f, 20, .4f, .9f, 20, .1f, .9f, 20);
            for (float t = .14f; t < .38f; t += .1f) post(t, .54f, 0, 20, GREY);
            for (float t = .16f; t < .4f; t += .1f) { box(t, .66f, t + .05f, .84f, 0, 6, 0xff2e4fa0); }
        } else if (st == 3) {
            tree(.1f, .12f, 22);
            box(.16f, .12f, .86f, .64f, 0, 24, 0xffe0d4bd);
            hip(.13f, .09f, .89f, .67f, 24, 8, TERRA2, .14f);
            for (float t = .22f; t < .8f; t += .2f) { wall(false, .642f, t, t + .14f, 0, 14, 0xffa8a8b0); for (float z = 3; z < 14; z += 3) ln(0xff878790, .8f, t, .644f, z, t + .14f, .644f, z); }
            grid(true, .862f, .2f, .56f, 8, 18, 1, 3, GLASS);
            parking(.16f, .7f, .86f, .96f); car(.3f, .83f, WHITE); car(.5f, .88f, WHITE); car(.72f, .82f, WHITE);
        } else {
            tree(.08f, .1f, 22);
            box(.12f, .1f, .88f, .56f, 0, 22, 0xffe0d4bd); sawtooth(.12f, .1f, .88f, .56f, 22, 5, TERRA2, GLASS);
            for (float t = .18f; t < .84f; t += .17f) { wall(false, .562f, t, t + .12f, 0, 13, 0xffa8a8b0); }
            box(.78f, .6f, .9f, .72f, 0, 14, SAND); hip(.76f, .58f, .92f, .74f, 14, 6, TERRA, .08f);
            parking(.12f, .64f, .74f, .98f);
            for (float t = .18f; t < .7f; t += .13f) box(t, .76f, t + .1f, .92f, 0, 8, t > .45f ? 0xffe0e0e0 : RED);
        }
    }

    // ---- 5 Textile: thatched hut, workshop, factory, mega mill ------------------------------------------------------------------------------
    private void textile(int st) {
        if (st == 1) {
            tree(.84f, .18f, 30); tree(.14f, .8f, 20);
            box(.26f, .26f, .74f, .72f, 0, 14, 0xffd9b88a);
            hip(.2f, .2f, .8f, .78f, 14, 20, THATCH, .22f);
            wall(false, .722f, .38f, .62f, 1, 11, DARK);
            for (int i = 0; i < 3; i++) wall(false, .722f, .28f + i * .08f, .34f + i * .08f, 8, 18 - i, i == 1 ? BLUE : RED);
            wall(true, .742f, .36f, .62f, 4, 12, 0xffc8433b);
        } else if (st == 2) {
            tree(.9f, .12f, 26);
            box(.18f, .2f, .82f, .74f, 0, 20, 0xffe0c590); hip(.15f, .17f, .85f, .77f, 20, 14, TERRA, .24f);
            grid(false, .742f, .24f, .76f, 4, 15, 1, 4, 0xff4a4a52); wall(true, .822f, .3f, .64f, 4, 15, DARK);
            for (int i = 0; i < 4; i++) wall(false, .744f, .26f + i * .13f, .34f + i * .13f, 3, 14, new int[]{RED, BLUE, YELLOW, GREEN}[i]);
            box(.25f, .8f, .75f, .9f, 0, 4, 0xffc89a5a);
        } else if (st == 3) {
            tree(.08f, .1f, 22);
            box(.14f, .24f, .86f, .78f, 0, 22, 0xffe0b98a); sawtooth(.14f, .24f, .86f, .78f, 22, 4, TERRA, GLASS);
            bothGrid(.14f, .24f, .86f, .78f, 4, 16, 1, 7, GLASS2);
            cyl(.2f, .16f, .05f, 0, 56, BRICK); box(.17f, .13f, .23f, .19f, 56, 58, DARK);
            box(.22f, .84f, .52f, .94f, 0, 6, 0xffc89a5a);
        } else {
            tree(.08f, .9f, 20);
            box(.1f, .24f, .9f, .76f, 0, 26, 0xffb5573c); sawtooth(.1f, .24f, .9f, .76f, 26, 6, TERRA2, GLASS);
            bothGrid(.1f, .24f, .9f, .76f, 5, 22, 2, 8, sh(GLASS, .8f));
            for (float t : new float[]{.2f, .32f, .44f}) { cyl(t, .16f, .045f, 0, 62 - (t - .2f) * 40, 0xffa04a34); }
            cyl(.78f, .14f, .09f, 18, 36, 0xffc9ced6); box(.74f, .1f, .82f, .18f, 0, 18, GREY);
            box(.3f, .82f, .7f, .94f, 0, 7, 0xffdac39a);
        }
    }

    // ---- 6 Tech: garage, startup, glass tower, tech park -------------------------------------------------------------------------------------
    private void tech(int st) {
        if (st == 1) {
            tree(.86f, .16f, 24);
            box(.22f, .22f, .78f, .7f, 0, 18, 0xffdfe0e6); box(.2f, .2f, .8f, .72f, 18, 20, 0xff6b6f86);
            wall(false, .702f, .28f, .72f, 1, 14, 0xffb0b4c4); for (float z = 3; z < 14; z += 3) ln(0xff8a8ea0, .8f, .28f, .704f, z, .72f, .704f, z);
            sign(.3f, .72f, 22, 26, .4f, 0xff4f46e5); box(.36f, .76f, .52f, .86f, 0, 6, 0xffb0b4c4); bush(.18f, .84f, LEAF);
        } else if (st == 2) {
            tree(.1f, .14f, 28); tree(.9f, .86f, 22);
            box(.2f, .22f, .8f, .78f, 0, 22, 0xffe8e0cc); box(.26f, .26f, .8f, .78f, 22, 36, 0xffdfe6ea);
            bothGrid(.2f, .22f, .8f, .78f, 4, 20, 1, 5, GLASS); bothGrid(.26f, .26f, .8f, .78f, 24, 34, 1, 4, GLASS2);
            box(.18f, .2f, .5f, .5f, 22, 24, 0xff5a5a68); tree(.3f, .35f, 10); tree(.4f, .4f, 8);
            sign(.5f, .8f, 28, 34, .22f, 0xff4f46e5);
        } else if (st == 3) {
            tree(.1f, .14f, 28); tree(.88f, .9f, 22);
            box(.18f, .18f, .82f, .82f, 0, 6, 0xffe0d8c0);
            box(.22f, .22f, .78f, .78f, 6, 84, 0xff9bc3e0);
            bothGrid(.22f, .22f, .78f, .78f, 8, 82, 7, 4, 0xff3f78a8);
            box(.2f, .2f, .8f, .8f, 84, 88, 0xff5d6b86); box(.4f, .4f, .6f, .6f, 88, 96, 0xff8d99b3); post(.5f, .5f, 96, 108, GREY);
        } else {
            tree(.08f, .1f, 24); tree(.92f, .9f, 24);
            q(0xff6bb255, .02f, .02f, .2f, .98f, .02f, .2f, .98f, .98f, .2f, .02f, .98f, .2f);
            box(.12f, .12f, .38f, .38f, 0, 52, 0xff9bc3e0); bothGrid(.12f, .12f, .38f, .38f, 4, 50, 5, 2, 0xff3f78a8);
            box(.58f, .12f, .86f, .4f, 0, 66, 0xff8fb6d6); bothGrid(.58f, .12f, .86f, .4f, 4, 64, 6, 2, 0xff3f78a8);
            box(.14f, .6f, .46f, .88f, 0, 38, 0xffa7c8e0); bothGrid(.14f, .6f, .46f, .88f, 4, 36, 4, 2, 0xff3f78a8);
            box(.62f, .64f, .84f, .86f, 0, 28, 0xffdfe0e6); bothGrid(.62f, .64f, .84f, .86f, 4, 26, 3, 2, GLASS2);
            q(0xff3d8fd1, .46f, .46f, 0, .56f, .46f, 0, .56f, .56f, 0, .46f, .56f, 0);
        }
    }

    // ---- 7 Mall: arcade, complex, mall, mega mall -------------------------------------------------------------------------------------------
    private void mall(int st) {
        if (st == 1) {
            tree(.12f, .16f, 26); tree(.9f, .84f, 22);
            box(.16f, .22f, .84f, .66f, 0, 16, 0xffe6c88f);
            for (float t = .2f; t < .8f; t += .14f) { wall(false, .662f, t, t + .1f, 0, 11, 0xff7a4a2a); s.oval(0xff7a4a2a, X(t + .05f, .662f), Y(t + .05f, .662f, 11), 4, 4); }
            gable(.12f, .18f, .88f, .7f, 16, 10, TERRA, 0xffe6c88f, true);
            awning(true, .862f, .26f, .6f, 12, .06f, BLUE, WHITE, 5);
        } else if (st == 2) {
            tree(.1f, .14f, 28);
            box(.14f, .2f, .86f, .72f, 0, 28, 0xffeacf9c); box(.12f, .18f, .88f, .74f, 28, 31, TERRA);
            wall(false, .722f, .14f, .86f, 15, 24, GLASS2);
            awning(false, .72f, .16f, .84f, 14, .07f, BLUE, ORANGE, 9);
            for (float t = .2f; t < .8f; t += .16f) wall(false, .722f, t, t + .1f, 2, 11, GLASS);
            grid(true, .862f, .26f, .66f, 6, 24, 1, 3, GLASS2); sign(.34f, .74f, 33, 38, .3f, RED);
            hip(.3f, .3f, .7f, .62f, 31, 8, TERRA, .12f);
        } else if (st == 3) {
            tree(.1f, .1f, 24); tree(.92f, .86f, 22);
            box(.14f, .18f, .86f, .8f, 0, 34, 0xffe0cfa8);
            box(.3f, .3f, .7f, .7f, 34, 42, GLASS2); dome(.5f, .5f, .22f, 42, GLASS);
            q(GLASS, .18f, .81f, 2, .82f, .81f, 2, .82f, .81f, 28, .18f, .81f, 28);
            grid(false, .802f, .18f, .82f, 4, 30, 2, 8, GLASS2); grid(true, .862f, .2f, .78f, 4, 30, 2, 5, GLASS2);
            box(.12f, .14f, .88f, .84f, 34, 37, 0xffc9663a);
        } else {
            tree(.08f, .1f, 24);
            box(.1f, .16f, .9f, .66f, 0, 38, 0xffe3d2ac);
            bothGrid(.1f, .16f, .9f, .66f, 5, 32, 2, 9, GLASS2);
            q(GLASS, .1f, .16f, 38, .9f, .16f, 38, .9f, .41f, 52, .1f, .41f, 52);
            q(sh(GLASS, .8f), .1f, .16f, 38, .1f, .66f, 38, .1f, .41f, 52);
            q(sh(GLASS, 1.08f), .1f, .41f, 52, .9f, .41f, 52, .9f, .66f, 38, .1f, .66f, 38);
            sign(.36f, .68f, 24, 36, .3f, RED);
            parking(.1f, .72f, .9f, .98f); car(.2f, .85f, BLUE); car(.4f, .9f, WHITE); car(.6f, .84f, RED); car(.8f, .9f, YELLOW);
        }
    }

    // ---- 8 Solar: roof panels, field, farm, park --------------------------------------------------------------------------------------------
    private void solarBiz(int st) {
        if (st == 1) {
            tree(.86f, .84f, 28);
            box(.24f, .24f, .76f, .74f, 0, 22, 0xffe8cf9d); gable(.2f, .2f, .8f, .78f, 22, 14, TERRA, 0xffe8cf9d, false);
            q(SOLAR, .54f, .24f, 30, .8f, .24f, 22, .8f, .8f, 22, .54f, .8f, 30);
            grid(false, .742f, .28f, .72f, 5, 16, 1, 3, GLASS2); wall(true, .762f, .3f, .55f, 4, 15, GLASS2);
        } else if (st == 2) {
            tree(.9f, .88f, 22);
            for (int i = 0; i < 4; i++) { float v = .1f + i * .2f; solar(.14f, v, .8f, v + .14f, 3, 6); }
            box(.84f, .6f, .94f, .76f, 0, 12, 0xffdac39a); hip(.82f, .58f, .96f, .78f, 12, 5, TERRA, .06f);
        } else if (st == 3) {
            tree(.08f, .92f, 20);
            for (int i = 0; i < 4; i++) solar(.1f, .08f + i * .16f, .66f, .2f + i * .16f, 3, 7);
            box(.74f, .3f, .92f, .56f, 0, 18, 0xffdfe0e6); cyl(.82f, .66f, .06f, 0, 14, 0xffc9ced6); box(.7f, .74f, .94f, .92f, 0, 6, 0xffb7b6bd);
        } else {
            for (int i = 0; i < 3; i++) solar(.06f, .06f + i * .2f, .46f, .2f + i * .2f, 3, 7);
            for (int i = 0; i < 3; i++) solar(.54f, .06f + i * .2f, .94f, .2f + i * .2f, 3, 7);
            box(.4f, .72f, .62f, .92f, 0, 14, 0xffdfe0e6); box(.66f, .76f, .92f, .94f, 0, 8, 0xffb7b6bd);
            for (float t : new float[]{.1f, .3f}) { ln(DARK, 1.6f, t, .82f, 0, t, .82f, 40); ln(DARK, 1.2f, t - .06f, .82f, 36, t + .06f, .82f, 36); ln(DARK, 1.2f, t - .05f, .82f, 30, t + .05f, .82f, 30); }
            tree(.08f, .94f, 16);
        }
    }

    // ---- 9 Office: bungalow, block, HQ tower, landmark --------------------------------------------------------------------------------------
    private void office(int st) {
        if (st == 1) {
            tree(.1f, .16f, 28); tree(.9f, .86f, 24);
            box(.2f, .2f, .8f, .64f, 0, 18, 0xffefdcb6); gable(.16f, .16f, .84f, .68f, 18, 12, TERRA, 0xffefdcb6, true);
            grid(false, .642f, .26f, .74f, 4, 14, 1, 4, GLASS2); wall(true, .822f, .3f, .5f, 0, 12, WOOD);
            q(sh(CREAM, 1), .2f, .66f, 11, .8f, .66f, 11, .8f, .84f, 11, .2f, .84f, 11);
            for (float t = .24f; t < .8f; t += .2f) post(t, .82f, 0, 11, WHITE);
        } else if (st == 2) {
            tree(.1f, .14f, 26); tree(.9f, .88f, 22);
            box(.2f, .2f, .8f, .8f, 0, 62, 0xffeadfc6);
            bothGrid(.2f, .2f, .8f, .8f, 6, 60, 5, 4, GLASS2);
            box(.18f, .18f, .82f, .82f, 62, 65, 0xff7a6f60); box(.34f, .34f, .5f, .5f, 65, 72, 0xffc9ced6);
            wall(false, .802f, .42f, .58f, 0, 5, DARK); awning(false, .8f, .38f, .62f, 8, .08f, 0xff1b2a5a, 0xff1b2a5a, 2);
        } else if (st == 3) {
            tree(.08f, .12f, 26);
            box(.2f, .2f, .8f, .8f, 0, 40, 0xffd8c9a8); box(.26f, .26f, .74f, .74f, 40, 96, 0xff9bc3e0);
            box(.32f, .32f, .68f, .68f, 96, 120, 0xff8fb6d6);
            bothGrid(.2f, .2f, .8f, .8f, 4, 38, 3, 5, GLASS2); bothGrid(.26f, .26f, .74f, .74f, 42, 94, 8, 4, 0xff3f78a8); bothGrid(.32f, .32f, .68f, .68f, 98, 118, 2, 3, 0xff3f78a8);
            box(.38f, .38f, .62f, .62f, 120, 124, 0xff5d6b86); post(.5f, .5f, 124, 140, GREY);
            q(0xff3d8fd1, .3f, .86f, 0, .7f, .86f, 0, .7f, .96f, 0, .3f, .96f, 0);
        } else {
            tree(.1f, .12f, 26); tree(.9f, .88f, 22);
            box(.2f, .2f, .8f, .8f, 0, 18, 0xffe0cfa8); box(.28f, .28f, .72f, .72f, 18, 52, 0xffe9d9b0); box(.34f, .34f, .66f, .66f, 52, 96, 0xffeee0b8); box(.4f, .4f, .6f, .6f, 96, 128, 0xfff2e6c4);
            bothGrid(.28f, .28f, .72f, .72f, 20, 50, 4, 4, GLASS2); bothGrid(.34f, .34f, .66f, .66f, 54, 94, 5, 3, GLASS2); bothGrid(.4f, .4f, .6f, .6f, 98, 126, 3, 2, GLASS);
            hip(.43f, .43f, .57f, .57f, 128, 22, GOLD(), .07f); post(.5f, .5f, 150, 172, 0xffd4a82c);
        }
    }
    private static int GOLD() { return 0xffd9b04a; }

    // ---- 10 Pharma: chemist, lab, plant, biotech campus -------------------------------------------------------------------------------------
    private void pharma(int st) {
        if (st == 1) {
            tree(.86f, .16f, 26);
            box(.22f, .24f, .78f, .7f, 0, 18, 0xffefdcb6); gable(.18f, .2f, .82f, .74f, 18, 11, TERRA, 0xffefdcb6, false);
            wall(false, .702f, .3f, .7f, 3, 14, GLASS2); wall(false, .704f, .38f, .62f, 14, 19, 0xff2a9d5c);
            wall(false, .704f, .47f, .53f, 15, 18.5f, WHITE); wall(false, .704f, .43f, .57f, 16.2f, 17.3f, WHITE);
            bush(.2f, .84f, LEAF); bush(.8f, .84f, LEAF2);
        } else if (st == 2) {
            tree(.1f, .14f, 26); tree(.9f, .88f, 22);
            box(.2f, .2f, .8f, .8f, 0, 38, 0xffeaeaea); bothGrid(.2f, .2f, .8f, .8f, 4, 36, 3, 4, GLASS);
            box(.18f, .18f, .82f, .82f, 38, 41, 0xff5a8a7a); box(.4f, .4f, .62f, .62f, 41, 48, 0xffc9ced6);
            wall(false, .802f, .42f, .58f, 0, 9, DARK); wall(false, .804f, .4f, .6f, 24, 30, 0xff2a9d5c);
        } else if (st == 3) {
            tree(.08f, .1f, 22);
            box(.12f, .14f, .56f, .52f, 0, 24, 0xffe0cfa8); hip(.1f, .12f, .58f, .54f, 24, 10, TERRA, .14f);
            bothGrid(.12f, .14f, .56f, .52f, 5, 20, 1, 4, GLASS2);
            cyl(.8f, .2f, .09f, 0, 40, 0xffc9ced6); cyl(.8f, .5f, .09f, 0, 34, 0xffc9ced6); cyl(.62f, .84f, .07f, 0, 46, 0xffb5bbc6); cyl(.86f, .82f, .06f, 0, 28, 0xffc9ced6);
            ln(0xff6b6f7e, 2.2f, .8f, .28f, 24, .8f, .42f, 24); ln(0xff6b6f7e, 2.2f, .58f, .6f, 8, .62f, .8f, 8);
        } else {
            tree(.08f, .1f, 22); tree(.92f, .9f, 22);
            box(.12f, .14f, .5f, .44f, 0, 40, 0xffe8eef0); bothGrid(.12f, .14f, .5f, .44f, 4, 38, 4, 3, GLASS);
            box(.58f, .14f, .88f, .5f, 0, 28, 0xffdfe6ea); bothGrid(.58f, .14f, .88f, .5f, 4, 26, 3, 3, GLASS2);
            dome(.4f, .74f, .28f, 8, 0xff9fd3e8); q(0xff6bb255, .1f, .56f, 0, .9f, .56f, 0, .9f, .96f, 0, .1f, .96f, 0);
            q(0xff3d8fd1, .6f, .62f, 0, .84f, .62f, 0, .84f, .78f, 0, .6f, .78f, 0);
            dome(.4f, .74f, .26f, 8, 0xffa6d9ee);
        }
    }

    // ---- 11 EV: garage, workshop, factory, gigafactory --------------------------------------------------------------------------------------
    private void ev(int st) {
        if (st == 1) {
            tree(.86f, .16f, 26);
            box(.2f, .22f, .66f, .66f, 0, 18, 0xffe6dcc6); gable(.16f, .18f, .7f, .7f, 18, 10, TERRA, 0xffe6dcc6, true);
            wall(false, .662f, .26f, .6f, 1, 14, 0xff40404a); box(.74f, .3f, .8f, .36f, 0, 14, 0xff2fb36a); wall(true, .802f, .3f, .36f, 8, 12, 0xffffffff);
            box(.34f, .72f, .42f, .8f, 0, 5, 0xff2c9bd3); ln(DARK, 1.4f, .5f, .74f, 0, .5f, .74f, 8);
        } else if (st == 2) {
            tree(.9f, .12f, 24);
            box(.14f, .16f, .86f, .62f, 0, 20, 0xffdfe4e8); gable(.1f, .12f, .9f, .66f, 20, 10, 0xff8e96a4, 0xffdfe4e8, true);
            for (float t = .2f; t < .8f; t += .22f) wall(false, .622f, t, t + .16f, 0, 14, 0xff2f3a4a);
            car(.3f, .78f, 0xff2fb36a); car(.56f, .84f, WHITE); car(.78f, .76f, BLUE);
            box(.84f, .68f, .9f, .74f, 0, 12, 0xff2fb36a);
        } else if (st == 3) {
            tree(.08f, .1f, 22);
            box(.12f, .14f, .88f, .6f, 0, 24, 0xffdfe4e8); sawtooth(.12f, .14f, .88f, .6f, 24, 5, 0xff4f5a6a, GLASS);
            for (float t = .18f; t < .86f; t += .17f) wall(false, .602f, t, t + .12f, 0, 14, 0xff2f3a4a);
            parking(.12f, .68f, .88f, .96f); car(.3f, .78f, 0xff2fb36a); car(.5f, .88f, WHITE); car(.7f, .8f, 0xff2c9bd3);
        } else {
            box(.08f, .1f, .92f, .6f, 0, 28, 0xffe3e6ea);
            q(0xff4f5a6a, .08f, .1f, 28, .92f, .1f, 28, .92f, .6f, 28, .08f, .6f, 28);
            solar(.12f, .14f, .88f, .24f, 28, 2); solar(.12f, .28f, .88f, .38f, 28, 2); solar(.12f, .42f, .88f, .52f, 28, 2);
            for (float t = .16f; t < .88f; t += .14f) wall(false, .602f, t, t + .1f, 0, 16, 0xff2f3a4a);
            parking(.08f, .66f, .92f, .98f);
            for (float t = .14f; t < .88f; t += .11f) car(t, .75f + (t > .5f ? .12f : 0), t > .5f ? 0xff2fb36a : WHITE);
            tree(.06f, .62f, 16);
        }
    }
}

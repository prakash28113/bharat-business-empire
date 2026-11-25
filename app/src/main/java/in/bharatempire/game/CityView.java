package in.bharatempire.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Living City: an isometric street grid under the city skyline. Each of the 12 businesses has a plot;
 * owned businesses show the art for their growth stage, empty plots offer to build. Autos and a bus
 * drive the roads, buildings pop coin bubbles to collect, and the city turns to night after 7 pm.
 */
final class CityView extends View {
    interface Host {
        void lotTapped(int business);
        void bubbleCollected(int business);
        double bubbleValue(int business);
        /** Chip under an empty plot ("Build ₹5,000", "Lv 12"), or null for none. */
        String lotLabel(int business);
        String money(double value);
        /** A pedestrian was tapped: return a tip label (already credited) or null. */
        default String personTapped() { return null; }
        /** An empty plot was tapped (plot index 0..PLOTS-1). */
        default void plotTapped(int plot) {}
        /** Chip shown on the next free plot ("Build ₹5,000", "Lv 3"), or null. */
        default String plotLabel() { return null; }
    }

    static final int LOTS = 12;
    /** Buildable plots on the wide map: any business can stand on any free plot (12 businesses, 2 spare). */
    static final int PLOTS = 19;
    /** Plot pitch S (plot 1 + road), road width ROAD with a sidewalk SW on each side, view aspect. The town is WORLD_W screens wide; a tile is TWU of the view width. */
    static final float S = 1.8f, ROAD = 0.62f, SW = 0.07f, ASPECT = 1.114f, WORLD_W = 2.6f, TWU = .355f;
    /** Painted ground map (3024x1296): plot pad centres as fractions of the map, nearest the middle first. */
    static final float MAP_RATIO = 1296f / 3024f;
    /** Corners (fractions of the map) of each painted pad, in MAP_PLOTS order: walkers use them to stroll along the real pavements. */
    static final float[][] PAD_QUADS = {
        {0.5380f,0.4583f,0.5625f,0.4267f,0.6815f,0.5177f,0.6071f,0.6019f},
        {0.5403f,0.2755f,0.5797f,0.3287f,0.5549f,0.4606f,0.4487f,0.3866f},
        {0.2345f,0.5332f,0.3373f,0.5039f,0.3843f,0.6543f,0.2937f,0.6883f},
        {0.6465f,0.3804f,0.6759f,0.2963f,0.7688f,0.3426f,0.7589f,0.4738f},
        {0.2272f,0.3233f,0.3403f,0.2531f,0.3839f,0.3557f,0.2705f,0.4614f},
        {0.6415f,0.6042f,0.6971f,0.5517f,0.7847f,0.6867f,0.7636f,0.7323f},
        {0.1729f,0.3603f,0.2897f,0.4537f,0.2470f,0.5455f,0.1465f,0.5039f},
        {0.7305f,0.4823f,0.8075f,0.4406f,0.8727f,0.4900f,0.7907f,0.6235f},
        {0.3409f,0.6867f,0.3952f,0.6373f,0.4861f,0.7708f,0.4464f,0.8225f},
        {0.5271f,0.1806f,0.6071f,0.1582f,0.6779f,0.2963f,0.5698f,0.3410f},
        {0.1597f,0.4784f,0.1875f,0.5394f,0.1710f,0.6582f,0.0615f,0.5687f},
        {0.8125f,0.4012f,0.9120f,0.3164f,0.9517f,0.3642f,0.8707f,0.4946f},
        {0.8168f,0.1991f,0.8634f,0.2554f,0.7460f,0.3812f,0.7209f,0.3426f},
        {0.0612f,0.3302f,0.1819f,0.2431f,0.2252f,0.2917f,0.1035f,0.4213f},
        {0.1366f,0.6443f,0.2603f,0.7554f,0.2216f,0.8310f,0.1214f,0.7747f},
        {0.8538f,0.5841f,0.9692f,0.6505f,0.9180f,0.7631f,0.8300f,0.6713f},
        {0.2569f,0.1397f,0.2917f,0.2230f,0.1710f,0.3233f,0.1538f,0.2955f},
        {0.7361f,0.7222f,0.7464f,0.6960f,0.8684f,0.7207f,0.8032f,0.8727f},
        {0.4841f,0.7708f,0.5744f,0.9113f,0.4970f,0.9583f,0.4388f,0.8627f},
    };
    static final float[][] MAP_PLOTS = {
            {0.6098f, 0.5116f},
            {0.5076f, 0.3688f},
            {0.3062f, 0.5965f},
            {0.7017f, 0.3843f},
            {0.3118f, 0.3472f},
            {0.7126f, 0.6412f},
            {0.2189f, 0.4537f},
            {0.8026f, 0.5340f},
            {0.4124f, 0.7307f},
            {0.5985f, 0.2500f},
            {0.1161f, 0.5687f},
            {0.8843f, 0.4090f},
            {0.7907f, 0.2840f},
            {0.1333f, 0.3326f},
            {0.1885f, 0.7315f},
            {0.9024f, 0.6705f},
            {0.2235f, 0.2323f},
            {0.8046f, 0.7824f},
            {0.5023f, 0.8619f}};
    /** Layout of the 27 map cells by distance from the centre: P plot, H house, M shopping complex, T park (non-plot types are shuffled per city). */
    private static final String PATTERN = "PPHPPHPPHPPHPPHMPHPTHPTMHTP";
    static final long BUBBLE_MIN_MS = 25_000, BUBBLE_SPREAD_MS = 20_000, BOUNCE_MS = 320;
    private static final int INK = 0xff1e2240, CREAM = 0xffffffff, SAFFRON = 0xfff29f05, GOLD = 0xfff7c948, ART_INK = 0xff3b2414;

    /** Continuous street animation; device tests turn it off so the UI can go idle. */
    static volatile boolean animations = true;
    Host host;
    final int[] owned = new int[LOTS];
    final boolean[] buildable = new boolean[LOTS], closed = new boolean[LOTS];
    private final long[] closedAt = new long[LOTS], openedAt = new long[LOTS], builtAt = new long[LOTS];
    private static final long BUILD_MS = 750;
    private static final long SHUTTER_MS = 700;
    private android.graphics.ColorMatrixColorFilter grey;
    boolean night;

    private final Map<Integer, Bitmap> bitmaps = new HashMap<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final RectF[] lotRect = new RectF[LOTS], bubbleRect = new RectF[LOTS];
    private final long[] nextBubble = new long[LOTS], bounceAt = new long[LOTS];
    private final boolean[] bubble = new boolean[LOTS];
    private final List<float[]> particles = new ArrayList<>(); // x, y, vx, vy, age, life, color, kind(0 coin, 1 confetti), rot
    private final Random random = new Random();
    private final float density;
    private float tw, th, cx, y0, skyH;
    private int groundDay = 0xffe6cfa6, groundNight = 0xff5d5168;
    private long lastFrame;
    private final Integer[] order = new Integer[320];
    private final float[] depth = new float[320];
    /** Walkers: {axis (0 = along v, 1 = along u), fixed coordinate, start, speed, sprite, phase}. */
    private final List<float[]> walkers = new ArrayList<>();
    final int[] staff = new int[LOTS];
    /** Fewer people and effects for low-power devices. */
    static volatile boolean lowPower;
    private int walkerSeed = -1;
    // ===== wide map: plots, houses, parks, residents =====
    /** Plot each business stands on (-1 = not placed yet). Owned by MainActivity (saved) and pushed with setPlots. */
    final int[] plotOf = new int[LOTS];
    final float[] plotU = new float[PLOTS], plotV = new float[PLOTS];
    private final RectF[] plotRect = new RectF[PLOTS];
    private final int[] occ = new int[PLOTS];
    private final long[] plotBounce = new long[PLOTS];
    /** Decor cells {u0, v0, kind (0 house, 1 shopping complex), variant}, nearest the centre first. */
    private final List<float[]> decos = new ArrayList<>();
    private final List<Integer> houseIdx = new ArrayList<>();
    private final List<float[]> parkCells = new ArrayList<>();
    private final List<float[]> parkProps = new ArrayList<>();
    private int theme = 0;
    private float ww;
    private boolean panInit, canBuildAny;
    int highlightPlot = -1;
    private final int[] openShops = new int[LOTS];
    private int openCount;
    private static final int RESIDENTS = 8;
    private final int[] resCycle = new int[RESIDENTS], resShop = new int[RESIDENTS];
    private final float[][][] resPts = new float[RESIDENTS][][];
    /** Camera: 1 = whole city; up to MAX_ZOOM with panning. */
    static final float MAX_ZOOM = 2.4f;
    float zoom = 1, panX, panY;
    private android.view.ScaleGestureDetector scaler;
    private float downX, downY, lastX, lastY; private boolean dragging, scaling;

    CityView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        for (int i = 0; i < LOTS; i++) { lotRect[i] = new RectF(); bubbleRect[i] = new RectF(); }
        for (int p = 0; p < PLOTS; p++) plotRect[p] = new RectF();
        Arrays.fill(plotOf, -1); Arrays.fill(occ, -1);
        buildLayout();
        label.setTypeface(FigmaUi.gameHeavy());
        label.setTextAlign(Paint.Align.CENTER);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        dash.setStyle(Paint.Style.STROKE);
        setFocusable(true);
        setClickable(true);
        scaler = new android.view.ScaleGestureDetector(context, new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScaleBegin(android.view.ScaleGestureDetector d) { scaling = true; if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true); return true; }
            @Override public boolean onScale(android.view.ScaleGestureDetector d) { zoomAround(zoom * d.getScaleFactor(), d.getFocusX(), d.getFocusY()); return true; }
        });
    }

    /** Sets the zoom keeping the screen point (fx, fy) fixed, then clamps the pan to the town edges. */
    void zoomAround(float z, float fx, float fy) {
        float nz = Math.max(1, Math.min(MAX_ZOOM, z));
        float wx = (fx - panX) / zoom, wy = (fy - panY) / zoom;
        zoom = nz; panX = fx - wx * zoom; panY = fy - wy * zoom;
        clampPan(); invalidate();
    }
    void zoomBy(float factor) {
        final float target = Math.max(1, Math.min(MAX_ZOOM, zoom * factor)), cx0 = getWidth() / 2f, cy0 = getHeight() * .55f;
        if (!animations) { zoomAround(target, cx0, cy0); return; }
        final float from = zoom;
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0, 1); a.setDuration(260);
        a.addUpdateListener(v -> zoomAround(from + (target - from) * (float) v.getAnimatedValue(), cx0, cy0)); a.start();
    }
    void resetZoom() { zoom = 1; panX = -(ww - getWidth()) / 2f; panY = 0; clampPan(); invalidate(); }
    private void clampPan() {
        float w = getWidth(), h = getHeight(), wide = ww > 0 ? ww : w;
        panX = Math.min(0, Math.max(w - wide * zoom, panX)); panY = Math.min(0, Math.max(h - h * zoom, panY));
    }
    /** Brings a world x into the middle 60% of the view (instant). */
    void revealX(float wx) {
        float w = getWidth(); if (w <= 0) return;
        float sxp = wx * zoom + panX;
        if (sxp < w * .2f || sxp > w * .8f) { panX = w / 2f - wx * zoom; clampPan(); invalidate(); }
    }
    /** Smoothly centres the view on a world x. */
    void panToWorldX(float wx) {
        final float w = getWidth(); if (w <= 0) return;
        final float target = Math.max(w - (ww > 0 ? ww : w) * zoom, Math.min(0, w / 2f - wx * zoom)), from = panX;
        if (!animations) { panX = target; invalidate(); return; }
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0, 1); a.setDuration(420);
        a.addUpdateListener(v -> { panX = from + (target - from) * (float) v.getAnimatedValue(); clampPan(); invalidate(); }); a.start();
    }
    boolean occupied(int j) { return j >= 0 && j < LOTS && plotOf[j] >= 0 && (owned[j] > 0 || constructing[j]); }
    /** Plot of business j (its own, else the one it would get). */
    int plot(int j) { return plotOf[j] >= 0 ? plotOf[j] : Math.max(0, Math.min(PLOTS - 1, j)); }
    private void rebuildOcc() { Arrays.fill(occ, -1); for (int j = 0; j < LOTS; j++) if (occupied(j)) occ[plotOf[j]] = j; }
    /** Which plot each business stands on (index per business, -1 = none). */
    void setPlots(int[] p) {
        for (int j = 0; j < LOTS; j++) plotOf[j] = p != null && j < p.length && p[j] >= 0 && p[j] < PLOTS ? p[j] : -1;
        rebuildOcc(); invalidate();
    }
    /** Free plot nearest the centre, or -1. */
    int freePlot() { rebuildOcc(); for (int p = 0; p < PLOTS; p++) if (occ[p] < 0 && !plotTaken(p)) return p; return -1; }
    private boolean plotTaken(int p) { for (int j = 0; j < LOTS; j++) if (plotOf[j] == p) return true; return false; }
    int plotCount() { return PLOTS; }
    int plotOfLot(int j) { return plotOf[j]; }
    RectF lotRectOf(int j) { return lotRect[j]; }
    float worldWidth() { return ww > 0 ? ww : getWidth(); }
    boolean plotFree(int p) { return p >= 0 && p < PLOTS && !plotTaken(p); }
    /** Business plot under a screen point at the current zoom, or -1. */
    int lotAt(float sxp, float syp) {
        float x = (sxp - panX) / zoom, y = (syp - panY) / zoom;
        int hit = -1; float best = -1;
        for (int j = 0; j < LOTS; j++) {
            if (!occupied(j)) continue;
            RectF r = lotRect[j];
            boolean inside = owned[j] > 0 ? (x >= r.left + r.width() * .12f && x <= r.right - r.width() * .12f && y >= r.top + r.height() * .15f && y <= r.bottom) : r.contains(x, y);
            float d = plotU[plotOf[j]] + plotV[plotOf[j]];
            if (inside && d > best) { best = d; hit = j; }
        }
        return hit;
    }
    /** Empty plot under a screen point, or -1. */
    int plotAt(float sxp, float syp) {
        float x = (sxp - panX) / zoom, y = (syp - panY) / zoom;
        int hit = -1; float best = -1;
        for (int p = 0; p < PLOTS; p++) {
            if (plotTaken(p) || !plotRect[p].contains(x, y)) continue;
            float d = plotU[p] + plotV[p];
            if (d > best) { best = d; hit = p; }
        }
        return hit;
    }
    /** Screen position of a plot's centre at the current zoom; scrolls it into view first (for tests and hints). */
    float[] plotScreenCenter(int p) {
        float wx = sx(plotU[p] + .5f, plotV[p] + .5f), wy = sy(plotU[p] + .5f, plotV[p] + .5f) - th * .2f;
        revealX(wx);
        return new float[]{wx * zoom + panX, wy * zoom + panY};
    }
    float[] lotScreenCenter(int j) {
        int p = plotOf[j] >= 0 ? plotOf[j] : Math.max(0, freePlot());
        return plotScreenCenter(p);
    }

    /** Lays out the 27 map cells (unit space, the same on every phone): plots first, houses between them, parks and a shopping complex around. */
    private void buildLayout() {
        final float tw0 = TWU, th0 = tw0 / 2, cx0 = WORLD_W / 2, y00 = .6667f * .82f, yc = y00 + (ASPECT - y00) * .5f;
        List<float[]> cells = new ArrayList<>();
        for (int m = 0; m < 12; m++) for (int d = -14; d <= 14; d++) {
            if (((d - m) & 1) != 0) continue;
            float X = cx0 + d * S * tw0 / 2, Y = y00 + (m * S + 1) * th0 / 2;
            if (X < S * tw0 * .33f || X > WORLD_W - S * tw0 * .33f || Y > ASPECT - th0 * .12f) continue;
            cells.add(new float[]{((m + d) / 2) * S, ((m - d) / 2) * S, X, Y});
        }
        final float fcx = cx0, fyc = yc;
        java.util.Collections.sort(cells, (a, b) -> { int c = Float.compare(Math.abs(a[2] - fcx) + Math.abs(a[3] - fyc) * 1.6f, Math.abs(b[2] - fcx) + Math.abs(b[3] - fyc) * 1.6f); return c != 0 ? c : Float.compare(a[2], b[2]); });
        char[] types = new char[cells.size()]; List<Integer> freeRanks = new ArrayList<>();
        for (int r = 0; r < types.length; r++) { types[r] = r < PATTERN.length() ? PATTERN.charAt(r) : 'H'; if (types[r] != 'P') freeRanks.add(r); }
        List<Character> pool = new ArrayList<>(); for (int r : freeRanks) pool.add(types[r]);
        java.util.Collections.shuffle(pool, new Random(1000L + theme * 977L));
        for (int k = 0; k < freeRanks.size(); k++) types[freeRanks.get(k)] = pool.get(k);
        decos.clear(); houseIdx.clear(); parkCells.clear(); parkProps.clear();
        int p = 0;
        for (int r = 0; r < cells.size(); r++) {
            float[] c = cells.get(r);
            switch (types[r]) {
                case 'P': if (p < PLOTS) { plotU[p] = c[0]; plotV[p] = c[1]; p++; } break;
                case 'M': decos.add(new float[]{c[0], c[1], 1, 0}); break;
                case 'T': parkCells.add(new float[]{c[0], c[1]}); break;
                default: houseIdx.add(decos.size()); decos.add(new float[]{c[0], c[1], 0, (r * 5 + theme) % 3});
            }
        }
        int[] arts = {CityArt.TREE_NEEM, CityArt.TREE_PINK, CityArt.LAMP, CityArt.BENCH, CityArt.PLANTS, CityArt.MARIGOLD, CityArt.TREE_NEEM, CityArt.TREE_PINK, CityArt.BENCH};
        float[][] at = {{.2f, .22f}, {.78f, .2f}, {.5f, .52f}, {.22f, .8f}, {.8f, .78f}};
        for (int q = 0; q < parkCells.size(); q++) for (int k = 0; k < at.length; k++) {
            float[] pc = parkCells.get(q);
            parkProps.add(new float[]{pc[0] + at[k][0], pc[1] + at[k][1], arts[(q * 3 + k + theme) % arts.length]});
        }
        decos.clear(); houseIdx.clear(); parkCells.clear(); parkProps.clear();   // the painted map carries the houses, parks and trees
        placePlots();
        resetPeople();
    }
    /** Each city gets its own mix of houses, shops and parks (plots never move). */
    void setTheme(int t) { if (t != theme) { theme = t; buildLayout(); invalidate(); } }
    /** Puts every plot on its painted pad: inverts the iso projection so sprites, taps and chips land on the map. */
    private void placePlots() {
        if (tw <= 0) return;
        float mh = ww * MAP_RATIO;
        for (int p = 0; p < PLOTS; p++) {
            float x = MAP_PLOTS[p][0] * ww, y = MAP_PLOTS[p][1] * mh;
            float a = 2 * (y - y0) / th, b = 2 * (x - cx) / tw;
            plotU[p] = (a + b) / 2 - .5f; plotV[p] = (a - b) / 2 - .5f;
        }
    }
    private void resetPeople() { walkerSeed = -1; vehInit = false; Arrays.fill(resCycle, -1); }

    /** Binds live state. Newly built businesses get their first coin bubble after a few seconds. */
    void set(int[] ownedCounts, boolean[] canBuild, boolean isNight) { set(ownedCounts, canBuild, null, isNight); }

    void set(int[] ownedCounts, boolean[] canBuild, boolean[] closedNow, boolean isNight) {
        long now = SystemClock.uptimeMillis();
        for (int i = 0; i < LOTS; i++) {
            int n = i < ownedCounts.length ? Math.max(0, ownedCounts[i]) : 0;
            if (n > 0 && (owned[i] == 0 || nextBubble[i] == 0)) nextBubble[i] = now + 5_000 + random.nextInt(12_000);
            owned[i] = n;
            buildable[i] = canBuild != null && i < canBuild.length && canBuild[i];
            closed[i] = closedNow != null && i < closedNow.length && closedNow[i] && n > 0;
            if (closed[i]) bubble[i] = false;
        }
        night = isNight;
        canBuildAny = false; for (int i = 0; i < LOTS; i++) if (buildable[i]) canBuildAny = true;
        rebuildOcc();
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, Math.round(w * ASPECT));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        ww = w * WORLD_W;
        tw = w * TWU;
        th = tw / 2f;
        cx = ww / 2f;
        skyH = w * 960f / 1440f;
        y0 = 0f;   // the painted map starts at the top of the view
        placePlots();
        if (!panInit && w > 0) { panX = -(ww - w) / 2f; panInit = true; } else clampPan();
        resetPeople();
        groundDay = sampleBottom(CityArt.SKY_DAY, groundDay);
        groundNight = sampleBottom(CityArt.SKY_NIGHT, groundNight);
    }

    float sx(float u, float v) { return cx + (u - v) * tw / 2f; }
    float sy(float u, float v) { return y0 + (u + v) * th / 2f; }

    private Bitmap bitmap(int res) {
        Bitmap b = bitmaps.get(res);
        if (b == null) {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            b = BitmapFactory.decodeResource(getResources(), res, o);
            if (b != null) bitmaps.put(res, b);
        }
        return b;
    }

    private int sampleBottom(int res, int fallback) {
        Bitmap b = bitmap(res);
        if (b == null) return fallback;
        long r = 0, g = 0, bl = 0; int n = 0, y = b.getHeight() - 3;
        for (int x = 0; x < b.getWidth(); x += 16) { int c = b.getPixel(x, y); r += Color.red(c); g += Color.green(c); bl += Color.blue(c); n++; }
        return n == 0 ? fallback : Color.rgb((int) (r / n), (int) (g / n), (int) (bl / n));
    }

    @Override protected void onDraw(Canvas canvas) {
        long drawStart = System.nanoTime();
        long now = SystemClock.uptimeMillis();
        float dt = lastFrame == 0 ? 0 : Math.min(.05f, (now - lastFrame) / 1000f);
        lastFrame = now;
        int w = getWidth(), h = getHeight();
        canvas.drawColor(night ? groundNight : groundDay);
        canvas.save();
        canvas.translate(panX, panY);
        canvas.scale(zoom, zoom);
        Bitmap sky = null;   // the painted map includes the bay and skyline
        if (sky != null) {
            // One skyline, scaled up a little and slid slowly against the town (parallax): it never repeats and never has a seam.
            paint.setColorFilter(null); paint.setAlpha(255);
            float visL = -panX / zoom, visW = w / zoom, skyW = w * 1.2f, skyHh = skyH * 1.2f;
            float travel = Math.max(1f, ww * zoom - w), prog = Math.max(0f, Math.min(1f, -panX / travel));
            float left = visL - (skyW - visW) * prog;
            rect.set(left, skyH - skyHh, left + skyW, skyH); canvas.drawBitmap(sky, null, rect, paint);
        }
        drawRoads(canvas, w, h, now);
        float tFest = now / 1000f; drawFestivalBack(canvas, w, tFest, dt, now);
        // Depth-sorted scene: businesses, houses, park props, vehicles and people.
        refreshOpen();
        int count = 0;
        float vx0 = -panX / zoom - tw * 1.6f, vx1 = (w - panX) / zoom + tw * 1.6f;
        for (int i = 0; i < LOTS; i++) { if (!occupied(i)) continue; order[count] = i; depth[count++] = plotU[plotOf[i]] + plotV[plotOf[i]] + 1f; }
        int shown = parkPropsShown();
        for (int d = 0; d < shown; d++) { float[] pp = parkProps.get(d); float px = sx(pp[0], pp[1]); if (px < vx0 || px > vx1) continue; order[count] = 100 + d; depth[count++] = pp[0] + pp[1]; }
        float t = now / 1000f;
        float[] vehicleDepth = vehicles(t, dt);
        for (int k = 0; k < VEHICLES; k++) { if (vehicleAlpha(k) <= 0) continue; order[count] = 200 + k; depth[count++] = vehicleDepth[k]; }
        ensureWalkers();
        for (int k = 0; k < walkers.size() && k < 16; k++) { float[] p = walkerPos(k, t); order[count] = 300 + k; depth[count++] = p[0] + p[1]; }
        for (int j = 0; j < LOTS && count < order.length - 40; j++) { if (!occupied(j)) continue; int n = customers(j); for (int c = 0; c < n; c++) { float[] p = customerState(j, c, t); if (p[4] == 0) continue; order[count] = 400 + j * 3 + c; depth[count++] = Math.max(p[0] + p[1], plotU[plotOf[j]] + plotV[plotOf[j]] + 1f) + .02f + c * .001f; } }
        for (int d = 0; d < decos.size(); d++) { float[] c = decos.get(d); float px = sx(c[0] + .5f, c[1] + .5f); if (px < vx0 || px > vx1) continue; order[count] = 500 + d; depth[count++] = c[0] + c[1] + 1f; }
        int rc = residentCount();
        for (int k = 0; k < rc; k++) { float[] p = residentState(k, t); if (p[4] == 0) continue; order[count] = 600 + k; depth[count++] = p[0] + p[1] + .01f; }
        Integer[] items = Arrays.copyOf(order, count);
        final float[] dd = Arrays.copyOf(depth, count);
        Integer[] idx = new Integer[count];
        for (int i = 0; i < count; i++) idx[i] = i;
        Arrays.sort(idx, (a, b) -> Float.compare(dd[a], dd[b]));
        for (Integer k : idx) {
            int item = items[k];
            if (item < LOTS) drawLot(canvas, item, now);
            else if (item < 200) drawParkProp(canvas, item - 100);
            else if (item < 300) drawVehicle(canvas, item - 200, t);
            else if (item < 400) { float[] p = walkerPos(item - 300, t); drawPerson(canvas, (int) walkers.get(item - 300)[4], p[0], p[1], p[2] == 1, t * 9 + walkers.get(item - 300)[5], true); }
            else if (item < 500) { int j = (item - 400) / 3, c = (item - 400) % 3; float[] p = customerState(j, c, t); drawPerson(canvas, (j * 3 + c + 2) % CityArt.PEOPLE.length, p[0], p[1], p[2] == 1, p[3] == 1 ? t * 9 + c : t * 2 + j + c, p[3] == 1); if (p[3] == 0 && j == 0) drawChai(canvas, p[0], p[1], p[2] == 1, t + c * 1.7f); else if (j > 0 && (p[3] == 0 || (t + j * 3.7f + c * 8.3f) % CUSTOMER_CYCLE > WALK_IN + STAY)) drawProp(canvas, j, p[0], p[1], p[2] == 1); }
            else if (item < 600) drawDeco(canvas, item - 500);
            else drawResident(canvas, item - 600, t);
        }
        drawFestivalFront(canvas, w, t);
        drawConstruction(canvas, t, now);
        chatter(t, now);
        drawHighlight(canvas, t);
        drawChips(canvas);
        drawBubbles(canvas, now);
        drawChat(canvas, now);
        drawParticles(canvas, dt);
        canvas.restore();
        frames++;
        drawNs += System.nanoTime() - drawStart;
        scheduleTick();
    }

    /** One paced redraw loop. Extra invalidate() calls (taps, income ticks) must not start extra loops,
     *  or redraw chains pile up and the city draws far faster than the screen refreshes. */
    private boolean tickQueued;
    private final Runnable tick = () -> { tickQueued = false; invalidate(); };
    private void scheduleTick() {
        if (tickQueued || !animations || !isShown() || !hasWindowFocus()) return;
        tickQueued = true;
        if (lowPower) postDelayed(tick, 50); else postOnAnimation(tick);
    }
    @Override protected void onDetachedFromWindow() { removeCallbacks(tick); tickQueued = false; super.onDetachedFromWindow(); }

    private ColorMatrixColorFilter nightTint;
    private Bitmap[] mapDay, mapNight; private boolean mapFailed; private int mapScaledW = -1;
    /** True while the painted ground map is usable. */
    private boolean painted() { return !mapFailed; }
    /** Cuts the map into three strips pre-scaled to the screen, so each frame only blits (no per-frame scaling) and every GPU texture stays small.
     *  The full-size source is dropped straight away; the night copy is dimmed once, only when first needed. */
    private void ensureScaledMap() {
        int wantW = Math.round(ww);
        if (wantW <= 0 || (mapDay != null && mapScaledW == wantW)) return;
        mapDay = null; mapNight = null;
        Bitmap full = bitmap(CityArt.MAP_MUMBAI);
        if (full == null) { mapFailed = true; return; }
        int n = 3, srcW = full.getWidth() / n, sw = (int) Math.ceil(ww / n) + 1, sh = Math.max(1, Math.round(ww * MAP_RATIO));
        Bitmap[] day = new Bitmap[n];
        for (int i = 0; i < n; i++) {
            Bitmap strip = Bitmap.createBitmap(full, i * srcW, 0, i == n - 1 ? full.getWidth() - i * srcW : srcW, full.getHeight());
            day[i] = Bitmap.createScaledBitmap(strip, sw, sh, true);
            if (strip != day[i]) strip.recycle();
        }
        bitmaps.remove(CityArt.MAP_MUMBAI); full.recycle();
        mapDay = day; mapScaledW = wantW;
    }
    private void ensureNightMap() {
        if (mapNight != null || mapDay == null) return;
        if (nightTint == null) nightTint = new ColorMatrixColorFilter(new float[]{.66f, 0, 0, 0, 0, 0, .66f, 0, 0, 0, 0, 0, .66f, 0, 0, 0, 0, 0, 1, 0});
        Paint cp = new Paint(); cp.setColorFilter(nightTint);
        Bitmap[] nt = new Bitmap[mapDay.length];
        for (int i = 0; i < nt.length; i++) { nt[i] = Bitmap.createBitmap(mapDay[i].getWidth(), mapDay[i].getHeight(), Bitmap.Config.RGB_565); new Canvas(nt[i]).drawBitmap(mapDay[i], 0, 0, cp); }
        mapNight = nt;
    }
    private void drawRoads(Canvas canvas, int w, int h, long now) {
        if (painted()) {
            paint.setStyle(Paint.Style.FILL); paint.setAlpha(255); paint.setColorFilter(null);
            ensureScaledMap(); if (night) ensureNightMap();
            Bitmap[] strips = night && mapNight != null ? mapNight : mapDay;
            if (strips == null) { paint.setColorFilter(null); for (int p = 0; p < PLOTS; p++) if (!plotTaken(p)) drawEmptyPlot(canvas, p, now); return; }
            float tileW = ww / strips.length, mh = ww * MAP_RATIO, vl = -panX / zoom, vr = (w - panX) / zoom;
            paint.setFilterBitmap(zoom != 1f);   // 1:1 blits at the default zoom are the cheapest draw there is
            for (int i = 0; i < strips.length; i++) {
                float l = i * tileW; if (l + tileW < vl || l > vr) continue;   // off-screen strips are never drawn
                rect.set(l, 0, l + tileW + 1f, mh); canvas.drawBitmap(strips[i], null, rect, paint);
            }
            paint.setColorFilter(null);
            for (int p = 0; p < PLOTS; p++) if (!plotTaken(p)) drawEmptyPlot(canvas, p, now);
            return;
        }
        paint.setColorFilter(null);
        paint.setStyle(Paint.Style.FILL);
        canvas.save();
        canvas.clipRect(0, y0, ww, h);
        // Sidewalk colour everywhere; roads and parks go on top.
        paint.setColor(night ? 0xff6f6774 : 0xffded2bd); canvas.drawRect(0, y0, ww, h, paint);
        float umin = 1e9f, umax = -1e9f, vmin = 1e9f, vmax = -1e9f;
        float[][] corner = {{0, y0}, {ww, y0}, {0, h}, {ww, h}};
        for (float[] c : corner) { float xx = (c[0] - cx) * 2 / tw, yy = (c[1] - y0) * 2 / th, u = (xx + yy) / 2, v = (yy - xx) / 2; umin = Math.min(umin, u); umax = Math.max(umax, u); vmin = Math.min(vmin, v); vmax = Math.max(vmax, v); }
        int i0 = (int) Math.floor(umin / S) - 1, i1 = (int) Math.ceil(umax / S) + 1, j0 = (int) Math.floor(vmin / S) - 1, j1 = (int) Math.ceil(vmax / S) + 1;
        float ulo = i0 * S - ROAD, uhi = i1 * S + 1, vlo2 = j0 * S - ROAD, vhi2 = j1 * S + 1;
        paint.setColor(night ? 0xff4a4552 : 0xff8f8a86);
        for (int i = i0; i <= i1; i++) { float a = i * S - ROAD + SW, b = i * S - SW; quad(a, vlo2, b, vlo2, b, vhi2, a, vhi2); canvas.drawPath(path, paint); }
        for (int j = j0; j <= j1; j++) { float a = j * S - ROAD + SW, b = j * S - SW; quad(ulo, a, uhi, a, uhi, b, ulo, b); canvas.drawPath(path, paint); }
        // Dashed centre lines only along plot sides (none inside crossings), drawn as one path.
        dash.setColor(night ? 0xccffd66b : 0xeefff6e5);
        dash.setStrokeWidth(2f * density);
        dash.setPathEffect(new DashPathEffect(new float[]{7 * density, 7 * density}, 0));
        path.reset();
        for (int i = i0; i <= i1; i++) {
            float m = i * S - ROAD / 2f;
            for (int j = j0; j <= j1; j++) {
                float s0 = j * S, s1 = j * S + 1;
                path.moveTo(sx(m, s0), sy(m, s0)); path.lineTo(sx(m, s1), sy(m, s1));
                path.moveTo(sx(s0, m), sy(s0, m)); path.lineTo(sx(s1, m), sy(s1, m));
            }
        }
        canvas.drawPath(path, dash);
        // Parks.
        for (float[] pk : parkCells) {
            float u0 = pk[0], v0 = pk[1];
            quad(u0, v0, u0 + 1, v0, u0 + 1, v0 + 1, u0, v0 + 1);
            paint.setColor(night ? 0xff3f5a46 : 0xff7dbb5c); canvas.drawPath(path, paint);
            quad(u0 + .38f, v0 + .02f, u0 + .5f, v0 + .02f, u0 + .5f, v0 + .98f, u0 + .38f, v0 + .98f);
            paint.setColor(night ? 0xff7b6f66 : 0xffe9d9b8); canvas.drawPath(path, paint);
        }
        // Empty plots: green pads with a dashed outline and a plus; saffron when something can be built.
        for (int p = 0; p < PLOTS; p++) if (!plotTaken(p)) drawEmptyPlot(canvas, p, now);
        canvas.restore();
    }

    private void drawEmptyPlot(Canvas canvas, int p, long now) {
        float u0 = plotU[p], v0 = plotV[p];
        quad(u0, v0, u0 + 1, v0, u0 + 1, v0 + 1, u0, v0 + 1);
        plotRect[p].set(sx(u0, v0 + 1), sy(u0, v0), sx(u0 + 1, v0), sy(u0 + 1, v0 + 1));
        long age = now - plotBounce[p];
        float pop = age >= 0 && age < BOUNCE_MS ? 1 + .06f * (float) Math.sin(Math.PI * age / BOUNCE_MS) : 1;
        if (painted()) {   // the painted pad already shows the outline and the plus; glow it when something can be built
            if (canBuildAny) {   // outline of the exact footprint diamond, so the preview matches where the building will stand
                float in = .07f;
                quad(u0 + in, v0 + in, u0 + 1 - in, v0 + in, u0 + 1 - in, v0 + 1 - in, u0 + in, v0 + 1 - in);
                canvas.save(); canvas.scale(pop, pop, sx(u0 + .5f, v0 + .5f), sy(u0 + .5f, v0 + .5f));
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(3f * density); paint.setColor(SAFFRON); paint.setAlpha(150 + (int) (90 * Math.sin(now / 260.0)));
                canvas.drawPath(path, paint); paint.setAlpha(255); paint.setStyle(Paint.Style.FILL);
                canvas.restore();
            }
            return;
        }
        canvas.save(); canvas.scale(pop, pop, sx(u0 + .5f, v0 + .5f), sy(u0 + .5f, v0 + .5f));
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(night ? 0xff4f6c55 : 0xff8fcb6e);
        canvas.drawPath(path, paint);
        stroke.setColor(0xffffffff); stroke.setAlpha(150); stroke.setStrokeWidth(1.5f * density);
        canvas.drawPath(path, stroke);
        stroke.setAlpha(255);
        float in = .14f;
        quad(u0 + in, v0 + in, u0 + 1 - in, v0 + in, u0 + 1 - in, v0 + 1 - in, u0 + in, v0 + 1 - in);
        dash.setColor(canBuildAny ? SAFFRON : 0xccfff6e5);
        dash.setStrokeWidth(2.4f * density);
        dash.setPathEffect(new DashPathEffect(new float[]{7 * density, 6 * density}, (now / 40f) % (13 * density)));
        canvas.drawPath(path, dash);
        float x = sx(u0 + .5f, v0 + .5f), y = sy(u0 + .5f, v0 + .5f), r = th * .2f;
        paint.setColor(canBuildAny ? SAFFRON : 0xccffffff); canvas.drawCircle(x, y, r, paint);
        stroke.setColor(canBuildAny ? 0xffffffff : 0xff6b8f5a); stroke.setStrokeWidth(2.6f * density); stroke.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(x - r * .5f, y, x + r * .5f, y, stroke); canvas.drawLine(x, y - r * .5f, x, y + r * .5f, stroke);
        stroke.setStrokeCap(Paint.Cap.BUTT);
        canvas.restore();
    }

    /** How many park props show: grows with the neighbourhood level (0..5). */
    private int parkPropsShown() { int total = parkProps.size(); return Math.min(total, (int) Math.ceil(total * (1 + Math.max(0, Math.min(5, neighbourhood))) / 6f)); }

    private void drawParkProp(Canvas canvas, int d) {
        float[] pp = parkProps.get(d);
        int res = (int) pp[2];
        Bitmap b = bitmap(res);
        if (b == null) return;
        float x = sx(pp[0], pp[1]), y = sy(pp[0], pp[1]);
        float dw = tw * (res == CityArt.LAMP ? .22f : res == CityArt.BENCH || res == CityArt.MARIGOLD || res == CityArt.PLANTS ? .34f : .5f), dh = dw * b.getHeight() / b.getWidth();
        if (night && res == CityArt.LAMP) {
            paint.setShader(new RadialGradient(x, y - dh * .75f, tw * .4f, 0x88ffd66b, 0x00ffd66b, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y - dh * .75f, tw * .4f, paint);
            paint.setShader(null);
        }
        rect.set(x - dw / 2, y - dh * .92f, x + dw / 2, y + dh * .08f);
        paint.setColorFilter(night ? new LightingColorFilter(0xffb4b6d6, 0x00140c20) : null);
        paint.setAlpha(255); canvas.drawBitmap(b, null, rect, paint);
        paint.setColorFilter(null);
    }

    /** Houses (three looks) and the shopping complex between the businesses. */
    private void drawDeco(Canvas canvas, int d) {
        float[] c = decos.get(d);
        boolean mall = c[2] == 1;
        Bitmap b = bitmap(mall ? CityArt.MALL : CityArt.HOMES[(int) c[3] % CityArt.HOMES.length]);
        if (b == null) return;
        float u0 = c[0], v0 = c[1], mx = sx(u0 + .5f, v0 + .5f), by = sy(u0 + 1, v0 + 1);
        float dw = tw * 1.0f, dh = dw * b.getHeight() / b.getWidth();
        rect.set(mx - dw / 2, by + th * .04f - dh, mx + dw / 2, by + th * .04f);
        if (night) {
            paint.setColorFilter(null);
            paint.setShader(new RadialGradient(mx, sy(u0 + .5f, v0 + .5f), tw * .6f, 0x55ffb347, 0x00ffb347, Shader.TileMode.CLAMP));
            canvas.drawCircle(mx, sy(u0 + .5f, v0 + .5f), tw * .6f, paint);
            paint.setShader(null);
        }
        paint.setColorFilter(night ? new LightingColorFilter(0xffb4b6d6, 0x00140c20) : null);
        paint.setAlpha(255); canvas.drawBitmap(b, null, rect, paint);
        paint.setColorFilter(null);
    }

    private void quad(float u1, float v1, float u2, float v2, float u3, float v3, float u4, float v4) {
        path.reset();
        path.moveTo(sx(u1, v1), sy(u1, v1)); path.lineTo(sx(u2, v2), sy(u2, v2)); path.lineTo(sx(u3, v3), sy(u3, v3)); path.lineTo(sx(u4, v4), sy(u4, v4)); path.close();
    }

    private ColorMatrixColorFilter gradeFilter;
    /** Softens the glossy 3D render toward the map's painted palette: slightly less saturated, a touch warmer and flatter. */
    private ColorMatrixColorFilter spriteGrade() {
        if (gradeFilter == null) {
            android.graphics.ColorMatrix m = new android.graphics.ColorMatrix(); m.setSaturation(.80f);
            android.graphics.ColorMatrix t = new android.graphics.ColorMatrix(new float[]{.93f, 0, 0, 0, 14, 0, .91f, 0, 0, 11, 0, 0, .86f, 0, 8, 0, 0, 0, 1, 0});
            m.postConcat(t); gradeFilter = new ColorMatrixColorFilter(m);
        }
        return gradeFilter;
    }
    private void drawLot(Canvas canvas, int j, long now) {
        if (!occupied(j)) return;
        float u0 = plotU[plotOf[j]], v0 = plotV[plotOf[j]];
        float bx = sx(u0 + 1, v0 + 1), by = sy(u0 + 1, v0 + 1), mx = sx(u0 + .5f, v0 + .5f), my = sy(u0 + .5f, v0 + .5f);
        int stage = CityArt.stage(owned[j]);
        if (stage > 0) {
            Bitmap b = bitmap(CityArt.SPRITES[j][stage - 1]);
            if (b == null) return;
            // Sprites are painted on their own isometric plinth in the map's art style: the plinth is ~94% of the pad, so a business sits on its
            // plot like the map's own buildings. Very tall towers are capped so they never dwarf the monuments.
            float ar = b.getHeight() / (float) b.getWidth(), dw = tw * .94f, dh = dw * ar;
            if (dh > tw * 2.0f) { dh = tw * 2.0f; dw = dh / ar; }
            float bottom = my + dw * .26f;
            lotRect[j].set(mx - dw / 2, bottom - dh, mx + dw / 2, bottom);
            if (night) {
                paint.setColorFilter(null);
                paint.setShader(new RadialGradient(mx, my, tw * .7f, 0x66ffb347, 0x00ffb347, Shader.TileMode.CLAMP));
                canvas.drawCircle(mx, my, tw * .7f, paint);
                paint.setShader(null);
            }
            float age = now - bounceAt[j];
            float s = age >= 0 && age < BOUNCE_MS ? 1 + .12f * (float) Math.sin(Math.PI * age / BOUNCE_MS) : 1;
            long ba = now - builtAt[j];
            if (builtAt[j] > 0 && ba < BUILD_MS) { float t = ba / (float) BUILD_MS, c = 1.7f; float back = 1 + (c + 1) * (float) Math.pow(t - 1, 3) + c * (float) Math.pow(t - 1, 2); s *= .15f + .85f * back; }
            canvas.save();
            canvas.scale(s, s, mx, bottom);
            float shut = shutter(j, now);
            if (shut > 0) {
                int layer = canvas.saveLayer(lotRect[j], null);
                paint.setColorFilter(closed[j] ? greyFilter() : null);
                paint.setAlpha(255); canvas.drawBitmap(b, null, lotRect[j], paint);
                paint.setColorFilter(null);
                paint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC_ATOP));
                float top = lotRect[j].bottom - lotRect[j].height() * .62f * shut;
                paint.setStyle(Paint.Style.FILL); paint.setColor(0xd96d7280);
                canvas.drawRect(lotRect[j].left, top, lotRect[j].right, lotRect[j].bottom, paint);
                paint.setColor(0x66303440);
                for (float yy = top + 5 * density; yy < lotRect[j].bottom; yy += 6 * density) canvas.drawRect(lotRect[j].left, yy, lotRect[j].right, yy + 1.4f * density, paint);
                paint.setXfermode(null);
                canvas.restoreToCount(layer);
            } else {
                paint.setColorFilter(night ? new LightingColorFilter(0xffa8a8a8, 0x00000000) : null);   // night: the same neutral dim as the map
                paint.setAlpha(255); canvas.drawBitmap(b, null, lotRect[j], paint);
            }
            canvas.restore();
            paint.setColorFilter(null);
        } else {
            quad(u0, v0, u0 + 1, v0, u0 + 1, v0 + 1, u0, v0 + 1);
            lotRect[j].set(sx(u0, v0 + 1), sy(u0, v0), sx(u0 + 1, v0), sy(u0 + 1, v0 + 1));
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(night ? 0xff4f6c55 : 0xff8fcb6e);
            canvas.drawPath(path, paint);
            stroke.setColor(0xffffffff); stroke.setAlpha(150); stroke.setStrokeWidth(1.5f * density);
            canvas.drawPath(path, stroke);
            stroke.setAlpha(255);
            float in = .14f;
            quad(u0 + in, v0 + in, u0 + 1 - in, v0 + in, u0 + 1 - in, v0 + 1 - in, u0 + in, v0 + 1 - in);
            dash.setColor(buildable[j] ? SAFFRON : 0xccfff6e5);
            dash.setStrokeWidth(2.4f * density);
            dash.setPathEffect(new DashPathEffect(new float[]{7 * density, 6 * density}, (now / 40f) % (13 * density)));
            canvas.drawPath(path, dash);
            // No flags: the saffron dashed outline already marks plots you can build.
        }
    }

    private void drawChips(Canvas canvas) {
        if (host == null) return;
        for (int j = 0; j < LOTS; j++) if (owned[j] > 0 && closed[j] && lotRect[j].width() > 0) closedChip(canvas, lotRect[j].centerX(), lotRect[j].top + lotRect[j].height() * .42f);
        for (int j = 0; j < LOTS; j++) {
            if (owned[j] > 0 || !occupied(j)) continue;   // construction countdown
            String text = host.lotLabel(j);
            if (text == null) continue;
            float u0 = plotU[plotOf[j]], v0 = plotV[plotOf[j]];
            chip(canvas, text, sx(u0 + .5f, v0 + .5f), sy(u0 + .5f, v0 + .5f) + th * .28f, CREAM, false);
        }
        int fp = freePlot();
        String pl = fp >= 0 ? host.plotLabel() : null;
        if (pl != null) chip(canvas, pl, sx(plotU[fp] + .5f, plotV[fp] + .5f), sy(plotU[fp] + .5f, plotV[fp] + .5f) + th * .36f, canBuildAny ? SAFFRON : CREAM, canBuildAny);
    }

    private void closedChip(Canvas canvas, float x, float y) {
        label.setTextSize(11.5f * density);
        String t = "CLOSED · TAX";
        float w = label.measureText(t) + 16 * density, h = 22 * density;
        rect.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2);
        paint.setStyle(Paint.Style.FILL); paint.setColor(0xffc33a33);
        canvas.drawRoundRect(rect, h / 2, h / 2, paint);
        label.setColor(0xffffffff);
        canvas.drawText(t, x, y + 4f * density, label);
        label.setColor(INK);
    }

    /** 0 = open, 1 = fully shuttered; animates over SHUTTER_MS after markClosed / markReopened. */
    private float shutter(int j, long now) {
        if (closed[j]) { long a = now - closedAt[j]; return closedAt[j] == 0 || a >= SHUTTER_MS ? 1 : a / (float) SHUTTER_MS; }
        long a = now - openedAt[j];
        return openedAt[j] == 0 || a >= SHUTTER_MS ? 0 : 1 - a / (float) SHUTTER_MS;
    }

    private android.graphics.ColorMatrixColorFilter greyFilter() {
        if (grey == null) { android.graphics.ColorMatrix m = new android.graphics.ColorMatrix(); m.setSaturation(.15f); android.graphics.ColorMatrix dark = new android.graphics.ColorMatrix(); dark.setScale(.8f, .8f, .82f, 1); m.postConcat(dark); grey = new android.graphics.ColorMatrixColorFilter(m); }
        return grey;
    }

    /** Shutters roll down on a business that has just been suspended. */
    void markClosed(int j) { if (j >= 0 && j < LOTS) { closed[j] = owned[j] > 0; closedAt[j] = animations ? SystemClock.uptimeMillis() : 0; bubble[j] = false; invalidate(); } }

    /** Shutters roll up and confetti flies when a business reopens. */
    void markReopened(int j) { if (j >= 0 && j < LOTS) { closed[j] = false; openedAt[j] = animations ? SystemClock.uptimeMillis() : 0; nextBubble[j] = SystemClock.uptimeMillis() + 4_000; celebrate(j); } }

    /** A newly bought business rises out of a dust cloud. */
    void markBuilt(int j) {
        if (j < 0 || j >= LOTS) return;
        if (!animations) { celebrate(j); return; }
        builtAt[j] = SystemClock.uptimeMillis();
        float u0 = plotU[plot(j)], v0 = plotV[plot(j)], x = sx(u0 + .5f, v0 + .5f), y = sy(u0 + .5f, v0 + .5f) + th * .2f;
        for (int i = 0; i < 10; i++) { double a = Math.PI * 2 * i / 10; float sp = (40 + random.nextFloat() * 40) * density / 3; particles.add(new float[]{x + (float) Math.cos(a) * tw * .2f, y + (float) Math.sin(a) * th * .2f, (float) Math.cos(a) * sp, (float) Math.sin(a) * sp * .5f, 0, .7f + random.nextFloat() * .3f, 0, 2, 0}); }
        celebrate(j);
        builtAt[j] = SystemClock.uptimeMillis();
    }

    boolean isClosed(int j) { return j >= 0 && j < LOTS && closed[j]; }

    private void chip(Canvas canvas, String text, float x, float y, int fill, boolean plus) {
        label.setTextSize(11.5f * density);
        String shown = plus ? "+ " + text : text;
        float w = label.measureText(shown) + 16 * density, h = 22 * density;
        rect.set(x - w / 2, y - h / 2, x + w / 2, y + h / 2);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(fill); canvas.drawRoundRect(rect, h / 2, h / 2, paint);
        label.setColor(INK);
        canvas.drawText(shown, x, y + 4f * density, label);
    }

    /** Visible stretch {lo, hi} of a road line inside the town (axis 0: along v at fixed u; axis 1: along u at fixed v). */
    private float[] lineRange(int axis, float fixed) {
        float h = getHeight();
        if (ww <= 0 || h <= 0) return new float[]{-1f, 6f};
        float a = cx * 2 / tw, b = (ww - cx) * 2 / tw, c = (h - y0) * 2 / th;
        if (axis == 0) return new float[]{Math.max(fixed - b, -fixed), Math.min(fixed + a, -fixed + c)};
        return new float[]{Math.max(fixed - a, -fixed), Math.min(fixed + b, -fixed + c)};
    }
    /** Index of the road nearest the middle of the plots, per axis. */
    private int centreRoad(int axis) { float sum = 0; for (int p = 0; p < PLOTS; p++) sum += axis == 0 ? plotU[p] : plotV[p]; return Math.round(sum / PLOTS / S); }

    private void initVehicles() {
        if (vehInit || ww <= 0) return;
        vehInit = true;
        for (int k = 0; k < VEHICLES; k++) {
            vehRoad[k] = centreRoad((int) VEH[k][0]) + (int) VEH[k][1];
            float[] r = lineRange((int) VEH[k][0], laneOf(k));
            vlo[k] = r[0] - .6f; vhi[k] = r[1] + .6f;
            vpos[k] = vlo[k] + (vhi[k] - vlo[k]) * (k + .5f) / VEHICLES;
        }
    }

    /** Pedestrian count grows with the empire: 4 + one per business type (max 14; 6 in low power). */
    private void ensureWalkers() {
        int types = 0; for (int n : owned) if (n > 0) types++;
        int want = Math.min(lowPower ? 6 : 14, 4 + types);
        if (want == walkerSeed) return;
        walkerSeed = want; walkers.clear();
        Random r = new Random(42);
        // Each walker owns a stretch of sidewalk along a road near the middle of the town: {axis, fixed, start, speed, sprite, phase, lo, hi}.
        if (painted()) {
            // Painted map: each walker owns one edge of a pad's pavement (the pad quad pushed ~18% outwards onto the sidewalk) and paces along it.
            for (int k = 0; k < want; k++)
                walkers.add(new float[]{2, k % PLOTS, k * 2.3f, .10f + (k % 3) * .015f, r.nextInt(CityArt.PEOPLE.length), r.nextFloat() * 6, (k / PLOTS * 2 + k) % 4, 0});
            return;
        }
        for (int k = 0; k < want; k++) {
            int axis = k % 2, off = ((k / 2) % 7) - 3, side = (k / 2) % 2;
            float a = (centreRoad(axis) + off) * S - ROAD;
            float fixed = side == 1 ? a + ROAD - SW / 2 : a + SW / 2;
            float[] range = lineRange(axis, fixed);
            walkers.add(new float[]{axis, fixed, k * 2.3f, .16f + (k % 3) * .02f, r.nextInt(CityArt.PEOPLE.length), r.nextFloat() * 6, range[0], range[1]});
        }
    }

    /** Iso position {u, v, mirror} of walker k: walks to the end of its sidewalk and turns back (no popping). */
    private float[] walkerPos(int k, float t) {
        float[] w = walkers.get(k);
        if (w[0] == 2) return paintedWalker(w, t);
        float lo = w[6] + SW, len = Math.max(.5f, w[7] - SW - lo), cyc = 2 * len;
        float d = (w[2] + t * w[3]) % cyc; boolean back = d > len; float pos = lo + (back ? cyc - d : d);
        // Facing: sprites face left by default; moving +u goes right on screen, moving +v goes left.
        boolean right = w[0] == 1 ? !back : back;
        return w[0] == 0 ? new float[]{w[1], pos, right ? 1 : 0} : new float[]{pos, w[1], right ? 1 : 0};
    }

    private float[] paintedWalker(float[] w, float t) {
        float[] q = PAD_QUADS[(int) w[1]];
        float mx = (q[0] + q[2] + q[4] + q[6]) / 4, my = (q[1] + q[3] + q[5] + q[7]) / 4;
        int e = (int) w[6], f = (e + 1) % 4;
        float ax = mx + (q[e * 2] - mx) * 1.18f, ay = my + (q[e * 2 + 1] - my) * 1.18f, bx = mx + (q[f * 2] - mx) * 1.18f, by = my + (q[f * 2 + 1] - my) * 1.18f;
        float len = .76f, cyc = 2 * len, d = (w[2] + t * w[3]) % cyc; boolean back = d > len; float s = .12f + (back ? cyc - d : d);
        float x = (ax + (bx - ax) * s) * ww, y = (ay + (by - ay) * s) * ww * MAP_RATIO;
        float a = 2 * (y - y0) / th, b = 2 * (x - cx) / tw;
        boolean right = (bx - ax > 0) != back;
        return new float[]{(a + b) / 2, (a - b) / 2, right ? 1 : 0};
    }

    /** Customers outside an open business: one per growth look plus one per two staff (max 3). */
    int customers(int j) {
        if (owned[j] <= 0 || closed[j]) return 0;
        int n = Math.min(3, CityArt.stage(owned[j]) / 2 + 1 + staff[j] / 2);
        return lowPower ? Math.min(1, n) : n;
    }

    static final float CUSTOMER_CYCLE = 26f, WALK_IN = 5f, STAY = 11f;

    /** Customer c of business j: walks in along the shop's front paving, waits (sips chai at the stall), walks out, gone.
     *  Returns {u, v, mirror, walking, visible}. Spots sit on the lot's own paving, never in a vehicle lane. */
    float[] customerState(int j, int c, float t) {
        float u0 = plotU[plot(j)], v0 = plotV[plot(j)];
        float[][] from = {{u0 - .4f, v0 + 1.05f}, {u0 + 1.4f, v0 + 1.05f}, {u0 + 1.05f, v0 - .4f}};
        float[][] to = {{u0 + .22f, v0 + .95f}, {u0 + .54f, v0 + .96f}, {u0 + .97f, v0 + .7f}};
        float ph = (t + j * 3.7f + c * 8.3f) % CUSTOMER_CYCLE;
        float[] a = from[c], b = to[c];
        boolean faceRight = sx(b[0], b[1]) > sx(a[0], a[1]);
        if (!animations) return new float[]{b[0], b[1], c == 1 ? 0 : 1, 0, 1};
        if (ph < WALK_IN) { float k = ph / WALK_IN; return new float[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, faceRight ? 1 : 0, 1, 1}; }
        if (ph < WALK_IN + STAY) return new float[]{b[0], b[1], c == 1 ? 0 : 1, 0, 1};
        if (ph < 2 * WALK_IN + STAY) { float k = (ph - WALK_IN - STAY) / WALK_IN; return new float[]{b[0] + (a[0] - b[0]) * k, b[1] + (a[1] - b[1]) * k, faceRight ? 0 : 1, 1, 1}; }
        return new float[]{a[0], a[1], 0, 0, 0};
    }

    // ===== residents: people leave their houses, walk along the sidewalks to a shop, buy something and walk home =====
    private static final float RES_SPEED = .85f, RES_CYCLE = 60f, RES_STAY = 4f;
    int residentCount() { return houseIdx.isEmpty() ? 0 : Math.min(RESIDENTS, Math.min(houseIdx.size(), lowPower ? 3 : RESIDENTS)); }
    private void refreshOpen() { openCount = 0; for (int j = 0; j < LOTS; j++) if (occupied(j) && owned[j] > 0 && !closed[j]) openShops[openCount++] = j; }
    private static int hash(int a, int b) { int h = a * 73856093 ^ b * 19349663; h ^= h >>> 13; h *= 0x5bd1e995; return h & 0x7fffffff; }

    /** Polyline {u, v}... from a house door to the front of shop j along the sidewalks and one cross road. */
    private float[][] residentPath(float hu, float hv, int j, int k) {
        float su = plotU[plotOf[j]], sv = plotV[plotOf[j]];
        float v1 = hv + 1f + SW / 2f, v2 = sv + 1f + SW / 2f;
        int col = Math.round(hu / S);
        float uc = (su >= hu ? col + 1 : col) * S - ROAD / 2f;
        float eu = su + .25f + .5f * ((k % 3) / 2f);
        return new float[][]{{hu + .62f, hv + 1f}, {hu + .62f, v1}, {uc, v1}, {uc, v2}, {eu, v2}, {eu, sv + .96f}};
    }
    private static float pathLength(float[][] p) { float l = 0; for (int i = 1; i < p.length; i++) l += (float) Math.hypot(p[i][0] - p[i - 1][0], p[i][1] - p[i - 1][1]); return l; }

    /** {u, v, mirror, walking, visible, carrying bag, shop} of resident k. */
    private float[] residentState(int k, float t) {
        float[] h = decos.get(houseIdx.get(k));
        float doorU = h[0] + .62f, doorV = h[1] + 1f;
        if (openCount == 0) return new float[]{doorU, doorV, 0, 0, 0, 0, -1};
        if (!animations) return new float[]{doorU, doorV + .14f, k % 2, 0, 1, 0, -1};
        float tt = t + k * 11.3f;
        int cyc = (int) Math.floor(tt / RES_CYCLE);
        float ph = tt - cyc * RES_CYCLE;
        if (resCycle[k] != cyc || resPts[k] == null || !occupied(resShop[k]) || closed[resShop[k]] || owned[resShop[k]] <= 0) {
            resCycle[k] = cyc; resShop[k] = openShops[hash(k, cyc) % openCount];
            resPts[k] = residentPath(h[0], h[1], resShop[k], k);
        }
        float[][] pts = resPts[k];
        float len = pathLength(pts), tw2 = len / RES_SPEED;
        float room = Math.max(0, RES_CYCLE - 2 * tw2 - RES_STAY - 4f);
        float start = (hash(k, cyc + 7) % 1000) / 1000f * room;
        float e = ph - start;
        if (e < 0 || e > 2 * tw2 + RES_STAY) return new float[]{doorU, doorV, 0, 0, 0, 0, resShop[k]};
        if (e >= tw2 && e <= tw2 + RES_STAY) { float[] end = pts[pts.length - 1]; return new float[]{end[0], end[1], k % 2, 0, 1, 0, resShop[k]}; }
        boolean back = e > tw2 + RES_STAY;
        float f = back ? 1 - (e - tw2 - RES_STAY) / tw2 : e / tw2;
        float d = f * len; int i = 1;
        while (i < pts.length - 1 && d > Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1])) { d -= (float) Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1]); i++; }
        float sl = (float) Math.max(1e-4, Math.hypot(pts[i][0] - pts[i - 1][0], pts[i][1] - pts[i - 1][1])), a = Math.min(1, d / sl);
        float u = pts[i - 1][0] + (pts[i][0] - pts[i - 1][0]) * a, v = pts[i - 1][1] + (pts[i][1] - pts[i - 1][1]) * a;
        float dx = (pts[i][0] - pts[i][1]) - (pts[i - 1][0] - pts[i - 1][1]);   // screen direction while heading to the shop
        boolean right = back ? dx < 0 : dx > 0;
        return new float[]{u, v, right ? 1 : 0, 1, 1, back ? 1 : 0, resShop[k]};
    }

    private void drawResident(Canvas canvas, int k, float t) {
        float[] p = residentState(k, t);
        drawPerson(canvas, (k * 3 + 1) % CityArt.PEOPLE.length, p[0], p[1], p[2] == 1, p[3] == 1 ? t * 9 + k : t * 2 + k, p[3] == 1);
        if (p[5] == 1 && p[6] >= 0) drawProp(canvas, (int) p[6], p[0], p[1], p[2] == 1);
    }

    /** A small chai cup with steam in a waiting customer's hand; lifted for a sip every few seconds. */
    private void drawChai(Canvas canvas, float u, float v, boolean mirror, float t) {
        float x = sx(u, v), y = sy(u, v), dh = tw * .23f;
        float sip = (t % 5f) < .9f ? dh * .16f : 0;
        float cx2 = x + (mirror ? 1 : -1) * dh * .14f, cy2 = y - dh * .5f - sip, r = dh * .055f;
        paint.setStyle(Paint.Style.FILL); paint.setColorFilter(null);
        paint.setColor(0xfffff6e5); rect.set(cx2 - r, cy2 - r * 1.3f, cx2 + r, cy2 + r); canvas.drawRoundRect(rect, r * .4f, r * .4f, paint);
        paint.setColor(0xffb5651d); rect.set(cx2 - r * .8f, cy2 - r * 1.1f, cx2 + r * .8f, cy2 - r * .5f); canvas.drawRect(rect, paint);
        stroke.setColor(0x99ffffff); stroke.setStrokeWidth(1.2f * density);
        for (int k = 0; k < 2; k++) { float sx0 = cx2 - r * .4f + k * r * .8f, w = (float) Math.sin(t * 3 + k) * r * .5f; canvas.drawLine(sx0, cy2 - r * 1.5f, sx0 + w, cy2 - r * 3.2f, stroke); }
    }

    /** What a customer carries away: a bag from shops, a parcel from food and delivery, a briefcase from offices, a medicine bag from the clinic. */
    private void drawProp(Canvas canvas, int j, float u, float v, boolean mirror) {
        float x = sx(u, v), y = sy(u, v), dh = tw * .23f, r = dh * .09f;
        float cx2 = x + (mirror ? 1 : -1) * dh * .17f, cy2 = y - dh * .32f;
        paint.setStyle(Paint.Style.FILL); paint.setColorFilter(null);
        int kind = (j == 2 || j == 3 || j == 4) ? 1 : (j == 6 || j == 8 || j == 9 || j == 11) ? 2 : j == 10 ? 3 : 0;
        int[] bag = {0xffe8407a, 0xff2bb3a3, 0xfff2a516, 0xff6c5ce7};
        if (kind == 0) { paint.setColor(bag[j % 4]); rect.set(cx2 - r, cy2 - r, cx2 + r, cy2 + r * 1.4f); canvas.drawRoundRect(rect, r * .3f, r * .3f, paint); stroke.setColor(0xff5a3a1a); stroke.setStrokeWidth(1.1f * density); rect.set(cx2 - r * .5f, cy2 - r * 1.7f, cx2 + r * .5f, cy2 - r * .3f); canvas.drawArc(rect, 180, 180, false, stroke); }
        else if (kind == 1) { paint.setColor(0xffc8925a); rect.set(cx2 - r * 1.2f, cy2 - r * .5f, cx2 + r * 1.2f, cy2 + r); canvas.drawRect(rect, paint); paint.setColor(0xffe0b27a); rect.set(cx2 - r * 1.2f, cy2 - r * .5f, cx2 + r * 1.2f, cy2 - r * .1f); canvas.drawRect(rect, paint); }
        else if (kind == 2) { paint.setColor(0xff3b2a20); rect.set(cx2 - r * 1.2f, cy2 - r * .4f, cx2 + r * 1.2f, cy2 + r); canvas.drawRoundRect(rect, r * .25f, r * .25f, paint); paint.setColor(0xfff2a516); rect.set(cx2 - r * .2f, cy2 - r * .2f, cx2 + r * .2f, cy2 + r * .2f); canvas.drawRect(rect, paint); }
        else { paint.setColor(0xffffffff); rect.set(cx2 - r, cy2 - r, cx2 + r, cy2 + r * 1.3f); canvas.drawRoundRect(rect, r * .3f, r * .3f, paint); paint.setColor(0xff2e9e5b); rect.set(cx2 - r * .15f, cy2 - r * .55f, cx2 + r * .15f, cy2 + r * .85f); canvas.drawRect(rect, paint); rect.set(cx2 - r * .55f, cy2 - r * .15f, cx2 + r * .55f, cy2 + r * .45f); canvas.drawRect(rect, paint); }
    }

    private void drawPerson(Canvas canvas, int sprite, float u, float v, boolean mirror, float phase, boolean walking) {
        Bitmap b = bitmap(CityArt.PEOPLE[Math.max(0, sprite) % CityArt.PEOPLE.length]);
        if (b == null) return;
        float x = sx(u, v), y = sy(u, v);
        if (y < skyH * .6f || y > getHeight() + th) return;
        float dh = tw * .23f, dw = dh * b.getWidth() / b.getHeight();
        float bob = walking ? (float) Math.abs(Math.sin(phase)) * -1.6f * density : (float) Math.sin(phase) * .8f * density;
        canvas.save();
        if (mirror) canvas.scale(-1, 1, x, y);
        if (walking) canvas.rotate((float) Math.sin(phase) * 3f, x, y);
        paint.setStyle(Paint.Style.FILL); paint.setColor(0x33000000);
        rect.set(x - dw * .32f, y - dh * .05f, x + dw * .32f, y + dh * .05f); canvas.drawOval(rect, paint); paint.setColor(0xff000000);
        rect.set(x - dw / 2, y - dh + bob, x + dw / 2, y + bob);
        paint.setColorFilter(night ? new LightingColorFilter(0xffb4b6d6, 0x00140c20) : null);
        paint.setAlpha(255); canvas.drawBitmap(b, null, rect, paint);
        paint.setColorFilter(null);
        canvas.restore();
    }

    /** Staff per business: busier shops draw more customers. */
    void setStaff(int[] counts) { for (int i = 0; i < LOTS; i++) staff[i] = counts != null && i < counts.length ? Math.max(0, counts[i]) : 0; invalidate(); }
    int walkerCount() { ensureWalkers(); return walkers.size(); }

    /** Vehicles: {axis (0 = drives along v, 1 = along u), road offset from the town centre, length (iso units), speed, art (0 auto, 1 bus)}. */
    static final int VEHICLES = 5;
    private static final float[][] VEH = {{0, -1, .32f, .55f, 0}, {1, 0, .5f, .38f, 1}, {0, 2, .32f, .47f, 0}, {1, -2, .32f, .5f, 0}, {0, 1, .5f, .34f, 1}};
    private final float[] vpos = new float[VEHICLES], vu = new float[VEHICLES], vv = new float[VEHICLES], vlo = new float[VEHICLES], vhi = new float[VEHICLES];
    private final int[] vehRoad = new int[VEHICLES];
    private boolean vehInit;
    private float laneOf(int k) { return vehRoad[k] * S - ROAD / 2f + .05f; }
    private static float roadStart(int i) { return i * S - ROAD; }
    float vehicleAlpha(int k) { if (painted()) return 1; return vehicleAlphaRoad(k); }
    private final boolean[] vmir = new boolean[VEHICLES];
    private static final int[] VEH_PAD = {0, 3, 7, 11, 15};
    private float vehicleAlphaRoad(int k) { return Math.max(0, Math.min(1, Math.min((vpos[k] - vlo[k]) / .6f, (vhi[k] - vpos[k]) / .6f))); }

    /** Advances traffic: a vehicle waits before a crossing while another is inside it (or about to enter with priority). */
    private float[] vehicles(float t, float dt) {
        if (painted()) return paintedVehicles(dt);
        initVehicles();
        if (animations) for (int k = 0; k < VEHICLES; k++) {
            float half = VEH[k][2] / 2, next = vpos[k] + VEH[k][3] * dt;
            boolean wait = false;
            for (int o = 0; o < VEHICLES && !wait; o++) {
                if (o == k || VEH[o][0] == VEH[k][0]) continue;
                // Crossing = the other vehicle's road band on my path.
                float c0 = roadStart(vehRoad[o]) - .04f, c1 = c0 + ROAD + .08f;
                boolean approaching = vpos[k] + half <= c0 && next + half > c0 - .25f;
                if (!approaching) continue;
                // Is the other vehicle inside my road band (or entering it first)?
                float m0 = roadStart(vehRoad[k]) - .04f, m1 = m0 + ROAD + .08f, oh = VEH[o][2] / 2;
                boolean inside = vpos[o] + oh > m0 && vpos[o] - oh < m1;
                boolean entering = vpos[o] + oh <= m0 && vpos[o] + oh > m0 - .25f && o < k;
                wait = inside || entering;
            }
            if (!wait) vpos[k] = next;
            if (vpos[k] > vhi[k]) vpos[k] = vlo[k];
        }
        float[] d = new float[VEHICLES];
        for (int k = 0; k < VEHICLES; k++) {
            if (VEH[k][0] == 0) { vu[k] = laneOf(k); vv[k] = vpos[k]; } else { vv[k] = laneOf(k); vu[k] = vpos[k]; }
            d[k] = vu[k] + vv[k];
        }
        return d;
    }

    /** Painted map: each vehicle loops round one pad's block along the road centreline (the pad quad pushed ~38% out, where the map's lanes run). */
    private float[] paintedVehicles(float dt) {
        float[] d = new float[VEHICLES];
        float mh = ww * MAP_RATIO;
        for (int k = 0; k < VEHICLES; k++) {
            if (animations) vpos[k] = (vpos[k] + VEH[k][3] * .3f * dt + (vpos[k] == 0 ? k * .9f : 0)) % 4f;
            float[] q = PAD_QUADS[VEH_PAD[k] % PLOTS];
            float mx = (q[0] + q[2] + q[4] + q[6]) / 4, my = (q[1] + q[3] + q[5] + q[7]) / 4;
            int e = (int) vpos[k] % 4, f = (e + 1) % 4; float s = vpos[k] - (int) vpos[k];
            float ax = mx + (q[e * 2] - mx) * 1.38f, ay = my + (q[e * 2 + 1] - my) * 1.38f, bx = mx + (q[f * 2] - mx) * 1.38f, by = my + (q[f * 2 + 1] - my) * 1.38f;
            float x = (ax + (bx - ax) * s) * ww, y = (ay + (by - ay) * s) * mh;
            float a = 2 * (y - y0) / th, b = 2 * (x - cx) / tw;
            vu[k] = (a + b) / 2; vv[k] = (a - b) / 2; vmir[k] = bx - ax > 0;
            d[k] = vu[k] + vv[k];
        }
        return d;
    }

    private void drawVehicle(Canvas canvas, int k, float t) {
        boolean bus = VEH[k][4] == 1;
        Bitmap b = bitmap(bus ? CityArt.BUS : CityArt.AUTO);
        if (b == null) return;
        float x = sx(vu[k], vv[k]), y = sy(vu[k], vv[k]);
        float dw = tw * (bus ? .36f : .27f), dh = dw * b.getHeight() / b.getWidth();
        float bob = animations ? (float) Math.sin(t * 9 + k) * density * .4f : 0;
        int alpha = Math.round(255 * vehicleAlpha(k));
        paint.setStyle(Paint.Style.FILL); paint.setColorFilter(null); paint.setColor(0xff000000); paint.setAlpha(alpha * 0x55 / 255);
        rect.set(x - dw * .5f, y - dh * .26f, x + dw * .5f, y + dh * .08f); canvas.drawOval(rect, paint);
        paint.setAlpha(alpha * 0x40 / 255); rect.set(x - dw * .36f, y - dh * .17f, x + dw * .36f, y + dh * .04f); canvas.drawOval(rect, paint);
        canvas.save();
        if (painted() ? vmir[k] : VEH[k][0] == 1) canvas.scale(-1, 1, x, y);   // heading right on screen = mirrored sprite
        rect.set(x - dw / 2, y - dh * .9f + bob, x + dw / 2, y + dh * .1f + bob);
        paint.setColorFilter(night ? new LightingColorFilter(painted() ? 0xffa8a8a8 : 0xffb4b6d6, painted() ? 0 : 0x00140c20) : null);
        paint.setAlpha(alpha); canvas.drawBitmap(b, null, rect, paint);
        paint.setColorFilter(null); paint.setAlpha(255);
        canvas.restore();
    }

    private void drawBubbles(Canvas canvas, long now) {
        if (host == null) return;
        for (int j = 0; j < LOTS; j++) {
            if (owned[j] <= 0 || closed[j]) { bubble[j] = false; continue; }
            if (!bubble[j] && nextBubble[j] > 0 && now >= nextBubble[j]) bubble[j] = true;
            if (!bubble[j]) continue;
            String text = "Tip +" + host.money(host.bubbleValue(j));
            label.setTextSize(13.5f * density);
            float bob = (float) Math.sin(now / 260.0 + j) * 3 * density;
            float x = lotRect[j].centerX(), y = lotRect[j].top + th * .25f + bob;
            float coin = 20 * density, w = label.measureText(text) + coin + 22 * density, h = 28 * density;
            bubbleRect[j].set(x - w / 2, y - h, x + w / 2, y);
            RectF r = bubbleRect[j];
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(CREAM); canvas.drawRoundRect(r, h / 2, h / 2, paint);
            drawCoin(canvas, r.left + 4 * density + coin / 2, r.centerY(), coin / 2);
            label.setColor(INK); label.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(text, r.left + coin + 9 * density, r.centerY() + 4.8f * density, label);
            label.setTextAlign(Paint.Align.CENTER);
            path.reset(); path.moveTo(x - 6 * density, y - 1); path.lineTo(x + 6 * density, y - 1); path.lineTo(x, y + 6 * density); path.close();
            paint.setColor(CREAM); canvas.drawPath(path, paint);
        }
    }

    private void drawCoin(Canvas canvas, float x, float y, float r) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(GOLD); canvas.drawCircle(x, y, r, paint);
        stroke.setColor(0xff8a5500); stroke.setStrokeWidth(1.6f * density); canvas.drawCircle(x, y, r, stroke);
        stroke.setColor(0xffe0a21b); stroke.setStrokeWidth(1.2f * density); canvas.drawCircle(x, y, r * .62f, stroke);
    }

    private void drawParticles(Canvas canvas, float dt) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            float[] p = particles.get(i);
            p[4] += dt;
            if (p[4] >= p[5]) { particles.remove(i); continue; }
            p[0] += p[2] * dt; p[1] += p[3] * dt;
            p[3] += (p[7] == 0 ? -900 : p[7] == 2 ? 0 : 700) * density / 3 * dt;
            p[8] += dt * 360;
            float a = 1 - p[4] / p[5];
            if (p[7] == 0) {
                paint.setAlpha((int) (255 * a)); drawCoin(canvas, p[0], p[1], 8 * density); paint.setAlpha(255);
            } else if (p[7] == 2) {
                paint.setStyle(Paint.Style.FILL); paint.setColor(0xffe9dfcf); paint.setAlpha((int) (200 * a));
                canvas.drawCircle(p[0], p[1], (6 + 22 * (p[4] / p[5])) * density, paint); paint.setAlpha(255);
            } else {
                canvas.save(); canvas.rotate(p[8], p[0], p[1]);
                paint.setStyle(Paint.Style.FILL); paint.setColor((int) p[6]); paint.setAlpha((int) (255 * a));
                canvas.drawRect(p[0] - 4 * density, p[1] - 2.5f * density, p[0] + 4 * density, p[1] + 2.5f * density, paint);
                paint.setAlpha(255); canvas.restore();
            }
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        scaler.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = e.getX(); downY = lastY = e.getY(); dragging = false; scaling = false;
                if (zoom > 1.01f && getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (scaling || e.getPointerCount() > 1) { lastX = e.getX(); lastY = e.getY(); return true; }
                if (!dragging && Math.hypot(e.getX() - downX, e.getY() - downY) > 8 * density) {
                    // Sideways swipes explore the wide town; a mostly vertical swipe scrolls the home screen instead.
                    boolean horizontal = Math.abs(e.getX() - downX) > Math.abs(e.getY() - downY) * 1.2f;
                    if (zoom > 1.01f || horizontal) { dragging = true; if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true); }
                }
                if (dragging) { panX += e.getX() - lastX; if (zoom > 1.01f) panY += e.getY() - lastY; clampPan(); invalidate(); }
                lastX = e.getX(); lastY = e.getY();
                return true;
            case MotionEvent.ACTION_UP:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                if (scaling || dragging || Math.hypot(e.getX() - downX, e.getY() - downY) > 12 * density) { scaling = false; dragging = false; return true; }
                float x = (e.getX() - panX) / zoom, y = (e.getY() - panY) / zoom;
                for (int k = 0; k < LOTS; k++) if (bubble[k] && bubbleRect[k].contains(x, y)) { collect(k); performClick(); return true; }
                int hit = lotAt(e.getX(), e.getY());
                if (hit < 0 && tapPerson(x, y, SystemClock.uptimeMillis() / 1000f)) { performClick(); return true; }
                if (hit >= 0) tapLot(hit);
                else { int pl = plotAt(e.getX(), e.getY()); if (pl >= 0) tapPlot(pl); }
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                scaling = false; dragging = false;
                return true;
            default:
                return true;
        }
    }

    @Override public boolean performClick() { return super.performClick(); }

    @Override public void onWindowFocusChanged(boolean focus) { super.onWindowFocusChanged(focus); if (focus) invalidate(); }

    /** Bounce the building, then let the host open it (or offer to build). */
    void tapLot(int j) {
        if (j < 0 || j >= LOTS) return;
        bounceAt[j] = SystemClock.uptimeMillis();
        invalidate();
        final int business = j;
        postDelayed(() -> { if (host != null) host.lotTapped(business); }, 140);
    }

    /** Bounce an empty plot, then let the host offer what to build there. */
    void tapPlot(int p) {
        if (p < 0 || p >= PLOTS) return;
        plotBounce[p] = SystemClock.uptimeMillis();
        invalidate();
        final int plot = p;
        postDelayed(() -> { if (host != null) host.plotTapped(plot); }, 140);
    }

    boolean hasBubble(int j) { return j >= 0 && j < LOTS && bubble[j]; }
    void forceBubble(int j) { if (j >= 0 && j < LOTS && owned[j] > 0 && !closed[j]) { bubble[j] = true; nextBubble[j] = SystemClock.uptimeMillis(); invalidate(); } }

    /** Collect a coin bubble: coins burst toward the wallet, and the next bubble comes 25–45 s later. */
    void collect(int j) {
        if (!hasBubble(j)) return;
        bubble[j] = false;
        nextBubble[j] = SystemClock.uptimeMillis() + BUBBLE_MIN_MS + random.nextInt((int) BUBBLE_SPREAD_MS);
        float x = bubbleRect[j].centerX(), y = bubbleRect[j].centerY();
        for (int i = 0; i < 9; i++) particles.add(new float[]{x, y, (random.nextFloat() - .5f) * 260 * density / 3, (-260 - random.nextFloat() * 220) * density / 3, 0, .75f + random.nextFloat() * .3f, 0, 0, 0});
        if (host != null) host.bubbleCollected(j);
        invalidate();
    }

    /** Confetti over a building that just reached a new look. */
    int celebrations;
    /** Frames drawn (for the performance test). */
    long frames;

    void celebrate(int j) {
        if (j < 0 || j >= LOTS) return;
        celebrations++;
        if (!animations) { invalidate(); return; }
        RectF r = lotRect[j];
        float x = r.width() > 0 ? r.centerX() : cx, y = r.height() > 0 ? r.top + r.height() * .3f : getHeight() / 3f;
        int[] colors = {0xfff5a623, 0xffe8457c, 0xff2fb86a, 0xff4aa3df, 0xffffd66b};
        for (int i = 0; i < 46; i++) {
            double a = random.nextDouble() * Math.PI * 2; float sp = (140 + random.nextFloat() * 260) * density / 3;
            particles.add(new float[]{x, y, (float) Math.cos(a) * sp, (float) Math.sin(a) * sp - 220 * density / 3, 0, 1.1f + random.nextFloat() * .7f, colors[i % colors.length], 1, random.nextFloat() * 360});
        }
        bounceAt[j] = SystemClock.uptimeMillis();
        invalidate();
    }

    int particleCount() { return particles.size(); }

    // ===== v0.9 living city: construction sites, chatter, tappable people, grand openings, festivals =====
    final boolean[] constructing = new boolean[LOTS];
    /** Neighbourhood level 0..5 (MainActivity, from real progress): how many park props are shown. */
    int neighbourhood = 5;
    /** Tutorial target plot (pulsing ring and arrow), or -1. */
    int highlightLot = -1;
    /** CPU time spent in onDraw (performance tests). */
    volatile long drawNs;
    /** Festival index from Shop.FESTIVALS, or -1. Diwali (4) adds fireworks at night. */
    int festival = -1;
    static final int BUBBLES = 3; private final String[] chatText = new String[BUBBLES]; private final float[] chatU = new float[BUBBLES], chatV = new float[BUBBLES]; private final long[] chatUntil = new long[BUBBLES]; private long nextChat; private int chatSlot; private final long[] lastTalk = new long[LOTS];
    private final long[] openedAt2 = new long[LOTS];
    private long nextDust, nextFirework;
    private final List<float[]> sparks = new ArrayList<>();
    static final String[][] CHATTER = {
            {"Ek cutting chai!", "Adrak wali please", "Chai garam hai!"},
            {"Bhaiya, 1 kilo atta", "Udhaar chalega?", "Doodh hai?"},
            {"Extra spicy!", "Ek pav bhaji", "Wah, mast!"},
            {"Table for four?", "Biryani lajawab!", "Bill please"},
            {"Parcel on the way!", "Same-day delivery", "Rasta saaf hai"},
            {"Naya design!", "Silk ka order", "Kapda first class"},
            {"Deploy ho gaya!", "Bug fix done", "Chai break?"},
            {"Sale lagi hai!", "Trial room kidhar?", "Shopping time!"},
            {"Suraj zindabad!", "Green power!", "Bijli bachao"},
            {"Board meeting at 3", "Deal pakki!", "Shares up!"},
            {"Dawai ready", "Lab report aayi", "Get well soon"},
            {"EV charged!", "Silent ride!", "Zoom zoom!"}};
    /** Shopkeepers call out from their own counters, like the chai wala. */
    static final String[][] VENDOR = {
            {"Garma garam chai!", "Chai lo, chai!"},
            {"Taaza sabzi, taaza doodh!", "Sab kuch milega!"},
            {"Garam samosa!", "Pav bhaji ready!"},
            {"Aaiye, baithiye!", "Aaj ka special: biryani"},
            {"Parcel ready!", "Next pickup, chalo!"},
            {"Naya stock aaya!", "Silk, cotton, sab!"},
            {"We're hiring!", "Launch day!"},
            {"Flat 50% off!", "New collection!"},
            {"Solar lagao, bill bachao!", "Green energy!"},
            {"Welcome to HQ", "Investors waiting"},
            {"Next patient, please", "Dawai yahan milegi"},
            {"Test ride free!", "Charge up!"}};
    static final String[] GENERIC = {"Kitna hua?", "Badhiya!", "Paisa vasool!", "Ek aur!", "Mast hai!", "Seth ji, namaste!"};
    void setConstruction(boolean[] c) { for (int i = 0; i < LOTS; i++) constructing[i] = c != null && i < c.length && c[i]; rebuildOcc(); invalidate(); }

    /** Grand opening: dust, confetti (via markBuilt) plus a ribbon and a gentle camera nudge toward the new shop. */
    void grandOpening(int j) {
        if (j < 0 || j >= LOTS) return;
        markBuilt(j);
        openedAt2[j] = SystemClock.uptimeMillis();
        if (!animations || zoom > 1.01f || getWidth() == 0) return;
        final float[] c = lotScreenCenter(j);
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0, 1, 1, 0); a.setDuration(2200);
        a.addUpdateListener(v -> zoomAround(1 + .28f * (float) v.getAnimatedValue(), c[0], c[1])); a.start();
    }

    private void say(String text, float u, float v, long now) { int k = chatSlot++ % BUBBLES; chatText[k] = text; chatU[k] = u; chatV[k] = v; chatUntil[k] = now + 2800; invalidate(); }

    private void chatter(float t, long now) {
        if (lowPower || now < nextChat) return;
        nextChat = now + 2400 + random.nextInt(1800);
        // The shop that has been quiet longest gets to talk next, so every business is heard, not just the chai stall.
        int shop = -1;
        for (int j = 0; j < LOTS; j++) { if (owned[j] <= 0 || closed[j]) continue; if (shop < 0 || lastTalk[j] < lastTalk[shop]) shop = j; }
        if (shop < 0) return;
        lastTalk[shop] = now;
        List<float[]> who = new ArrayList<>();
        int n = customers(shop); for (int c = 0; c < n; c++) { float[] p = customerState(shop, c, t); if (p[4] != 0) who.add(p); }
        if (who.isEmpty() || random.nextInt(3) == 0) {
            float u0 = plotU[plot(shop)], v0 = plotV[plot(shop)]; String[] calls = VENDOR[shop % VENDOR.length];
            say(calls[random.nextInt(calls.length)], u0 + .5f, v0 + .55f, now); return;
        }
        float[] p = who.get(random.nextInt(who.size()));
        String[] lines = random.nextInt(5) == 0 ? GENERIC : CHATTER[shop % CHATTER.length];
        say(lines[random.nextInt(lines.length)], p[0], p[1], now);
    }

    /** A tapped pedestrian or customer says something; the host may add a small tip (rate-limited there). */
    boolean tapPerson(float x, float y, float t) {
        float best = 22 * density, bu = 0, bv = 0; boolean hit = false;
        for (int k = 0; k < walkers.size() && k < 16; k++) { float[] p = walkerPos(k, t); float px = sx(p[0], p[1]), py = sy(p[0], p[1]) - 14 * density; float d = (float) Math.hypot(px - x, py - y); if (d < best) { best = d; bu = p[0]; bv = p[1]; hit = true; } }
        for (int j = 0; j < LOTS; j++) { if (owned[j] <= 0 || !occupied(j)) continue; int n = customers(j); for (int c = 0; c < n; c++) { float[] p = customerState(j, c, t); if (p[4] == 0) continue; float px = sx(p[0], p[1]), py = sy(p[0], p[1]) - 14 * density; float d = (float) Math.hypot(px - x, py - y); if (d < best) { best = d; bu = p[0]; bv = p[1]; hit = true; } } }
        for (int k = 0; k < residentCount(); k++) { float[] p = residentState(k, t); if (p[4] == 0) continue; float px = sx(p[0], p[1]), py = sy(p[0], p[1]) - 14 * density; float d = (float) Math.hypot(px - x, py - y); if (d < best) { best = d; bu = p[0]; bv = p[1]; hit = true; } }
        if (!hit) return false;
        long now = SystemClock.uptimeMillis();
        String tip = host != null ? host.personTapped() : null;
        say(tip != null ? "Tip for you, Seth! " + tip : GENERIC[random.nextInt(GENERIC.length)], bu, bv, now);
        if (tip != null) { float px = sx(bu, bv), py = sy(bu, bv) - 30 * density; for (int i = 0; i < 6; i++) particles.add(new float[]{px, py, (random.nextFloat() - .5f) * 200 * density / 3, (-240 - random.nextFloat() * 160) * density / 3, 0, .7f, 0, 0, 0}); }
        nextChat = now + 6000;
        return true;
    }

    private void drawChat(Canvas canvas, long now) {
        for (int k = 0; k < BUBBLES; k++) drawBubble(canvas, k, now);
    }

    private void drawBubble(Canvas canvas, int k, long now) {
        String chatText = this.chatText[k]; long chatUntil = this.chatUntil[k];
        if (chatText == null || now > chatUntil) return;
        float a = Math.min(1, (chatUntil - now) / 300f);
        float x = sx(chatU[k], chatV[k]), y = sy(chatU[k], chatV[k]) - 40 * density;
        label.setTextSize(12 * density);
        float w = label.measureText(chatText) + 18 * density, h = 24 * density;
        rect.set(x - w / 2, y - h, x + w / 2, y);
        paint.setStyle(Paint.Style.FILL); paint.setColor(0xffffffff); paint.setAlpha((int) (240 * a));
        canvas.drawRoundRect(rect, h / 2, h / 2, paint);
        Path tail = new Path(); tail.moveTo(x - 5 * density, y - 1); tail.lineTo(x + 5 * density, y - 1); tail.lineTo(x, y + 6 * density); tail.close(); canvas.drawPath(tail, paint);
        label.setColor(INK); label.setAlpha((int) (255 * a)); canvas.drawText(chatText, x, y - h / 2 + 4.3f * density, label); label.setAlpha(255);
        paint.setAlpha(255);
    }

    /** Scaffolding, a little crane and rising dust on plots that are being built. */
    private void drawConstruction(Canvas canvas, float t, long now) {
        boolean dust = now >= nextDust;
        for (int j = 0; j < LOTS; j++) {
            if (!constructing[j] || owned[j] > 0 || plotOf[j] < 0) continue;
            float u0 = plotU[plotOf[j]], v0 = plotV[plotOf[j]], in = .2f;
            float[][] c = {{sx(u0 + in, v0 + in), sy(u0 + in, v0 + in)}, {sx(u0 + 1 - in, v0 + in), sy(u0 + 1 - in, v0 + in)}, {sx(u0 + 1 - in, v0 + 1 - in), sy(u0 + 1 - in, v0 + 1 - in)}, {sx(u0 + in, v0 + 1 - in), sy(u0 + in, v0 + 1 - in)}};
            float hgt = th * 1.5f;
            paint.setStyle(Paint.Style.FILL); paint.setColor(0x55a0784a);
            Path base = new Path(); base.moveTo(c[0][0], c[0][1]); for (int k = 1; k < 4; k++) base.lineTo(c[k][0], c[k][1]); base.close(); canvas.drawPath(base, paint);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(2.4f * density); paint.setColor(0xff8b5a2b); paint.setStrokeCap(Paint.Cap.ROUND);
            float grow = .55f + .45f * (float) ((Math.sin(t * .6 + j) + 1) / 2) * 0 + .45f;
            for (int k = 0; k < 4; k++) canvas.drawLine(c[k][0], c[k][1], c[k][0], c[k][1] - hgt * grow, paint);
            for (float f : new float[]{.5f, 1f}) for (int k = 0; k < 4; k++) { int m = (k + 1) % 4; canvas.drawLine(c[k][0], c[k][1] - hgt * grow * f, c[m][0], c[m][1] - hgt * grow * f, paint); }
            paint.setColor(0xfff2a516); paint.setStrokeWidth(3 * density);
            float mx = c[0][0], my = c[0][1] - hgt * 2.1f; canvas.drawLine(c[0][0], c[0][1], mx, my, paint);
            float ex = c[2][0] + tw * .1f; canvas.drawLine(mx - tw * .08f, my, ex, my, paint);
            float hook = (float) (Math.sin(t * 1.4 + j) * .5 + .5);
            paint.setStrokeWidth(1.2f * density); paint.setColor(0xff3b2414); float hx = mx + (ex - mx) * (.35f + .45f * hook); canvas.drawLine(hx, my, hx, my + hgt * .9f, paint);
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xffd9822b); canvas.drawRect(hx - 6 * density, my + hgt * .9f, hx + 6 * density, my + hgt * .9f + 8 * density, paint);
            if ((int) (t * 3 + j) % 2 == 0) { paint.setColor(0xffffe27a); canvas.drawCircle(c[1][0] - tw * .05f, c[1][1] - hgt * .5f, 3.2f * density, paint); }
            if (dust) { float bx = (c[0][0] + c[2][0]) / 2 + (random.nextFloat() - .5f) * tw * .4f, by = (c[0][1] + c[2][1]) / 2; particles.add(new float[]{bx, by, (random.nextFloat() - .5f) * 30 * density / 3, -40 * density / 3, 0, 1.1f, 0, 2, 0}); }
        }
        if (dust) nextDust = now + (lowPower ? 900 : 380);
        paint.setStrokeCap(Paint.Cap.BUTT);
        for (int j = 0; j < LOTS; j++) {
            long age = now - openedAt2[j];
            if (openedAt2[j] == 0 || age > 2600 || owned[j] <= 0) continue;
            float pop = Math.min(1, age / 250f), fade = Math.min(1, (2600 - age) / 400f);
            String text = "GRAND OPENING!";
            label.setTextSize(13 * density * (.6f + .4f * pop));
            float w = label.measureText(text) + 24 * density, h = 28 * density, x = lotRect[j].centerX(), y = lotRect[j].top - 6 * density;
            rect.set(x - w / 2, y - h, x + w / 2, y);
            paint.setStyle(Paint.Style.FILL); paint.setColor(0xffe8407a); paint.setAlpha((int) (255 * fade)); canvas.drawRoundRect(rect, 8 * density, 8 * density, paint);
            label.setColor(0xffffffff); label.setAlpha((int) (255 * fade)); canvas.drawText(text, x, y - h / 2 + 4.6f * density, label); label.setAlpha(255); paint.setAlpha(255);
        }
    }

    private void drawFestivalBack(Canvas canvas, int w, float t, float dt, long now) {
        if (festival < 0) return;
        // Board review: no world-space toran across the city and no rangoli on park plots (they read as clutter).
        if (night && (festival == Shop.DIWALI || festival == Shop.NEW_YEAR) && !lowPower) {
            if (now >= nextFirework) {
                nextFirework = now + 900 + random.nextInt(900);
                float fx = w * (.15f + random.nextFloat() * .7f), fy = skyH * (.12f + random.nextFloat() * .3f);
                int[] cols = {0xffffd66b, 0xffe8407a, 0xff6ee7ff, 0xffb2ff59, 0xffff9f43};
                int col = cols[random.nextInt(cols.length)];
                for (int i = 0; i < 18; i++) { double a = Math.PI * 2 * i / 18; float sp = (70 + random.nextFloat() * 30) * density; sparks.add(new float[]{fx, fy, (float) Math.cos(a) * sp, (float) Math.sin(a) * sp, 0, 1.3f, col}); }
            }
            paint.setStyle(Paint.Style.FILL);
            for (int i = sparks.size() - 1; i >= 0; i--) { float[] s = sparks.get(i); s[4] += dt; if (s[4] > s[5]) { sparks.remove(i); continue; } s[0] += s[2] * dt; s[1] += s[3] * dt; s[3] += 40 * density * dt; s[2] *= .985f; s[3] *= .985f; paint.setColor((int) s[6]); paint.setAlpha((int) (255 * (1 - s[4] / s[5]))); canvas.drawCircle(s[0], s[1], 2.2f * density, paint); }
            paint.setAlpha(255);
        }
    }

    private final Path leafPath = new Path();
    private void drawFestivalFront(Canvas canvas, int w, float t) {
        if (festival < 0) return;
        // Festival decor lives on the shops: marigold torans with mango leaves on every shop front, plus diya strings at night.
        paint.setStyle(Paint.Style.FILL); paint.setColorFilter(null);
        for (int j = 0; j < LOTS; j++) {
            if (owned[j] <= 0 || lotRect[j].width() <= 0) continue;
            RectF r = lotRect[j]; float x0 = r.left + r.width() * .2f, x1 = r.right - r.width() * .2f, y0 = r.top + r.height() * .44f, sag = r.height() * .05f, rad = Math.max(1.6f * density, r.width() * .016f);
            int beads = 14;
            for (int sw = 0; sw < 2; sw++) {
                float a0 = x0 + (x1 - x0) * sw / 2f, a1 = x0 + (x1 - x0) * (sw + 1) / 2f;
                for (int k = 0; k <= beads / 2; k++) { float f = k / (beads / 2f), x = a0 + (a1 - a0) * f, y = y0 + sag * 4 * f * (1 - f); paint.setColor(k % 2 == 0 ? 0xfff28c18 : 0xfffbc531); canvas.drawCircle(x, y, rad, paint); }
            }
            paint.setColor(0xff3f9b3a);
            for (int k = 1; k < 6; k++) { float x = x0 + (x1 - x0) * k / 6f, y = y0 + sag * .6f + rad; Path leaf = leafPath; leaf.reset(); leaf.moveTo(x - rad * .9f, y); leaf.lineTo(x + rad * .9f, y); leaf.lineTo(x, y + rad * 3.2f); leaf.close(); canvas.drawPath(leaf, paint); }
        }
        if (night) {   // a row of small diyas along the pavement in front of each open shop
            for (int j = 0; j < LOTS; j++) {
                if (!occupied(j) || owned[j] <= 0) continue;
                float u0 = plotU[plotOf[j]], v0 = plotV[plotOf[j]], cup = th * .075f;
                for (int e = 0; e < 2; e++) for (int k = 0; k < 4; k++) {
                    float f = .16f + .68f * k / 3f, du = e == 0 ? u0 + f : u0 + 1.07f, dv = e == 0 ? v0 + 1.07f : v0 + f;
                    float x = sx(du, dv), y = sy(du, dv), fl = 1f + .15f * (float) Math.sin(t * 8 + k * 1.7f + j + e);
                    paint.setShader(new RadialGradient(x, y - cup, cup * 4.2f, 0x66ffb347, 0x00ffb347, Shader.TileMode.CLAMP)); canvas.drawCircle(x, y - cup, cup * 4.2f, paint); paint.setShader(null);
                    paint.setColor(0xffb5521b); rect.set(x - cup, y - cup * .55f, x + cup, y + cup * .45f); canvas.drawOval(rect, paint);
                    paint.setColor(0xffffd23f); rect.set(x - cup * .45f, y - cup * 1.9f * fl, x + cup * .45f, y - cup * .3f); canvas.drawOval(rect, paint);
                }
            }
        }
    }

    private void drawHighlight(Canvas canvas, float t) {
        int j = highlightLot, p;
        boolean built = false;
        if (highlightPlot >= 0 && highlightPlot < PLOTS) p = highlightPlot;
        else if (j >= 0 && j < LOTS && occupied(j)) { p = plotOf[j]; built = owned[j] > 0 && lotRect[j].height() > 0; }
        else return;
        float u0 = plotU[p], v0 = plotV[p], x = sx(u0 + .5f, v0 + .5f), y = sy(u0 + .5f, v0 + .5f);
        float k = 1 + .08f * (float) Math.sin(t * 5);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(4 * density); paint.setColor(SAFFRON);
        rect.set(x - tw * .55f * k, y - th * .55f * k, x + tw * .55f * k, y + th * .55f * k); canvas.drawOval(rect, paint);
        paint.setStyle(Paint.Style.FILL);
        float ay = (built ? lotRect[j].top : y - th * 1.4f) - 10 * density + (float) Math.sin(t * 6) * 6 * density;
        Path arrow = new Path(); arrow.moveTo(x - 12 * density, ay - 14 * density); arrow.lineTo(x + 12 * density, ay - 14 * density); arrow.lineTo(x, ay); arrow.close();
        paint.setColor(0xffe8407a); canvas.drawPath(arrow, paint);
    }
}

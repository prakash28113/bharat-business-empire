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
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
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
        default boolean supplyWarning(int business) { return false; }
        /** Chip under an empty plot ("Build ₹5,000", "Lv 12"), or null for none. */
        String lotLabel(int business);
        String money(double value);
        /** A pedestrian was tapped: return a tip label (already credited) or null. */
        default String personTapped() { return null; }
        /** An empty plot was tapped (plot index 0..PLOTS-1). */
        default void plotTapped(int plot) {}
        default void headquartersTapped() {}
        /** Chip shown on the next free plot ("Build ₹5,000", "Lv 3"), or null. */
        default String plotLabel() { return null; }
    }

    static final int LOTS = 12;
    static final int MAP_RESIZE_SIZE=48, MAP_RESIZE_MARGIN=12;
    /** Buildable plots on the wide map: any business can stand on any free plot (12 businesses, 2 spare). */
    static final int PLOTS = 19;
    /** The existing pad just east of the fountain: never allocated to a shop. */
    static final int HQ_PLOT = 0;
    private static final int HQ_DRAW_ITEM = 90;
    static boolean isBusinessPlot(int p) { return p >= 0 && p < PLOTS && p != HQ_PLOT; }

    /** Keep all valid saved assignments; relocate only missing, invalid, or conflicting ones. */
    static int assignBusinessPlots(int[] assignments, boolean[] active, int preferred) {
        boolean[] used=new boolean[PLOTS];
        for (int j=0;j<assignments.length;j++) {
            int p=assignments[j];
            if (!active[j] || !isBusinessPlot(p) || used[p]) assignments[j]=-1;
            else used[p]=true;
        }
        if (!isBusinessPlot(preferred) || used[preferred]) preferred=-1;
        for (int j=0;j<assignments.length;j++) {
            if (!active[j] || assignments[j]>=0) continue;
            int pick=preferred;
            if (pick<0) for (int p=0;p<PLOTS;p++) {
                if (isBusinessPlot(p) && !used[p]) {pick=p;break;}
            }
            if (pick>=0) {
                assignments[j]=pick;used[pick]=true;
                if (preferred==pick) preferred=-1;
            }
        }
        return preferred;
    }
    /** Plot pitch S (plot 1 + road), road width ROAD with a sidewalk SW on each side, view aspect. The town is WORLD_W screens wide; a tile is TWU of the view width. */
    static final float S = 1.8f, ROAD = 0.62f, SW = 0.07f, ASPECT = 1.114f, WORLD_W = 2.6f, TWU = .355f;
    /** Painted ground map (3024x1296): plot pad centres as fractions of the map, nearest the middle first. */
    static final float MAP_RATIO = 1296f / 3024f;
    /** Corners (fractions of the map) of each painted pad's grass, in MAP_PLOTS order (counter-clockwise on screen), measured from the map. */
    static final float[][] PAD_QUADS = {
        {0.6146f,0.4303f,0.5486f,0.5216f,0.6137f,0.6040f,0.6797f,0.5126f},
        {0.5124f,0.2875f,0.4464f,0.3788f,0.5115f,0.4612f,0.5775f,0.3698f},
        {0.3110f,0.5152f,0.2450f,0.6065f,0.3101f,0.6889f,0.3761f,0.5975f},
        {0.7065f,0.3030f,0.6405f,0.3943f,0.7056f,0.4767f,0.7716f,0.3853f},
        {0.3166f,0.2659f,0.2506f,0.3572f,0.3157f,0.4396f,0.3817f,0.3482f},
        {0.7174f,0.5599f,0.6514f,0.6512f,0.7165f,0.7336f,0.7825f,0.6422f},
        {0.2237f,0.3724f,0.1577f,0.4637f,0.2228f,0.5461f,0.2888f,0.4547f},
        {0.8074f,0.4527f,0.7414f,0.5440f,0.8065f,0.6264f,0.8725f,0.5350f},
        {0.4172f,0.6494f,0.3512f,0.7407f,0.4163f,0.8231f,0.4823f,0.7317f},
        {0.6033f,0.1687f,0.5373f,0.2600f,0.6024f,0.3424f,0.6684f,0.2510f},
        {0.1209f,0.4874f,0.0549f,0.5787f,0.1200f,0.6611f,0.1860f,0.5697f},
        {0.8891f,0.3277f,0.8231f,0.4190f,0.8882f,0.5014f,0.9542f,0.4100f},
        {0.7955f,0.2027f,0.7295f,0.2940f,0.7946f,0.3764f,0.8606f,0.2850f},
        {0.1381f,0.2513f,0.0721f,0.3426f,0.1372f,0.4250f,0.2032f,0.3336f},
        {0.1933f,0.6502f,0.1273f,0.7415f,0.1924f,0.8239f,0.2584f,0.7325f},
        {0.9072f,0.5892f,0.8412f,0.6805f,0.9063f,0.7629f,0.9723f,0.6715f},
        {0.2283f,0.1510f,0.1623f,0.2423f,0.2274f,0.3247f,0.2934f,0.2333f},
        {0.8094f,0.7011f,0.7434f,0.7924f,0.8085f,0.8748f,0.8745f,0.7834f},
        {0.5071f,0.7806f,0.4411f,0.8719f,0.5062f,0.9543f,0.5722f,0.8629f},
    };
    /** Pavement loop around each pad (corners counter-clockwise on screen, map fractions): pedestrians walk along its edges. Measured from the painted map. */
    static final float[][] SIDE_QUADS = {
        {0.6115f,0.4053f,0.5296f,0.5187f,0.6168f,0.6290f,0.6987f,0.5156f},
        {0.5093f,0.2625f,0.4274f,0.3759f,0.5146f,0.4862f,0.5965f,0.3728f},
        {0.3079f,0.4902f,0.2260f,0.6036f,0.3132f,0.7139f,0.3951f,0.6005f},
        {0.7034f,0.2780f,0.6215f,0.3914f,0.7087f,0.5017f,0.7906f,0.3883f},
        {0.3135f,0.2409f,0.2316f,0.3543f,0.3188f,0.4646f,0.4007f,0.3512f},
        {0.7143f,0.5349f,0.6324f,0.6483f,0.7196f,0.7586f,0.8015f,0.6452f},
        {0.2206f,0.3474f,0.1387f,0.4608f,0.2259f,0.5711f,0.3078f,0.4577f},
        {0.8043f,0.4277f,0.7224f,0.5411f,0.8096f,0.6514f,0.8915f,0.5380f},
        {0.4141f,0.6244f,0.3322f,0.7378f,0.4194f,0.8481f,0.5013f,0.7347f},
        {0.6002f,0.1437f,0.5183f,0.2571f,0.6055f,0.3674f,0.6874f,0.2540f},
        {0.1178f,0.4624f,0.0359f,0.5758f,0.1231f,0.6861f,0.2050f,0.5727f},
        {0.8860f,0.3027f,0.8041f,0.4161f,0.8913f,0.5264f,0.9732f,0.4130f},
        {0.7924f,0.1777f,0.7105f,0.2911f,0.7977f,0.4014f,0.8796f,0.2880f},
        {0.1350f,0.2263f,0.0531f,0.3397f,0.1403f,0.4500f,0.2222f,0.3366f},
        {0.1902f,0.6252f,0.1083f,0.7386f,0.1955f,0.8489f,0.2774f,0.7355f},
        {0.9041f,0.5642f,0.8222f,0.6776f,0.9094f,0.7879f,0.9913f,0.6745f},
        {0.2252f,0.1260f,0.1433f,0.2394f,0.2305f,0.3497f,0.3124f,0.2363f},
        {0.8063f,0.6761f,0.7244f,0.7895f,0.8116f,0.8998f,0.8935f,0.7864f},
        {0.5040f,0.7556f,0.4221f,0.8690f,0.5093f,0.9793f,0.5912f,0.8659f},
    };
    /** Keep-left traffic lane around each pad (corners counter-clockwise on screen, map fractions), on the painted asphalt. Measured from the painted map. */
    static final float[][] ROAD_QUADS = {
        {0.6051f,0.3956f,0.5221f,0.5106f,0.6232f,0.6386f,0.7063f,0.5236f},
        {0.5029f,0.2528f,0.4199f,0.3678f,0.5210f,0.4958f,0.6041f,0.3808f},
        {0.3015f,0.4805f,0.2185f,0.5955f,0.3196f,0.7235f,0.4027f,0.6085f},
        {0.6970f,0.2683f,0.6140f,0.3833f,0.7151f,0.5113f,0.7982f,0.3963f},
        {0.3071f,0.2312f,0.2241f,0.3462f,0.3252f,0.4742f,0.4083f,0.3592f},
        {0.7079f,0.5252f,0.6249f,0.6402f,0.7260f,0.7682f,0.8091f,0.6532f},
        {0.2142f,0.3377f,0.1312f,0.4527f,0.2323f,0.5807f,0.3154f,0.4657f},
        {0.7979f,0.4180f,0.7149f,0.5330f,0.8160f,0.6610f,0.8991f,0.5460f},
        {0.4077f,0.6147f,0.3247f,0.7297f,0.4258f,0.8577f,0.5089f,0.7427f},
        {0.5938f,0.1340f,0.5108f,0.2490f,0.6119f,0.3770f,0.6950f,0.2620f},
        {0.1114f,0.4527f,0.0284f,0.5677f,0.1295f,0.6957f,0.2126f,0.5807f},
        {0.8796f,0.2930f,0.7966f,0.4080f,0.8977f,0.5360f,0.9808f,0.4210f},
        {0.7860f,0.1680f,0.7030f,0.2830f,0.8041f,0.4110f,0.8872f,0.2960f},
        {0.1286f,0.2166f,0.0456f,0.3316f,0.1467f,0.4596f,0.2298f,0.3446f},
        {0.1838f,0.6155f,0.1008f,0.7305f,0.2019f,0.8585f,0.2850f,0.7435f},
        {0.8977f,0.5545f,0.8147f,0.6695f,0.9158f,0.7975f,0.9989f,0.6825f},
        {0.2188f,0.1163f,0.1358f,0.2313f,0.2369f,0.3593f,0.3200f,0.2443f},
        {0.7999f,0.6664f,0.7169f,0.7814f,0.8180f,0.9094f,0.9011f,0.7944f},
        {0.4976f,0.7459f,0.4146f,0.8609f,0.5157f,0.9889f,0.5988f,0.8739f},
    };
    static final float[][] MAP_PLOTS = {
        {0.605885f,0.522794f}, // plot 0
        {0.506583f,0.374615f}, // plot 1
        {0.310527f,0.603347f}, // plot 2
        {0.704860f,0.394943f}, // plot 3
        {0.311591f,0.349595f}, // plot 4
        {0.706483f,0.665200f}, // plot 5
        {0.220730f,0.463575f}, // plot 6
        {0.805406f,0.540530f}, // plot 7
        {0.409384f,0.747305f}, // plot 8
        {0.603611f,0.261325f}, // plot 9
        {0.115390f,0.583949f}, // plot 10
        {0.889702f,0.417990f}, // plot 11
        {0.792924f,0.286662f}, // plot 12
        {0.131346f,0.340551f}, // plot 13
        {0.198386f,0.736917f}, // plot 14
        {0.906116f,0.682926f}, // plot 15
        {0.220502f,0.237279f}, // plot 16
        {0.803250f,0.809392f}, // plot 17
        {0.512025f,0.868292f}, // plot 18
    };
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
    private final TextPaint chatPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final StaticLayout[] chatLayout = new StaticLayout[CityView.BUBBLES];
    private final Paint dash = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final RectF[] lotRect = new RectF[LOTS], bubbleRect = new RectF[LOTS];
    private final RectF[] supplyWarningHits=new RectF[LOTS];
    private final SupplyWarningBadge supplyBadge=new SupplyWarningBadge();
    private int supplyWarningMask=-1;
    private CharSequence supplyDescriptionBase;
    void refreshSupplyWarnings(){
        int mask=0;
        if(host!=null)for(int j=0;j<LOTS;j++)if(owned[j]>0&&host.supplyWarning(j))mask|=1<<j;
        if(mask==supplyWarningMask)return;
        if(supplyWarningMask<0)supplyDescriptionBase=getContentDescription();
        supplyWarningMask=mask;
        if(supplyDescriptionBase!=null){
            int count=Integer.bitCount(mask);
            setContentDescription(count==0?supplyDescriptionBase:supplyDescriptionBase+" "+count
                +(count==1?" business is":" businesses are")+" out of supplies. Tap its warning to restock.");
        }
        invalidate();
    }

    private final long[] nextBubble = new long[LOTS], bounceAt = new long[LOTS];
    private final boolean[] bubble = new boolean[LOTS];
    private final List<float[]> particles = new ArrayList<>(); // x, y, vx, vy, age, life, color, kind(0 coin, 1 confetti), rot
    private final Random random = new Random();
    private final float density;
    private float tw, th, cx, y0, skyH;
    private int groundDay = 0xffe6cfa6, groundNight = 0xff5d5168;
    private long lastFrame;
    private final MumbaiVignettes streetVignettes = new MumbaiVignettes();
    private static final int PAINTED_VISIT_ITEM=640;
    private final MumbaiShopVisits.Pose[] shopVisits = new MumbaiShopVisits.Pose[LOTS];
    private final Path customerApronClip = new Path();
    private final Paint customerApron = new Paint(Paint.ANTI_ALIAS_FLAG);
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
    /** First session: only the plot the next building will stand on glows. */
    boolean focusFirst = false;
    private final int[] openShops = new int[LOTS];
    private int openCount;
    private static final int RESIDENTS = 8;
    private final int[] resCycle = new int[RESIDENTS], resShop = new int[RESIDENTS];
    private final float[][][] resPts = new float[RESIDENTS][][];
    /** Camera: 1 = whole city; up to MAX_ZOOM with panning. */
    static final float MAX_ZOOM = 2.4f;
    float zoom = 1, panX, panY;
    /** Full-screen mode: the view is as tall as the screen, so the painted town is scaled up to fill it (and panned sideways). */
    boolean fill;
    float minZoom() { return fill && getWidth() > 0 ? minZoom(getWidth(), getHeight()) : 1f; }
    static float minZoom(int w, int h) { return Math.max(1f, h / (w * ASPECT)); }
    void setFill(boolean on) { if (fill == on) return; fill = on; requestLayout(); zoom = minZoom(); panY = 0; invalidate(); }
    private android.view.ScaleGestureDetector scaler;
    private float downX, downY, lastX, lastY; private boolean dragging, scaling;

    CityView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        for (int i = 0; i < LOTS; i++) { lotRect[i] = new RectF(); bubbleRect[i] = new RectF(); supplyWarningHits[i] = new RectF(); }
        for (int p = 0; p < PLOTS; p++) plotRect[p] = new RectF();
        for (int j = 0; j < LOTS; j++) shopVisits[j] = new MumbaiShopVisits.Pose();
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
        float mz = minZoom(), nz = Math.max(mz, Math.min(MAX_ZOOM * mz, z));
        float wx = (fx - panX) / zoom, wy = (fy - panY) / zoom;
        zoom = nz; panX = fx - wx * zoom; panY = fy - wy * zoom;
        clampPan(); invalidate();
    }
    void zoomBy(float factor) {
        final float target = Math.max(minZoom(), Math.min(MAX_ZOOM * minZoom(), zoom * factor)), cx0 = getWidth() / 2f, cy0 = getHeight() * .55f;
        if (!animations) { zoomAround(target, cx0, cy0); return; }
        final float from = zoom;
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0, 1); a.setDuration(260);
        a.addUpdateListener(v -> zoomAround(from + (target - from) * (float) v.getAnimatedValue(), cx0, cy0)); a.start();
    }
    void resetZoom() { zoom = minZoom(); panX = -(ww - getWidth()) / 2f; panY = 0; clampPan(); invalidate(); }
    private void clampPan() {
        float w = getWidth(), h = getHeight(), wide = ww > 0 ? ww : w;
        if (zoom < minZoom()) zoom = minZoom();
        float content = w * ASPECT * zoom;   // painted town height at this zoom (equals the view height when not full-screen)
        panX = Math.min(0, Math.max(w - wide * zoom, panX)); panY = Math.min(0, Math.max(h - content, panY));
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
    int plot(int j) { return isBusinessPlot(plotOf[j]) ? plotOf[j] : Math.min(PLOTS - 1, j + 1); }
    private void rebuildOcc() { Arrays.fill(occ, -1); for (int j = 0; j < LOTS; j++) if (occupied(j)) occ[plotOf[j]] = j; }
    /** Which plot each business stands on (index per business, -1 = none). */
    void setPlots(int[] p) {
        for (int j = 0; j < LOTS; j++) plotOf[j] = p != null && j < p.length && isBusinessPlot(p[j]) ? p[j] : -1;
        rebuildOcc(); invalidate();
    }
    /** Free plot nearest the centre, or -1. */
    int freePlot() { rebuildOcc(); for (int p = 0; p < PLOTS; p++) if (occ[p] < 0 && !plotTaken(p)) return p; return -1; }
    private boolean plotTaken(int p) { if (!isBusinessPlot(p)) return true; for (int j = 0; j < LOTS; j++) if (plotOf[j] == p) return true; return false; }
    int plotCount() { return PLOTS; }
    int plotOfLot(int j) { return plotOf[j]; }
    RectF lotRectOf(int j) { return lotRect[j]; }
    float worldWidth() { return ww > 0 ? ww : getWidth(); }
    boolean plotFree(int p) { return isBusinessPlot(p) && !plotTaken(p); }
    /** Business plot under a screen point at the current zoom, or -1. */
    int lotAt(float sxp, float syp) {
        float x = (sxp - panX) / zoom, y = (syp - panY) / zoom;
        int hit = -1; float best = -1;
        for (int j = 0; j < LOTS; j++) {
            if (!occupied(j)) continue;
            if(supplyWarningMask>0&&(supplyWarningMask&(1<<j))!=0&&supplyWarningHits[j].contains(x,y))return j;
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
        if (hqGroundAt(x,y)) return -1;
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
        night = isNight && !forceDay;
        canBuildAny = false; for (int i = 0; i < LOTS; i++) if (buildable[i]) canBuildAny = true;
        rebuildOcc();
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        if (fill && MeasureSpec.getMode(heightSpec) == MeasureSpec.EXACTLY) { setMeasuredDimension(w, MeasureSpec.getSize(heightSpec)); return; }
        setMeasuredDimension(w, Math.round(w * ASPECT));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (fill && w > 0 && h > 0) zoom = Math.max(zoom, minZoom(w, h));   // a taller card (or full screen) starts zoomed in so the town fills it
        ww = w * WORLD_W;
        tw = w * TWU;
        th = tw / 2f;
        cx = ww / 2f;
        skyH = w * 960f / 1440f;
        y0 = 0f;   // the painted map starts at the top of the view
        placePlots();
        if (!panInit && w > 0) {
            panX = -(ww - w) / 2f;
            if (highlightPlot>=0 && highlightPlot<PLOTS) {
                float u=plotU[highlightPlot]+.5f, v=plotV[highlightPlot]+.5f;
                panX=w*.50f-sx(u,v)*zoom;panY=h*.54f-sy(u,v)*zoom;
            }
            panInit=true;
        }
        clampPan();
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
        if (painted()) drawCustomerAprons(canvas);
        headquartersBounds.setEmpty();
        float tFest = now / 1000f; drawFestivalBack(canvas, w, tFest, dt, now);
        if (painted()) {
            streetVignettes.draw(canvas, getResources(), ww, ww * MAP_RATIO, tFest, animations, standingHeight());
            drawTrafficOfficer(canvas);
        }
        // Depth-sorted scene: businesses, houses, park props, vehicles and people.
        refreshOpen();
        int count = 0;
        float vx0 = -panX / zoom - tw * 1.6f, vx1 = (w - panX) / zoom + tw * 1.6f;
        for (int i = 0; i < LOTS; i++) { if (!occupied(i)) continue; order[count] = i; depth[count++] = plotU[plotOf[i]] + plotV[plotOf[i]] + 1f; }
        if (headquartersStage>=0) {
            order[count]=HQ_DRAW_ITEM;depth[count++]=plotU[HQ_PLOT]+plotV[HQ_PLOT]+1.11f;
        }
        int shown = parkPropsShown();
        for (int d = 0; d < shown; d++) { float[] pp = parkProps.get(d); float px = sx(pp[0], pp[1]); if (px < vx0 || px > vx1) continue; order[count] = 100 + d; depth[count++] = pp[0] + pp[1]; }
        float t = now / 1000f;
        float[] vehicleDepth = vehicles(t, dt);
        int visibleFleet = painted() ? MumbaiTraffic.COUNT : VEHICLES;
        for (int k = 0; k < visibleFleet; k++) {
            if (vehicleAlpha(k) <= 0) continue;
            float px = sx(vu[k], vv[k]);
            if (px < vx0 || px > vx1) continue;
            order[count] = 200 + k; depth[count++] = vehicleDepth[k];
        }
        ensureWalkers();
        if (painted()) {
            for (int j=0;j<LOTS;j++) {
                sampleShopVisit(j,now*.001d);
                MumbaiShopVisits.Pose pose=shopVisits[j];
                if(pose.alpha<=.02f)continue;
                float px=visitX(pose), py=visitY(pose);
                if(!visiblePerson(px,py))continue;
                order[count]=PAINTED_VISIT_ITEM+j;
                depth[count++]=Math.max(2*(py-y0)/th,plotU[plotOf[j]]+plotV[plotOf[j]]+1f)+.015f;
            }
        }
        for (int k = 0; k < walkers.size(); k++) {
            float[] p = walkerPos(k, t);
            if (painted() && (!visiblePerson(sx(p[0],p[1]),sy(p[0],p[1])) ||
                    nearShopVisit(sx(p[0],p[1]),sy(p[0],p[1])))) continue;
            order[count] = 300 + k; depth[count++] = p[0] + p[1];
        }
        for (int j = 0; j < LOTS && count < order.length - 40; j++) { if (!occupied(j)) continue; int n = painted() ? 0 : customers(j); for (int c = 0; c < n; c++) { float[] p = customerState(j, c, t); if (p[4] == 0) continue; order[count] = 400 + j * 3 + c; depth[count++] = Math.max(p[0] + p[1], plotU[plotOf[j]] + plotV[plotOf[j]] + 1f) + .02f + c * .001f; } }
        for (int d = 0; d < decos.size(); d++) { float[] c = decos.get(d); float px = sx(c[0] + .5f, c[1] + .5f); if (px < vx0 || px > vx1) continue; order[count] = 500 + d; depth[count++] = c[0] + c[1] + 1f; }
        int rc = painted() ? 0 : residentCount();
        for (int k = 0; k < rc; k++) { float[] p = residentState(k, t); if (p[4] == 0) continue; order[count] = 600 + k; depth[count++] = p[0] + p[1] + .01f; }
        Integer[] items = Arrays.copyOf(order, count);
        final float[] dd = Arrays.copyOf(depth, count);
        Integer[] idx = new Integer[count];
        for (int i = 0; i < count; i++) idx[i] = i;
        Arrays.sort(idx, (a, b) -> Float.compare(dd[a], dd[b]));
        for (Integer k : idx) {
            int item = items[k];
            if (item == HQ_DRAW_ITEM) drawHeadquarters(canvas);
            else if (item < LOTS) drawLot(canvas, item, now);
            else if (item < 200) drawParkProp(canvas, item - 100);
            else if (item < 300) drawVehicle(canvas, item - 200, t);
            else if (item < 400) { float[] p = walkerPos(item - 300, t); drawPerson(canvas, (int) walkers.get(item - 300)[4], p[0], p[1], p[2] == 1, t * 9 + walkers.get(item - 300)[5], true); }
            else if (item < 500) { int j = (item - 400) / 3, c = (item - 400) % 3; float[] p = customerState(j, c, t); drawPerson(canvas, (j * 3 + c + 2) % CityArt.PEOPLE.length, p[0], p[1], p[2] == 1, p[3] == 1 ? t * 9 + c : t * 2 + j + c, p[3] == 1); if (p[3] == 0 && j == 0) drawChai(canvas, p[0], p[1], p[2] == 1, t + c * 1.7f); else if (j > 0 && (p[3] == 0 || (t + j * 3.7f + c * 8.3f) % CUSTOMER_CYCLE > WALK_IN + STAY)) drawProp(canvas, j, p[0], p[1], p[2] == 1); }
            else if (item < 600) drawDeco(canvas, item - 500);
            else if (item < PAINTED_VISIT_ITEM) drawResident(canvas, item - 600, t);
            else drawShopVisit(canvas,item-PAINTED_VISIT_ITEM,t);
        }
        drawFestivalFront(canvas, w, t);
        drawConstruction(canvas, t, now);
        chatter(t, now);
        drawHighlight(canvas, t);
        drawChips(canvas);
        drawBubbles(canvas, now);
        drawChat(canvas, now);
        drawSupplyWarnings(canvas);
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

    // Ground the painted plinth just forward of the reserved pad's measured centre.
    static final float HQ_MAP_X=MAP_PLOTS[HQ_PLOT][0], HQ_MAP_Y=MAP_PLOTS[HQ_PLOT][1]+.014f, HQ_MAP_WIDTH=.066f;
    static boolean onHeadquartersPad(float x,float y) {
        float[] q=PAD_QUADS[HQ_PLOT];boolean pos=false,neg=false;
        for (int i=0;i<4;i++) {
            int a=i*2,b=((i+1)%4)*2;
            float cross=(q[b]-q[a])*(y-q[a+1])-(q[b+1]-q[a+1])*(x-q[a]);
            pos|=cross>0;neg|=cross<0;
        }
        return !(pos&&neg);
    }
    private boolean hqGroundAt(float x,float y) {
        return ww>0 && onHeadquartersPad(x/ww,y/(ww*MAP_RATIO));
    }
    private final int headquartersAction=View.generateViewId();
    private int headquartersStage=-1;
    private String headquartersLabel;
    private final RectF headquartersBounds=new RectF();

    void setHeadquartersStage(int stage) {
        if (stage == headquartersStage) return;
        headquartersStage=stage;
        invalidate();
    }

    void setHeadquartersLabel(String label) { headquartersLabel=label; }

    @Override public void onInitializeAccessibilityNodeInfo(android.view.accessibility.AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (headquartersStage>=0 && headquartersLabel!=null && host!=null)
            info.addAction(new android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction(headquartersAction,headquartersLabel));
    }

    @Override public boolean performAccessibilityAction(int action,android.os.Bundle args) {
        if (action==headquartersAction && headquartersStage>=0 && host!=null) { host.headquartersTapped(); return true; }
        return super.performAccessibilityAction(action,args);
    }

    private void drawHeadquarters(Canvas canvas) {
        if (headquartersStage<0 || headquartersStage>=CityArt.HQ.length) return;
        final float x=HQ_MAP_X*ww, foot=HQ_MAP_Y*ww*MAP_RATIO, width=HQ_MAP_WIDTH*ww;
        if ((x+width)*zoom+panX < 0 || (x-width)*zoom+panX > getWidth()) return;
        Bitmap art=bitmap(CityArt.HQ[headquartersStage]);
        if (art==null) return;
        float height=width*art.getHeight()/art.getWidth();
        headquartersBounds.set(x-width*.5f,foot-height,x+width*.5f,foot);
        paint.setColorFilter(null);paint.setStyle(Paint.Style.FILL);paint.setColor(0x30392718);
        canvas.drawOval(x-width*.42f,foot-width*.12f,x+width*.49f,foot+width*.035f,paint);
        paint.setColorFilter(night?buildingNight():null);paint.setAlpha(255);
        canvas.drawBitmap(art,null,headquartersBounds,paint);
        paint.setColorFilter(null);
    }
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
    /** QA only: draws the daytime look whatever the clock says. */
    static boolean forceDay;
    private ColorMatrixColorFilter buildingNight() { if (nightTint == null) nightTint = new ColorMatrixColorFilter(new float[]{.84f, 0, 0, 0, 8, 0, .85f, 0, 0, 8, 0, 0, .96f, 0, 12, 0, 0, 0, 1, 0}); return nightTint; }
    private void ensureNightMap() {
        if (mapNight != null || mapDay == null) return;
        if (nightTint == null) nightTint = new ColorMatrixColorFilter(new float[]{.84f, 0, 0, 0, 8, 0, .85f, 0, 0, 8, 0, 0, .96f, 0, 12, 0, 0, 0, 1, 0});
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
            if (canBuildAny && p!=highlightPlot && (!focusFirst || p == freePlot())) {   // outline of the exact footprint diamond, so the preview matches where the building will stand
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
        paint.setColorFilter(night ? new LightingColorFilter(0xffd6d8ee, 0x00201830) : null);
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
        paint.setColorFilter(night ? new LightingColorFilter(0xffd6d8ee, 0x00201830) : null);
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
    private final RectF isoDst = new RectF();

    // Keep tap feedback inside the idle sprite footprint on every frame.
    static float buildingTapScale(long ageMs) {
        if (ageMs <= 0 || ageMs >= BOUNCE_MS) return 1f;
        return 1f - .045f * (float) Math.sin(Math.PI * ageMs / BOUNCE_MS);
    }

    // The old overshoot briefly enlarged a finished business beyond its audited footprint.
    static float buildingRevealScale(long ageMs) {
        float t = Math.max(0f, Math.min(1f, ageMs / (float) BUILD_MS));
        float rest = 1f - t;
        return 1f - .85f * rest * rest * rest;
    }

    private void drawLot(Canvas canvas, int j, long now) {
        if (!occupied(j)) return;
        float u0 = plotU[plotOf[j]], v0 = plotV[plotOf[j]];
        if (mapDay == null) {   // Only the procedural fallback needs an occupied ground fill. Mumbai already has clean painted grass.
            float in = .035f;
            quad(u0 + in, v0 + in, u0 + 1 - in, v0 + in, u0 + 1 - in, v0 + 1 - in, u0 + in, v0 + 1 - in);
            paint.setColorFilter(null); paint.setStyle(Paint.Style.FILL); paint.setColor(night ? 0xff9ab527 : 0xffaecb1c);
            canvas.drawPath(path, paint);
        }
        float bx = sx(u0 + 1, v0 + 1), by = sy(u0 + 1, v0 + 1), mx = sx(u0 + .5f, v0 + .5f), my = sy(u0 + .5f, v0 + .5f);
        int stage = CityArt.stage(owned[j]);
        if (stage > 0) {
            // Mumbai art pack: one painted building per business per stage, placed by its ground pin on the shared map transform.
            Bitmap b = bitmap(CityArt.SPRITES[j][stage - 1]);
            if (b == null) return;
            float[] pin = CityPlacement.PIN[j][stage - 1], at = CityPlacement.PLACE[j][stage - 1][plotOf[j]];
            float mapH = ww * MAP_RATIO, k = at[2] * at[3] * (ww / CityPlacement.MAP_W) / pin[2];
            float gx = at[0] / CityPlacement.MAP_W * ww, gy = y0 + at[1] / CityPlacement.MAP_H * mapH, bottom = gy;
            mx = gx;
            float dw = b.getWidth() * k, dh = b.getHeight() * k;
            isoDst.set(gx - pin[0] * k, gy - pin[1] * k, gx - pin[0] * k + dw, gy - pin[1] * k + dh);
            lotRect[j].set(isoDst);
            if (night) {
                paint.setColorFilter(null);
                paint.setShader(new RadialGradient(mx, my, tw * .7f, 0x66ffb347, 0x00ffb347, Shader.TileMode.CLAMP));
                canvas.drawCircle(mx, my, tw * .7f, paint);
                paint.setShader(null);
            }
            float s = buildingTapScale(now - bounceAt[j]);
            long ba = now - builtAt[j];
            if (builtAt[j] > 0) s *= buildingRevealScale(ba);
            canvas.save();
            canvas.scale(s, s, mx, bottom);
            float shut = shutter(j, now);
            if (shut > 0) {
                int layer = canvas.saveLayer(isoDst, null);
                paint.setColorFilter(closed[j] ? greyFilter() : null);
                paint.setAlpha(255); canvas.drawBitmap(b, null, isoDst, paint);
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
                paint.setColorFilter(night ? buildingNight() : null);   // night: the same tint as the painted map
                paint.setAlpha(255); canvas.drawBitmap(b, null, isoDst, paint);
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
        paintMapNotice(canvas,"CLOSED · TAX",x,y,0xffc33a33,0xffffffff);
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
        paintMapNotice(canvas,plus?"+ "+text:text,x,y,fill,INK);
    }

    private void paintMapNotice(Canvas canvas,String text,float x,float y,int fill,int ink) {
        if (!mapLabelVisible(x,y)) return;
        final float u = density/zoom;
        label.setTextSize(11.5f*density);
        final float w=label.measureText(text)+16*density,h=22*density;
        x=mapLabelX(x,w/(2*zoom),u);y=mapLabelCenterY(y,h/(2*zoom),u);
        canvas.save();canvas.translate(x,y);canvas.scale(1/zoom,1/zoom);
        rect.set(-w/2,-h/2,w/2,h/2);
        paint.setStyle(Paint.Style.FILL);paint.setColor(fill);
        canvas.drawRoundRect(rect,h/2,h/2,paint);
        label.setColor(ink);
        canvas.drawText(text,0,-(label.ascent()+label.descent())*.5f,label);
        canvas.restore();label.setColor(INK);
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
        if (painted()) want = MumbaiPedestrians.visiblePopulation(types, lowPower);
        int layoutSeed=want*64 + (painted()?32:0) + Math.min(15,types) + (lowPower?16:0);
        if (layoutSeed == walkerSeed) return;
        walkerSeed = layoutSeed; walkers.clear();
        Random r = new Random(42);
        // Each walker owns a stretch of sidewalk along a road near the middle of the town: {axis, fixed, start, speed, sprite, phase, lo, hi}.
        if (painted()) {
            // Authored sidewalk routes, with a distinct costume for each starter walker.
            for (int k = 0; k < want; k++)
                walkers.add(new float[]{2, MumbaiPedestrians.routeForWalker(k,types,lowPower), 0, 0, (k * 3 + 2) % CityArt.PEOPLE.length, r.nextFloat() * 6, 0, 0});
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
        float[] pose = new float[3];
        MumbaiPedestrians.sample((int) w[1], t, animations, pose);
        float x = pose[0] * ww, y = pose[1] * ww * MAP_RATIO;
        float a = 2 * (y - y0) / th, b = 2 * (x - cx) / tw;
        return new float[]{(a + b) / 2, (a - b) / 2, pose[2]};
    }

    private float visitX(MumbaiShopVisits.Pose p) { return p.x * ww / CityPlacement.MAP_W; }
    private float visitY(MumbaiShopVisits.Pose p) { return y0+p.y * ww * MAP_RATIO / CityPlacement.MAP_H; }

    private boolean visiblePerson(float x,float y) {
        float px=x*zoom+panX,py=y*zoom+panY;
        return px>=-th&&px<=getWidth()+th&&py>=-th&&py<=getHeight()+th;
    }

    private boolean nearShopVisit(float x,float y) {
        // Prevent a separately scheduled lane walker from stacking on a customer.
        float minimum=standingHeight()*.19f;
        if (minimum<=0f) return false;
        for (MumbaiShopVisits.Pose p:shopVisits) if(p.alpha>.18f &&
                Math.abs(x-visitX(p))<minimum && Math.abs(y-visitY(p))<minimum*.6f) return true;
        return false;
    }

    private void sampleShopVisit(int j,double seconds){
        MumbaiShopVisits.Pose pose=shopVisits[j];
        boolean open=occupied(j)&&MumbaiShopVisits.open(owned[j],closed[j],constructing[j],
                host==null||!host.supplyWarning(j));
        if(lowPower && (openCount<=0 || j!=openShops[0] && (openCount<2 || j!=openShops[1])))open=false;
        MumbaiShopVisits.sample(open?MumbaiShopVisits.path(j,CityArt.stage(owned[j]),plotOf[j]):null,
                j,plotOf[j],seconds,animations,pose);
    }

    private void drawCustomerAprons(Canvas canvas) {
        if(ww<=0)return;
        float mx=ww/CityPlacement.MAP_W,my=ww*MAP_RATIO/CityPlacement.MAP_H;
        for (int j=0;j<LOTS;j++) {
            if (!occupied(j)||owned[j]<=0) continue;
            int plot=plotOf[j];
            short[] visit=MumbaiShopVisits.path(j,CityArt.stage(owned[j]),plot);
            if (visit==null||!visiblePerson(visit[4]*mx,y0+visit[5]*my))continue;
            float[] pad=PAD_QUADS[plot];
            customerApronClip.reset();customerApronClip.moveTo(pad[0]*ww,y0+pad[1]*ww*MAP_RATIO);
            for (int k=2;k<8;k+=2)customerApronClip.lineTo(pad[k]*ww,y0+pad[k+1]*ww*MAP_RATIO);
            customerApronClip.close();
            int frame=canvas.save();
            canvas.clipPath(customerApronClip);
            customerApron.setStrokeCap(Paint.Cap.BUTT);
            customerApron.setStrokeWidth(9f*mx);
            customerApron.setColor(night?0xff66544d:0xffbb9a73);
            float ax=visit[2]*mx,ay=y0+visit[3]*my,bx=visit[4]*mx,by=y0+visit[5]*my;
            canvas.drawLine(ax,ay,bx,by,customerApron);
            customerApron.setStrokeWidth(6f*mx);
            customerApron.setColor(night?0xff92765b:0xffe6c798);
            canvas.drawLine(ax,ay,bx,by,customerApron);
            canvas.restoreToCount(frame);
        }
    }

    private void drawShopVisit(Canvas canvas,int j,float t){
        MumbaiShopVisits.Pose p=shopVisits[j];
        float x=visitX(p),y=visitY(p),a=2*(y-y0)/th,b=2*(x-cx)/tw;
        float u=(a+b)/2,v=(a-b)/2;
        drawPerson(canvas,(j*3+Math.max(0,plotOf[j])+1)%CityArt.PEOPLE.length,u,v,p.mirror,t*9+j,
                p.walking()&&animations,Math.round(p.alpha*255));
        if(p.alpha<.70f)return;
        if(j==0 && (p.state==MumbaiShopVisits.AT_COUNTER||p.state==MumbaiShopVisits.LEAVING))
            drawChai(canvas,u,v,p.mirror,animations?t+j:1f);
        else if(p.state==MumbaiShopVisits.LEAVING)drawProp(canvas,j,u,v,p.mirror);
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
        float x = sx(u, v), y = sy(u, v), dh = painted()?standingHeight():tw * PERSON_H;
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
        float x = sx(u, v), y = sy(u, v), dh = painted()?standingHeight():tw * PERSON_H, r = dh * .09f;
        float cx2 = x + (mirror ? 1 : -1) * dh * .17f, cy2 = y - dh * .32f;
        paint.setStyle(Paint.Style.FILL); paint.setColorFilter(null);
        int kind = (j == 2 || j == 3 || j == 4) ? 1 : (j == 6 || j == 8 || j == 9 || j == 11) ? 2 : j == 10 ? 3 : 0;
        int[] bag = {0xffe8407a, 0xff2bb3a3, 0xfff2a516, 0xff6c5ce7};
        if (kind == 0) { paint.setColor(bag[j % 4]); rect.set(cx2 - r, cy2 - r, cx2 + r, cy2 + r * 1.4f); canvas.drawRoundRect(rect, r * .3f, r * .3f, paint); stroke.setColor(0xff5a3a1a); stroke.setStrokeWidth(1.1f * density); rect.set(cx2 - r * .5f, cy2 - r * 1.7f, cx2 + r * .5f, cy2 - r * .3f); canvas.drawArc(rect, 180, 180, false, stroke); }
        else if (kind == 1) { paint.setColor(0xffc8925a); rect.set(cx2 - r * 1.2f, cy2 - r * .5f, cx2 + r * 1.2f, cy2 + r); canvas.drawRect(rect, paint); paint.setColor(0xffe0b27a); rect.set(cx2 - r * 1.2f, cy2 - r * .5f, cx2 + r * 1.2f, cy2 - r * .1f); canvas.drawRect(rect, paint); }
        else if (kind == 2) { paint.setColor(0xff3b2a20); rect.set(cx2 - r * 1.2f, cy2 - r * .4f, cx2 + r * 1.2f, cy2 + r); canvas.drawRoundRect(rect, r * .25f, r * .25f, paint); paint.setColor(0xfff2a516); rect.set(cx2 - r * .2f, cy2 - r * .2f, cx2 + r * .2f, cy2 + r * .2f); canvas.drawRect(rect, paint); }
        else { paint.setColor(0xffffffff); rect.set(cx2 - r, cy2 - r, cx2 + r, cy2 + r * 1.3f); canvas.drawRoundRect(rect, r * .3f, r * .3f, paint); paint.setColor(0xff2e9e5b); rect.set(cx2 - r * .15f, cy2 - r * .55f, cx2 + r * .15f, cy2 + r * .85f); canvas.drawRect(rect, paint); rect.set(cx2 - r * .55f, cy2 - r * .15f, cx2 + r * .55f, cy2 + r * .45f); canvas.drawRect(rect, paint); }
    }

    private void drawPerson(Canvas canvas,int sprite,float u,float v,boolean mirror,float phase,boolean walking) {
        drawPerson(canvas,sprite,u,v,mirror,phase,walking,255);
    }

    private void drawPerson(Canvas canvas, int sprite, float u, float v, boolean mirror, float phase, boolean walking,int alpha) {
        int si = Math.max(0, sprite) % CityArt.PEOPLE.length;
        Bitmap b = bitmap(CityArt.PEOPLE[si]);
        if (b == null) return;
        float x = sx(u, v), y = sy(u, v);
        if (painted()) {
            float screenY = y * zoom + panY;
            float screenX = x * zoom + panX;
            if (screenY < -th || screenY > getHeight() + th ||
                    screenX < -th || screenX > getWidth() + th) return;
        } else if (y < skyH * .6f || y > getHeight() + th) return;
        // Draw by the visible figure, not the bitmap: every person is PERSON_H tall, centred on the point and with the feet exactly on it.
        float[] box = CityArt.PEOPLE_BOX[si];
        float footY = painted() ? MumbaiPedestrians.footY(si) : box[3];
        float dh = painted() ? standingHeight() : tw * PERSON_H;
        float bh = painted() ? MumbaiPedestrians.canvasHeight(dh, MumbaiPedestrians.crownY(si), footY)
                             : dh / Math.max(.2f, footY - box[2]);
        float bw = bh * b.getWidth() / b.getHeight(), dw = bw * (box[1] - box[0]);
        float step = painted() ? 0 : walking ? (float) Math.abs(Math.sin(phase)) * -.035f * dh : (float) Math.sin(phase) * .012f * dh;
        canvas.save();
        if (mirror) canvas.scale(-1, 1, x, y);
        if (walking && animations) canvas.rotate((float) Math.sin(phase) * (painted()?1.3f:2f), x, y);
        paint.setStyle(Paint.Style.FILL); paint.setColor((68*alpha/255)<<24);
        float halfShadow = painted() ? dw * .29f : dw * .5f;
        rect.set(x - halfShadow, y - dh * .029f, x + halfShadow, y + dh * .039f); canvas.drawOval(rect, paint); paint.setColor(0xff000000);
        float cxFrac = painted() ? MumbaiPedestrians.footX(si) : (box[0] + box[1]) / 2f;
        rect.set(x - cxFrac * bw, y - footY * bh + step, x + (1 - cxFrac) * bw, y + (1 - footY) * bh + step);
        paint.setColorFilter(night ? new LightingColorFilter(0xffd6d8ee, 0x00201830) : null);
        paint.setAlpha(alpha); canvas.drawBitmap(b, null, rect, paint);
        paint.setAlpha(255);paint.setColorFilter(null);
        canvas.restore();
    }

    /** Staff per business: busier shops draw more customers. */
    void setStaff(int[] counts) { for (int i = 0; i < LOTS; i++) staff[i] = counts != null && i < counts.length ? Math.max(0, counts[i]) : 0; invalidate(); }
    int walkerCount() { ensureWalkers(); return walkers.size(); }

    /** Vehicles: {axis (0 = drives along v, 1 = along u), road offset from the town centre, length (iso units), speed, art (0 auto, 1 bus)}. */
    /** Sprite widths as a fraction of the tile: an auto is about a quarter of a plot wide and a bus about a third, so vehicles never rival buildings. */
    static final float VEHICLE_AUTO_W = .115f, VEHICLE_BUS_W = .17f;
    /** Pedestrian height as a fraction of the tile (a person is a fraction of a shop's height). */
    static final float PERSON_H = .105f;
    /** Painted blocks are drawn ~10% taller than a 2:1 diamond; building sprites are stretched to match so their plinth fills the block. */
    static final float PLINTH_STRETCH = 1.10f;
    /** Width in art pixels of the widest painted building: scales every sprite to the plot. */
    static final float ART_WIDE = 376f;
    static final int VEHICLES = 5;
    private static final float[][] VEH = {{0, -1, .32f, .55f, 0}, {1, 0, .5f, .38f, 1}, {0, 2, .32f, .47f, 0}, {1, -2, .32f, .5f, 0}, {0, 1, .5f, .34f, 1}};
    private final float[] vpos = new float[VEHICLES], vlo = new float[VEHICLES], vhi = new float[VEHICLES];
    private final float[] vu = new float[MumbaiTraffic.COUNT], vv = new float[MumbaiTraffic.COUNT];
    private final float[] paintedAlpha = new float[MumbaiTraffic.COUNT], paintedDepth = new float[MumbaiTraffic.COUNT];
    private final int[] trafficKind = new int[MumbaiTraffic.COUNT];
    private final MumbaiTraffic.Pose trafficPose = new MumbaiTraffic.Pose();
    private float streetClock;
    private final Paint officerPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final int[] vehRoad = new int[VEHICLES];
    private boolean vehInit;
    private float laneOf(int k) { return vehRoad[k] * S - ROAD / 2f + .05f; }
    private static float roadStart(int i) { return i * S - ROAD; }
    float vehicleAlpha(int k) { return painted() ? paintedAlpha[k] : vehicleAlphaRoad(k); }
    private final boolean[] vmir = new boolean[MumbaiTraffic.COUNT], vrear = new boolean[MumbaiTraffic.COUNT];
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

    /** Ground pins from independent surveyed circuits. Reduced motion keeps the same pin positions. */
    private float[] paintedVehicles(float dt) {
        if (animations) streetClock += dt;
        float mh = ww * MAP_RATIO;
        for (int k = 0; k < MumbaiTraffic.COUNT; k++) {
            MumbaiTraffic.sample(k, streetClock, trafficPose);
            float x = trafficPose.x * ww, y = trafficPose.y * mh;
            float a = 2 * (y - y0) / th, b = 2 * (x - cx) / tw;
            vu[k] = (a + b) / 2; vv[k] = (a - b) / 2;
            vmir[k] = trafficPose.right; vrear[k] = trafficPose.rear;
            paintedAlpha[k] = trafficPose.alpha;
            trafficKind[k] = trafficPose.kind;
            paintedDepth[k] = vu[k] + vv[k];
        }
        return paintedDepth;
    }

    /** Original painted sprite; the small signal matches the cosmetic roundabout hold. */
    private float standingHeight() { return MumbaiPedestrians.figureHeight(tw * PERSON_H, density, zoom); }

    private void drawTrafficOfficer(Canvas canvas) {
        float x = MumbaiTraffic.POLICE_X * ww, y = MumbaiTraffic.POLICE_Y * ww * MAP_RATIO;
        float h = MumbaiPedestrians.canvasHeight(standingHeight(), MumbaiVignettes.OFFICER_CROWN, MumbaiVignettes.OFFICER_Y);
        if (h <= 0 || x * zoom + panX < -24 || x * zoom + panX > getWidth() + 24) return;
        Bitmap character = bitmap(R.drawable.mumbai_npc_officer);
        if (character == null) return;
        float w = h * character.getWidth() / character.getHeight();
        Paint p = officerPaint;
        p.setColor(0x4e2d251e); canvas.drawOval(x-w*.26f,y-h*.04f,x+w*.26f,y+h*.035f,p);
        p.setColor(0xffffffff);
        float left=x-w*MumbaiVignettes.OFFICER_X,top=y-h*MumbaiVignettes.OFFICER_Y;
        rect.set(left,top,left+w,top+h);
        canvas.drawBitmap(character,null,rect,p);
        float markerX=x+w*.55f, markerY=y-h*.41f, radius=Math.max(1f,h*.080f);
        p.setColor(0xfff8e4b5); canvas.drawCircle(markerX,markerY,radius*1.28f,p);
        p.setColor(animations && MumbaiTraffic.policeHolding(streetClock)?0xffd94333:0xff398d64);
        canvas.drawCircle(markerX,markerY,radius,p);
    }

    /** Forward and rear sprites use matching canvases with the same wheel contact height. */
    static int paintedVehicleResource(int kind, boolean rear) {
        if (kind == MumbaiTraffic.TAXI) return rear?R.drawable.mumbai_veh_taxi_rear:R.drawable.mumbai_veh_taxi_front;
        if (kind == MumbaiTraffic.BUS) return rear?R.drawable.mumbai_veh_bus_rear:R.drawable.mumbai_veh_bus_front;
        return rear?R.drawable.mumbai_veh_auto_rear:R.drawable.mumbai_veh_auto_front;
    }

    private void drawVehicle(Canvas canvas, int k, float t) {
        int kind = painted() ? trafficKind[k] : (int) VEH[k][4];
        boolean bus = kind == MumbaiTraffic.BUS, taxi = kind == MumbaiTraffic.TAXI;
        boolean rear = painted() && vrear[k];
        Bitmap b = bitmap(painted() ? paintedVehicleResource(kind,rear) : (bus ? CityArt.BUS : CityArt.AUTO));
        if (b == null) return;
        float x = sx(vu[k], vv[k]), y = sy(vu[k], vv[k]);
        float dw = painted() ? MumbaiTraffic.roadWidth(kind,rear,tw,standingHeight(),x/ww,(y-y0)/(ww*MAP_RATIO))
            : tw*(bus?VEHICLE_BUS_W:VEHICLE_AUTO_W);
        float dh = dw * b.getHeight() / b.getWidth();
        int alpha = Math.round(255 * vehicleAlpha(k));
        if (alpha <= 2) return;
        final boolean mirror = painted() ? (rear ? !vmir[k] : vmir[k]) : VEH[k][0] == 1;
        paint.setStyle(Paint.Style.FILL); paint.setColorFilter(null); paint.setColor(0xff000000);
        canvas.save();
        if (mirror) canvas.scale(-1,1,x,y);
        if (painted()) {
            float ax=MumbaiTraffic.anchorX(kind,rear),ay=MumbaiTraffic.anchorY(kind,rear);
            float left=x-dw*ax,top=y-dh*ay;
            paint.setAlpha(alpha * 52 / 255);
            rect.set(x-dw*.32f,y-dw*.11f,x+dw*.32f,y+dw*.11f);
            canvas.drawOval(rect,paint);
            paint.setAlpha(alpha * 74 / 255);
            for(int wheel=0;wheel<4;wheel++){
                float wx=left+dw*MumbaiTraffic.supportX(kind,rear,wheel), wy=top+dh*MumbaiTraffic.supportY(kind,rear,wheel);
                rect.set(wx-dw*.060f,wy-dw*.028f,wx+dw*.060f,wy+dw*.028f);canvas.drawOval(rect,paint);
            }
            rect.set(left,top,left+dw,top+dh);
        } else {
            float bob=animations?(float)Math.sin(t*9+k)*dh*.008f:0;
            paint.setAlpha(alpha * 0x55 / 255);
            rect.set(x-dw*.46f,y-dh*.10f,x+dw*.46f,y+dh*.07f);canvas.drawOval(rect,paint);
            rect.set(x-dw/2,y-dh*.96f+bob,x+dw/2,y+dh*.04f+bob);
        }
        paint.setColorFilter(night ? new LightingColorFilter(painted() ? 0xffa8a8a8 : 0xffb4b6d6, painted() ? 0 : 0x00140c20) : null);
        paint.setAlpha(alpha); canvas.drawBitmap(b, null, rect, paint);
        paint.setColorFilter(null); paint.setAlpha(255);
        canvas.restore();
    }

    // An anchor tracks its building or speaker. The text stays in screen dp.
    private boolean mapLabelVisible(float x,float y) {
        float px = x * zoom + panX, py = y * zoom + panY;
        return px >= 0 && px <= getWidth() && py >= 0 && py <= getHeight();
    }

    private float mapLabelX(float x,float halfWidth,float u) {
        float min = -panX / zoom + halfWidth + 4 * u;
        float max = (getWidth() - panX) / zoom - halfWidth - 4 * u;
        return max >= min ? Math.max(min,Math.min(max,x)) : (getWidth() / 2f - panX) / zoom;
    }

    private float mapLabelCenterY(float y,float halfHeight,float u) {
        float min = -panY / zoom + halfHeight + 4 * u;
        float max = (getHeight() - panY) / zoom - halfHeight - 4 * u;
        return max >= min ? Math.max(min,Math.min(max,y)) : y;
    }

    private void drawSupplyWarnings(Canvas canvas){
        if(supplyWarningMask<=0)return;
        float unit=density/zoom,radius=11*unit;
        for(int j=0;j<LOTS;j++){
            supplyWarningHits[j].setEmpty();
            if((supplyWarningMask&(1<<j))==0||!occupied(j)||lotRect[j].isEmpty())continue;
            RectF lot=lotRect[j];
            float x=mapLabelX(lot.centerX(),radius,unit),y=lot.top+radius;
            if(!mapLabelVisible(lot.centerX(),y))continue;
            y=mapLabelCenterY(y,radius,unit);
            float touch=22*unit;
            // The map's resize button is a real view over this canvas. Keep both tap areas apart.
            float limitX=(getWidth()-(MAP_RESIZE_SIZE+MAP_RESIZE_MARGIN+4)*density-panX)/zoom-touch;
            float limitY=(getHeight()-(MAP_RESIZE_SIZE+MAP_RESIZE_MARGIN+4)*density-panY)/zoom-touch;
            if(x>limitX&&y>limitY){if(x-limitX<y-limitY)x=limitX;else y=limitY;}
            supplyBadge.draw(canvas,x,y,radius);
            supplyWarningHits[j].set(x-touch,y-touch,x+touch,y+touch);
        }
    }

    private void drawBubbles(Canvas canvas, long now) {
        if (host == null) return;
        final float u=density/zoom;
        for (int j = 0; j < LOTS; j++) {
            bubbleRect[j].setEmpty();
            if (owned[j] <= 0 || closed[j]) { bubble[j] = false; continue; }
            if (!bubble[j] && nextBubble[j] > 0 && now >= nextBubble[j]) bubble[j] = true;
            if (!bubble[j]) continue;
            double reward=host.bubbleValue(j);
            if(reward<=0){bubble[j]=false;continue;}
            String text = "Tip +" + host.money(reward);
            // Measure as well as paint in screen pixels. Measuring fractional zoomed text
            // can otherwise change glyph hinting and make the plaque jump a few pixels.
            label.setTextSize(12.5f*density);
            float bob=(float)Math.sin(now/260.0+j)*2*u;
            float x=lotRect[j].centerX(),y=lotRect[j].top+th*.25f+bob;
            if (!mapLabelVisible(x,y)) continue;
            float coin=15*density,w=label.measureText(text)+coin+15*density,h=23*density;
            float anchorX=x; x=mapLabelX(x,w/(2*zoom),u);
            y=mapLabelCenterY(y-h/(2*zoom),h/(2*zoom),u)+h/(2*zoom);
            bubbleRect[j].set(x-w/(2*zoom),y-h/zoom,x+w/(2*zoom),y);
            float tail=Math.max(-w/2+9*density,Math.min(w/2-9*density,(anchorX-x)*zoom));
            canvas.save();canvas.translate(x,y);canvas.scale(1/zoom,1/zoom);
            rect.set(-w/2,-h,w/2,0);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xfffff6e2);canvas.drawRoundRect(rect,h/2,h/2,paint);
            path.reset();path.moveTo(tail-4*density,-.5f*density);path.lineTo(tail+4*density,-.5f*density);
            path.lineTo(tail,4*density);path.close();canvas.drawPath(path,paint);
            float coinX=-w/2+4.5f*density+coin/2,coinY=-h/2;
            paint.setColor(GOLD);canvas.drawCircle(coinX,coinY,coin/2,paint);
            stroke.setColor(0xff8a5500);stroke.setStrokeWidth(1.1f*density);canvas.drawCircle(coinX,coinY,coin/2,stroke);
            stroke.setColor(0xffe0a21b);stroke.setStrokeWidth(.8f*density);canvas.drawCircle(coinX,coinY,coin*.31f,stroke);
            label.setColor(ART_INK);label.setTextAlign(Paint.Align.LEFT);
            canvas.drawText(text,-w/2+coin+7.5f*density,coinY-(label.ascent()+label.descent())*.5f,label);
            label.setTextAlign(Paint.Align.CENTER);canvas.restore();
        }
    }

    private void drawCoin(Canvas canvas, float x, float y, float r) {
        drawCoin(canvas, x, y, r, density, 255);
    }

    private void drawCoin(Canvas canvas, float x, float y, float r, float u, int opacity) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(GOLD); paint.setAlpha(opacity); canvas.drawCircle(x, y, r, paint);
        stroke.setColor(0xff8a5500); stroke.setStrokeWidth(1.6f * u); stroke.setAlpha(opacity);
        canvas.drawCircle(x, y, r, stroke);
        stroke.setColor(0xffe0a21b); stroke.setStrokeWidth(1.2f * u); stroke.setAlpha(opacity);
        canvas.drawCircle(x, y, r * .62f, stroke);
        paint.setAlpha(255);
        stroke.setAlpha(255);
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
                // Keep the trail anchored to the scene, without enlarging the coin with the map.
                // setColor resets a Paint's alpha; apply fade after each pigment is set.
                float u = density / zoom;
                drawCoin(canvas, p[0], p[1], 5.5f * u, u, Math.round(255 * a));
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
                if (host != null && (hqGroundAt(x,y) || (hit<0 && headquartersBounds.contains(x,y)))) {
                    host.headquartersTapped();performClick();return true;
                }
                // Only the visible tip takes priority over a business. The extra 48dp
                // touch area helps when the player taps just outside it on the map.
                if (hit < 0) {
                    int tip = nearestTipTarget(x, y);
                    if (tip >= 0) { collect(tip); performClick(); return true; }
                }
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
        if (!plotFree(p)) return;
        plotBounce[p] = SystemClock.uptimeMillis();
        invalidate();
        final int plot = p;
        postDelayed(() -> { if (host != null) host.plotTapped(plot); }, 140);
    }

    private int nearestTipTarget(float x, float y) {
        float half = 24 * density / zoom;
        int best = -1;
        float bestDistance = Float.POSITIVE_INFINITY;
        for (int j = 0; j < LOTS; j++) {
            RectF r = bubbleRect[j];
            if (!bubble[j] || r.isEmpty()) continue;
            float dx = x - r.centerX(), dy = y - r.centerY();
            float distance = dx * dx + dy * dy;
            if (Math.abs(dx) <= Math.max(half, r.width() * .5f) && Math.abs(dy) <= half
                    && distance < bestDistance) { best = j; bestDistance = distance; }
        }
        return best;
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
    /** Festival index from Shop.FESTIVALS, or -1. New Year (6) adds fireworks at night. */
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

    private void say(String text, float u, float v, long now) { int k = chatSlot++ % BUBBLES; chatText[k] = text; chatLayout[k] = null; chatU[k] = u; chatV[k] = v; chatUntil[k] = now + 2800; invalidate(); }

    private void chatter(float t, long now) {
        if (lowPower || now < nextChat) return;
        nextChat = now + 2400 + random.nextInt(1800);
        // The shop that has been quiet longest gets to talk next, so every business is heard, not just the chai stall.
        int shop = -1;
        for (int j = 0; j < LOTS; j++) { if (owned[j] <= 0 || closed[j]) continue; if (shop < 0 || lastTalk[j] < lastTalk[shop]) shop = j; }
        if (shop < 0) return;
        if(painted()) {
            for(int j=0;j<LOTS;j++) if(shopVisits[j].state==MumbaiShopVisits.AT_COUNTER &&
                    (shopVisits[shop].state!=MumbaiShopVisits.AT_COUNTER||lastTalk[j]<lastTalk[shop])) shop=j;
            MumbaiShopVisits.Pose p=shopVisits[shop];
            if(p.state!=MumbaiShopVisits.AT_COUNTER)return;
            lastTalk[shop]=now;
            float a=2*(visitY(p)-y0)/th,b=2*(visitX(p)-cx)/tw;
            String[] lines=CHATTER[shop%CHATTER.length];
            say(lines[random.nextInt(lines.length)],(a+b)/2,(a-b)/2,now);
            return;
        }
        lastTalk[shop] = now;
        List<float[]> who = new ArrayList<>();
        int n = painted() ? 0 : customers(shop); for (int c = 0; c < n; c++) { float[] p = customerState(shop, c, t); if (p[4] != 0) who.add(p); }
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
        for (int k = 0; k < walkers.size(); k++) { float[] p = walkerPos(k, t); if (painted() && (MumbaiPedestrians.decorativeRoute((int)walkers.get(k)[1]) || nearShopVisit(sx(p[0],p[1]),sy(p[0],p[1]))))continue; float px = sx(p[0], p[1]), py = sy(p[0], p[1]) - 14 * density; float d = (float) Math.hypot(px - x, py - y); if (d < best) { best = d; bu = p[0]; bv = p[1]; hit = true; } }
        for (int j = 0; j < LOTS; j++) { if (owned[j] <= 0 || !occupied(j)) continue; int n = painted() ? 0 : customers(j); for (int c = 0; c < n; c++) { float[] p = customerState(j, c, t); if (p[4] == 0) continue; float px = sx(p[0], p[1]), py = sy(p[0], p[1]) - 14 * density; float d = (float) Math.hypot(px - x, py - y); if (d < best) { best = d; bu = p[0]; bv = p[1]; hit = true; } } }
        for (int k = 0; !painted() && k < residentCount(); k++) { float[] p = residentState(k, t); if (p[4] == 0) continue; float px = sx(p[0], p[1]), py = sy(p[0], p[1]) - 14 * density; float d = (float) Math.hypot(px - x, py - y); if (d < best) { best = d; bu = p[0]; bv = p[1]; hit = true; } }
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
        String line = chatText[k]; long until = chatUntil[k];
        if (line == null || now > until) return;
        float a = Math.min(1, (until - now) / 300f);
        StaticLayout layout = chatLayout[k];
        if (layout == null) {
            chatPaint.setTextSize(12 * density);
            int width = Math.max(1, (int) Math.ceil(Math.min(124 * density, chatPaint.measureText(line))));
            layout = StaticLayout.Builder.obtain(line, 0, line.length(), chatPaint, width)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(false).build();
            chatLayout[k] = layout;
        }
        float anchorX = sx(chatU[k], chatV[k]), u = density / zoom;
        float anchorY = sy(chatU[k], chatV[k]);
        if (!mapLabelVisible(anchorX,anchorY)) return;
        float y = anchorY - 32 * u;
        float w = layout.getWidth() + 14 * density, h = layout.getHeight() + 8 * density;
        float radius = 9 * density;
        float x = mapLabelX(anchorX,w/2/zoom,u);
        y = mapLabelCenterY(y-h/2/zoom,h/2/zoom,u)+h/2/zoom;
        float tail = Math.max(-w/2+9*density,Math.min(w/2-9*density,(anchorX-x)*zoom));
        // Keep the speaker in world-space and give the text a fixed screen size.
        canvas.save(); canvas.translate(x, y); canvas.scale(1 / zoom, 1 / zoom);
        rect.set(-w / 2, -h, w / 2, 0);
        paint.setStyle(Paint.Style.FILL); paint.setColor(0xfffffbf1); paint.setAlpha((int) (246 * a));
        canvas.drawRoundRect(rect, radius, radius, paint);
        path.reset(); path.moveTo(tail-4 * density, -.5f * density); path.lineTo(tail+4 * density, -.5f * density);
        path.lineTo(tail, 4 * density); path.close(); canvas.drawPath(path, paint);
        canvas.translate(-layout.getWidth() / 2f, -h + 4 * density);
        chatPaint.setColor(ART_INK); chatPaint.setAlpha((int) (255 * a)); layout.draw(canvas);
        canvas.restore();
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
            float u=density/zoom;
            label.setTextSize(13*density*(.6f+.4f*pop));
            float w=label.measureText(text)+24*density,h=28*density,x=lotRect[j].centerX(),y=lotRect[j].top-6*u;
            if (!mapLabelVisible(x,y)) continue;
            x=mapLabelX(x,w/(2*zoom),u);y=mapLabelCenterY(y-h/(2*zoom),h/(2*zoom),u)+h/(2*zoom);
            canvas.save();canvas.translate(x,y);canvas.scale(1/zoom,1/zoom);
            rect.set(-w/2,-h,w/2,0);
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xffe8407a);paint.setAlpha((int)(255*fade));
            canvas.drawRoundRect(rect,8*density,8*density,paint);
            label.setColor(0xffffffff);label.setAlpha((int)(255*fade));
            canvas.drawText(text,0,-h/2-(label.ascent()+label.descent())*.5f,label);
            label.setAlpha(255);paint.setAlpha(255);canvas.restore();
        }
    }

    private void drawFestivalBack(Canvas canvas, int w, float t, float dt, long now) {
        if (festival < 0) return;
        // Board review: no world-space toran across the city and no rangoli on park plots (they read as clutter).
        if (night && festival == Shop.NEW_YEAR && !lowPower) {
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

    /** Festival seasons no longer dress the shops (no torans, garlands or diyas): the city looks the same all year. */
    private void drawFestivalFront(Canvas canvas, int w, float t) { }

    private void drawHighlight(Canvas canvas, float t) {
        int j = highlightLot, p;
        boolean built = false;
        if (highlightPlot >= 0 && highlightPlot < PLOTS) p = highlightPlot;
        else if (j >= 0 && j < LOTS && occupied(j)) { p = plotOf[j]; built = owned[j] > 0 && lotRect[j].height() > 0; }
        else return;
        float u0 = plotU[p], v0 = plotV[p], x = sx(u0 + .5f, v0 + .5f), y = sy(u0 + .5f, v0 + .5f);
        // Trace the reserved parcel, not a circle that spills onto the road.
        float in=.16f;
        quad(u0+in,v0+in,u0+1-in,v0+in,u0+1-in,v0+1-in,u0+in,v0+1-in);
        paint.setColor(0x42573212);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(6*density/zoom);
        canvas.drawPath(path,paint);
        paint.setColor(0xffffed9f);paint.setStrokeWidth(3*density/zoom);canvas.drawPath(path,paint);
        paint.setStyle(Paint.Style.FILL);
        float d=density/zoom, ay=(built?lotRect[j].top:y)-25*d;
        paint.setColor(0xfff3ae34);canvas.drawCircle(x,ay,13*d,paint);
        paint.setColor(0xfffffae8);
        canvas.drawRoundRect(x-6*d,ay-1.25f*d,x+6*d,ay+1.25f*d,1.25f*d,1.25f*d,paint);
        canvas.drawRoundRect(x-1.25f*d,ay-6*d,x+1.25f*d,ay+6*d,1.25f*d,1.25f*d,paint);
    }
}

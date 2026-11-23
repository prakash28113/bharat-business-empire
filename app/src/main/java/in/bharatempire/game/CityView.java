package in.bharatempire.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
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
    }

    static final int LOTS = 12;
    /** Plot cells on the iso grid, top to bottom: a five-lane band so the whole city fits on about one screen. */
    static final int[][] CELLS = {{0, 0}, {1, 0}, {0, 1}, {2, 0}, {1, 1}, {0, 2}, {2, 1}, {1, 2}, {3, 1}, {2, 2}, {1, 3}, {3, 2}};
    /** Plot pitch S (plot 1 + road), road width with a sidewalk SW on each side, view aspect. Roads fit vehicles and people. */
    static final float S = 1.45f, ROAD = 0.45f, SW = 0.09f, ASPECT = 1.24f;
    /** Free grid cells (no business) become small parks. */
    static final int[][] PARKS = {{3, 0}, {0, 3}, {2, 3}, {3, 3}};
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
    private final Integer[] order = new Integer[120];
    private final float[] depth = new float[120];
    /** Walkers: {axis (0 = along v, 1 = along u), fixed coordinate, start, speed, sprite, phase}. */
    private final List<float[]> walkers = new ArrayList<>();
    final int[] staff = new int[LOTS];
    /** Fewer people and effects for low-power devices. */
    static volatile boolean lowPower;
    private int walkerSeed = -1;
    /** Camera: 1 = whole city; up to MAX_ZOOM with panning. */
    static final float MAX_ZOOM = 2.4f;
    float zoom = 1, panX, panY;
    private android.view.ScaleGestureDetector scaler;
    private float downX, downY, lastX, lastY; private boolean dragging, scaling;

    CityView(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        for (int i = 0; i < LOTS; i++) { lotRect[i] = new RectF(); bubbleRect[i] = new RectF(); }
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

    /** Sets the zoom keeping the screen point (fx, fy) fixed, then clamps the pan to the city edges. */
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
    void resetZoom() { zoom = 1; panX = 0; panY = 0; invalidate(); }
    private void clampPan() {
        float w = getWidth(), h = getHeight();
        panX = Math.min(0, Math.max(w - w * zoom, panX)); panY = Math.min(0, Math.max(h - h * zoom, panY));
    }
    /** Business plot under a screen point at the current zoom, or -1. */
    int lotAt(float sxp, float syp) {
        float x = (sxp - panX) / zoom, y = (syp - panY) / zoom;
        int hit = -1; float best = -1;
        for (int j = 0; j < LOTS; j++) {
            RectF r = lotRect[j];
            boolean inside = owned[j] > 0 ? (x >= r.left + r.width() * .12f && x <= r.right - r.width() * .12f && y >= r.top + r.height() * .15f && y <= r.bottom) : r.contains(x, y);
            float d = CELLS[j][0] + CELLS[j][1];
            if (inside && d > best) { best = d; hit = j; }
        }
        return hit;
    }
    /** Screen position of a plot's centre at the current zoom (for tests and hints). */
    float[] lotScreenCenter(int j) {
        float u0 = CELLS[j][0] * S, v0 = CELLS[j][1] * S;
        return new float[]{sx(u0 + .5f, v0 + .5f) * zoom + panX, (sy(u0 + .5f, v0 + .5f) - th * .2f) * zoom + panY};
    }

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
        invalidate();
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        setMeasuredDimension(w, Math.round(w * ASPECT));
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        tw = w / (1f + 2 * S);
        th = tw / 2f;
        cx = w / 2f;
        skyH = w * 960f / 1440f;
        y0 = skyH * 0.82f;   // ring road starts on the sand, below the promenade railing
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
        Bitmap sky = bitmap(night ? CityArt.SKY_NIGHT : CityArt.SKY_DAY);
        if (sky != null) { rect.set(0, 0, w, skyH); paint.setColorFilter(null); paint.setAlpha(255); canvas.drawBitmap(sky, null, rect, paint); }
        drawRoads(canvas, w, h, now);
        float tFest = now / 1000f; drawFestivalBack(canvas, w, tFest, dt, now);
        // Depth-sorted scene: plots, side decor and vehicles.
        int count = 0;
        for (int i = 0; i < LOTS; i++) { order[count] = i; depth[count++] = CELLS[i][0] * S + CELLS[i][1] * S + 1f; }
        for (int d = 0; d < Math.min(PROPS.length, 1 + neighbourhood * 2); d++) { order[count] = 100 + d; depth[count++] = propU(d) + propV(d); }
        float t = now / 1000f;
        float[] vehicleDepth = vehicles(t, dt);
        for (int k = 0; k < VEHICLES; k++) { if (vehicleAlpha(k) <= 0) continue; order[count] = 200 + k; depth[count++] = vehicleDepth[k]; }
        ensureWalkers();
        for (int k = 0; k < walkers.size() && k < 16; k++) { float[] p = walkerPos(k, t); order[count] = 300 + k; depth[count++] = p[0] + p[1]; }
        for (int j = 0; j < LOTS && count < order.length - 3; j++) { int n = customers(j); for (int c = 0; c < n; c++) { float[] p = customerState(j, c, t); if (p[4] == 0) continue; order[count] = 400 + j * 3 + c; depth[count++] = Math.max(p[0] + p[1], CELLS[j][0] * S + CELLS[j][1] * S + 1f) + .02f + c * .001f; } }
        Integer[] items = Arrays.copyOf(order, count);
        final float[] dd = Arrays.copyOf(depth, count);
        Integer[] idx = new Integer[count];
        for (int i = 0; i < count; i++) idx[i] = i;
        Arrays.sort(idx, (a, b) -> Float.compare(dd[a], dd[b]));
        for (Integer k : idx) {
            int item = items[k];
            if (item < LOTS) drawLot(canvas, item, now);
            else if (item < 200) drawProp(canvas, item - 100);
            else if (item < 300) drawVehicle(canvas, item - 200, t);
            else if (item < 400) { float[] p = walkerPos(item - 300, t); drawPerson(canvas, (int) walkers.get(item - 300)[4], p[0], p[1], p[2] == 1, t * 9 + walkers.get(item - 300)[5], true); }
            else { int j = (item - 400) / 3, c = (item - 400) % 3; float[] p = customerState(j, c, t); drawPerson(canvas, (j * 3 + c + 2) % CityArt.PEOPLE.length, p[0], p[1], p[2] == 1, p[3] == 1 ? t * 9 + c : t * 2 + j + c, p[3] == 1); if (p[3] == 0 && j == 0) drawChai(canvas, p[0], p[1], p[2] == 1, t + c * 1.7f); else if (j > 0 && (p[3] == 0 || (t + j * 3.7f + c * 8.3f) % CUSTOMER_CYCLE > WALK_IN + STAY)) drawProp(canvas, j, p[0], p[1], p[2] == 1); }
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

    private void drawRoads(Canvas canvas, int w, int h, long now) {
        float lo = -ROAD, hi = 3 * S + 1 + ROAD;
        paint.setColorFilter(null);
        paint.setStyle(Paint.Style.FILL);
        // Block base = sidewalk colour, with a darker curb outline.
        quad(lo, lo, hi, lo, hi, hi, lo, hi);
        paint.setColor(night ? 0xff6f6774 : 0xffded2bd); canvas.drawPath(path, paint);
        stroke.setColor(night ? 0xff4d4654 : 0xffb9a98f); stroke.setStrokeWidth(2f * density); canvas.drawPath(path, stroke);
        int road = night ? 0xff4a4552 : 0xff8f8a86;
        paint.setColor(road);
        for (int i = 0; i <= 4; i++) {
            float a = i * S - ROAD + SW, b = i * S - SW;
            quad(a, lo + SW, b, lo + SW, b, hi - SW, a, hi - SW); canvas.drawPath(path, paint);
            quad(lo + SW, a, hi - SW, a, hi - SW, b, lo + SW, b); canvas.drawPath(path, paint);
        }
        // Dashed centre lines only along plot sides (none inside crossings).
        dash.setColor(night ? 0xccffd66b : 0xeefff6e5);
        dash.setStrokeWidth(2f * density);
        dash.setPathEffect(new DashPathEffect(new float[]{7 * density, 7 * density}, 0));
        for (int i = 0; i <= 4; i++) {
            float m = i * S - ROAD / 2f;
            for (int j = 0; j < 4; j++) {
                float s0 = j * S, s1 = j * S + 1;
                canvas.drawLine(sx(m, s0), sy(m, s0), sx(m, s1), sy(m, s1), dash);
                canvas.drawLine(sx(s0, m), sy(s0, m), sx(s1, m), sy(s1, m), dash);
            }
        }
        // Parks on the free cells.
        for (int[] pk : PARKS) {
            float u0 = pk[0] * S, v0 = pk[1] * S;
            quad(u0, v0, u0 + 1, v0, u0 + 1, v0 + 1, u0, v0 + 1);
            paint.setColor(night ? 0xff3f5a46 : 0xff7dbb5c); canvas.drawPath(path, paint);
            quad(u0 + .38f, v0 + .02f, u0 + .5f, v0 + .02f, u0 + .5f, v0 + .98f, u0 + .38f, v0 + .98f);
            paint.setColor(night ? 0xff7b6f66 : 0xffe9d9b8); canvas.drawPath(path, paint);
        }
    }

    /** Park props: {cell index in PARKS, u, v (0..1 inside the cell), art}. */
    // The two side parks sit mostly off-screen, so they get one tree each at their inner corner.
    private static final int[][] PROP_CELL = {{0}, {1}, {2}, {2}, {2}, {2}, {3}, {3}, {3}, {3}, {3}};
    private static final float[][] PROP_AT = {{.14f, .86f}, {.86f, .14f}, {.22f, .24f}, {.78f, .2f}, {.7f, .62f}, {.26f, .78f}, {.24f, .24f}, {.16f, .62f}, {.74f, .3f}, {.66f, .72f}, {.3f, .86f}};
    private static final int[] PROPS = {CityArt.TREE_NEEM, CityArt.TREE_PINK, CityArt.TREE_PINK, CityArt.LAMP, CityArt.BENCH, CityArt.PLANTS, CityArt.TREE_NEEM, CityArt.LAMP, CityArt.MARIGOLD, CityArt.BENCH, CityArt.TREE_PINK};
    private float propU(int d) { return PARKS[PROP_CELL[d][0]][0] * S + PROP_AT[d][0]; }
    private float propV(int d) { return PARKS[PROP_CELL[d][0]][1] * S + PROP_AT[d][1]; }
    private void drawProp(Canvas canvas, int d) {
        int res = PROPS[d];
        Bitmap b = bitmap(res);
        if (b == null) return;
        float x = sx(propU(d), propV(d)), y = sy(propU(d), propV(d));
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

    private void quad(float u1, float v1, float u2, float v2, float u3, float v3, float u4, float v4) {
        path.reset();
        path.moveTo(sx(u1, v1), sy(u1, v1)); path.lineTo(sx(u2, v2), sy(u2, v2)); path.lineTo(sx(u3, v3), sy(u3, v3)); path.lineTo(sx(u4, v4), sy(u4, v4)); path.close();
    }

    private void drawLot(Canvas canvas, int j, long now) {
        float u0 = CELLS[j][0] * S, v0 = CELLS[j][1] * S;
        float bx = sx(u0 + 1, v0 + 1), by = sy(u0 + 1, v0 + 1), mx = sx(u0 + .5f, v0 + .5f), my = sy(u0 + .5f, v0 + .5f);
        int stage = CityArt.stage(owned[j]);
        if (stage > 0) {
            Bitmap b = bitmap(CityArt.SPRITES[j][stage - 1]);
            if (b == null) return;
            float dw = tw * 1.04f, dh = dw * b.getHeight() / b.getWidth(), bottom = by + th * .06f;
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
                paint.setColorFilter(night ? new LightingColorFilter(0xffb4b6d6, 0x00140c20) : null);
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
            if (owned[j] > 0) continue;
            String text = host.lotLabel(j);
            if (text == null) continue;
            float u0 = CELLS[j][0] * S, v0 = CELLS[j][1] * S;
            chip(canvas, text, sx(u0 + .5f, v0 + .5f), sy(u0 + .5f, v0 + .5f) + th * .28f, buildable[j] ? SAFFRON : CREAM, buildable[j]);
        }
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
        float u0 = CELLS[j][0] * S, v0 = CELLS[j][1] * S, x = sx(u0 + .5f, v0 + .5f), y = sy(u0 + .5f, v0 + .5f) + th * .2f;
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

    /** Pedestrian count grows with the empire: 4 + one per business type (max 14; 6 in low power). */
    private void ensureWalkers() {
        int types = 0; for (int n : owned) if (n > 0) types++;
        int want = Math.min(lowPower ? 6 : 14, 4 + types);
        if (want == walkerSeed) return;
        walkerSeed = want; walkers.clear();
        Random r = new Random(42);
        // Sidewalk slots {axis, road, side}; each walker owns one stretch so nobody overlaps.
        int[][] slots = {{0, 2, 0}, {1, 1, 1}, {0, 4, 1}, {1, 3, 0}, {0, 0, 1}, {1, 4, 0}, {0, 2, 1}, {1, 0, 1}, {0, 1, 0}, {1, 2, 1}, {0, 3, 1}, {1, 3, 1}, {0, 4, 0}, {1, 1, 0}};
        for (int k = 0; k < want; k++) {
            int[] sl = slots[k % slots.length];
            float a = sl[1] * S - ROAD, b = sl[1] * S;
            float fixed = sl[2] == 1 ? b - SW / 2 : a + SW / 2;
            walkers.add(new float[]{sl[0], fixed, k * 2.3f, .16f + (k % 3) * .02f, r.nextInt(CityArt.PEOPLE.length), r.nextFloat() * 6});
        }
    }

    /** Iso position {u, v, mirror} of walker k: walks to the end of its sidewalk and turns back (no popping). */
    private float[] walkerPos(int k, float t) {
        float[] w = walkers.get(k);
        float lo = -ROAD + SW, len = 3 * S + 1 + ROAD - SW - lo, cyc = 2 * len;
        float d = (w[2] + t * w[3]) % cyc; boolean back = d > len; float pos = lo + (back ? cyc - d : d);
        // Facing: sprites face left by default; moving +u goes right on screen, moving +v goes left.
        boolean right = w[0] == 1 ? !back : back;
        return w[0] == 0 ? new float[]{w[1], pos, right ? 1 : 0} : new float[]{pos, w[1], right ? 1 : 0};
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
        float u0 = CELLS[j][0] * S, v0 = CELLS[j][1] * S;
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

    /** Vehicles: {axis (0 = drives along v, 1 = along u), road index, length (iso units), speed, art (0 auto, 1 bus)}. */
    static final int VEHICLES = 3;
    private static final float[][] VEH = {{0, 1, .32f, .55f, 0}, {1, 2, .5f, .38f, 1}, {0, 3, .32f, .47f, 0}};
    private final float[] vpos = {-1.2f, 1.4f, 3.6f}, vu = new float[VEHICLES], vv = new float[VEHICLES];
    private float laneOf(int k) { return VEH[k][1] * S - ROAD / 2f + .05f; }
    private static float roadStart(int i) { return i * S - ROAD; }
    float vehicleAlpha(int k) { float lo = -ROAD - .6f, hi = 3 * S + 1 + ROAD + .6f; return Math.max(0, Math.min(1, Math.min((vpos[k] - lo) / .6f, (hi - vpos[k]) / .6f))); }

    /** Advances traffic: a vehicle waits before a crossing while another is inside it (or about to enter with priority). */
    private float[] vehicles(float t, float dt) {
        float lo = -ROAD - .6f, hi = 3 * S + 1 + ROAD + .6f;
        if (animations) for (int k = 0; k < VEHICLES; k++) {
            float half = VEH[k][2] / 2, next = vpos[k] + VEH[k][3] * dt;
            boolean wait = false;
            for (int o = 0; o < VEHICLES && !wait; o++) {
                if (o == k || VEH[o][0] == VEH[k][0]) continue;
                // Crossing = the other vehicle's road band on my path.
                float c0 = roadStart((int) VEH[o][1]) - .04f, c1 = c0 + ROAD + .08f;
                boolean approaching = vpos[k] + half <= c0 && next + half > c0 - .25f;
                if (!approaching) continue;
                // Is the other vehicle inside my road band (or entering it first)?
                float m0 = roadStart((int) VEH[k][1]) - .04f, m1 = m0 + ROAD + .08f, oh = VEH[o][2] / 2;
                boolean inside = vpos[o] + oh > m0 && vpos[o] - oh < m1;
                boolean entering = vpos[o] + oh <= m0 && vpos[o] + oh > m0 - .25f && o < k;
                wait = inside || entering;
            }
            if (!wait) vpos[k] = next;
            if (vpos[k] > hi) vpos[k] = lo;
        }
        float[] d = new float[VEHICLES];
        for (int k = 0; k < VEHICLES; k++) {
            if (VEH[k][0] == 0) { vu[k] = laneOf(k); vv[k] = vpos[k]; } else { vv[k] = laneOf(k); vu[k] = vpos[k]; }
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
        paint.setStyle(Paint.Style.FILL); paint.setColorFilter(null); paint.setColor(0x40000000); paint.setAlpha(alpha * 0x40 / 255);
        rect.set(x - dw * .42f, y - dh * .08f, x + dw * .42f, y + dh * .06f); canvas.drawOval(rect, paint);
        canvas.save();
        if (VEH[k][0] == 1) canvas.scale(-1, 1, x, y);   // driving along +u heads right on screen
        rect.set(x - dw / 2, y - dh * .94f + bob, x + dw / 2, y + dh * .06f + bob);
        paint.setColorFilter(night ? new LightingColorFilter(0xffb4b6d6, 0x00140c20) : null);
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
                if (zoom > 1.01f) {
                    if (Math.hypot(e.getX() - downX, e.getY() - downY) > 8 * density) dragging = true;
                    if (dragging) { panX += e.getX() - lastX; panY += e.getY() - lastY; clampPan(); invalidate(); }
                }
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
    void setConstruction(boolean[] c) { for (int i = 0; i < LOTS; i++) constructing[i] = c != null && i < c.length && c[i]; invalidate(); }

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
            float u0 = CELLS[shop][0] * S, v0 = CELLS[shop][1] * S; String[] calls = VENDOR[shop % VENDOR.length];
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
        for (int j = 0; j < LOTS; j++) { if (owned[j] <= 0) continue; int n = customers(j); for (int c = 0; c < n; c++) { float[] p = customerState(j, c, t); if (p[4] == 0) continue; float px = sx(p[0], p[1]), py = sy(p[0], p[1]) - 14 * density; float d = (float) Math.hypot(px - x, py - y); if (d < best) { best = d; bu = p[0]; bv = p[1]; hit = true; } } }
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
            if (!constructing[j] || owned[j] > 0) continue;
            float u0 = CELLS[j][0] * S, v0 = CELLS[j][1] * S, in = .2f;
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
        if (night) { Bitmap diyas = bitmap(CityArt.FEST_DIYAS); if (diyas != null) for (int j = 0; j < LOTS; j++) { if (owned[j] <= 0 || lotRect[j].width() <= 0) continue; float dw = lotRect[j].width() * .6f, dh = dw * diyas.getHeight() / diyas.getWidth(); float x = lotRect[j].centerX() - dw / 2, y = lotRect[j].bottom - lotRect[j].height() * .22f; rect.set(x, y, x + dw, y + dh); canvas.drawBitmap(diyas, null, rect, paint); } }
    }

    private void drawHighlight(Canvas canvas, float t) {
        int j = highlightLot; if (j < 0 || j >= LOTS) return;
        float u0 = CELLS[j][0] * S, v0 = CELLS[j][1] * S, x = sx(u0 + .5f, v0 + .5f), y = sy(u0 + .5f, v0 + .5f);
        float k = 1 + .08f * (float) Math.sin(t * 5);
        paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(4 * density); paint.setColor(SAFFRON);
        rect.set(x - tw * .55f * k, y - th * .55f * k, x + tw * .55f * k, y + th * .55f * k); canvas.drawOval(rect, paint);
        paint.setStyle(Paint.Style.FILL);
        float ay = (owned[j] > 0 && lotRect[j].height() > 0 ? lotRect[j].top : y - th * 1.4f) - 10 * density + (float) Math.sin(t * 6) * 6 * density;
        Path arrow = new Path(); arrow.moveTo(x - 12 * density, ay - 14 * density); arrow.lineTo(x + 12 * density, ay - 14 * density); arrow.lineTo(x, ay); arrow.close();
        paint.setColor(0xffe8407a); canvas.drawPath(arrow, paint);
    }
}

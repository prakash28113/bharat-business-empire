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
    }

    static final int LOTS = 12;
    /** Plot cells on the iso grid, top to bottom: a five-lane band so the whole city fits on about one screen. */
    static final int[][] CELLS = {{0, 0}, {1, 0}, {0, 1}, {2, 0}, {1, 1}, {0, 2}, {2, 1}, {1, 2}, {3, 1}, {2, 2}, {1, 3}, {3, 2}};
    static final float S = 1.25f, ROAD = 0.25f, ASPECT = 1.24f;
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
    private final Integer[] order = new Integer[LOTS + 12 + 16 + 40];
    private final float[] depth = new float[LOTS + 12 + 16 + 40];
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
        y0 = skyH * 0.74f;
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
        // Depth-sorted scene: plots, side decor and vehicles.
        int count = 0;
        for (int i = 0; i < LOTS; i++) { order[count] = i; depth[count++] = CELLS[i][0] * S + CELLS[i][1] * S + 1.6f; }
        for (int d = 0; d < 3; d++) { float dep = (2 * d + 1) * S + 2f; order[count] = 100 + d * 2; depth[count++] = dep; order[count] = 101 + d * 2; depth[count++] = dep; }
        float t = now / 1000f;
        float[] vehicleDepth = vehicles(t);
        for (int k = 0; k < 3; k++) { order[count] = 200 + k; depth[count++] = vehicleDepth[k]; }
        ensureWalkers();
        for (int k = 0; k < walkers.size() && k < 16; k++) { float[] p = walkerPos(k, t); order[count] = 300 + k; depth[count++] = p[0] + p[1] + .1f; }
        for (int j = 0; j < LOTS && count < order.length - 3; j++) { int n = customers(j); for (int c = 0; c < n; c++) { float[] p = customerState(j, c, t); if (p[4] == 0) continue; order[count] = 400 + j * 3 + c; depth[count++] = Math.max(p[0] + p[1], CELLS[j][0] * S + CELLS[j][1] * S + 1.6f) + .02f + c * .001f; } }
        Integer[] items = Arrays.copyOf(order, count);
        final float[] dd = Arrays.copyOf(depth, count);
        Integer[] idx = new Integer[count];
        for (int i = 0; i < count; i++) idx[i] = i;
        Arrays.sort(idx, (a, b) -> Float.compare(dd[a], dd[b]));
        for (Integer k : idx) {
            int item = items[k];
            if (item < LOTS) drawLot(canvas, item, now);
            else if (item < 200) drawDecor(canvas, item - 100);
            else if (item < 300) drawVehicle(canvas, item - 200, t);
            else if (item < 400) { float[] p = walkerPos(item - 300, t); drawPerson(canvas, (int) walkers.get(item - 300)[4], p[0], p[1], walkers.get(item - 300)[0] == 1, t * 9 + walkers.get(item - 300)[5], true); }
            else { int j = (item - 400) / 3, c = (item - 400) % 3; float[] p = customerState(j, c, t); drawPerson(canvas, (j * 3 + c + 2) % CityArt.PEOPLE.length, p[0], p[1], p[2] == 1, p[3] == 1 ? t * 9 + c : t * 2 + j + c, p[3] == 1); if (p[3] == 0 && j == 0) drawChai(canvas, p[0], p[1], p[2] == 1, t + c * 1.7f); }
        }
        drawChips(canvas);
        drawBubbles(canvas, now);
        drawParticles(canvas, dt);
        canvas.restore();
        frames++;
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
        canvas.save();
        canvas.clipRect(0, skyH * 0.84f, w, h);
        paint.setColorFilter(null);
        paint.setStyle(Paint.Style.FILL);
        int road = night ? 0xff4a4552 : 0xff8f8a86, edge = night ? 0xff6d6472 : 0xffcfc3b2;
        dash.setColor(night ? 0xccffd66b : 0xeefff6e5);
        dash.setStrokeWidth(2.2f * density);
        dash.setPathEffect(new DashPathEffect(new float[]{9 * density, 9 * density}, 0));
        stroke.setColor(edge);
        stroke.setStrokeWidth(2f * density);
        for (int i = -4; i <= 9; i++) {
            float a = i * S - ROAD, b = i * S;
            quad(a, -8, b, -8, b, 14, a, 14);
            paint.setColor(road); canvas.drawPath(path, paint); canvas.drawPath(path, stroke);
            float m = (a + b) / 2f; canvas.drawLine(sx(m, -8), sy(m, -8), sx(m, 14), sy(m, 14), dash);
            quad(-8, a, 14, a, 14, b, -8, b);
            paint.setColor(road); canvas.drawPath(path, paint); canvas.drawPath(path, stroke);
            canvas.drawLine(sx(-8, m), sy(-8, m), sx(14, m), sy(14, m), dash);
        }
        canvas.restore();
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
            // Flag only on plots that can be built now, at the back corner so it never hides a price chip.
            if (!buildable[j]) return;
            stroke.setColor(ART_INK); stroke.setStrokeWidth(2.2f * density);
            float fx = sx(u0 + .22f, v0 + .22f), fy = sy(u0 + .22f, v0 + .22f), pole = th * .62f;
            canvas.drawLine(fx, fy, fx, fy - pole, stroke);
            path.reset(); path.moveTo(fx, fy - pole); path.lineTo(fx + tw * .14f, fy - pole + th * .14f); path.lineTo(fx, fy - pole + th * .28f); path.close();
            paint.setColor(buildable[j] ? SAFFRON : 0xffe8457c); canvas.drawPath(path, paint);
            stroke.setStrokeWidth(1.6f * density); canvas.drawPath(path, stroke);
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

    /** Side decor at the even rows (where only the centre plot sits): trees, a lamp, a bench, flowers. */
    private void drawDecor(Canvas canvas, int k) {
        int row = k / 2; boolean left = k % 2 == 0;
        float y = y0 + ((2 * row + 1) * S + 1) * th / 2f + th * .5f, x = cx + (left ? -1 : 1) * 2 * S * tw / 2f;
        int[] leftArt = {CityArt.TREE_NEEM, CityArt.LAMP, CityArt.TREE_PINK, CityArt.MARIGOLD};
        int[] rightArt = {CityArt.TREE_PINK, CityArt.BENCH, CityArt.TREE_NEEM, CityArt.PLANTS};
        int res = left ? leftArt[row % 4] : rightArt[row % 4];
        Bitmap b = bitmap(res);
        if (b == null) return;
        float dw = tw * (res == CityArt.LAMP ? .3f : res == CityArt.BENCH || res == CityArt.MARIGOLD || res == CityArt.PLANTS ? .36f : .5f), dh = dw * b.getHeight() / b.getWidth();
        if (night && res == CityArt.LAMP) {
            paint.setShader(new RadialGradient(x, y - dh * .75f, tw * .45f, 0x88ffd66b, 0x00ffd66b, Shader.TileMode.CLAMP));
            canvas.drawCircle(x, y - dh * .75f, tw * .45f, paint);
            paint.setShader(null);
        }
        rect.set(x - dw / 2, y - dh, x + dw / 2, y);
        paint.setColorFilter(night ? new LightingColorFilter(0xffb4b6d6, 0x00140c20) : null);
        paint.setAlpha(255); canvas.drawBitmap(b, null, rect, paint);
        paint.setColorFilter(null);
    }

    /** Pedestrian count grows with the empire: 4 + one per business type (max 14; 6 in low power). */
    private void ensureWalkers() {
        int types = 0; for (int n : owned) if (n > 0) types++;
        int want = Math.min(lowPower ? 6 : 14, 4 + types);
        if (want == walkerSeed) return;
        walkerSeed = want; walkers.clear();
        Random r = new Random(42);
        // Pavement slots {axis, lane, side}: lanes carrying vehicles are left to the traffic.
        int[][] slots = {{0, 2, 0}, {1, 1, 1}, {0, 4, 1}, {1, 3, 0}, {0, 2, 1}, {1, 4, 1}, {0, 4, 0}, {1, 1, 0}, {0, 0, 1}, {1, 3, 1}, {0, 5, 0}, {1, 4, 0}, {0, 0, 0}, {1, 5, 1}};
        for (int k = 0; k < want; k++) {
            int[] sl = slots[k % slots.length]; int axis = sl[0], lane = sl[1];
            float fixed = sl[2] == 1 ? lane * S + .07f : lane * S - ROAD - .07f;
            float start = -6 + (k * 22f / want + (k / slots.length) * 5.5f) % 22f;
            walkers.add(new float[]{axis, fixed, start, .17f, r.nextInt(CityArt.PEOPLE.length), r.nextFloat() * 6});
        }
    }

    /** Iso position {u, v} of walker k at time t, looping along its pavement. */
    private float[] walkerPos(int k, float t) {
        float[] w = walkers.get(k);
        float pos = -6 + ((w[2] + 6 + t * w[3]) % 22f);
        return w[0] == 0 ? new float[]{w[1], pos} : new float[]{pos, w[1]};
    }

    /** Customers outside an open business: one per growth look plus one per two staff (max 3). */
    int customers(int j) {
        if (owned[j] <= 0 || closed[j]) return 0;
        int n = Math.min(3, CityArt.stage(owned[j]) / 2 + 1 + staff[j] / 2);
        return lowPower ? Math.min(1, n) : n;
    }

    static final float CUSTOMER_CYCLE = 26f, WALK_IN = 3.5f, STAY = 14f;

    /** Customer c of business j: walks in along the shop's front paving, waits (sips chai at the stall), walks out, gone.
     *  Returns {u, v, mirror, walking, visible}. Spots sit on the lot's own paving, never in a vehicle lane. */
    float[] customerState(int j, int c, float t) {
        float u0 = CELLS[j][0] * S, v0 = CELLS[j][1] * S;
        float[][] from = {{u0 - .12f, v0 + .97f}, {u0 + 1.12f, v0 + .98f}, {u0 + .99f, v0 - .12f}};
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

    private void drawPerson(Canvas canvas, int sprite, float u, float v, boolean mirror, float phase, boolean walking) {
        Bitmap b = bitmap(CityArt.PEOPLE[Math.max(0, sprite) % CityArt.PEOPLE.length]);
        if (b == null) return;
        float x = sx(u, v), y = sy(u, v);
        if (y < skyH * .86f || y > getHeight() + th) return;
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

    private final float[] vu = new float[3], vv = new float[3];

    /** Vehicle positions: two autos heading down-left, one bus heading down-right. Returns their depths. */
    private float[] vehicles(float t) {
        float[] d = new float[3];
        float loop = 22f;
        vu[0] = S - ROAD / 2; vv[0] = -6 + ((t * .55f) % loop);
        vu[1] = 3 * S - ROAD / 2; vv[1] = -6 + ((t * .42f + 9) % loop);
        vv[2] = 2 * S - ROAD / 2; vu[2] = -6 + ((t * .35f + 4) % loop);
        for (int k = 0; k < 3; k++) d[k] = vu[k] + vv[k] + .2f;
        return d;
    }

    private void drawVehicle(Canvas canvas, int k, float t) {
        Bitmap b = bitmap(k == 2 ? CityArt.BUS : CityArt.AUTO);
        if (b == null) return;
        float x = sx(vu[k], vv[k]), y = sy(vu[k], vv[k]) + th * .08f;
        if (y < skyH * .86f || y > getHeight() + th) return;
        float dw = tw * (k == 2 ? .36f : .28f), dh = dw * b.getHeight() / b.getWidth();
        float bob = (float) Math.sin(t * 9 + k) * density * .4f;
        paint.setStyle(Paint.Style.FILL); paint.setColorFilter(null); paint.setColor(0x40000000);
        rect.set(x - dw * .44f, y - dh * .1f, x + dw * .44f, y + dh * .05f); canvas.drawOval(rect, paint); paint.setColor(0xff000000);
        canvas.save();
        if (k == 2) canvas.scale(-1, 1, x, y);
        rect.set(x - dw / 2, y - dh + bob, x + dw / 2, y + bob);
        paint.setColorFilter(night ? new LightingColorFilter(0xffb4b6d6, 0x00140c20) : null);
        paint.setAlpha(255); canvas.drawBitmap(b, null, rect, paint);
        paint.setColorFilter(null);
        canvas.restore();
    }

    private void drawBubbles(Canvas canvas, long now) {
        if (host == null) return;
        for (int j = 0; j < LOTS; j++) {
            if (owned[j] <= 0 || closed[j]) { bubble[j] = false; continue; }
            if (!bubble[j] && nextBubble[j] > 0 && now >= nextBubble[j]) bubble[j] = true;
            if (!bubble[j]) continue;
            String text = "+" + host.money(host.bubbleValue(j));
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
}

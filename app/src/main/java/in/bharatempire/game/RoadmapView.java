package in.bharatempire.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

/**
 * The Empire roadmap: the twelve businesses as isometric nodes joined by the connections the player is building.
 * Gold flowing lines run out of businesses you own, green rings pulse on businesses you can open today, and everything
 * else waits quietly. Tapping a node reports it; nothing here knows about requirements or locks.
 */
final class RoadmapView extends View {
    interface Listener { void onNode(int business); }

    static final int FUTURE = 0, READY = 1, OWNED = 2;
    /** {column 0..2, row 0..5} for each business id. */
    static final int[][] POS = {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {2, 0}, {2, 1}, {1, 4}, {1, 3}, {2, 2}, {1, 5}, {1, 2}, {2, 3}};
    /** Direct dependencies only (the transitive ones are implied). */
    static final int[][] EDGES = {{0, 1}, {1, 2}, {2, 3}, {4, 5}, {5, 7}, {3, 6}, {5, 8}, {5, 10}, {8, 11}};
    /** "Needs variety" links into the Conglomerate. */
    static final int[][] DASHED = {{7, 9}, {8, 9}};
    static final float[] COLS = {.19f, .5f, .81f};
    static final int N = 12, ROWS = 6;

    final int[] state = new int[N];
    final float[] progress = new float[N];
    final Bitmap[] art = new Bitmap[N];
    final String[] label = new String[N], note = new String[N];
    final boolean[] burst = new boolean[N];
    Listener listener;
    int ink, muted, gold, green, panel, line, soft;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint artPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint grey = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path path = new Path(), tmp = new Path();
    private final PathMeasure measure = new PathMeasure();
    private final float[] pos = new float[2];
    private final RectF oval = new RectF();
    private final float d;
    private final long born = SystemClock.uptimeMillis();
    private boolean attached;

    RoadmapView(Context context) {
        super(context);
        d = context.getResources().getDisplayMetrics().density;
        ColorMatrix cm = new ColorMatrix(); cm.setSaturation(.15f);
        grey.setColorFilter(new ColorMatrixColorFilter(cm)); grey.setAlpha(120);
        for (int i = 0; i < N; i++) { label[i] = ""; note[i] = ""; }
    }

    float rowH() { return 152 * d; }
    float node() { return 66 * d; }
    float cx(int j) { return getWidth() * COLS[POS[j][0]]; }
    float cy(int j) { return 18 * d + node() * .62f + POS[j][1] * rowH(); }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, (int) (ROWS * rowH() + 30 * d));
    }

    boolean animated() { return CityView.animations && attached; }
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); attached = true; invalidate(); }
    @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); attached = false; }

    @Override protected void onDraw(Canvas c) {
        float t = (SystemClock.uptimeMillis() - born) / 1000f;
        for (int[] e : EDGES) edge(c, e[0], e[1], false, t);
        for (int[] e : DASHED) edge(c, e[0], e[1], true, t);
        for (int j = 0; j < N; j++) drawNode(c, j, t);
        if (animated()) postInvalidateOnAnimation();
    }

    private void edge(Canvas c, int a, int b, boolean dashed, float t) {
        float ax = cx(a), ay = cy(a) + node() * .5f + 34 * d, bx = cx(b), by = cy(b) - node() * .56f;
        float mid = (ay + by) / 2;
        path.reset(); path.moveTo(ax, ay); path.cubicTo(ax, mid, bx, mid, bx, by);
        boolean live = state[a] == OWNED, done = live && state[b] == OWNED;
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        if (done) { p.setColor(gold); p.setStrokeWidth(4 * d); p.setPathEffect(null); p.setAlpha(255); c.drawPath(path, p); }
        else if (live) { p.setColor(gold); p.setStrokeWidth(3 * d); p.setPathEffect(null); p.setAlpha(150); c.drawPath(path, p); }
        else { p.setColor(line); p.setStrokeWidth(2.2f * d); p.setPathEffect(new DashPathEffect(new float[]{3 * d, 8 * d}, 0)); p.setAlpha(255); c.drawPath(path, p); }
        p.setPathEffect(null); p.setAlpha(255);
        if (live && !dashed) {
            // energy travelling from the owned business towards the next one
            measure.setPath(path, false); float len = measure.getLength();
            p.setStyle(Paint.Style.FILL); p.setColor(0xfffff4c2);
            int dots = done ? 2 : 3;
            for (int k = 0; k < dots; k++) {
                float f = animated() ? ((t * .22f + k / (float) dots) % 1f) : (k + .5f) / dots;
                measure.getPosTan(len * f, pos, null);
                c.drawCircle(pos[0], pos[1], (done ? 3.4f : 2.8f) * d, p);
            }
        }
    }

    private void drawNode(Canvas c, int j, float t) {
        float x = cx(j), y = cy(j), s = node();
        int st = state[j];
        // isometric platform
        float pw = s * 1.0f, ph = s * .42f, py = y + s * .3f;
        tmp.reset(); tmp.moveTo(x, py - ph / 2); tmp.lineTo(x + pw / 2, py); tmp.lineTo(x, py + ph / 2); tmp.lineTo(x - pw / 2, py); tmp.close();
        p.setStyle(Paint.Style.FILL); p.setPathEffect(null);
        p.setColor(st == OWNED ? 0x33f2a71b : st == READY ? 0x3322a06b : soft); c.drawPath(tmp, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2 * d); p.setColor(st == OWNED ? gold : st == READY ? green : line); c.drawPath(tmp, p);
        p.setStyle(Paint.Style.FILL); p.setColor(panel); c.drawCircle(x, y, s * .56f, p);
        // ready pulse
        if (st == READY) {
            float k = animated() ? (t * .8f) % 1f : .35f;
            p.setStyle(Paint.Style.STROKE); p.setColor(green); p.setAlpha((int) (200 * (1 - k))); p.setStrokeWidth(3 * d);
            c.drawCircle(x, y, s * (.55f + .35f * k), p); p.setAlpha(255);
        }
        // progress ring (how close the cash is) for businesses not yet owned
        if (st != OWNED) {
            oval.set(x - s * .56f, y - s * .56f, x + s * .56f, y + s * .56f);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(4 * d); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(line); c.drawArc(oval, 0, 360, false, p);
            if (progress[j] > 0) { p.setColor(st == READY ? green : gold); c.drawArc(oval, -90, 360 * Math.min(1f, progress[j]), false, p); }
        }
        // illustration
        Bitmap b = art[j];
        if (b != null) {
            float w = s * .98f, h = w * b.getHeight() / b.getWidth(); if (h > s * .98f) { h = s * .98f; w = h * b.getWidth() / b.getHeight(); }
            float bob = (st == OWNED && animated()) ? (float) Math.sin(t * 1.6 + j) * 1.5f * d : 0;
            oval.set(x - w / 2, y - h / 2 - 2 * d + bob, x + w / 2, y + h / 2 - 2 * d + bob);
            c.drawBitmap(b, null, oval, st == FUTURE ? grey : artPaint);
        }
        // owned badge
        if (st == OWNED) {
            float bx = x + s * .46f, by = y - s * .44f, r = 11 * d;
            p.setStyle(Paint.Style.FILL); p.setColor(green); c.drawCircle(bx, by, r, p);
            p.setStyle(Paint.Style.STROKE); p.setColor(0xffffffff); p.setStrokeWidth(2.4f * d); p.setStrokeCap(Paint.Cap.ROUND);
            tmp.reset(); tmp.moveTo(bx - r * .45f, by); tmp.lineTo(bx - r * .1f, by + r * .38f); tmp.lineTo(bx + r * .5f, by - r * .34f); c.drawPath(tmp, p);
        }
        // unlock sparkle, once, when the state just changed
        float age = (SystemClock.uptimeMillis() - born) / 1000f;
        if (burst[j] && age < 1.6f) {
            float k = age / 1.6f; p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.4f * d); p.setColor(gold); p.setAlpha((int) (255 * (1 - k)));
            for (int r = 0; r < 10; r++) {
                double a = Math.PI * 2 * r / 10; float r0 = s * (.5f + .25f * k), r1 = s * (.62f + .55f * k);
                c.drawLine(x + (float) Math.cos(a) * r0, y + (float) Math.sin(a) * r0, x + (float) Math.cos(a) * r1, y + (float) Math.sin(a) * r1, p);
            }
            p.setAlpha(255);
        }
        // labels
        p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER); p.setFakeBoldText(true);
        p.setTextSize(12.5f * d); halo(c, ellipsize(label[j], p, getWidth() * .4f), x, y + s * .56f + 17 * d, st == FUTURE ? muted : ink);
        p.setFakeBoldText(false); p.setTextSize(10.5f * d); halo(c, ellipsize(note[j], p, getWidth() * .4f), x, y + s * .56f + 31 * d, st == FUTURE ? muted : green);
    }

    private void halo(Canvas c, String s, float x, float y, int color) {
        float base = p.getTextSize(), maxW = getWidth() * .32f; while (p.measureText(s) > maxW && p.getTextSize() > 9 * d) p.setTextSize(p.getTextSize() - d * .5f);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5 * d); p.setStrokeJoin(Paint.Join.ROUND); p.setColor(panel); c.drawText(s, x, y, p);
        p.setStyle(Paint.Style.FILL); p.setColor(color); c.drawText(s, x, y, p);
        p.setTextSize(base);
    }

    private static String ellipsize(String s, Paint p, float max) {
        if (p.measureText(s) <= max) return s;
        int n = s.length(); while (n > 1 && p.measureText(s, 0, n) + p.measureText("…") > max) n--;
        return s.substring(0, n) + "…";
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
        if (e.getAction() == MotionEvent.ACTION_UP) {
            int best = -1; float bd = Float.MAX_VALUE;
            for (int j = 0; j < N; j++) { float dx = e.getX() - cx(j), dy = e.getY() - cy(j) - node() * .15f, dist = dx * dx + dy * dy; if (dist < bd) { bd = dist; best = j; } }
            float lim = node() * .75f;
            if (best >= 0 && bd <= lim * lim) { performClick(); if (listener != null) listener.onNode(best); return true; }
        }
        return super.onTouchEvent(e);
    }

    @Override public boolean performClick() { return super.performClick(); }

    /** Screen-reader summary of the whole tree (the nodes are also reachable through the mission and detail sheets). */
    void describe() {
        StringBuilder sb = new StringBuilder("Business tree. ");
        for (int j = 0; j < N; j++) sb.append(label[j]).append(state[j] == OWNED ? " owned. " : state[j] == READY ? " ready to open. " : " not yet. ");
        setContentDescription(sb.toString());
    }
}

package in.bharatempire.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

/** Native building blocks for the approved Figma design system (file da5BPKFd27WVb8e8tg05Hp,
 * tokens read from Home frame 6:2 on 19 November 2026). Fonts: Khand (numbers, headings) and Mukta (text), both Indian-designed, OFL
 * Grotesque, SIL OFL 1.1, bundled in assets/fonts with their licences. */
final class FigmaUi {
    private FigmaUi() {}

    // Colour tokens (Figma variables) not already present in FigmaDarkTheme.
    static int SUNKEN, TERTIARY_TEXT, ON_ACCENT, LOSS_SOFT, TINT, CHIP_BG, SKY_SOFT, GRID, GRID_DASH, GRID_STRONG, TEXT_SHADOW;
    static int PRIMARY_SOFT, SECONDARY, SECONDARY_TEXT, SECONDARY_SOFT;
    static int MARKET, MARKET_SOFT, LUXURY, LUXURY_SOFT, GAIN_SOFT;

    /** Theme tokens beyond FigmaDarkTheme; called from FigmaDarkTheme.apply. */
    static void applyTheme(boolean dark) {
        if (dark) {
            SUNKEN = 0xff171a27; TERTIARY_TEXT = 0xff9296ab; ON_ACCENT = 0xff1a1406; LOSS_SOFT = 0xff3d1f1f; TINT = 0x14ffffff; CHIP_BG = 0xee1c1f2e; SKY_SOFT = 0xff1d2c3a;
            GRID = 0x26ffffff; GRID_DASH = 0x80aeb2c6; GRID_STRONG = 0xccf2f0ea; TEXT_SHADOW = 0xcc12141f;
            PRIMARY_SOFT = 0xff3a2c10; SECONDARY = 0xff8fa1ff; SECONDARY_TEXT = 0xffa9b6ff; SECONDARY_SOFT = 0xff22284a;
            MARKET = 0xff8fa1ff; MARKET_SOFT = 0xff22284a; LUXURY = 0xfff5b947; LUXURY_SOFT = 0xff3a2c10; GAIN_SOFT = 0xff133526;
            System.arraycopy(new int[]{0xfff5b947, 0xfff5b947, 0xfff5b947, 0xff3dd68c, 0xfff5b947, 0xff8fa1ff, 0xfff5b947, 0xff8fa1ff, 0xff3dd68c, 0xff3dd68c}, 0, INDUSTRY_TINT, 0, 10);
            System.arraycopy(new int[]{0xff3a2c10, 0xff3a2c10, 0xff3a2c10, 0xff133526, 0xff3a2c10, 0xff22284a, 0xff3a2c10, 0xff22284a, 0xff133526, 0xff133526}, 0, INDUSTRY_SOFT, 0, 10);
        } else {
            SUNKEN = 0xffefeadf; TERTIARY_TEXT = 0xff63667d; ON_ACCENT = 0xff1e2240; LOSS_SOFT = 0xfffbe7e5; TINT = 0x0f1e2240; CHIP_BG = 0xf2ffffff; SKY_SOFT = 0xffe1eef7;
            GRID = 0x1f1e2240; GRID_DASH = 0x8063667d; GRID_STRONG = 0xcc1e2240; TEXT_SHADOW = 0xccffffff;
            PRIMARY_SOFT = 0xfffff0d4; SECONDARY = 0xff2b3a8c; SECONDARY_TEXT = 0xff2b3a8c; SECONDARY_SOFT = 0xffe8ebf7;
            MARKET = 0xff2b3a8c; MARKET_SOFT = 0xffe8ebf7; LUXURY = 0xff9a5b00; LUXURY_SOFT = 0xfffff0d4; GAIN_SOFT = 0xffe2f3ec;
            System.arraycopy(new int[]{0xff9a5b00, 0xff9a5b00, 0xff9a5b00, 0xff0b7a53, 0xff9a5b00, 0xff2b3a8c, 0xff9a5b00, 0xff2b3a8c, 0xff0b7a53, 0xff0b7a53}, 0, INDUSTRY_TINT, 0, 10);
            System.arraycopy(new int[]{0xfffff0d4, 0xfffff0d4, 0xfffff0d4, 0xffe2f3ec, 0xfffff0d4, 0xffe8ebf7, 0xfffff0d4, 0xffe8ebf7, 0xffe2f3ec, 0xffe2f3ec}, 0, INDUSTRY_SOFT, 0, 10);
        }
    }

    private static Typeface medium, bold, extraBold, display, gameBold, gameHeavy;

    static void init(Context context) {
        if (bold != null) return;
        medium = load(context, "fonts/Mukta_500Medium.ttf", Typeface.NORMAL);
        bold = load(context, "fonts/Mukta_700Bold.ttf", Typeface.BOLD);
        extraBold = load(context, "fonts/Khand_600SemiBold.ttf", Typeface.BOLD);
        display = load(context, "fonts/Khand_700Bold.ttf", Typeface.BOLD);
        gameBold = load(context, "fonts/Mukta_700Bold.ttf", Typeface.BOLD);
        gameHeavy = load(context, "fonts/Khand_700Bold.ttf", Typeface.BOLD);
    }

    private static Typeface load(Context context, String path, int fallbackStyle) {
        try { return Typeface.createFromAsset(context.getAssets(), path); }
        catch (RuntimeException missing) { return Typeface.create("sans-serif", fallbackStyle); }
    }

    static Typeface gameBold() { return gameBold != null ? gameBold : Typeface.DEFAULT_BOLD; }
    static Typeface gameHeavy() { return gameHeavy != null ? gameHeavy : Typeface.DEFAULT_BOLD; }
    static Typeface medium() { return medium != null ? medium : Typeface.DEFAULT; }
    static Typeface bold() { return bold != null ? bold : Typeface.DEFAULT_BOLD; }
    static Typeface extraBold() { return extraBold != null ? extraBold : Typeface.DEFAULT_BOLD; }
    static Typeface display() { return display != null ? display : Typeface.DEFAULT_BOLD; }

    /** Figma text styles: size sp, typeface, letter spacing (px at 1x / size). */
    enum Style { LABEL_S, LABEL_M, BODY_S, TITLE_S, TITLE_M, NUMBER_S, NUMBER_M, NUMBER_XL }

    static TextView style(TextView view, Style style) {
        switch (style) {
            case LABEL_S: apply(view, 11, bold(), .6f); break;
            case LABEL_M: apply(view, 13, bold(), .2f); break;
            case BODY_S: apply(view, 13, medium(), 0); break;
            case TITLE_S: apply(view, 15, bold(), 0); break;
            case TITLE_M: apply(view, 17, bold(), 0); break;
            case NUMBER_S: apply(view, 14, bold(), 0); break;
            case NUMBER_M: apply(view, 19, extraBold(), .2f); break;
            case NUMBER_XL: apply(view, 42, display(), .4f); break;
        }
        return view;
    }

    private static void apply(TextView view, float sp, Typeface face, float trackingPx) {
        view.setTextSize(sp);
        view.setTypeface(face);
        view.setLetterSpacing(trackingPx / sp);
        view.setIncludeFontPadding(false);
    }

    /** Shrinks a single-line label until it fits its laid-out width, never below minSp. */
    static void fitWidth(TextView view, float minSp) {
        view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            int available = view.getWidth() - view.getPaddingLeft() - view.getPaddingRight();
            if (available <= 0) return;
            float scaled = view.getResources().getDisplayMetrics().scaledDensity;
            float size = view.getTextSize();
            Paint paint = new Paint(view.getPaint());
            String text = view.getText().toString();
            float floor = minSp * scaled;
            while (size > floor && paint.measureText(text) > available) { size -= scaled * .5f; paint.setTextSize(size); }
            if (Math.abs(size - view.getTextSize()) > .1f) { float finalSize = size; view.post(() -> view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, finalSize)); }
        });
    }

    /** Outline icons drawn on a 24-unit grid, matching the Figma icon set's stroke style. */
    static final class Icon extends View {
        final String name; int color; final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        Icon(Context context, String name, int color) {
            super(context); this.name = name; this.color = color;
            stroke.setStyle(Paint.Style.STROKE); stroke.setStrokeCap(Paint.Cap.ROUND); stroke.setStrokeJoin(Paint.Join.ROUND);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        void setColor(int value) { color = value; invalidate(); }
        @Override protected void onDraw(Canvas canvas) {
            float s = Math.min(getWidth(), getHeight()) / 24f;
            canvas.save(); canvas.translate((getWidth() - 24 * s) / 2, (getHeight() - 24 * s) / 2); canvas.scale(s, s);
            stroke.setColor(color); stroke.setStrokeWidth(1.8f); fill.setColor(color);
            Path p = new Path();
            switch (name) {
                case "home": p.moveTo(3, 11); p.lineTo(12, 3.5f); p.lineTo(21, 11); p.moveTo(5, 9.5f); p.lineTo(5, 20.5f); p.lineTo(19, 20.5f); p.lineTo(19, 9.5f); p.moveTo(10, 20.5f); p.lineTo(10, 15); p.lineTo(14, 15); p.lineTo(14, 20.5f); break;
                case "briefcase": p.addRoundRect(new RectF(3, 7, 21, 20), 2.5f, 2.5f, Path.Direction.CW); p.moveTo(9, 7); p.lineTo(9, 4.5f); p.lineTo(15, 4.5f); p.lineTo(15, 7); p.moveTo(3, 12.5f); p.lineTo(21, 12.5f); break;
                case "chart": p.moveTo(4, 4); p.lineTo(4, 20); p.lineTo(20, 20); p.moveTo(7, 15.5f); p.lineTo(11, 11); p.lineTo(14, 13.5f); p.lineTo(19.5f, 7.5f); break;
                case "building": p.addRect(new RectF(4.5f, 3, 14.5f, 21), Path.Direction.CW); p.moveTo(14.5f, 9); p.lineTo(19.5f, 9); p.lineTo(19.5f, 21); p.moveTo(3, 21); p.lineTo(21, 21); for (int y = 7; y <= 15; y += 4) { p.moveTo(7.5f, y); p.lineTo(11.5f, y); } break;
                case "crown": p.moveTo(3.5f, 17); p.lineTo(3, 7.5f); p.lineTo(8, 11.5f); p.lineTo(12, 5); p.lineTo(16, 11.5f); p.lineTo(21, 7.5f); p.lineTo(20.5f, 17); p.close(); p.moveTo(4, 20.5f); p.lineTo(20, 20.5f); break;
                case "wallet": p.addRoundRect(new RectF(3, 6, 21, 19.5f), 2.5f, 2.5f, Path.Direction.CW); p.moveTo(15, 10); p.lineTo(21, 10); p.lineTo(21, 15.5f); p.lineTo(15, 15.5f); p.close(); p.moveTo(5.5f, 6); p.lineTo(15.5f, 3); p.lineTo(16.5f, 6); break;
                case "bolt": p.moveTo(13, 2.5f); p.lineTo(4.5f, 13.5f); p.lineTo(11.5f, 13.5f); p.lineTo(10.5f, 21.5f); p.lineTo(19.5f, 10.5f); p.lineTo(12.5f, 10.5f); p.close(); break;
                case "gift": p.addRect(new RectF(4.5f, 11, 19.5f, 21), Path.Direction.CW); p.addRect(new RectF(3, 7.5f, 21, 11), Path.Direction.CW); p.moveTo(12, 7.5f); p.lineTo(12, 21); p.moveTo(12, 7.5f); p.cubicTo(9, 7.5f, 6.5f, 3, 9.2f, 3); p.cubicTo(11, 3, 12, 5.5f, 12, 7.5f); p.cubicTo(12, 5.5f, 13, 3, 14.8f, 3); p.cubicTo(17.5f, 3, 15, 7.5f, 12, 7.5f); break;
                case "target": p.addCircle(12, 12, 9, Path.Direction.CW); p.addCircle(12, 12, 5.5f, Path.Direction.CW); p.addCircle(12, 12, 2, Path.Direction.CW); break;
                case "bank": p.moveTo(3, 9.5f); p.lineTo(12, 3.5f); p.lineTo(21, 9.5f); p.close(); for (int x = 6; x <= 18; x += 4) { p.moveTo(x, 12); p.lineTo(x, 17.5f); } p.moveTo(3, 20.5f); p.lineTo(21, 20.5f); break;
                case "users": p.addCircle(9, 8, 3.5f, Path.Direction.CW); p.moveTo(2.5f, 20); p.cubicTo(2.5f, 14.5f, 15.5f, 14.5f, 15.5f, 20); p.addCircle(17, 8.5f, 2.6f, Path.Direction.CW); p.moveTo(16.5f, 14); p.cubicTo(19.5f, 14, 21.5f, 16, 21.5f, 19.5f); break;
                case "trophy": p.moveTo(7, 4); p.lineTo(17, 4); p.lineTo(17, 9); p.cubicTo(17, 12, 15, 14, 12, 14); p.cubicTo(9, 14, 7, 12, 7, 9); p.close(); p.moveTo(7, 6); p.lineTo(4, 6); p.cubicTo(4, 9, 5.5f, 10, 7, 10); p.moveTo(17, 6); p.lineTo(20, 6); p.cubicTo(20, 9, 18.5f, 10, 17, 10); p.moveTo(12, 14); p.lineTo(12, 18); p.moveTo(8, 20.5f); p.lineTo(16, 20.5f); p.moveTo(9.5f, 18); p.lineTo(14.5f, 18); break;
                case "pin": p.moveTo(12, 21); p.cubicTo(8, 16.5f, 5, 13, 5, 9.5f); p.cubicTo(5, 5.6f, 8.1f, 2.5f, 12, 2.5f); p.cubicTo(15.9f, 2.5f, 19, 5.6f, 19, 9.5f); p.cubicTo(19, 13, 16, 16.5f, 12, 21); p.close(); p.addCircle(12, 9.5f, 2.5f, Path.Direction.CW); break;
                case "coin": p.addCircle(12, 12, 9, Path.Direction.CW); break;
                case "chevron": p.moveTo(9, 6); p.lineTo(15, 12); p.lineTo(9, 18); break;
                case "truck": p.addRoundRect(new RectF(2.5f, 6, 14.5f, 16.5f), 1.5f, 1.5f, Path.Direction.CW); p.moveTo(14.5f, 9.5f); p.lineTo(18.5f, 9.5f); p.lineTo(21.5f, 13); p.lineTo(21.5f, 16.5f); p.lineTo(14.5f, 16.5f); p.addCircle(7, 18, 2, Path.Direction.CW); p.addCircle(17.5f, 18, 2, Path.Direction.CW); break;
                case "chip": p.addRoundRect(new RectF(6, 6, 18, 18), 2, 2, Path.Direction.CW); p.addRect(new RectF(9.5f, 9.5f, 14.5f, 14.5f), Path.Direction.CW); for (int k = 9; k <= 15; k += 3) { p.moveTo(k, 3); p.lineTo(k, 6); p.moveTo(k, 18); p.lineTo(k, 21); p.moveTo(3, k); p.lineTo(6, k); p.moveTo(18, k); p.lineTo(21, k); } break;
                case "fork": p.moveTo(7, 3); p.lineTo(7, 21); p.moveTo(4.5f, 3); p.lineTo(4.5f, 8); p.cubicTo(4.5f, 10, 9.5f, 10, 9.5f, 8); p.lineTo(9.5f, 3); p.moveTo(17, 21); p.lineTo(17, 3); p.cubicTo(14, 4.5f, 13.5f, 9, 13.5f, 13); p.lineTo(17, 13); break;
                case "store": p.moveTo(3.5f, 9); p.lineTo(5, 4); p.lineTo(19, 4); p.lineTo(20.5f, 9); p.close(); p.moveTo(5, 9); p.lineTo(5, 20.5f); p.lineTo(19, 20.5f); p.lineTo(19, 9); p.moveTo(9.5f, 20.5f); p.lineTo(9.5f, 14); p.lineTo(14.5f, 14); p.lineTo(14.5f, 20.5f); break;
                case "factory": p.moveTo(3, 20.5f); p.lineTo(3, 10); p.lineTo(8.5f, 13); p.lineTo(8.5f, 10); p.lineTo(14, 13); p.lineTo(14, 4); p.lineTo(18.5f, 4); p.lineTo(18.5f, 20.5f); p.close(); p.moveTo(18.5f, 20.5f); p.lineTo(21, 20.5f); break;
                case "sun": p.addCircle(12, 12, 4, Path.Direction.CW); for (int k = 0; k < 8; k++) { double a = Math.PI * k / 4; p.moveTo(12 + (float) Math.cos(a) * 7, 12 + (float) Math.sin(a) * 7); p.lineTo(12 + (float) Math.cos(a) * 9.5f, 12 + (float) Math.sin(a) * 9.5f); } break;
                case "pill": p.addRoundRect(new RectF(3, 8.5f, 21, 15.5f), 3.5f, 3.5f, Path.Direction.CW); p.moveTo(12, 8.5f); p.lineTo(12, 15.5f); break;
                case "car": p.moveTo(3, 16.5f); p.lineTo(3, 12); p.lineTo(5.5f, 7); p.lineTo(18.5f, 7); p.lineTo(21, 12); p.lineTo(21, 16.5f); p.close(); p.moveTo(3, 12); p.lineTo(21, 12); p.addCircle(7.5f, 17.5f, 1.8f, Path.Direction.CW); p.addCircle(16.5f, 17.5f, 1.8f, Path.Direction.CW); break;
                case "search": p.addCircle(10.5f, 10.5f, 6.5f, Path.Direction.CW); p.moveTo(15.5f, 15.5f); p.lineTo(20.5f, 20.5f); break;
                case "trend": p.moveTo(3, 17); p.lineTo(9, 11); p.lineTo(13, 15); p.lineTo(21, 7); p.moveTo(15.5f, 7); p.lineTo(21, 7); p.lineTo(21, 12.5f); break;
                case "back": p.moveTo(15, 5); p.lineTo(8, 12); p.lineTo(15, 19); break;
                case "gear": p.addCircle(12, 12, 3.2f, Path.Direction.CW); for (int k = 0; k < 8; k++) { double a = Math.PI * k / 4, w = .26; float r1 = 6.4f, r2 = 9.4f; p.moveTo(12 + (float) (Math.cos(a - w) * r1), 12 + (float) (Math.sin(a - w) * r1)); p.lineTo(12 + (float) (Math.cos(a - w * .7) * r2), 12 + (float) (Math.sin(a - w * .7) * r2)); p.lineTo(12 + (float) (Math.cos(a + w * .7) * r2), 12 + (float) (Math.sin(a + w * .7) * r2)); p.lineTo(12 + (float) (Math.cos(a + w) * r1), 12 + (float) (Math.sin(a + w) * r1)); } p.addCircle(12, 12, 6.4f, Path.Direction.CW); break;
case "arrowdown": p.moveTo(12, 4); p.lineTo(12, 18.5f); p.moveTo(6, 12.5f); p.lineTo(12, 18.5f); p.lineTo(18, 12.5f); break;
                case "arrowup": p.moveTo(12, 20); p.lineTo(12, 5.5f); p.moveTo(6, 11.5f); p.lineTo(12, 5.5f); p.lineTo(18, 11.5f); break;
case "check": p.moveTo(5, 12.5f); p.lineTo(10, 17.5f); p.lineTo(19.5f, 7); break;
                case "play": p.addCircle(12, 12, 9, Path.Direction.CW); p.moveTo(10, 8.5f); p.lineTo(15.5f, 12); p.lineTo(10, 15.5f); p.close(); break;
                case "clock": p.addCircle(12, 12, 9, Path.Direction.CW); p.moveTo(12, 7); p.lineTo(12, 12); p.lineTo(15.5f, 14); break;
                case "star": p.moveTo(12, 3); p.lineTo(14.6f, 9); p.lineTo(21, 9.5f); p.lineTo(16, 13.7f); p.lineTo(17.6f, 20); p.lineTo(12, 16.6f); p.lineTo(6.4f, 20); p.lineTo(8, 13.7f); p.lineTo(3, 9.5f); p.lineTo(9.4f, 9); p.close(); break;
                case "cart": p.moveTo(2.5f, 4); p.lineTo(5.5f, 4); p.lineTo(8, 15.5f); p.lineTo(18.5f, 15.5f); p.lineTo(20.5f, 7.5f); p.lineTo(6.3f, 7.5f); p.addCircle(9.5f, 19.5f, 1.5f, Path.Direction.CW); p.addCircle(17, 19.5f, 1.5f, Path.Direction.CW); break;
                case "crane": p.moveTo(6, 21); p.lineTo(6, 4); p.lineTo(20, 4); p.moveTo(3, 7); p.lineTo(20, 7); p.moveTo(6, 4); p.lineTo(9, 7); p.moveTo(17, 7); p.lineTo(17, 12); p.addRect(new RectF(15, 12, 19, 15), Path.Direction.CW); p.moveTo(3, 21); p.lineTo(10, 21); break;
                case "doc": p.moveTo(6, 3); p.lineTo(14, 3); p.lineTo(19, 8); p.lineTo(19, 21); p.lineTo(6, 21); p.close(); p.moveTo(14, 3); p.lineTo(14, 8); p.lineTo(19, 8); p.moveTo(9, 12.5f); p.lineTo(16, 12.5f); p.moveTo(9, 16.5f); p.lineTo(14, 16.5f); break;
                case "lock": p.addRoundRect(new RectF(5, 10.5f, 19, 20.5f), 2, 2, Path.Direction.CW); p.moveTo(8, 10.5f); p.lineTo(8, 7.5f); p.cubicTo(8, 2.5f, 16, 2.5f, 16, 7.5f); p.lineTo(16, 10.5f); break;
                default: p.addCircle(12, 12, 8, Path.Direction.CW);
            }
            canvas.drawPath(p, stroke);
            if (name.equals("coin")) { fill.setTextAlign(Paint.Align.CENTER); fill.setTextSize(12); fill.setTypeface(extraBold()); canvas.drawText("₹", 12, 16.3f, fill); }
            canvas.restore();
        }
    }

    /** Decorative jaali lattice (eight-point stars), as in the Wealth hero "Jaali motif" 6:95. */
    static final class Jaali extends View {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Jaali(Context context) { super(context); paint.setStyle(Paint.Style.STROKE); paint.setColor(0x14f29f05); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override protected void onDraw(Canvas canvas) {
            float d = getResources().getDisplayMetrics().density, cell = 44 * d, r = 15 * d;
            paint.setStrokeWidth(1.2f * d);
            float left = getWidth() - 170 * d;
            for (float y = -cell / 2; y < 150 * d; y += cell)
                for (float x = left + cell / 2; x < getWidth() + cell; x += cell) {
                    Path star = new Path();
                    for (int i = 0; i < 16; i++) {
                        double a = Math.PI * i / 8; float rr = i % 2 == 0 ? r : r * .62f;
                        float px = x + (float) Math.cos(a) * rr, py = y + (float) Math.sin(a) * rr;
                        if (i == 0) star.moveTo(px, py); else star.lineTo(px, py);
                    }
                    star.close(); canvas.drawPath(star, paint); canvas.drawCircle(x, y, r * .3f, paint);
                }
        }
    }

    /** Portfolio composition bar (frame 6:174): rounded segments separated by 3dp gaps. */
    static final class SegmentBar extends View {
        final double[] values; final int[] colors; final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        SegmentBar(Context context, double[] values, int[] colors) { super(context); this.values = values; this.colors = colors; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override protected void onDraw(Canvas canvas) {
            double total = 0; int shown = 0; for (double v : values) if (v > 0) { total += v; shown++; }
            float d = getResources().getDisplayMetrics().density, gap = 3 * d, h = getHeight(), x = 0;
            float usable = getWidth() - gap * Math.max(0, shown - 1);
            if (total <= 0) { paint.setColor(FigmaDarkTheme.RAISED); canvas.drawRoundRect(new RectF(0, 0, getWidth(), h), h / 2, h / 2, paint); return; }
            for (int i = 0; i < values.length; i++) {
                if (values[i] <= 0) continue;
                float w = (float) (usable * values[i] / total);
                paint.setColor(colors[i]); canvas.drawRoundRect(new RectF(x, 0, x + Math.max(w, h), h), h / 2, h / 2, paint);
                x += w + gap;
            }
        }
    }

    /** Tooltip text for a chart point (minSdk 23: no java.util.function). */
    interface Label { String of(double value, double time); }
    /** Index picker callback. */
    interface Pick { void pick(int value); }

    /** Area line chart with dashed baseline and drag tooltip (Figma 9:2 index chart). */
    static final class LineChart extends View {
        double[] values = new double[0], times = new double[0]; int color = 0xff0b7a53; boolean fill = true, touch = true; int selected = -1;
        Label label;
        final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG), area = new Paint(Paint.ANTI_ALIAS_FLAG), grid = new Paint(Paint.ANTI_ALIAS_FLAG), text = new Paint(Paint.ANTI_ALIAS_FLAG);
        LineChart(Context context) { super(context); line.setStyle(Paint.Style.STROKE); line.setStrokeCap(Paint.Cap.ROUND); line.setStrokeJoin(Paint.Join.ROUND); grid.setStyle(Paint.Style.STROKE); setFocusable(true); }
        void set(double[][] series, int color) { values = series[0]; times = series[1]; this.color = color; selected = -1; invalidate(); }
        float downX, downY; boolean scrubbing;
        float reveal = 1f;
        /** Draws the line in from left to right (v0.9 market polish). */
        void animateIn(boolean on) { if (!on) { reveal = 1f; return; } reveal = 0f; android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f); va.setDuration(750); va.setInterpolator(new android.view.animation.DecelerateInterpolator()); va.addUpdateListener(x -> { reveal = (float) x.getAnimatedValue(); invalidate(); }); va.start(); }
        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            if (!touch || values.length < 2) return super.onTouchEvent(e);
            int a = e.getActionMasked();
            float slop = 8 * getResources().getDisplayMetrics().density;
            if (a == android.view.MotionEvent.ACTION_DOWN) { downX = e.getX(); downY = e.getY(); scrubbing = false; return true; }
            if (a == android.view.MotionEvent.ACTION_MOVE && !scrubbing) {
                float dx = Math.abs(e.getX() - downX), dy = Math.abs(e.getY() - downY);
                if (dy > slop && dy > dx) { getParent().requestDisallowInterceptTouchEvent(false); return false; }   // vertical drag scrolls the page
                if (dx > slop) { scrubbing = true; getParent().requestDisallowInterceptTouchEvent(true); }
            }
            if (a == android.view.MotionEvent.ACTION_MOVE && scrubbing) { selected = Math.max(0, Math.min(values.length - 1, Math.round(e.getX() / Math.max(1, getWidth()) * (values.length - 1)))); invalidate(); return true; }
            if (a == android.view.MotionEvent.ACTION_UP && !scrubbing) { selected = Math.max(0, Math.min(values.length - 1, Math.round(e.getX() / Math.max(1, getWidth()) * (values.length - 1)))); invalidate(); }
            if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL) { performClick(); return true; }
            return true;
        }
        @Override public boolean performClick() { super.performClick(); return true; }
        @Override protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight(), top = 6 * d, bottom = h - 4 * d;
            grid.setColor(GRID); grid.setStrokeWidth(d); for (int k = 1; k <= 3; k++) c.drawLine(0, top + (bottom - top) * k / 4, w, top + (bottom - top) * k / 4, grid);
            if (values.length < 2) return;
            double min = Double.MAX_VALUE, max = -Double.MAX_VALUE; for (double v : values) { min = Math.min(min, v); max = Math.max(max, v); }
            double span = Math.max(max - min, Math.abs(max) * 1e-6 + 1e-9);
            Path p = new Path(); float[] xs = new float[values.length], ys = new float[values.length];
            for (int k = 0; k < values.length; k++) { xs[k] = w * k / (values.length - 1f); ys[k] = (float) (bottom - (values[k] - min) / span * (bottom - top)); if (k == 0) p.moveTo(xs[k], ys[k]); else p.lineTo(xs[k], ys[k]); }
            c.save(); c.clipRect(0, 0, w * reveal, h);
            if (fill) { Path a = new Path(p); a.lineTo(w, h); a.lineTo(0, h); a.close(); area.setShader(new android.graphics.LinearGradient(0, top, 0, h, (color & 0x00ffffff) | 0x55000000, color & 0x00ffffff, android.graphics.Shader.TileMode.CLAMP)); c.drawPath(a, area); }
            grid.setColor(GRID_DASH); grid.setPathEffect(new android.graphics.DashPathEffect(new float[]{4 * d, 4 * d}, 0)); c.drawLine(0, ys[0], w, ys[0], grid); grid.setPathEffect(null);
            line.setColor(color); line.setStrokeWidth(2.2f * d); c.drawPath(p, line);
            c.restore();
            if (selected >= 0 && label != null) {
                float x = xs[selected]; grid.setColor(GRID_STRONG); grid.setPathEffect(new android.graphics.DashPathEffect(new float[]{3 * d, 3 * d}, 0)); c.drawLine(x, top, x, h, grid); grid.setPathEffect(null);
                area.setShader(null); area.setColor(color); c.drawCircle(x, ys[selected], 4 * d, area);
                String[] lines = label.of(values[selected], times[selected]).split("\n");
                text.setTypeface(bold()); text.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity); float tw = 0; for (String l : lines) tw = Math.max(tw, text.measureText(l));
                float bw = tw + 20 * d, bh = (lines.length * 16 + 10) * d, bx = Math.max(0, Math.min(w - bw, x - bw / 2)), by = top;
                area.setColor(0xf01a2b30); c.drawRoundRect(new RectF(bx, by, bx + bw, by + bh), 8 * d, 8 * d, area);
                grid.setColor(0xff24393f); c.drawRoundRect(new RectF(bx, by, bx + bw, by + bh), 8 * d, 8 * d, grid);
                for (int k = 0; k < lines.length; k++) { text.setColor(k == 0 ? 0xffa9a091 : 0xfff6f0e4); c.drawText(lines[k], bx + 10 * d, by + (17 + k * 16) * d, text); }
            }
        }
    }

    /** Ring chart for the portfolio (v0.9). */
    static final class Donut extends View {
        final double[] parts; final int[] colors; final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); float sweep = 1f;
        Donut(Context context, double[] parts, int[] colors) { super(context); this.parts = parts; this.colors = colors; paint.setStyle(Paint.Style.STROKE); paint.setStrokeCap(Paint.Cap.BUTT);
            android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f); va.setDuration(700); va.addUpdateListener(x -> { sweep = (float) x.getAnimatedValue(); invalidate(); }); if (CityView.animations) va.start(); }
        @Override protected void onDraw(Canvas c) { float d = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight(), sw = 9 * d; RectF r = new RectF(sw / 2, sw / 2, w - sw / 2, h - sw / 2); paint.setStrokeWidth(sw);
            double total = 0; for (double p : parts) total += Math.max(0, p); if (total <= 0) return; float a = -90;
            for (int i = 0; i < parts.length; i++) { float s = (float) (Math.max(0, parts[i]) / total * 360 * sweep); if (s <= 0) continue; paint.setColor(colors[i]); c.drawArc(r, a, Math.max(0, s - 1.5f), false, paint); a += s; } }
    }

    /** Compact trend line for list rows. */
    static final class Sparkline extends View {
        final double[] values; final int color; final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float reveal = 1f;
        void animateIn(boolean on) { if (!on) return; reveal = 0f; android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f); va.setDuration(600); va.setStartDelay(120); va.addUpdateListener(x -> { reveal = (float) x.getAnimatedValue(); invalidate(); }); va.start(); }
        Sparkline(Context context, double[] values, int color) { super(context); this.values = values; this.color = color; paint.setStyle(Paint.Style.STROKE); paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override protected void onDraw(Canvas c) {
            if (values.length < 2) return; float d = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight(), pad = 2 * d;
            double min = Double.MAX_VALUE, max = -Double.MAX_VALUE; for (double v : values) { min = Math.min(min, v); max = Math.max(max, v); } double span = Math.max(max - min, 1e-9);
            Path p = new Path(); for (int k = 0; k < values.length; k++) { float x = w * k / (values.length - 1f), y = (float) (h - pad - (values[k] - min) / span * (h - 2 * pad)); if (k == 0) p.moveTo(x, y); else p.lineTo(x, y); }
            c.save(); c.clipRect(0, 0, w * reveal, h); paint.setColor(color); paint.setStrokeWidth(1.8f * d); c.drawPath(p, paint); c.restore();
        }
    }

    /** Candlestick chart (Figma 19:143) with a dashed last-price line. */
    static final class CandleChart extends View {
        double[][] candles = new double[0][]; final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); int up = 0xff0b9a65, down = 0xffd2463a;
        CandleChart(Context context) { super(context); }
        void set(double[][] value) { candles = value; invalidate(); }
        @Override protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight(), top = 6 * d, bottom = h - 6 * d;
            paint.setStyle(Paint.Style.STROKE); paint.setColor(GRID); paint.setStrokeWidth(d); for (int k = 1; k <= 3; k++) c.drawLine(0, top + (bottom - top) * k / 4, w, top + (bottom - top) * k / 4, paint);
            if (candles.length == 0) return;
            double min = Double.MAX_VALUE, max = -Double.MAX_VALUE; for (double[] cd : candles) { min = Math.min(min, cd[2]); max = Math.max(max, cd[1]); } double span = Math.max(max - min, 1e-9);
            float slot = w / candles.length, body = Math.max(2 * d, slot * .55f);
            for (int k = 0; k < candles.length; k++) {
                double[] cd = candles[k]; boolean rising = cd[3] >= cd[0]; paint.setColor(rising ? up : down);
                float cx = slot * k + slot / 2, yo = (float) (bottom - (cd[0] - min) / span * (bottom - top)), yc = (float) (bottom - (cd[3] - min) / span * (bottom - top)), yh = (float) (bottom - (cd[1] - min) / span * (bottom - top)), yl = (float) (bottom - (cd[2] - min) / span * (bottom - top));
                paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.2f * d); c.drawLine(cx, yh, cx, yl, paint);
                paint.setStyle(Paint.Style.FILL); c.drawRoundRect(new RectF(cx - body / 2, Math.min(yo, yc), cx + body / 2, Math.max(Math.max(yo, yc), Math.min(yo, yc) + 1.5f * d)), 1.5f * d, 1.5f * d, paint);
            }
            double last = candles[candles.length - 1][3]; float yl = (float) (bottom - (last - min) / span * (bottom - top));
            paint.setStyle(Paint.Style.STROKE); paint.setColor(0x995bd39a); paint.setStrokeWidth(d); paint.setPathEffect(new android.graphics.DashPathEffect(new float[]{4 * d, 4 * d}, 0)); c.drawLine(0, yl, w, yl, paint); paint.setPathEffect(null);
        }
    }

    /** Illustrated skyline header for property cards (Figma 10:2 / 26:215): deterministic per seed. */
    static final class Skyline extends View {
        final int seed; final boolean residential; final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        Skyline(Context context, int seed, boolean residential) { super(context); this.seed = seed; this.residential = residential; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override protected void onDraw(Canvas c) {
            float d = getResources().getDisplayMetrics().density, w = getWidth(), h = getHeight();
            paint.setShader(new android.graphics.LinearGradient(0, 0, 0, h, residential ? 0xff1e6b5f : 0xff2a2f6e, residential ? 0xff0f2e2b : 0xff151a3a, android.graphics.Shader.TileMode.CLAMP)); c.drawRect(0, 0, w, h, paint); paint.setShader(null);
            if (residential) { paint.setColor(0xfff3e2b8); c.drawCircle(w * .82f, h * .3f, 16 * d, paint); }
            java.util.Random r = new java.util.Random(seed * 7919L + (residential ? 1 : 2));
            float ground = h * .86f, x = w * .1f;
            while (x < w * .92f) {
                float bw = (36 + r.nextInt(40)) * d, bh = h * (.32f + r.nextFloat() * .4f);
                if (!residential && r.nextBoolean()) bh = h * (.55f + r.nextFloat() * .3f);
                paint.setColor(residential ? 0xff142a2a : 0xff1a1f3f); c.drawRect(x, ground - bh, Math.min(w, x + bw), ground, paint);
                paint.setColor(residential ? 0xfff0a23b : 0xff8b97f0);
                float win = 7 * d, gap = 10 * d;
                for (float wy = ground - bh + 12 * d; wy < ground - 14 * d; wy += win + gap * .9f)
                    for (float wx = x + 10 * d; wx < x + bw - 12 * d; wx += win + gap)
                        if (r.nextFloat() < (residential ? .55f : .7f)) { if (residential) c.drawRect(wx, wy, wx + win, wy + win * .8f, paint); else c.drawRect(wx, wy, wx + win * 2.2f, wy + 2 * d, paint); }
                x += bw + (8 + r.nextInt(14)) * d;
            }
            paint.setColor(0xff0b1416); c.drawRect(0, ground, w, h, paint);
        }
    }

    /** Flat luxury illustrations in the Figma 34:183 style: 0 car, 1 mansion, 2 jet, 3 yacht. */
    static final class LuxuryArt extends View {
        final int kind, color, variant; final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        LuxuryArt(Context context, int kind, int color, int variant) { super(context); this.kind = kind; this.color = color; this.variant = variant; setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
            int top = kind == 2 ? 0xff2a2f6e : kind == 3 ? 0xff1e6b5f : kind == 1 ? 0xff3a1d2e : 0xff3a1622, bottom = kind == 2 ? 0xff151a3a : kind == 3 ? 0xff0f2e2b : 0xff1a1015;
            p.setShader(new android.graphics.LinearGradient(0, 0, 0, h, top, bottom, android.graphics.Shader.TileMode.CLAMP)); c.drawRect(0, 0, w, h, p); p.setShader(null);
            float s = Math.min(w / 320f, h / 140f), cx = w / 2, base = h * .82f;
            if (kind == 1 || kind == 3) { p.setColor(0xfff3e2b8); c.drawCircle(w * .84f, h * .2f, 11 * s, p); }
            if (kind == 0) {
                p.setColor(0xff0b1416); c.drawRect(0, base, w, h, p); p.setColor(0x33f6f0e4); c.drawRect(0, base - 1 * d, w, base, p);
                float L = 250 * s, x0 = cx - L / 2, bodyTop = base - 42 * s - (variant == 2 ? 6 * s : 0);
                Path body = new Path(); body.moveTo(x0, base - 14 * s); body.cubicTo(x0, bodyTop + 6 * s, x0 + 20 * s, bodyTop, x0 + 60 * s, bodyTop);
                body.lineTo(x0 + (variant == 1 ? 95 : 80) * s, bodyTop - (variant == 1 ? 14 : 22) * s); body.lineTo(x0 + (variant == 1 ? 165 : 160) * s, bodyTop - (variant == 1 ? 14 : 22) * s);
                body.lineTo(x0 + 205 * s, bodyTop); body.cubicTo(x0 + 240 * s, bodyTop + 2 * s, L + x0, bodyTop + 10 * s, x0 + L, base - 14 * s); body.close();
                p.setColor(color); c.drawPath(body, p);
                p.setColor(0xaa1a2b30); Path glass = new Path(); glass.moveTo(x0 + (variant == 1 ? 100 : 86) * s, bodyTop - (variant == 1 ? 11 : 18) * s); glass.lineTo(x0 + 158 * s, bodyTop - (variant == 1 ? 11 : 18) * s); glass.lineTo(x0 + 190 * s, bodyTop); glass.lineTo(x0 + 72 * s, bodyTop); glass.close(); c.drawPath(glass, p);
                p.setColor(0xfff3e2b8); c.drawRect(x0 + L - 10 * s, bodyTop + 6 * s, x0 + L - 2 * s, bodyTop + 10 * s, p);
                for (float wx : new float[]{x0 + 55 * s, x0 + L - 55 * s}) { p.setColor(0xff0b1416); c.drawCircle(wx, base - 12 * s, 17 * s, p); p.setColor(0xffa9a091); c.drawCircle(wx, base - 12 * s, 13 * s, p); p.setColor(0xff1a2b30); c.drawCircle(wx, base - 12 * s, 9 * s, p); }
            } else if (kind == 1) {
                p.setColor(0xff1e6b5f); c.drawRect(0, base, w, h, p);
                float bw = (150 + variant * 30) * s, bx = cx - bw / 2, bh = (52 + variant * 8) * s;
                p.setColor(0xff0b1416); c.drawRect(bx, base - bh, bx + bw, base, p);
                Path roof = new Path(); roof.moveTo(bx - 10 * s, base - bh); roof.lineTo(cx, base - bh - 28 * s); roof.lineTo(bx + bw + 10 * s, base - bh); roof.close(); p.setColor(0xff1a2b30); c.drawPath(roof, p);
                p.setColor(0xfff6f0e4); int cols = 4 + variant * 2; for (int k = 0; k < cols; k++) { float px = bx + 12 * s + k * (bw - 24 * s) / (cols - 1); c.drawRect(px - 3 * s, base - bh + 6 * s, px + 3 * s, base, p); }
                p.setColor(color); c.drawRoundRect(new RectF(cx - 9 * s, base - 30 * s, cx + 9 * s, base), 9 * s, 9 * s, p);
                p.setColor(0xff0f2e2b); for (int side = -1; side <= 1; side += 2) { float tx = cx + side * (bw / 2 + 28 * s); c.drawOval(new RectF(tx - 12 * s, base - 46 * s, tx + 12 * s, base), p); }
            } else if (kind == 2) {
                p.setColor(0x33f6f0e4); c.drawOval(new RectF(cx - 120 * s, h * .62f, cx + 120 * s, h * .7f), p);
                float L = (210 + variant * 20) * s, y = h * .45f, x0 = cx - L / 2;
                Path wing = new Path(); wing.moveTo(cx - 10 * s, y); wing.lineTo(cx + 30 * s, y + 46 * s); wing.lineTo(cx + 46 * s, y + 46 * s); wing.lineTo(cx + 30 * s, y); wing.close(); p.setColor(0xffa9a091); c.drawPath(wing, p);
                Path tail = new Path(); tail.moveTo(x0 + 10 * s, y); tail.lineTo(x0 - 6 * s, y - 30 * s); tail.lineTo(x0 + 12 * s, y - 30 * s); tail.lineTo(x0 + 40 * s, y - 4 * s); tail.close(); p.setColor(0xfff0a23b); c.drawPath(tail, p);
                p.setColor(color); c.drawRoundRect(new RectF(x0, y - 9 * s, x0 + L, y + 9 * s), 9 * s, 9 * s, p);
                Path nose = new Path(); nose.moveTo(x0 + L - 12 * s, y - 9 * s); nose.quadTo(x0 + L + 18 * s, y, x0 + L - 12 * s, y + 9 * s); nose.close(); c.drawPath(nose, p);
                p.setColor(0xff1a2b30); for (int k = 0; k < 7 + variant * 2; k++) c.drawCircle(x0 + 40 * s + k * 18 * s, y - 2 * s, 2.5f * s, p);
            } else {
                p.setColor(0xff0f2e2b); c.drawRect(0, base - 6 * s, w, h, p);
                float L = (190 + variant * 35) * s, x0 = cx - L / 2, deck = base - 10 * s;
                Path hull = new Path(); hull.moveTo(x0, deck - 18 * s); hull.lineTo(x0 + L, deck - 18 * s); hull.lineTo(x0 + L - 30 * s, deck); hull.lineTo(x0 + 18 * s, deck); hull.close(); p.setColor(color); c.drawPath(hull, p);
                p.setColor(0xfff6f0e4); c.drawRect(x0 + 40 * s, deck - 34 * s, x0 + L - 60 * s, deck - 18 * s, p); c.drawRect(x0 + 70 * s, deck - 48 * s, x0 + L - 95 * s, deck - 34 * s, p); if (variant >= 1) c.drawRect(x0 + 95 * s, deck - 60 * s, x0 + L - 125 * s, deck - 48 * s, p);
                p.setColor(0xff1a2b30); for (float k = x0 + 48 * s; k < x0 + L - 66 * s; k += 14 * s) c.drawRect(k, deck - 30 * s, k + 8 * s, deck - 24 * s, p);
                p.setColor(0x55f6f0e4); for (int k = 0; k < 4; k++) c.drawRect(x0 - 10 * s + k * 70 * s, base + 2 * s, x0 + 30 * s + k * 70 * s, base + 4 * s, p);
            }
        }
    }

    /** Home "your city" skyline: one building per business; owned ones grow with units and upgrades, locked ones are outlines. */
    static final class EmpireSkyline extends View {
        int[] owned = new int[0], upgrades = new int[0], staff = new int[0], industry = new int[0]; int city; float grow = 1f;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Listener listener;
        interface Listener { void tapped(int business); }
        EmpireSkyline(Context context) { super(context); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        void set(int[] owned, int[] upgrades, int[] staff, int[] industry, int city) {
            this.owned = owned.clone(); this.upgrades = upgrades.clone(); this.staff = staff.clone(); this.industry = industry; this.city = city;
            android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(.85f, 1f); a.setDuration(450); a.addUpdateListener(v -> { grow = (float) v.getAnimatedValue(); invalidate(); }); a.start();
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            if (e.getActionMasked() == android.view.MotionEvent.ACTION_UP && owned.length > 0 && listener != null) { int slot = (int) (e.getX() / (getWidth() / (float) owned.length)); if (slot >= 0 && slot < owned.length) listener.tapped(slot); performClick(); }
            return true;
        }
        @Override public boolean performClick() { super.performClick(); return true; }
        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density, ground = h - 14 * d;
            int[] skyTop = {0xff1e3a4a, 0xff2a2f6e, 0xff3a1d2e, 0xff1e6b5f, 0xff3a2a10}, skyBottom = {0xff111d20, 0xff151a3a, 0xff1a1015, 0xff0f2e2b, 0xff1a1408};
            int ci = Math.max(0, Math.min(skyTop.length - 1, city));
            p.setShader(new android.graphics.LinearGradient(0, 0, 0, h, skyTop[ci], skyBottom[ci], android.graphics.Shader.TileMode.CLAMP)); c.drawRect(0, 0, w, h, p); p.setShader(null);
            p.setColor(0x33f3e2b8); c.drawCircle(w * .86f, h * .22f, 12 * d, p);
            int n = owned.length; if (n == 0) return; float slot = w / n, bw = slot * .78f;
            for (int i = 0; i < n; i++) {
                float x = i * slot + (slot - bw) / 2;
                if (owned[i] <= 0) {
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f * d); p.setColor(0x44a9a091); p.setPathEffect(new android.graphics.DashPathEffect(new float[]{3 * d, 3 * d}, 0));
                    c.drawRect(x, ground - 28 * d, x + bw, ground, p); p.setPathEffect(null); p.setStyle(Paint.Style.FILL); continue;
                }
                float level = (float) (Math.log10(owned[i] + 1) * 22 + upgrades[i] * 2.4 + 26) * d * grow, top = Math.max(8 * d, ground - level);
                int tint = INDUSTRY_TINT[Math.max(0, Math.min(INDUSTRY_TINT.length - 1, industry[i]))];
                p.setColor(0xff0b1416); c.drawRect(x, top, x + bw, ground, p);
                p.setColor((tint & 0x00ffffff) | 0x55000000); c.drawRect(x, top, x + bw, top + 3 * d, p);
                int lit = Math.min(60, 2 + staff[i] * 2 + owned[i]); int k = 0; p.setColor(tint);
                for (float wy = top + 8 * d; wy < ground - 6 * d && k < lit; wy += 7 * d)
                    for (float wx = x + 3 * d; wx < x + bw - 4 * d && k < lit; wx += 6 * d) { c.drawRect(wx, wy, wx + 3 * d, wy + 3 * d, p); k++; }
            }
            p.setColor(0xff0b1416); c.drawRect(0, ground, w, h, p); p.setColor(0x55f0a23b); c.drawRect(0, ground, w, ground + 1.5f * d, p);
        }
    }

    /** Integer percentages that always total 100 (largest remainder method). */
    static int[] percentages(double[] values) {
        int[] out = new int[values.length]; double total = 0; for (double v : values) total += Math.max(0, v);
        if (total <= 0) return out;
        double[] remainder = new double[values.length]; int used = 0;
        for (int i = 0; i < values.length; i++) { double exact = Math.max(0, values[i]) * 100 / total; out[i] = (int) Math.floor(exact); remainder[i] = exact - out[i]; used += out[i]; }
        while (used < 100) { int best = 0; for (int i = 1; i < values.length; i++) if (remainder[i] > remainder[best]) best = i; out[best]++; remainder[best] = -1; used++; }
        return out;
    }

    /** Industry icon/tint/soft-tile mapping for GameContent.INDUSTRIES (Figma business cards 12:2). */
    static final String[] INDUSTRY_ICON = {"fork", "store", "fork", "truck", "factory", "chip", "sun", "building", "pill", "car"};
    static final int[] INDUSTRY_TINT = new int[10];
    static final int[] INDUSTRY_SOFT = new int[10];

    /** Level titles shown in the HUD and Empire level card (presentation only). */
    static final String[] LEVEL_TITLES = {"Hustler", "Trader", "Founder", "Tycoon", "Magnate", "Mogul", "Legend"};
    static int titleIndex(int level) { return Math.min(LEVEL_TITLES.length - 1, Math.max(0, (level - 1) / 5)); }
    static String levelTitle(int level) { return LEVEL_TITLES[titleIndex(level)]; }

    static String duration(long seconds) {
        long h = seconds / 3600, m = (seconds % 3600) / 60;
        return h > 0 ? h + "h " + m + "m" : Math.max(1, m) + "m";
    }
}

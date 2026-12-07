package in.bharatempire.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

/** A decorative Empire card, independent of the live city and its saved plots. */
final class MumbaiHeadquartersScene extends View {
    private static final int MAP_W = 3024;
    private static final int MAP_H = 1296;
    private static final float GROUND_X = 1493f;
    private static final float GROUND_Y = 535f;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF image = new RectF();
    private final Rect opaque = new Rect();
    private final Rect crop = new Rect();
    private final Bitmap neighbourhood;
    private final Bitmap hq;
    private Shader shade;

    MumbaiHeadquartersScene(Context context, int building) {
        super(context);
        // Render a small panorama from the same original Mumbai painting as Home.
        BitmapFactory.Options sample = new BitmapFactory.Options();
        sample.inSampleSize = 2;
        sample.inScaled = false;
        neighbourhood = BitmapFactory.decodeResource(getResources(), CityArt.MAP_MUMBAI, sample);
        hq = BitmapFactory.decodeResource(getResources(), building, sample);
        if (hq != null) findOpaqueBounds(hq, opaque);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        if (neighbourhood != null && width > 0 && height > 0) {
            int sourceWidth = 960;
            int sourceHeight = Math.min(900, Math.round(sourceWidth * height / (float) width));
            // Keep the island and ground contact in frame at both compact and wide widths.
            int left = 1013;
            int top = Math.max(0, Math.round(GROUND_Y - sourceHeight * .79f));
            crop.set(Math.round(left * neighbourhood.getWidth() / (float) MAP_W),
                    Math.round(top * neighbourhood.getHeight() / (float) MAP_H),
                    Math.round((left + sourceWidth) * neighbourhood.getWidth() / (float) MAP_W),
                    Math.round((top + sourceHeight) * neighbourhood.getHeight() / (float) MAP_H));
        }
        if (height > 0) shade = new LinearGradient(0, 0, 0, height,
                new int[]{0x06fff2d2, 0x00fff2d2, 0x32633b1a}, new float[]{0, .56f, 1}, Shader.TileMode.CLAMP);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        paint.setShader(null);
        paint.setColor(0xffe4c191);
        canvas.drawRect(0, 0, w, h, paint);
        float x = w * .5f, foot = h * .79f;
        if (neighbourhood != null && !crop.isEmpty()) {
            image.set(0, 0, w, h);
            paint.setAlpha(255);
            canvas.drawBitmap(neighbourhood, crop, image, paint);
            x = (GROUND_X * neighbourhood.getWidth() / MAP_W - crop.left) * w / crop.width();
            foot = (GROUND_Y * neighbourhood.getHeight() / MAP_H - crop.top) * h / crop.height();
        }
        paint.setShader(shade);
        paint.setAlpha(255);
        canvas.drawRect(0, 0, w, h, paint);
        paint.setShader(null);
        if (hq == null || opaque.isEmpty()) return;

        // Keep the visible plinth centered on the fixed card contact, not the bitmap padding.
        final float scale = Math.min(h * .67f / opaque.height(), w * .35f / opaque.width());
        final float half = opaque.width() * scale * .5f;
        paint.setColor(0x2c483525);
        image.set(x - half * .95f, foot - half * .22f, x + half * 1.07f, foot + half * .06f);
        canvas.drawOval(image, paint);
        final float left = x - opaque.exactCenterX() * scale;
        final float top = foot - opaque.bottom * scale;
        image.set(left, top, left + hq.getWidth() * scale, top + hq.getHeight() * scale);
        paint.setAlpha(255);
        canvas.drawBitmap(hq, null, image, paint);
    }

    private static void findOpaqueBounds(Bitmap art, Rect result) {
        int w = art.getWidth(), h = art.getHeight();
        int[] row = new int[w];
        int left = w, top = h, right = 0, bottom = 0;
        for (int y = 0; y < h; y++) {
            art.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                if ((row[x] >>> 24) < 96) continue;
                left = Math.min(left, x); right = Math.max(right, x + 1);
                top = Math.min(top, y); bottom = Math.max(bottom, y + 1);
            }
        }
        result.set(left, top, right, bottom);
    }
}

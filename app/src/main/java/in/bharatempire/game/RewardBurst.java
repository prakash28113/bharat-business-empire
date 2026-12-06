package in.bharatempire.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

/** Reward reveal backdrop: slowly turning sunburst with a short shower of coins and confetti. */
final class RewardBurst extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path ray = new Path();
    private final float density;
    private final long start = SystemClock.uptimeMillis();
    private final float[][] bits;
    private static final long SHOWER_MS = 2600;

    RewardBurst(Context context) {
        super(context);
        density = context.getResources().getDisplayMetrics().density;
        Random r = new Random();
        int n = CityView.lowPower ? 18 : 46;
        bits = new float[n][];
        int[] colors = {0xfff29f05, 0xfff7c948, 0xff0b7a53, 0xff2b3a8c, 0xffe8457c};
        for (int i = 0; i < n; i++) bits[i] = new float[]{r.nextFloat(), -r.nextFloat() * .6f, .25f + r.nextFloat() * .35f, r.nextFloat() * 360, i % 3 == 0 ? 1 : 0, colors[i % colors.length], (r.nextFloat() - .5f) * .08f};
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight(), cx = w / 2, cy = h * .44f, t = (SystemClock.uptimeMillis() - start) / 1000f;
        float radius = Math.max(w, h);
        c.save();
        c.rotate(t * 12, cx, cy);
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 14; i++) {
            ray.reset(); ray.moveTo(cx, cy);
            double a0 = Math.PI * 2 * i / 14, a1 = a0 + Math.PI / 14;
            ray.lineTo(cx + (float) Math.cos(a0) * radius, cy + (float) Math.sin(a0) * radius);
            ray.lineTo(cx + (float) Math.cos(a1) * radius, cy + (float) Math.sin(a1) * radius);
            ray.close();
            paint.setColor(0x26f29f05);
            c.drawPath(ray, paint);
        }
        c.restore();
        float shower = (SystemClock.uptimeMillis() - start) / (float) SHOWER_MS;
        if (shower < 1.3f) {
            for (float[] b : bits) {
                float y = (b[1] + shower * b[2] * 3.2f) * h, x = (b[0] + (float) Math.sin(t * 3 + b[3]) * .02f + b[6] * shower) * w;
                if (y < -20 || y > h + 20) continue;
                int alpha = shower > 1 ? (int) (255 * (1.3f - shower) / .3f) : 255;
                if (b[4] == 1) {
                    paint.setColor(0xfff7c948); paint.setAlpha(alpha); c.drawCircle(x, y, 7 * density, paint);
                    paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1.5f * density); paint.setColor(0xff9a5b00); paint.setAlpha(alpha); c.drawCircle(x, y, 7 * density, paint); paint.setStyle(Paint.Style.FILL);
                } else {
                    c.save(); c.rotate(b[3] + t * 220, x, y);
                    paint.setColor((int) b[5]); paint.setAlpha(alpha); c.drawRect(x - 4 * density, y - 2.5f * density, x + 4 * density, y + 2.5f * density, paint);
                    c.restore();
                }
            }
            paint.setAlpha(255);
        }
        if (CityView.animations && isShown()) postInvalidateDelayed(shower < 1.3f ? 16 : 40);
    }
}

package in.bharatempire.game;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;

/** Background-only street cameos. The coordinates are surveyed ground contacts on the
 * painted Mumbai plate; they do not read plot ownership or participate in input or traffic. */
final class MumbaiVignettes {
    static final int TEA_VENDOR = 0, MARKET_VENDOR = 1, PROPOSAL = 2, BICKER = 3, FENDER_BENDER = 4;
    private static final float REF_W = 1512f, REF_H = 648f;
    // Baseline artwork contact points, in reference pixels. Same projection as the map.
    static final int[][] ANCHORS = {
        {522,317, 507,314}, // hawker and patron on the fountain's northwest pedestrian island
        {1040,137, 1054,141}, // striped storefront apron
        {827,104, 842,100}, // seafront promenade
        {801,428, 816,436}, // edge of the southeast pedestrian island
        {505,629, 523,620, 502,611} // wheels on the road edge; driver stays on the sidewalk
    };
    private static final int[] SPRITE = {
        R.drawable.mumbai_npc_vendor,
        R.drawable.mumbai_npc_customer,
        R.drawable.mumbai_npc_proposal_a,
        R.drawable.mumbai_npc_proposal_b,
        R.drawable.mumbai_npc_bicker_a,
        R.drawable.mumbai_npc_bicker_b,
        R.drawable.mumbai_npc_driver,
        R.drawable.fest_stall,
        R.drawable.mumbai_veh_taxi_front,
        R.drawable.mumbai_veh_auto_rear
    };
    private static final int[][] BOX = {
        {0,0,102,160},
        {0,0,86,160},
        {0,0,106,160},
        {0,0,92,160},
        {0,0,136,160},
        {0,0,86,160},
        {0,0,86,160},
        {0,0,336,312},
        {0,0,232,202},
        {0,0,232,265}
    };
    // Sole midpoint in source pixels, not canvas center or the transparent margin.
    private static final float[] CONTACT_X = {52.5f,42f,53f,47f,68f,42f,42.5f,113f};
    private static final float[] CONTACT_Y = {155,155,155,155,155,155,155,312};
    private static final int[] CROWN = {6,6,6,5,5,6,5};
    static final float OFFICER_X = 57f / 114f, OFFICER_Y = 155f / 160f;
    static final float OFFICER_CROWN = 5f / 160f;
    static float crownY(int actor) { return CROWN[actor] / 160f; }

    static float contactX(int asset) {
        if (asset >= 8) return MumbaiTraffic.anchorX(kind(asset), asset == 9);
        return CONTACT_X[asset] / BOX[asset][2];
    }

    static float contactY(int asset) {
        if (asset >= 8) return MumbaiTraffic.anchorY(kind(asset), asset == 9);
        return CONTACT_Y[asset] / BOX[asset][3];
    }

    private static int kind(int asset) {
        return asset == 8 ? MumbaiTraffic.TAXI : MumbaiTraffic.AUTORICKSHAW;
    }

    private final Bitmap[] bitmaps = new Bitmap[SPRITE.length];
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Path badge = new Path();
    private final Rect clip = new Rect(), src = new Rect();
    private final RectF rect = new RectF();
    private float u, v, personHeight;

    void draw(Canvas canvas, Resources resources, float width, float height, float seconds, boolean animate, float standingHeight) {
        if (width <= 0 || height <= 0 || !canvas.getClipBounds(clip)) return;
        personHeight = standingHeight;
        u = width / REF_W;
        v = height / REF_H;
        for (int i = 0; i < ANCHORS.length; i++) {
            int[] a = ANCHORS[i];
            float x = a[0] * u, y = a[1] * v;
            if (x + 55 * u < clip.left || x - 48 * u > clip.right ||
                    y + 18 * v < clip.top || y - 52 * v > clip.bottom) continue;
            final float cue = cue(i, seconds, animate);
            switch (i) {
                case TEA_VENDOR:
                    person(canvas, resources, 0, 516,315, false);
                    actor(canvas, resources, 7, a[0],a[1], 17, false);
                    person(canvas, resources, 1, a[2],a[3], true);
                    marks(canvas, x, y - personHeight - 5 * u, i, cue);
                    break;
                case MARKET_VENDOR:
                    person(canvas, resources, 0, 1033,130, true);
                    actor(canvas, resources, 7, a[0],a[1], 16, false);
                    person(canvas, resources, 1, a[2],a[3], false);
                    break;
                case PROPOSAL:
                    person(canvas, resources, 2, a[0],a[1], true);
                    person(canvas, resources, 3, a[2],a[3], false);
                    marks(canvas, (a[0]+a[2])*.5f*u, Math.min(a[1],a[3])*v - personHeight - 5*u, i, cue);
                    break;
                case BICKER:
                    person(canvas, resources, 4, a[0],a[1], true);
                    person(canvas, resources, 5, a[2],a[3], false);
                    marks(canvas, (a[0]+a[2])*.5f*u, y - personHeight - 5*u, i, cue);
                    break;
                case FENDER_BENDER:
                    person(canvas, resources, 6, a[4],a[5], false);
                    actor(canvas, resources, 8, a[0],a[1], 14, false);
                    actor(canvas, resources, 9, a[2],a[3], 13, false);
                    marks(canvas, (a[0]+a[2])*.5f*u, y - 16*u, i, cue);
                    break;
                default: throw new AssertionError();
            }
        }
    }

    private void person(Canvas c, Resources r, int asset, int ax, int ay, boolean mirror) {
        actor(c, r, asset, ax, ay, personHeight, mirror, true);
    }

    private void actor(Canvas c, Resources r, int asset, int ax, int ay, float height, boolean mirror) {
        actor(c, r, asset, ax, ay, height * u, mirror, false);
    }

    private void actor(Canvas c, Resources r, int asset, int ax, int ay, float height, boolean mirror, boolean person) {
        Bitmap b = bitmaps[asset];
        if (b == null) {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inScaled = false;
            b = BitmapFactory.decodeResource(r, SPRITE[asset], opts);
            if (b == null) return;
            bitmaps[asset] = b;
        }
        int[] crop = BOX[asset];
        src.set(crop[0], crop[1], crop[2], crop[3]);
        final float x = ax * u, y = ay * v;
        final float dh;
        if(asset>=8){
            float tile=u*REF_W*CityView.TWU/CityView.WORLD_W;
            // The stopped pair has less room than its moving counterparts; keep the measured wheel pins.
            float width=Math.min(32*u,MumbaiTraffic.displayWidth(kind(asset),asset==9,tile,personHeight));
            dh=Math.max(height,width*src.height()/src.width());
        }else dh=person?MumbaiPedestrians.canvasHeight(height,crownY(asset),contactY(asset)):height;
        final float dw = dh * src.width() / src.height();
        final float left = x - dw * contactX(asset), top = y - dh * contactY(asset);
        final int save = c.save();
        if (mirror) c.scale(-1f, 1f, x, y);
        paint.setColor(0x4a36291a);
        if (asset >= 8) {
            // Use the same four surveyed supports as traffic, including when parked.
            for (int wheel=0; wheel<4; wheel++) {
                float wx = left + dw * MumbaiTraffic.supportX(kind(asset), asset == 9, wheel);
                float wy = top + dh * MumbaiTraffic.supportY(kind(asset), asset == 9, wheel);
                c.drawOval(wx-dw*.060f,wy-dw*.028f,wx+dw*.060f,wy+dw*.028f,paint);
            }
        } else {
            float sw = asset == 7 ? dw*.24f : dw*.17f;
            c.drawOval(x-sw,y-dh*.025f,x+sw,y+dh*.028f,paint);
        }
        rect.set(left, top, left + dw, top + dh);
        paint.setAlpha(255);
        c.drawBitmap(b, src, rect, paint);
        c.restoreToCount(save);
    }

    private void marks(Canvas c, float x, float y, int kind, float cue) {
        if (cue <= 0) return;
        // Hand-painted warm accent colours; symbols only, no text labels or tap targets.
        paint.setColor(kind == PROPOSAL ? 0xffe86176 : kind == BICKER ? 0xffe48c28 : 0xfff6ca55);
        paint.setAlpha(Math.round(235 * cue));
        badge.reset();
        if (kind == PROPOSAL) {
            badge.moveTo(x, y + 3*u);
            badge.cubicTo(x-10*u,y-4*u,x-4*u,y-8*u,x,y-4*u);
            badge.cubicTo(x+4*u,y-8*u,x+10*u,y-4*u,x,y+3*u);
        } else if (kind == TEA_VENDOR) {
            c.drawCircle(x-3*u,y+u,u,paint); c.drawCircle(x,y-u,u,paint); c.drawCircle(x+3*u,y-3*u,u,paint);
            return;
        } else {
            badge.moveTo(x-u,y+5*u);badge.lineTo(x+.5f*u,y);
            badge.lineTo(x-3*u,y);badge.lineTo(x+2*u,y-5*u);badge.lineTo(x+u,y-u);
            badge.lineTo(x+4*u,y-u);
        }
        badge.close();
        c.drawPath(badge, paint);
    }

    static float cue(int scene, float seconds, boolean animate) {
        if (!animate || !Float.isFinite(seconds)) return .85f;
        final float phase = (((seconds + scene * 3.7f) % 17f) + 17f) % 17f;
        if (phase > 4.6f) return 0;
        return Math.min(1f, Math.min(phase * 2, (4.6f-phase) * 2));
    }
}

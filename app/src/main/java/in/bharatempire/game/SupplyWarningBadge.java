package in.bharatempire.game;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Small map-space badge with a non-colour warning cue; each map owns its drawing state. */
final class SupplyWarningBadge {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path triangle=new Path();

    void draw(Canvas c,float x,float y,float radius){
        paint.setColor(0x473a2316);
        c.drawCircle(x,y+radius*.13f,radius,paint);
        paint.setColor(0xfffff3d4);
        c.drawCircle(x,y,radius,paint);
        triangle.reset();
        triangle.moveTo(x,y-radius*.72f);
        triangle.lineTo(x+radius*.72f,y+radius*.50f);
        triangle.lineTo(x-radius*.72f,y+radius*.50f);
        triangle.close();
        paint.setColor(0xffa3410d);
        c.drawPath(triangle,paint);
        float bar=radius*.085f;
        paint.setColor(0xfffff3d4);
        c.drawRoundRect(x-bar,y-radius*.27f,x+bar,y+radius*.07f,bar,bar,paint);
        c.drawCircle(x,y+radius*.26f,bar,paint);
    }
}

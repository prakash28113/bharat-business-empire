package in.bharatempire.game;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;

/** Projects the existing painted faces onto the same map axes without changing their size. */
final class MumbaiSpriteRenderer {
    private final MumbaiSpriteProjection g;
    private final Matrix left,right;
    private final RectF model=new RectF(0,0,MumbaiSpriteProjection.WIDTH,MumbaiSpriteProjection.HEIGHT);
    MumbaiSpriteRenderer(MumbaiSpriteProjection geometry){g=geometry;left=matrix(false);right=matrix(true);}
    private Matrix matrix(boolean r){
        Matrix m=new Matrix();
        m.setValues(new float[]{1,0,0,g.slope(r),1,g.offset(r),0,0,1});
        return m;
    }
    void draw(Canvas c,Bitmap sprite,RectF target,Paint p){
        int save=c.save();
        c.translate(target.left,target.top);
        // Target is derived from one scale for both dimensions; preserve this if reused.
        float s=target.width()/MumbaiSpriteProjection.WIDTH;
        c.scale(s,s);
        face(c,sprite,p,false);
        face(c,sprite,p,true);
        c.restoreToCount(save);
    }
    private void face(Canvas c,Bitmap b,Paint p,boolean r){
        int save=c.save();
        // Project both faces through their common seam with one continuous ground origin.
        c.clipRect(r?g.seam:0,-100f,r?MumbaiSpriteProjection.WIDTH:g.seam,740f);
        c.concat(r?right:left);
        c.drawBitmap(b,null,model,p);
        c.restoreToCount(save);
    }
}

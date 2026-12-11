package in.bharatempire.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/** Noninteractive Hyderabad QA artwork; the sandbox business board is separate. */
final class HyderabadMetroPreview extends View {
    private final Bitmap background,train;
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect visible=new Rect();
    private final RectF box=new RectF(0,0,HyderabadMetroProjection.MAP_W,HyderabadMetroProjection.MAP_H);
    private final HyderabadMetroMotion.Car car=new HyderabadMetroMotion.Car();
    private final Matrix transform=new Matrix();
    private final float[] values=new float[9];
    private long firstFrame=-1;
    HyderabadMetroPreview(Context context,Bitmap map,Bitmap rollingStock){
        super(context);background=map;train=rollingStock;
        setContentDescription("Hyderabad metro, animated map preview. Business plots are on the board below.");
    }
    static boolean available(Bitmap map,Bitmap train){
        return map!=null&&train!=null
            &&map.getWidth()==HyderabadMetroProjection.MAP_W&&map.getHeight()==HyderabadMetroProjection.MAP_H
            &&train.getWidth()==HyderabadMetroProjection.CAR_W&&train.getHeight()==HyderabadMetroProjection.CAR_H;
    }
    @Override protected void onMeasure(int width,int height){
        int w=MeasureSpec.getSize(width);
        setMeasuredDimension(w,Math.round(w*HyderabadMetroProjection.MAP_H/(float)HyderabadMetroProjection.MAP_W));
    }
    @Override protected void onDraw(Canvas canvas){
        if(getWidth()<=0||getHeight()<=0)return;
        long now=SystemClock.uptimeMillis();
        if(firstFrame<0)firstFrame=now;
        double seconds=(now-firstFrame)/1000.0;
        canvas.save();
        canvas.scale(getWidth()/(float)HyderabadMetroProjection.MAP_W,
                     getHeight()/(float)HyderabadMetroProjection.MAP_H);
        canvas.clipRect(box);
        canvas.drawBitmap(background,null,box,paint);
        for(int i=HyderabadMetroMotion.CARS-1;i>=0;i--){
            if(!HyderabadMetroMotion.at(seconds,i,car))continue;
            HyderabadMetroProjection.matrix(car,values);
            transform.setValues(values);
            canvas.drawBitmap(train,transform,paint);
        }
        canvas.restore();
        if(getWindowVisibility()==VISIBLE&&isShown()&&getLocalVisibleRect(visible))postInvalidateDelayed(33);
    }
}

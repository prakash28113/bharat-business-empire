package in.bharatempire.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/** QA Cyber map: painted metro plus taps into the existing Hyderabad business controls. */
final class HyderabadMetroPreview extends View {
    private final Bitmap background,train;
    private final Paint selectionPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path selection=new Path();
    private final HyderabadCyberPlots.Tap tap=new HyderabadCyberPlots.Tap();
    interface Selection { void open(int shop); }
    private final Selection openBusiness;
    private final int touchSlop;
    private final RectF buildingBounds=new RectF();
    private final Bitmap[] buildings;
    private int chaiFit=-1,vegetableFit=-1,kiranaFit=-1;
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect visible=new Rect();
    private final RectF box=new RectF(0,0,HyderabadMetroProjection.MAP_W,HyderabadMetroProjection.MAP_H);
    private final HyderabadMetroMotion.Car car=new HyderabadMetroMotion.Car();
    private final Matrix transform=new Matrix();
    private final float[] values=new float[9];
    private long firstFrame=-1;
    HyderabadMetroPreview(Context context,Bitmap map,Bitmap rollingStock,int selected,Selection openBusiness,Bitmap[] buildingArt){
        super(context);background=map;train=rollingStock;this.openBusiness=openBusiness;
        buildings=buildingArt;
        touchSlop=ViewConfiguration.get(context).getScaledTouchSlop();
        selectionPaint.setStyle(Paint.Style.STROKE);selectionPaint.setStrokeWidth(3f);
        if(selected>=0&&selected<HyderabadCyberPlots.COUNT){
            selection.moveTo(HyderabadCyberPlots.x(selected,0),HyderabadCyberPlots.y(selected,0));
            for(int i=1;i<4;i++)selection.lineTo(HyderabadCyberPlots.x(selected,i),HyderabadCyberPlots.y(selected,i));
            selection.close();
        }
        setContentDescription("Hyderabad map and metro. Use the numbered business list below for accessible selection.");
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
    void refreshBuildings(int chaiLevel,int vegetableLevel,int kiranaLevel){
        int nextChai=HyderabadCyberBuildings.fitIndex(0,chaiLevel);
        int nextVegetable=HyderabadCyberBuildings.fitIndex(1,vegetableLevel);
        int nextKirana=HyderabadCyberBuildings.fitIndex(2,kiranaLevel);
        if(nextChai!=chaiFit||nextVegetable!=vegetableFit||nextKirana!=kiranaFit){
            chaiFit=nextChai;vegetableFit=nextVegetable;kiranaFit=nextKirana;invalidate();
        }
    }
    private void drawBusiness(Canvas canvas,int frame){
        if(buildings==null||frame<0||frame>=buildings.length)return;
        Bitmap bitmap=buildings[frame];
        if(bitmap==null)return;
        HyderabadCyberBuildings.Fit fit=HyderabadCyberBuildings.fit(frame);
        if(!fit.accepts(bitmap.getWidth(),bitmap.getHeight()))return;
        buildingBounds.set(fit.left(),fit.top(),fit.right(),fit.bottom());
        canvas.drawBitmap(bitmap,null,buildingBounds,paint);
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
        selectionPaint.setColor(0xb03c2a1d);selectionPaint.setStrokeWidth(6f);
        canvas.drawPath(selection,selectionPaint);
        selectionPaint.setColor(0xffffe08d);selectionPaint.setStrokeWidth(3f);
        canvas.drawPath(selection,selectionPaint);
        // The first three business candidates are painted back-to-front.
        drawBusiness(canvas,vegetableFit);
        drawBusiness(canvas,chaiFit);
        drawBusiness(canvas,kiranaFit);
        canvas.restore();
        if(getWindowVisibility()==VISIBLE&&isShown()&&getLocalVisibleRect(visible))postInvalidateDelayed(33);
    }
    @Override public boolean onTouchEvent(MotionEvent event){
        if(openBusiness==null)return false;
        float x=event.getX(),y=event.getY();
        int shop=HyderabadCyberPlots.hit(x,y,getWidth(),getHeight());
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:return tap.down(shop,x,y);
            case MotionEvent.ACTION_MOVE:tap.move(shop,x,y,touchSlop);return true;
            case MotionEvent.ACTION_UP:
                int result=tap.up(shop,x,y,touchSlop);
                if(result>=0){performClick();openBusiness.open(result);}
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_POINTER_UP:
            case MotionEvent.ACTION_CANCEL:tap.cancel();return true;
            default:return true;
        }
    }
    @Override public boolean performClick(){return super.performClick();}

}

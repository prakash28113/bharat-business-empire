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
    private final Bitmap background;
    private final Bitmap[] train=new Bitmap[3];
    private static final float BODY_NEAR_BIAS=-1.0f;
    private final HyderabadMetroMotion.Car nextCar=new HyderabadMetroMotion.Car();
    private final float[] rearSocket=new float[2], frontSocket=new float[2], pivotSocket=new float[2];
    private final Path jointPath=new Path();
    private final Paint jointPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint selectionPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path selection=new Path();
    private final Path metroInsideDeck=new Path();
    private final HyderabadCyberPlots.Tap tap=new HyderabadCyberPlots.Tap();
    interface Selection { void open(int shop); }
    private final Selection openBusiness;
    private final int touchSlop;
    private final RectF buildingBounds=new RectF();
    private final Bitmap[] buildings;
    private final int[] activeFits=new int[HyderabadCyberBuildings.drawShopCount()];
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Rect visible=new Rect();
    private final RectF box=new RectF(0,0,HyderabadMetroProjection.MAP_W,HyderabadMetroProjection.MAP_H);
    private final HyderabadMetroMotion.Car car=new HyderabadMetroMotion.Car();
    private final Matrix transform=new Matrix();
    private final float[] values=new float[9];
    private long firstFrame=-1;
    HyderabadMetroPreview(Context context,Bitmap map,Bitmap rollingStock,int selected,Selection openBusiness,Bitmap[] buildingArt){
        super(context);background=map;this.openBusiness=openBusiness;
        for(int i=0;i<train.length;i++)
            train[i]=Bitmap.createBitmap(rollingStock,0,i*HyderabadMetroProjection.CAR_H,
                HyderabadMetroProjection.CAR_W,HyderabadMetroProjection.CAR_H);
        float[] edge=HyderabadMetroMotion.FRONT_EDGE;
        metroInsideDeck.moveTo(0,0);
        for(int i=0;i<edge.length;i+=2)metroInsideDeck.lineTo(edge[i],edge[i+1]);
        metroInsideDeck.close();
        jointPaint.setColor(0xff344456);jointPaint.setStrokeWidth(3.2f);
        jointPaint.setStrokeCap(Paint.Cap.ROUND);jointPaint.setStrokeJoin(Paint.Join.ROUND);
        jointPaint.setStyle(Paint.Style.STROKE);
        buildings=buildingArt;
        java.util.Arrays.fill(activeFits,-1);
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
            &&train.getWidth()==HyderabadMetroProjection.CAR_W&&train.getHeight()==HyderabadMetroProjection.ATLAS_H;
    }
    @Override protected void onMeasure(int width,int height){
        int w=MeasureSpec.getSize(width);
        setMeasuredDimension(w,Math.round(w*HyderabadMetroProjection.MAP_H/(float)HyderabadMetroProjection.MAP_W));
    }
    void refreshBuildings(RegionalDistrict district){
        if(buildings==null)return;
        boolean changed=false;
        for(int i=0;i<activeFits.length;i++){
            int shop=HyderabadCyberBuildings.drawShop(i);
            int frame=HyderabadCyberBuildings.fitIndex(shop,district.shops[shop].level);
            if(frame==activeFits[i])continue;
            activeFits[i]=frame;changed=true;
        }
        if(changed)invalidate();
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
        canvas.save();
        canvas.clipPath(metroInsideDeck);
        // The short dark vestibule is the only articulated piece. Draw behind the
        // car bodies: each end overlaps its own rigid shell and joins at the hinge.
        for(int i=0;i<HyderabadMetroMotion.CARS-1;i++){
            if(!HyderabadMetroMotion.at(seconds,i,car)
                ||!HyderabadMetroMotion.at(seconds,i+1,nextCar))continue;
            double lift=3-BODY_NEAR_BIAS;
            HyderabadMetroProjection.socket(car,true,lift,frontSocket);
            HyderabadMetroProjection.socket(nextCar,false,lift,rearSocket);
            double ax=car.frontX-car.rearX,ay=car.frontY-car.rearY,al=Math.hypot(ax,ay);
            double bx=nextCar.frontX-nextCar.rearX,by=nextCar.frontY-nextCar.rearY,bl=Math.hypot(bx,by);
            double tx=ax/al+bx/bl,ty=ay/al+by/bl,tl=Math.hypot(tx,ty);
            pivotSocket[0]=(float)(car.frontX+lift*ty/tl);
            pivotSocket[1]=(float)(car.frontY-lift*tx/tl);
            jointPath.rewind();
            jointPath.moveTo(frontSocket[0]-(float)(3.8*ax/al),frontSocket[1]-(float)(3.8*ay/al));
            jointPath.lineTo(pivotSocket[0],pivotSocket[1]);
            jointPath.lineTo(rearSocket[0]+(float)(3.8*bx/bl),rearSocket[1]+(float)(3.8*by/bl));
            canvas.drawPath(jointPath,jointPaint);
        }
        for(int i=HyderabadMetroMotion.CARS-1;i>=0;i--){
            if(!HyderabadMetroMotion.at(seconds,i,car))continue;
            HyderabadMetroProjection.matrix(car,values);
            // Align the visible body, not the top-down support line, with the
            // center of the deck. Hide its lower edge behind the foreground rail.
            double dx=car.frontX-car.rearX,dy=car.frontY-car.rearY;
            double length=Math.hypot(dx,dy);
            values[2]-=BODY_NEAR_BIAS*(float)(dy/length);
            values[5]+=BODY_NEAR_BIAS*(float)(dx/length);
            transform.setValues(values);
            canvas.drawBitmap(train[i],transform,paint);
        }
        canvas.restore();
        selectionPaint.setColor(0xb03c2a1d);selectionPaint.setStrokeWidth(6f);
        canvas.drawPath(selection,selectionPaint);
        selectionPaint.setColor(0xffffe08d);selectionPaint.setStrokeWidth(3f);
        canvas.drawPath(selection,selectionPaint);
        for(int frame:activeFits)drawBusiness(canvas,frame);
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

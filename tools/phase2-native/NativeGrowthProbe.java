package in.bharatempire.game;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.io.*;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

public final class NativeGrowthProbe extends Instrumentation {
 int checks;
 final int[] OWN={1,10,25,50};
 final int[] plots={12,10,13,16};
 final int[] focus={3,7,9,10};
 final String[] names={"Restaurant","Shopping Mall","Business Conglomerate","Pharma Lab"};
 final float[][] factors={{3,0.8916798f,0.9052992f,0.9231082f,1.0000000f},{7,0.8886426f,0.9553870f,0.9756828f,1.0000000f},{9,0.8806687f,0.9630479f,0.9832166f,1.0000000f},{10,0.9027569f,0.9162647f,0.9347976f,1.0000000f}};
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 void ok(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 static Rect contents(Bitmap img){
  int l=img.getWidth(),t=img.getHeight(),r=0,b=0;
  for(int x=0;x<img.getWidth();x++)for(int y=0;y<img.getHeight();y++){
   if((img.getPixel(x,y)>>>24)<104)continue;
   l=Math.min(l,x);r=Math.max(r,x+1);t=Math.min(t,y);b=Math.max(b,y+1);
  }
  return new Rect(l,t,r,b);
 }
 static void measure(View v,int x,int y){v.measure(View.MeasureSpec.makeMeasureSpec(x,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(y,View.MeasureSpec.EXACTLY));v.layout(0,0,x,y);}
 void capture(String name,Bitmap b)throws Exception{
  try(FileOutputStream f=getTargetContext().openFileOutput(name+".png",0)){ok(b.compress(Bitmap.CompressFormat.PNG,100,f),"PNG "+name);}
 }
 void verify()throws Exception{
  Context c=getTargetContext();
  CityView.animations=false;
  Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
  Bitmap[] boards={Bitmap.createBitmap(1440,1080,Bitmap.Config.ARGB_8888),Bitmap.createBitmap(1440,1080,Bitmap.Config.ARGB_8888)};
  Canvas[] board={new Canvas(boards[0]),new Canvas(boards[1])};
  for(Canvas x:board)x.drawColor(0xffffefd2);
  float[][][] widths=new float[2][4][4],heights=new float[2][4][4];
  float[][][] pinsX=new float[2][4][4],pinsY=new float[2][4][4];
  for(int y:new int[]{1280,1600}){
   CityView view=new CityView(c);
   measure(view,720,y);
   Bitmap frame=Bitmap.createBitmap(720,y,Bitmap.Config.ARGB_8888);
   Canvas canvas=new Canvas(frame);
   int[] positions=new int[12];boolean[] canBuild=new boolean[12];
   for(int variant=0;variant<2;variant++)for(int ix=0;ix<4;ix++)for(int stage=0;stage<4;stage++){
    int family=focus[ix],lot=plots[ix];
    int[] owned=new int[12];owned[family]=OWN[stage];
    Arrays.fill(positions,-1);positions[family]=lot;
    float[] placement=CityPlacement.PLACE[family][stage][lot],pin=CityPlacement.PIN[family][stage];
    float original=placement[3];
    float worldWidth=720*2.6f, worldHeight=worldWidth*1296f/3024f;
    view.zoom=1.50f;
    view.panX=360f-placement[0]/1915f*worldWidth*view.zoom;
    view.panY=y*.5f-placement[1]/821f*worldHeight*view.zoom;
    if(variant==1)placement[3]*=factors[ix][stage+1];
    try{
     view.setPlots(positions);view.set(owned,canBuild,false);
     view.draw(canvas);
     RectF r=new RectF(view.lotRectOf(family));
     ok(view.plotOfLot(family)==lot && r.width()>0,"saved plot or runtime sprite missing");
     BitmapFactory.Options o=new BitmapFactory.Options();o.inScaled=false;
     Bitmap art=BitmapFactory.decodeResource(c.getResources(),CityArt.SPRITES[family][stage],o);
     Rect alpha=contents(art);
     float kx=r.width()/art.getWidth(),ky=r.height()/art.getHeight();
     ok(Math.abs(kx-ky)<.00002f,"independent axes would stretch the art");
     pinsX[variant][ix][stage]=r.left+pin[0]*kx;
     pinsY[variant][ix][stage]=r.top+pin[1]*ky;
     widths[variant][ix][stage]=kx*alpha.width();
     heights[variant][ix][stage]=ky*alpha.height();
     ok(Math.abs(pinsX[variant][ix][stage]-placement[0]/1915f*worldWidth)<.02f,"ground x drift");
     ok(Math.abs(pinsY[variant][ix][stage]-placement[1]/821f*worldHeight)<.02f,"ground y drift");
     if(y==1280){
      int x=8+stage*360,z=ix*270+20;
      board[variant].drawBitmap(frame,new Rect(210,y/2-190,510,y/2+45),new Rect(x,z,x+336,z+227),paint);
      paint.setColor(0xff3b2b1e);paint.setTextSize(19);
      board[variant].drawText(names[ix]+" · stage "+(stage+1),x,z+247,paint);
     }
     art.recycle();
    }finally{placement[3]=original;}
   }
   for(int b=0;b<4;b++){
    ok(Math.abs(widths[0][b][3]-widths[1][b][3])<.02f&&Math.abs(heights[0][b][3]-heights[1][b][3])<.02f,"stage 4 changed");
    boolean earlierDrop=false;
    for(int s=0;s<3;s++){
     earlierDrop|=heights[0][b][s+1]<heights[0][b][s]*.95f;
     ok(widths[1][b][s+1]>widths[1][b][s]*1.009f&&heights[1][b][s+1]>heights[1][b][s]*1.009f,"candidate stage does not grow");
    }
    ok(earlierDrop,"representative baseline must reproduce height regression");
    for(int s=0;s<4;s++)ok(Math.abs(pinsX[0][b][s]-pinsX[1][b][s])<.02f&&Math.abs(pinsY[0][b][s]-pinsY[1][b][s])<.02f,"candidate ground pin drift");
   }
   frame.recycle();
  }
  for(int ms=0;ms<4000;ms+=17)ok(CityView.buildingTapScale(ms)<=1.00001f&&CityView.buildingRevealScale(ms)<=1.00001f,"animation exceeds idle fitted envelope");
  capture("growth-old",boards[0]);capture("growth-new",boards[1]);
  boards[0].recycle();boards[1].recycle();
 }
 @Override public void onStart(){Bundle out=new Bundle();
  try{
   AtomicReference<Throwable> problem=new AtomicReference<>();
   runOnMainSync(()->{try{verify();}catch(Throwable t){problem.set(t);}});
   if(problem.get()!=null)throw new Exception(problem.get());
   out.putString("stream","MUMBAI_NATIVE_GROWTH "+checks+" Android assertions passed\n");finish(Activity.RESULT_OK,out);
  }catch(Throwable t){out.putString("stream",android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,out);}
 }
}

package in.bharatempire.game;

import android.app.*;
import android.content.*;
import android.graphics.Bitmap;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.concurrent.atomic.AtomicReference;
import static in.bharatempire.game.CityTravelState.City.*;

public final class HyderabadBoardProbe extends Instrumentation {
    private MainActivity app;
    private CityTravelFileStore store;
    private int checks;
    interface Step { void run() throws Exception; }
    @Override public void onCreate(Bundle a){super.onCreate(a);start();}
    private void ok(boolean b,String label){if(!b)throw new AssertionError(label);checks++;}
    private void ui(Step f)throws Exception{
        AtomicReference<Throwable> e=new AtomicReference<>();
        runOnMainSync(()->{try{f.run();}catch(Throwable t){e.set(t);}});
        if(e.get()!=null)throw new Exception(e.get());
    }
    private View find(View v,String value,boolean desc){
        CharSequence s=desc?v.getContentDescription():v instanceof TextView?((TextView)v).getText():null;
        if(s!=null&&s.toString().startsWith(value))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){View m=find(g.getChildAt(i),value,desc);if(m!=null)return m;}
        }
        return null;
    }
    private void click(String value){
        View v=find(app.content,value,false);ok(v!=null&&v.getVisibility()==View.VISIBLE&&v.performClick(),"click "+value);
    }
    private void tap(float x,float y)throws Exception{
        waitForIdleSync();
        ui(()->{
            View v=find(app.content,"Hyderabad district. 17 business plots.",true);
            ok(v!=null&&v.getWidth()>0&&v.getHeight()>0,"painted board is laid out");
            float s=RegionalPlotGeometry.scale(v.getWidth(),v.getHeight());
            float px=RegionalPlotGeometry.left(v.getWidth(),s)+x*s,py=RegionalPlotGeometry.top(v.getHeight(),s)+y*s;
            long now=SystemClock.uptimeMillis();
            MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,px,py,0);
            MotionEvent up=MotionEvent.obtain(now,now+12,MotionEvent.ACTION_UP,px,py,0);
            try{ok(v.dispatchTouchEvent(down)&&v.dispatchTouchEvent(up),"native board touch");}
            finally{down.recycle();up.recycle();}
        });
    }
    private Bitmap captureBoard()throws Exception {
        AtomicReference<Bitmap> result=new AtomicReference<>();
        ui(()->{
            View board=find(app.content,"Hyderabad district. 17 business plots.",true);
            ok(board!=null&&board.getWidth()>0&&board.getHeight()>0,"native board capture has a layout");
            Bitmap bitmap=Bitmap.createBitmap(board.getWidth(),board.getHeight(),Bitmap.Config.ARGB_8888);
            board.draw(new android.graphics.Canvas(bitmap));
            result.set(bitmap);
        });
        return result.get();
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try{
            Context c=getTargetContext();
            ok(CityTravelPreview.CONNECTED&&c.getPackageName().equals("in.gullytycoon.game.qa.phase3travel"),"disposable connected QA package");
            MumbaiDistrict m=new MumbaiDistrict();m.clock=System.currentTimeMillis();m.funds=MumbaiDistrict.LIMIT;
            for(MumbaiDistrict.Shop shop:m.shops){shop.level=10;shop.licence=true;}
            ok(c.getSharedPreferences("mumbai_phase2_preview",0).edit().putString(MumbaiDistrict.RECORD,m.serialize()).commit(),"disposable Mumbai fixture");
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Hyderabad QA").putInt("tutStep",99).commit();
            MainActivity.introOn=false;CityView.animations=false;
            app=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            store=new CityTravelFileStore(app.getFilesDir(),true);
            ui(()->{
                app.openEmpire(0);click("Four-city travel lab");click("Visit Hyderabad");
                CityTravelFileStore.Snapshot s=store.snapshot();
                ok(s.state.active==HYDERABAD,"opened Hyderabad through connected travel");
                RegionalDistrict d=new RegionalDistrict(HYDERABAD,s.state.account(HYDERABAD).activeMillis);
                d.cash=1_000_000_000L;
                d.shops[0].level=1;
                ok(store.commitDistrict(s,d,s.state),"single early shop fixture persisted");
                app.regionalPlot=0;app.openEmpire(19);
                ok(find(app.content,"Level 1 / 10 · Out of supplies",false)!=null,"early shop stock copy preserved");
            });
            waitForIdleSync();SystemClock.sleep(350);
            Bitmap early=captureBoard();ok(early!=null,"early stage captured");
            try(java.io.OutputStream file=c.openFileOutput("hyderabad-stage-one-native.png",0)){
                ok(early.compress(Bitmap.CompressFormat.PNG,100,file),"early stage screenshot saved");
            }
            early.recycle();
            ui(()->{
                CityTravelFileStore.Snapshot s=store.snapshot();
                RegionalDistrict d=s.regions.get(HYDERABAD);
                // Only valid progression shapes: every later owned shop follows at least level 5.
                int[] levels={5,5,10};
                for(int i=0;i<levels.length;i++){d.shops[i].level=levels[i];d.shops[i].stock=i==0?0:RegionalDistrict.STOCK;}
                ok(store.commitDistrict(s,d,s.state),"later stage fixtures persisted with all predecessor gates");
                app.regionalPlot=0;app.openEmpire(19);
                ok(find(app.content,"Level 5 / 10 · Out of supplies",false)!=null,"warning on empty stock preserved");
            });
            waitForIdleSync();SystemClock.sleep(550);
            Bitmap screenshot=captureBoard();
            ok(screenshot!=null,"native screenshot captured");
            try(java.io.OutputStream file=c.openFileOutput("hyderabad-board-native.png",0)){
                ok(screenshot.compress(Bitmap.CompressFormat.PNG,100,file),"native screenshot saved");
            }
            screenshot.recycle();
            for(int i=0;i<17;i++){
                final int plot=i;
                tap(RegionalPlotGeometry.centerX(i),RegionalPlotGeometry.centerY(i));
                ui(()->ok(app.regionalPlot==plot,"tap selects original plot "+plot));
            }
            tap(160,228);ui(()->ok(app.regionalPlot==16,"lake is not a plot"));
            tap(260,235);ui(()->ok(app.regionalPlot==16,"landmark foreground is not a plot"));
            tap(RegionalPlotGeometry.centerX(0),RegionalPlotGeometry.centerY(0));
            ui(()->{
                click("Restock ·");
                ok(store.snapshot().regions.get(HYDERABAD).shops[0].stock>0,"ordinary restock committed");
                ok(find(app.content,"Level 5 / 10 · Out of supplies",false)==null,"warning cleared after restock");
            });
            out.putString("stream","\nHYDERABAD_BOARD passed "+checks+" checks\n");finish(Activity.RESULT_OK,out);
        }catch(Throwable t){out.putString("stream","\n"+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,out);}
    }
}

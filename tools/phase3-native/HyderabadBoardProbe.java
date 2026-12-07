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
            ok(!c.getSharedPreferences("mumbai_phase2_preview",0).contains(MumbaiDistrict.RECORD),"fresh QA installation");
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Hyderabad QA").putInt("tutStep",99).commit();
            MainActivity.introOn=false;CityView.animations=false;
            app=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            store=new CityTravelFileStore(app.getFilesDir(),true);
            ui(()->{
                app.openEmpire(0);click("Four-city travel lab");
                ok(find(app.content,"Visit Hyderabad",false)==null,"natural Mumbai Prestige gate stays locked");
                click("Prepare fresh Hyderabad test");
                ok(find(app.content,"Prepare fresh Hyderabad test",false)==null,"setup is not offered for a saved district");
                ok(!MumbaiDistrictScreen.prepareFreshHyderabadReview(app,System.currentTimeMillis()),"fixture cannot overwrite Mumbai progress");
                click("Visit Hyderabad");
                CityTravelFileStore.Snapshot s=store.snapshot();
                ok(s.state.active==HYDERABAD,"opened Hyderabad through connected travel");
                RegionalDistrict d=new RegionalDistrict(HYDERABAD,s.state.account(HYDERABAD).activeMillis);
                d.cash=1_000_000_000L;
                d.shops[0].level=1;
                ok(store.commitDistrict(s,d,s.state),"single early shop fixture persisted");
                app.regionalPlot=0;app.openEmpire(19);
                ok(find(app.content,"Level 1 / 10 · Out of supplies",false)!=null,"early shop stock copy preserved");
                ok(find(app.content,"Ask Munna · Text tips",false)!=null,"local text guidance entry exists");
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
                // Use the whole district at level 10 for a maximum-size fit and future-city scope fixture.
                for(int i=0;i<d.shops.length;i++){
                    d.shops[i].level=10;d.shops[i].stock=0;
                    if(i!=1)d.licensedMask|=1<<i; // Leave Vegetable Shop unlicensed in this fixture.
                }
                ok(store.commitDistrict(s,d,s.state),"full stage fixtures persisted with all predecessor gates");
                app.openEmpire(18);
                ok(find(app.content,"Visit Bengaluru",false)==null,"Bengaluru is not enterable in the Hyderabad combined test");
                ok(find(app.content,"Visit Delhi",false)==null,"Delhi is not enterable in the Hyderabad combined test");
                ok(find(app.content,"Not included in this Hyderabad test",false)!=null,"later cities identified as deferred");
                app.regionalPlot=0;app.openEmpire(19);
                ok(find(app.content,"Level 10 / 10 · Prestige · Out of supplies",false)!=null,"warning on empty stock preserved");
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
            tap(RegionalPlotGeometry.centerX(1),RegionalPlotGeometry.centerY(1));
            ui(()->{
                RegionalDistrict d=store.snapshot().regions.get(HYDERABAD);
                ok(d.licenseLocked(1),"unlicensed operating lock persisted");
                ok(find(app.content,"Level 10 / 10 · Prestige · Licence locked · no sales",false)!=null,"licence reason is visible");
                long cash=d.cash,price=d.licenseQuote(1);
                click("Buy QA licence ·");
                d=store.snapshot().regions.get(HYDERABAD);
                ok(!d.licenseLocked(1)&&d.cash==cash-price,"licence purchase charges once and releases only its lock");
                click("Hire all");
                d=store.snapshot().regions.get(HYDERABAD);
                ok(d.staffLevel(1,0)==1&&d.staffLevel(1,3)==1&&d.rate(1)>d.baseRate(1),"hire all adds local staff and rate");
                click("Upgrade all");
                d=store.snapshot().regions.get(HYDERABAD);
                ok(d.staffLevel(1,0)==2&&d.staffLevel(1,3)==2,"upgrade all persists capped role levels");
            });
            tap(RegionalPlotGeometry.centerX(0),RegionalPlotGeometry.centerY(0));
            ui(()->{
                CityTravelFileStore.Snapshot before=store.snapshot();
                long cash=before.regions.get(HYDERABAD).cash;
                click("Deposit ₹1,000");
                CityTravelFileStore.Snapshot deposited=store.snapshot();
                RegionalDistrict d=deposited.regions.get(HYDERABAD);
                ok(d.cash==cash-100_000&&d.savings==100_000,"local deposit committed in exact paise");
                ok(deposited.state.account(HYDERABAD).netWorth()==before.state.account(HYDERABAD).netWorth(),"no net worth created by bank transfer");
                ok(deposited.state.account(MUMBAI).cash==before.state.account(MUMBAI).cash,"Mumbai wallet unchanged");
                click("Withdraw ₹1,000");
                d=store.snapshot().regions.get(HYDERABAD);
                ok(d.cash==cash&&d.savings==0,"local withdrawal round trip");
                click("Close temporarily");
                ok(store.snapshot().regions.get(HYDERABAD).isClosed(0),"voluntary closure committed");
                ok(find(app.content,"Level 10 / 10 · Prestige · Closed · no sales",false)!=null,"closure shown and not confused with depletion");
                click("Reopen");
                ok(!store.snapshot().regions.get(HYDERABAD).isClosed(0),"reopen committed");
                click("Restock ·");
                ok(store.snapshot().regions.get(HYDERABAD).shops[0].stock>0,"ordinary restock committed");
                ok(find(app.content,"Level 10 / 10 · Prestige · Out of supplies",false)==null,"warning cleared after restock");
                click("Claim: Open your first Hyderabad business");
                RegionalDistrict local=store.snapshot().regions.get(HYDERABAD);
                ok(local.missions.claimed(0)&&local.missions.credits==1,"mission claim credits persisted exactly once");
                click("Hyderabad investments · QA");
                ok(find(app.content,"Pearl Basket",false)!=null,"local stock cards opened");
                click("Cryptocurrency");ok(find(app.content,"Tank Bund Token",false)!=null,"local crypto cards opened");
                click("Real estate");ok(find(app.content,"Deccan land parcel",false)!=null,"local property cards opened");
                click("Luxuries");ok(find(app.content,"Ruby roadster",false)!=null,"Prestige luxury desk opened");
                click("Back to Hyderabad businesses");
                click("Hyderabad loans and taxes · QA");
                ok(find(app.content,"Create practice bill",false)!=null,"manual QA tax flow is available");
                ok(find(app.content,"Borrow ·",false)!=null,"stocked operating shop can see the local loan quote");
                click("Back to Hyderabad businesses");
            });
            out.putString("stream","\nHYDERABAD_BOARD passed "+checks+" checks\n");finish(Activity.RESULT_OK,out);
        }catch(Throwable t){out.putString("stream","\n"+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,out);}
    }
}

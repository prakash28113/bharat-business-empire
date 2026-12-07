package in.bharatempire.game;
import android.app.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;
import java.io.*;import java.util.concurrent.atomic.AtomicReference;
import static in.bharatempire.game.CityTravelState.City.*;

public final class RegionalDistrictProbe extends Instrumentation {
    MainActivity app;CityTravelFileStore store;int checks;
    interface Step{void go()throws Exception;}
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    void ok(boolean v,String s){checks++;if(!v)throw new AssertionError(s);}
    void ui(Step f)throws Exception{AtomicReference<Throwable> err=new AtomicReference<>();runOnMainSync(()->{try{f.go();}catch(Throwable t){err.set(t);}});if(err.get()!=null)throw new Exception(err.get());}
    View match(View v,String t,boolean description){
        CharSequence s=description?v.getContentDescription():v instanceof TextView?((TextView)v).getText():null;
        if(s!=null&&s.toString().startsWith(t))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View child=match(g.getChildAt(i),t,description);if(child!=null)return child;}}
        return null;
    }
    void click(String label){View v=match(app.content,label,false);ok(v!=null&&v.getVisibility()==View.VISIBLE&&v.performClick(),"click "+label);}
    void completeFixture(){
        // Use ordinary domain actions, with a synthetic clock and QA funds to avoid hours of elapsed time.
        CityTravelFileStore.Snapshot s=store.snapshot();
        RegionalDistrict d=RegionalDistrict.decode(s.state.active,s.regions.get(s.state.active).encode());
        d.addQaFunds();
        for(int b=0;b<17;b++)while(d.shops[b].level<10){
            if(d.shops[b].target==0)ok(d.buy(b),"QA lifecycle "+s.state.active+" "+b);
            if(d.shops[b].target!=0)d.advance(d.shops[b].due);
        }
        CityTravelState live=s.state.tick(s.state.lastWallMillis+d.clock-s.state.account(s.state.active).activeMillis);
        ok(store.commitDistrict(s,d,live),"atomic city and dashboard update");
    }
    @Override public void onStart(){Bundle out=new Bundle();
      try{
        Context c=getTargetContext();
        ok(BuildConfig.MUMBAI_PHASE3_BUILD&&c.getPackageName().endsWith(".qa.phase3travel"),"isolated build");
        c.getSharedPreferences("bbe_profile",0).edit().putString("company","Regional QA").putInt("tutStep",99).commit();
        MainActivity.introOn=false;app=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        store=new CityTravelFileStore(app.getFilesDir());
        ui(()->{
            app.openEmpire(0);click("Four-city travel lab");click("Load Mumbai Prestige test fixture");click("Visit Hyderabad");
            ok(store.snapshot().regions.isEmpty(),"travel alone does not create funds");
            click("Open Hyderabad district");
            ok(match(app.content,"Hyderabad district schematic",true)!=null,"17-plot view");
            click("Build ·");
            CityTravelFileStore.Snapshot s=store.snapshot();
            ok(s.regions.get(HYDERABAD).shops[0].target==1,"Hyderabad contract queued");
            ok(s.state.account(HYDERABAD).cash==s.regions.get(HYDERABAD).cash,"save cash and dashboard reconcile");
            ok(s.state.account(MUMBAI).cash==1_000_000,"Mumbai QA account untouched");
            ok(s.regions.get(HYDERABAD).shops[0].due>s.regions.get(HYDERABAD).clock,"construction not granted early");
        });
        SystemClock.sleep(450);
        ui(()->{
            View board=match(app.content,"Hyderabad district schematic",true);
            ok(board.getWidth()>0&&board.getHeight()>0,"plot board laid out");
            float x=(56+98)*board.getWidth()/450f,y=37*board.getHeight()/265f;
            long t=SystemClock.uptimeMillis();
            MotionEvent d=MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,x,y,0), u=MotionEvent.obtain(t,t+30,MotionEvent.ACTION_UP,x,y,0);
            try{board.dispatchTouchEvent(d);board.dispatchTouchEvent(u);}finally{d.recycle();u.recycle();}
            ok(app.regionalPlot==1,"tap plot 2 selects Vegetable Shop");
            ok(match(app.content,"Requires previous shop at level 5",false)!=null,"later shop shows correct gate");
            CityTravelFileStore.Snapshot stale=store.snapshot();
            completeFixture();app.openEmpire(18);click("Visit Bengaluru");
            ok(store.snapshot().state.active==BENGALURU,"Bengaluru unlocked by Hyderabad’s 17 Prestige businesses");
            ok(!store.commitDistrict(stale,stale.regions.get(HYDERABAD),stale.state),"old district revision rejected");
            click("Open Bengaluru district");click("Build ·");completeFixture();app.openEmpire(18);click("Visit Delhi");
            ok(store.snapshot().state.active==DELHI,"Delhi unlocks in order");
            click("Open Delhi district");
            ok(match(app.content,"Chole Bhature Stall",false)!=null,"Delhi has its own catalogue");
            click("Build ·");
            CityTravelFileStore.Snapshot snapshot=store.snapshot();
            ok(snapshot.regions.size()==3&&snapshot.regions.get(HYDERABAD).prestige()==17&&snapshot.regions.get(BENGALURU).prestige()==17,"different cities survived reopening the atomic file");
            ok(snapshot.regions.get(DELHI).shops[0].target==1&&snapshot.state.account(DELHI).businesses==0,"Delhi owns only its pending build");
        });
        SystemClock.sleep(400);
        ui(()->{
            Bitmap image=Bitmap.createBitmap(app.root.getWidth(),app.root.getHeight(),Bitmap.Config.ARGB_8888);
            app.root.draw(new Canvas(image));try(FileOutputStream f=app.openFileOutput("regional-review.png",0)){ok(image.compress(Bitmap.CompressFormat.PNG,100,f),"native capture");}image.recycle();
        });
        out.putString("stream","REGIONAL_DISTRICT_LAB "+checks+" native assertions passed\n");finish(Activity.RESULT_OK,out);
      }catch(Throwable e){out.putString("stream",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,out);}
    }
}

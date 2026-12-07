package in.bharatempire.game;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import static in.bharatempire.game.CityTravelState.City.*;
import java.util.concurrent.atomic.AtomicReference;

public final class MumbaiTravelProbe extends Instrumentation {
    private MainActivity app;
    private CityTravelFileStore store;
    private String stage;
    private int checks;
    private interface Step { void run() throws Exception; }
    @Override public void onCreate(Bundle args){super.onCreate(args);stage=args.getString("stage","seed");start();}
    private void ok(boolean value,String label){if(!value)throw new AssertionError(label);checks++;}
    private void ui(Step f)throws Exception{
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{f.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw new Exception(error.get());
    }
    private View find(View v,String value,boolean description){
        CharSequence s=description?v.getContentDescription():v instanceof TextView?((TextView)v).getText():null;
        if(s!=null&&s.toString().startsWith(value))return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){View m=find(g.getChildAt(i),value,description);if(m!=null)return m;}
        }
        return null;
    }
    private void click(String value,boolean description){
        View v=find(app.content,value,description);
        ok(v!=null&&v.getVisibility()==View.VISIBLE&&v.performClick(),"click "+value);
    }
    private void click(String value){click(value,false);}
    private SharedPreferences fixture(Context c){return c.getSharedPreferences("native_travel_fixture",0);}
    private void seed(Context c){
        long now=System.currentTimeMillis();
        MumbaiDistrict m=new MumbaiDistrict();m.clock=now;
        m.funds=MumbaiDistrict.LIMIT;
        for(int i=0;i<17;i++){m.shops[i].licence=true;m.shops[i].level=i==16?9:10;}
        ok(m.buy(16,now),"existing final upgrade queued in disposable fixture");
        // Keep it pending even while a slow software emulator starts the app.
        m.shops[16].due=now+86_400_000;
        m.missions.credits=1;
        ok(c.getSharedPreferences("mumbai_phase2_preview",0).edit().putString(MumbaiDistrict.RECORD,m.serialize()).commit(),"seed district only");
        CityTravelFileStore legacy=new CityTravelFileStore(c.getFilesDir());
        ok(legacy.replaceIfUnchanged(legacy.read(),CityTravelState.start(now).withActiveAccount(7_000_000,0,0,17,17,0).encode()),"seed old synthetic lab record");
    }
    private void setup(Context c)throws Exception{
        ui(()->{
            app.openEmpire(0);click("Four-city travel lab");
            ok(find(app.content,"Load Mumbai Prestige test fixture",false)==null,"combined flow has no fixture unlock button");
            ok(find(app.content,"Visit Hyderabad",false)==null,"Hyderabad locked on ordinary 16 of 17 even with old 17 of 17 fixture");
            ok(store.snapshot().state.account(MUMBAI).prestige==16,"authoritative 16 of 17");
            click("Open Mumbai expansion");
            String last=MumbaiCatalogue.entries()[16].title;
            click(last+". Open expansion plot.",true);
            ok(find(app.content,"Use construction credit",false)!=null,"normal earned credit is available");
            click("Use construction credit");
            String earned=MumbaiDistrictScreen.committedProgress(app);
            MumbaiDistrict committed=MumbaiDistrict.read(earned);
            ok(committed!=null&&committed.shops[16].level==10&&committed.missions.credits==0,"ordinary credit completed Level 10 and saved Prestige");
            app.openEmpire(0);click("Four-city travel lab");
            ok(earned.equals(MumbaiDistrictScreen.committedProgress(app)),"travel menu did not rewrite source save");
            ok(store.snapshot().state.account(MUMBAI).cash==committed.wallet(),"dashboard reflects the Mumbai wallet");
            click("Visit Hyderabad");
            ok(store.snapshot().state.active==HYDERABAD&&store.snapshot().regions.isEmpty(),"switching city did not transfer or create cash");
            click("Open Hyderabad district");click("Build ·");
            CityTravelFileStore.Snapshot built=store.snapshot();
            RegionalDistrict d=built.regions.get(HYDERABAD);
            ok(d!=null&&d.shops[0].target==1&&d.shops[0].due>d.clock,"ordinary Hyderabad build remains queued");
            long cash=d.cash;
            app.openEmpire(18);click("Visit Mumbai");
            CityTravelFileStore.Snapshot left=store.snapshot();
            ok(left.state.active==MUMBAI,"returned to Mumbai");
            ok(left.state.account(HYDERABAD).cash==cash,"Hyderabad cash unchanged on return");
            ok(fixture(c).edit().putLong("frozen",left.state.account(HYDERABAD).activeMillis).putLong("regional",cash)
                    .putLong("mumbai",committed.wallet()).commit(),"store observations for second process");
        });
    }
    private void restart(Context c)throws Exception{
        ui(()->{
            SharedPreferences f=fixture(c);
            long frozen=f.getLong("frozen",-1);
            ok(frozen>=0,"first process left evidence");
            app.openEmpire(0);click("Four-city travel lab");
            CityTravelFileStore.Snapshot snap=store.snapshot();
            ok(snap.state.account(MUMBAI).prestige==17,"Prestige survives force-stop and restart");
            ok(snap.state.account(MUMBAI).cash==f.getLong("mumbai",-1),"Mumbai wallet persisted");
            ok(snap.regions.get(HYDERABAD).shops[0].target==1,"away construction persisted, not completed");
            ok(snap.state.tick(System.currentTimeMillis()).account(HYDERABAD).activeMillis==frozen,"away city timer stayed frozen across process death");
            long switchStart=SystemClock.elapsedRealtime();
            click("Visit Hyderabad");
            CityTravelFileStore.Snapshot back=store.snapshot();
            long live=back.state.account(HYDERABAD).activeMillis;
            ok(live>=frozen&&live-frozen<=SystemClock.elapsedRealtime()-switchStart+25,
               "return advances only during the UI transition");
            ok(back.regions.get(HYDERABAD).shops[0].target==1,"queued build not granted early on return");
            ok(back.state.account(HYDERABAD).cash==f.getLong("regional",-1),"Hyderabad wallet persisted independently");
            click("Open Hyderabad district");
        });
        SystemClock.sleep(1000);
        ui(()->{
            ok(app.getResources().getConfiguration().screenWidthDp==320,"320 dp phone width");
            ok(Math.abs(app.getResources().getConfiguration().fontScale-1.3f)<.01f,"1.3x font scale");
            for(String title:new String[]{"NET WORTH","Hyderabad district"}){
                View v=find(app.getWindow().getDecorView(),title,false);
                ok(v instanceof TextView,title+" found");
                android.text.Layout l=((TextView)v).getLayout();
                ok(l!=null&&l.getLineCount()>0&&l.getLineEnd(l.getLineCount()-1)==title.length(),title+" complete");
                for(int i=0;i<l.getLineCount();i++)ok(l.getEllipsisCount(i)==0&&l.getLineWidth(i)<=l.getWidth()+1,title+" within bounds");
            }
        });
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try{
            Context c=getTargetContext();
            ok(CityTravelPreview.CONNECTED&&c.getPackageName().equals("in.gullytycoon.game.qa.phase3travel"),"isolated connected QA package");
            if("seed".equals(stage))seed(c);
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Travel QA").putInt("tutStep",99).commit();
            MainActivity.introOn=false;CityView.animations=false;
            app=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            store=new CityTravelFileStore(app.getFilesDir(),true);
            if("seed".equals(stage))setup(c);else restart(c);
            out.putString("stream","\nCONNECTED_TRAVEL "+stage+" passed "+checks+" checks\n");finish(Activity.RESULT_OK,out);
        }catch(Throwable t){out.putString("stream","\n"+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,out);}
    }
}

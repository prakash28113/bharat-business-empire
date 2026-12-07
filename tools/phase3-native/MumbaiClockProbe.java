package in.bharatempire.game;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import static in.bharatempire.game.CityTravelState.City.*;
import java.util.concurrent.atomic.AtomicReference;

public final class MumbaiClockProbe extends Instrumentation {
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
    private SharedPreferences fixture(Context c){return c.getSharedPreferences("native_clock_fixture",0);}
    private void seed(Context c){
        long now=System.currentTimeMillis();
        MumbaiDistrict m=new MumbaiDistrict();m.clock=now;
        m.funds=MumbaiDistrict.LIMIT;
        for(int i=0;i<17;i++){m.shops[i].licence=true;m.shops[i].level=10;}
        m.shops[0].stock=MumbaiDistrict.STOCK;
        ok(m.investments.buy(m,MumbaiDistrictInvestments.PROPERTY),"fixture owns rentable property");
        ok(m.sampleBill(0,now),"fixture has pending tax");
        ok(c.getSharedPreferences("mumbai_phase2_preview",0).edit().putString(MumbaiDistrict.RECORD,m.serialize()).commit(),"seed disposable Mumbai assets");
    }
    private String raw(){return MumbaiDistrictScreen.committedProgress(app);}
    private void setup(Context c)throws Exception{
        ui(()->{
            app.openEmpire(0);click("Four-city travel lab");click("Visit Hyderabad");
            ok(store.snapshot().state.active==HYDERABAD,"departed Mumbai");
            MumbaiDistrict source=MumbaiDistrict.read(raw());
            ok(source!=null&&source.shops[0].stock>0&&source.investments.rentRate()>0,"stock and income still exist at departure");
            ok(fixture(c).edit().putString("before",raw()).commit(),"departure bytes recorded for new process");
        });
    }
    private void restart(Context c)throws Exception{
        final long[] arrived={0};
        final String before=fixture(c).getString("before",null);
        ui(()->{
            ok(before!=null&&before.equals(raw()),"inactive Mumbai save unchanged across force-stop");
            app.openEmpire(13);
            ok(find(app.content,"Return to Mumbai to manage this district.",false)!=null,"away Mumbai management blocked");
            ok(find(app.content,"Add sandbox test funds",false)==null,"no Mumbai transactions while away");
        });
        SystemClock.sleep(17_000);
        ui(()->{
            ok(before.equals(raw()),"inactive Mumbai save unchanged across heartbeat window");
            app.openEmpire(18);
            arrived[0]=SystemClock.elapsedRealtime();
            click("Visit Mumbai");
            ok(store.snapshot().state.active==MUMBAI,"returned to Mumbai");
            click("Open Mumbai expansion");
            ok(find(app.content,"17 reserved business plots",false)!=null,"Mumbai management restored");
        });
        SystemClock.sleep(2200);
        ui(()->{
            app.openEmpire(18);click("Visit Hyderabad");
            MumbaiDistrict original=MumbaiDistrict.read(before), live=MumbaiDistrict.read(raw());
            ok(live!=null&&original!=null,"both serializations parse");
            long delta=live.clock-original.clock;
            ok(delta>0&&delta<=SystemClock.elapsedRealtime()-arrived[0]+150,"only new active time reached Mumbai simulation");
            ok(live.shops[0].stock<original.shops[0].stock,"sales resume on return");
            ok(live.investments.rent>original.investments.rent,"rent resumes on return");
            ok(live.shops[0].tax==original.shops[0].tax&&live.shops[0].taxDue==original.shops[0].taxDue,"tax remains on the same virtual deadline");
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
            out.putString("stream","\nVIRTUAL_MUMBAI_CLOCK "+stage+" passed "+checks+" checks\n");finish(Activity.RESULT_OK,out);
        }catch(Throwable t){out.putString("stream","\n"+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,out);}
    }
}

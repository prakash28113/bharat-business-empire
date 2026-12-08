package in.bharatempire.game;
import android.app.*;
import android.content.*;
import android.os.*;
import android.graphics.Rect;
import android.view.*;
import android.widget.TextView;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

public final class MumbaiSaveReviewProbe extends Instrumentation {
    private MainActivity app;
    private int checks;
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    private void check(boolean result,String label){if(!result)throw new AssertionError(label);checks++;}
    private void ui(Runnable r) throws Throwable{
        AtomicReference<Throwable> fail=new AtomicReference<>();
        runOnMainSync(()->{try{r.run();}catch(Throwable t){fail.set(t);}});
        if(fail.get()!=null)throw fail.get();waitForIdleSync();
    }
    private View label(View t,String prefix,boolean description){
        CharSequence at=description?t.getContentDescription():t instanceof TextView?((TextView)t).getText():null;
        if(at!=null&&at.toString().startsWith(prefix)&&t.isShown())return t;
        if(t instanceof ViewGroup)for(int i=0;i<((ViewGroup)t).getChildCount();i++){
            View v=label(((ViewGroup)t).getChildAt(i),prefix,description);if(v!=null)return v;
        }
        return null;
    }
    private void fullyShown(View target,String label){
        Rect r=new Rect();
        check(target!=null&&target.getGlobalVisibleRect(r)&&r.width()==target.getWidth()&&r.height()==target.getHeight(),label);
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try{
            Context ctx=getTargetContext();
            check(ctx.getPackageName().equals("in.gullytycoon.game.qa.ownerreview24")&&BuildConfig.MUMBAI_PHASE2_BUILD&&Store.FAKE&&!CloudSave.available(),"disposable QA only");
            check(!new java.io.File(ctx.getFilesDir(),"empire_v2.save").exists(),"fresh QA install");
            verify(out);
        }catch(Throwable t){out.putString("stream","\n"+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,out);}
    }
    private void verify(Bundle out) throws Throwable{
        Context ctx=getTargetContext();long now=System.currentTimeMillis();
        SharedPreferences preferences=ctx.getSharedPreferences("mumbai_phase2_preview",0);
        check(!preferences.contains(MumbaiDistrict.RECORD),"district initially missing");
        Map<String,Object> legacy=new HashMap<>();
        legacy.put("cash",Double.doubleToLongBits(123456.78));legacy.put("b0",2);legacy.put("b1",1);
        legacy.put("suInit0",1);legacy.put("suInit1",1);legacy.put("su0",0L);legacy.put("su1",0L);
        legacy.put("skips",5);legacy.put("packTokens","qaReceipt1|");legacy.put("saved",now);legacy.put("market",now);legacy.put("rev",19L);
        SaveStore disk=new SaveStore(ctx);
        check(disk.save(legacy,now),"first persist legacy-only profile");
        Map<String,String> prior=disk.load(Collections.emptyMap(),now);
        check(!prior.containsKey(MumbaiProgressCapsule.KEY),"V3 stays legacy-only");
        MumbaiDistrict m=new MumbaiDistrict();
        check(m.license(0)&&m.buy(0,now-90000)&&m.completeQaTimer(0,now-90000),"prepare independently built district shop");
        check(m.setSalariedManager(0,true),"district manager fixture");
        m.advance(now-30000,true);check(m.close(0),"no synthetic earnings while checking restart");
        long expectedWallet=m.wallet(),expectedBonus=m.availableAwayBonus(),expectedDay=m.shops[0].managerProfitDay;
        double expectedProfit=m.shops[0].managerDailyProfit;
        Map<String,String> complete=new TreeMap<>(prior);
        complete.put(MumbaiProgressCapsule.KEY,MumbaiProgressCapsule.pack(m.serialize()));complete.put("rev","20");
        check(disk.save(CloudMerge.restored(prior,complete),now),"commit combined checkpoint through restore policy");
        check(!preferences.contains(MumbaiDistrict.RECORD),"fixture skips sidecar to exercise app recovery");
        ctx.getSharedPreferences("bbe_profile",0).edit().putString("company","Save Recovery QA").putInt("tutStep",99).putBoolean("reminders",false).commit();
        MainActivity.introOn=false;CityView.animations=false;
        app=(MainActivity)startActivitySync(new Intent(ctx,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        ui(()->{app.running=false;app.showTab(0);});
        ui(()->{
            check(!app.recoveryBlocked&&!app.preKirana(),"ready after restoring Chai and Kirana");
            check(app.owned[0]==2&&app.owned[1]==1,"legacy businesses survived");
            check(Math.abs(app.cash-123456.78)<.001,"exact legacy cash unchanged");
            check("qaReceipt1|".equals(app.packTokens),"legacy paid receipt survived");
            MumbaiDistrict imported=MumbaiDistrict.read(MumbaiDistrictScreen.committedProgress(app));
            check(imported!=null&&imported.wallet()==expectedWallet&&imported.availableAwayBonus()==expectedBonus,"both district wallet and optional bonus recovered");
            check(imported.shops[0].level==1&&imported.shops[0].salariedManager&&imported.shops[0].managerProfitDay==expectedDay&&imported.shops[0].managerDailyProfit==expectedProfit,"district level and per-shop manager profit recovered");
            check(app.snapshot().containsKey(MumbaiProgressCapsule.KEY),"next app save retains the district");
            View dock=app.content.findViewWithTag("firstSessionHustles");
            check(dock!=null,"post-Kirana dock present");
            View mapFrame=(View)app.cityView.getParent();
            check(mapFrame.getBottom()<=dock.getTop(),"dock is below and does not cover map");
            for(String k:new String[]{"Hustles","Earn","Missions","Shop"})fullyShown(label(dock,k,true),"visible Home shortcut "+k);
            fullyShown(label(app.getWindow().getDecorView(),"Cash ₹123,456.78",false),"exact spendable wallet is visible");
            check(imported.setSalariedManager(0,false),"make a newer local preference");
            String locallyPaused=imported.serialize();
            check(preferences.edit().putString(MumbaiDistrict.RECORD,locallyPaused).commit(),"save local checkpoint");
            check(MumbaiDistrictScreen.recoverEmptyDistrict(app,m.serialize()),"existing district retained");
            check(locallyPaused.equals(MumbaiDistrictScreen.committedProgress(app)),"backup cannot overwrite existing district");
            Map<String,String> onPhone=SaveCodec.normalize(app.snapshot(),now);
            Map<String,String> chosen=new TreeMap<>(onPhone);
            chosen.put(MumbaiProgressCapsule.KEY,MumbaiProgressCapsule.pack(m.serialize()));
            MumbaiProgressCapsule.RestoreChoice intent=new MumbaiProgressCapsule.RestoreChoice(onPhone,chosen);
            check(disk.save(CloudMerge.restored(onPhone,chosen,intent),now),"save explicitly selected district");
            app.load();
            check(m.serialize().equals(MumbaiDistrictScreen.committedProgress(app)),"exact selected district is loaded");
            check(locallyPaused.equals(preferences.getString("mumbai:district:before-restore",null)),"prior phone district remains available");
            check(!app.snapshot().containsKey(MumbaiProgressCapsule.APPLY_KEY),"successful restore consumes local marker");
        });
        out.putString("stream","\nMUMBAI_SAVE_REVIEW passed "+checks+" checks\n");finish(Activity.RESULT_OK,out);
    }
}

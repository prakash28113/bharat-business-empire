package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Runs only on a fresh offline emulator. No Play purchase, sign-in, or live player save. */
public final class AlphaSupplyProbe extends Instrumentation {
    private int checks;
    @Override public void onCreate(Bundle state){super.onCreate(state);start();}
    private void ok(boolean value,String label){if(!value)throw new AssertionError(label);checks++;}
    private void equal(double expected,double actual,String label){
        ok(Math.abs(expected-actual)<=Math.max(.02,Math.abs(expected)*1e-8),label+": "+actual+" != "+expected);
    }
    private void ui(Runnable task) throws Throwable {
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{task.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw error.get();
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try {
            Context context=getTargetContext();
            String pkg=context.getPackageName();
            ok("in.gullytycoon.game".equals(pkg)&&!Store.FAKE,"store flavor");
            Bundle flags=context.getPackageManager().getApplicationInfo(pkg,PackageManager.GET_META_DATA).metaData;
            String prefix=pkg+".flags.";
            ok(flags.getBoolean(prefix+"SUPPLY_TRIAL_BUILD",false),"supply marker");
            for(String flag:new String[]{"GATE_TEST_BUILD","MUMBAI_PHASE2_BUILD","MUMBAI_PHASE3_BUILD"})
                ok(flags.containsKey(prefix+flag)&&!flags.getBoolean(prefix+flag,true),"release marker "+flag);
            ok(!new File(context.getFilesDir(),"empire_v2.save").exists(),"no existing player save");
            ok(context.getSharedPreferences("bbe_profile",0).edit().putString("company","Supply QA").putInt("tutStep",99).commit(),"disposable profile");
            MainActivity.introOn=false; CityView.animations=false;
            MainActivity app=(MainActivity)startActivitySync(new Intent(context,MainActivity.class)
                .putExtra("supplyTrial",false).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{
                ok(app.supplyTrial(),"packaged opt-in works without a true launcher override");
                app.running=false;app.lastSaved=System.currentTimeMillis();
                Arrays.fill(app.properties,0);Arrays.fill(app.shares,0);Arrays.fill(app.simulation.building,0);
                ok(app.owned.length==12,"all twelve businesses");
                for(int i=0;i<app.owned.length;i++){
                    Arrays.fill(app.owned,0);app.owned[i]=1;app.supplies.load(Collections.emptyMap());
                    String label=GameContent.BUSINESS_NAMES[i];
                    double net=app.simulation.businessGross(i,GameContent.BUSINESS_RATE[i],1)
                        -app.simulation.businessCosts(i,GameContent.BUSINESS_RATE[i],1);
                    equal(net*BusinessSupplies.START_SECONDS*.30,app.advance(3600,true),label+" limited by stock while away");
                    equal(net*BusinessSupplies.START_SECONDS*.70,app.awaySaleBonus,label+" optional remainder");
                    equal(0,app.advance(60,false),label+" no empty-stock online sales");
                    equal(0,app.advance(3600,true),label+" no empty-stock offline sales");
                    equal(0,app.awaySaleBonus,label+" no empty-stock optional bonus");
                    equal(0,app.supplies.available(i,1),label+" no free refill");
                    double cost=app.supplies.refillPrice(i,app.supplies.refillCredits(i,1));
                    app.cash=cost*10+5;app.lastSaved=System.currentTimeMillis();
                    ok(app.buySupplies(i,cost),label+" successful refill");
                    equal(cost*9+5,app.cash,label+" exact debit");
                    equal(net*15,app.advance(15,false),label+" sales resumed");
                }
                Map<String,String> saved=new SaveStore(context).load(Collections.emptyMap(),System.currentTimeMillis());
                ok("1".equals(saved.get("suInit11")),"real Android save contains last refill");
                BusinessSupplies replay=new BusinessSupplies(); replay.load(saved);
                equal(BusinessSupplies.MAX_SECONDS,replay.available(11,1),"re-opened store reads full last refill");
            });
            result.putString("stream","\nALPHA_SUPPLY passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable error){
            result.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");finish(Activity.RESULT_CANCELED,result);
        }
    }
}

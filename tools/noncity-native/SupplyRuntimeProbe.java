package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Runs only in the isolated QA package with fake ads/store, no Play Games and a synthetic save. */
public final class SupplyRuntimeProbe extends Instrumentation {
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
    private boolean shows(View view,String value){
        if(view instanceof TextView && value.contentEquals(((TextView)view).getText()))return true;
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(shows(group.getChildAt(i),value))return true;
        }
        return false;
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try {
            Context context=getTargetContext();
            String pkg=context.getPackageName();
            ok("in.gullytycoon.game.qa.supply".equals(pkg)&&Store.FAKE&&Ads.TEST_MODE&&!CloudSave.available(),"isolated QA with fake services");
            Bundle flags=context.getPackageManager().getApplicationInfo(pkg,PackageManager.GET_META_DATA).metaData;
            String prefix="in.gullytycoon.game.flags.";
            ok(flags.getBoolean(prefix+"SUPPLY_TRIAL_BUILD",false),"supply marker");
            ok(flags.getBoolean(prefix+"GATE_TEST_BUILD",false),"QA marker");
            for(String flag:new String[]{"MUMBAI_PHASE2_BUILD","MUMBAI_PHASE3_BUILD"})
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
                    SaveStore.testFailSave=true;
                    try{ok(!app.buySupplies(i,cost),label+" failed save rejects refill");}
                    finally{SaveStore.testFailSave=false;}
                    equal(cost*10+5,app.cash,label+" failed save does not debit");
                    equal(0,app.supplies.available(i,1),label+" failed save does not add stock");
                    ok(app.buySupplies(i,cost),label+" successful refill");
                    equal(cost*9+5,app.cash,label+" exact debit");
                    equal(net*15,app.advance(15,false),label+" sales resumed");
                }
                Map<String,String> saved=new SaveStore(context).load(Collections.emptyMap(),System.currentTimeMillis());
                ok("1".equals(saved.get("suInit11")),"real Android save contains last refill");
                BusinessSupplies replay=new BusinessSupplies(); replay.load(saved);
                equal(BusinessSupplies.MAX_SECONDS,replay.available(11,1),"re-opened app reads full last refill");

                Arrays.fill(app.owned,0);app.owned[0]=1;app.supplies.load(Collections.emptyMap());
                double baseNet=app.simulation.businessGross(0,GameContent.BUSINESS_RATE[0],1)
                    -app.simulation.businessCosts(0,GameContent.BUSINESS_RATE[0],1);
                app.cash=1000; // Keep reward assertions sensitive to even small cash differences.
                double before=app.cash;
                double credited=app.settleAwayOffer(300);
                equal(baseNet*300*.30,credited,"settled automatic 30%");
                equal(before+credited,app.cash,"automatic amount actually credited");
                double optional=app.awaySaleBonus;
                equal(baseNet*300*.70,optional,"settled optional 70%");
                ok(!app.adFree(),"test uses the fake rewarded-ad callback");
                Ads.available=true;
                int originalAds=Ads.shown;
                app.doubleAway();
                equal(before+credited+optional,app.cash,"reward fills exactly the remainder");
                app.doubleAway();
                equal(before+credited+optional,app.cash,"repeat claim has no effect");
                ok(Ads.shown==originalAds+1,"reward callback shown once");

                app.supplies.consume(0,1,3600);
                for(ShellLanguage.Language language: ShellLanguage.Language.values()){
                    ok(app.playerPrefs().edit().putString("revamp_display_language",language.id).commit(),"synthetic selection "+language.id);
                    app.supplyPopup(0);
                    android.app.Dialog sheet=app.supplyPopupShown;
                    ok(sheet!=null&&sheet.isShowing(),"supply popup opens "+language.id);
                    View window=sheet.getWindow().getDecorView();
                    ok(shows(window,ShellLanguage.Key.SUPPLY_EMPTY.in(language)),"localized empty stock "+language.id);
                    ok(shows(window,ShellLanguage.Key.SUPPLY_INPUT_0.in(language)),"localized Chai ingredients "+language.id);
                    sheet.dismiss();
                }
            });
            result.putString("stream","\nQA_SUPPLY_RUNTIME passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable error){
            result.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");finish(Activity.RESULT_CANCELED,result);
        }
    }
}

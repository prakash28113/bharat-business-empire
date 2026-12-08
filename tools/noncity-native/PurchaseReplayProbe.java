package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicReference;

/** Offline synthetic receipt exercise using the exact app grant route and atomic Android save. */
public final class PurchaseReplayProbe extends Instrumentation {
    private int checks;
    @Override public void onCreate(Bundle state){super.onCreate(state);start();}
    private void ok(boolean value,String name){if(!value)throw new AssertionError(name);checks++;}
    private void ui(Runnable action) throws Exception {
        AtomicReference<Throwable> failure=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable error){failure.set(error);}});
        if(failure.get()!=null)throw new Exception(failure.get());
    }
    private MainActivity launch(Context app){
        return (MainActivity)startActivitySync(new Intent(app,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context target=getTargetContext();
            ok("in.gullytycoon.game.qa.phase3travel".equals(target.getPackageName())&&Store.FAKE,"isolated fake store");
            target.getSharedPreferences("bbe_profile",0).edit().putString("company","Receipt QA").putInt("tutStep",99).commit();
            CityView.animations=false;MainActivity.introOn=false;
            MainActivity original=launch(target);
            String first="qa:receipt/one+opaque",second="qa:receipt/two+pend";
            final int before=original.simulation.skips;
            ui(()->{
                original.grantPack(Shop.SKIPS,first);
                ok(original.simulation.skips==before+5&&original.tokenSeen(first),"first durable pack grants exactly five");
                original.grantPack(Shop.SKIPS,first);
                ok(original.simulation.skips==before+5,"duplicate callback does not regrant");
                SaveStore.testFailSave=true;
                try {original.grantPack(Shop.SKIPS,second);} finally {SaveStore.testFailSave=false;}
                ok(original.simulation.skips==before+5&&!original.tokenSeen(second),"failed save rolls back skips and receipt");
                java.util.Map<String,String> disk=new SaveStore(target).load(Collections.emptyMap(),System.currentTimeMillis());
                ok(Integer.toString(before+5).equals(disk.get("skips")),"five skips persisted");
                ok(PurchaseTokens.seen(disk.get("packTokens"),first)&&!PurchaseTokens.seen(disk.get("packTokens"),second),"only the first receipt committed");
                original.finish();
            });
            waitForIdleSync();
            MainActivity reopened=launch(target);
            ui(()->{
                ok(reopened.simulation.skips==before+5,"five skips intact after activity restart");
                reopened.grantPack(Shop.SKIPS,first);
                ok(reopened.simulation.skips==before+5,"persisted replay cannot double grant");
                reopened.grantPack(Shop.SKIPS,second);
                ok(reopened.simulation.skips==before+10&&reopened.tokenSeen(second),"retry commits exactly five after storage recovers");
            });
            result.putString("stream","\nPURCHASE_REPLAY passed "+checks+" checks\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable error){
            SaveStore.testFailSave=false;
            result.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}

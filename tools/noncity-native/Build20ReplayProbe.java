package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.os.Bundle;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Replays the synthetic original-build fixture through real Android AtomicFile, without live Play access. */
public final class Build20ReplayProbe extends Instrumentation {
    private int checks;
    @Override public void onCreate(Bundle state){super.onCreate(state);start();}
    private void ok(boolean value,String what){if(!value)throw new AssertionError(what);checks++;}
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context app=getTargetContext();
            ok("in.gullytycoon.game.qa.phase3travel".equals(app.getPackageName())&&Store.FAKE,"isolated offline QA app");
            File destination=new File(app.getFilesDir(),"empire_v2.save");
            ok(!destination.exists(),"refuse to replace existing progress");
            try(InputStream input=getContext().getAssets().open("build20-profile-v3.save"); FileOutputStream out=new FileOutputStream(destination)){
                byte[] b=new byte[4096];int n;while((n=input.read(b))!=-1)out.write(b,0,n);
            }
            long now=1790000005000L;
            SaveStore actual=new SaveStore(app);
            Map<String,String> first=actual.load(Collections.emptyMap(),now);
            ok(CloudMerge.cash(first)==84250.75,"raw original cash");
            ok("7".equals(first.get("founderShares"))&&"2".equals(first.get("prestige")),"prestige and shares");
            ok("8".equals(first.get("skips"))&&PurchaseTokens.seen(first.get("packTokens"),"fixture-old-receipt.B"),"skips and old receipt");
            for(int i=0;i<Simulation.BUSINESSES;i++)ok(Integer.toString(i+1).equals(first.get("b"+i)),"same stable business slot "+i);
            ok(actual.save(first,now),"Android AtomicFile commit succeeded");
            ok(first.equals(new SaveStore(app).load(Collections.emptyMap(),now)),"new SaveStore instance reads identical state");
            Map<String,String> missing=new HashMap<>(first);
            missing.put("packTokens",PurchaseTokens.append("","fixture-old-receipt.A"));
            boolean rejected=false;
            try{CloudMerge.restored(first,missing);}catch(IllegalArgumentException expected){rejected=true;}
            ok(rejected&&first.equals(actual.load(Collections.emptyMap(),now)),"cloud copy without a receipt never replaces working file");
            result.putString("stream","\nBUILD20_REPLAY passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable error){
            result.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");finish(Activity.RESULT_CANCELED,result);
        }
    }
}

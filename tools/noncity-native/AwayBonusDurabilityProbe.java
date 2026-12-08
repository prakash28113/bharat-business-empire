package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Fake reward and forced storage failure on the isolated offline QA variant. */
public final class AwayBonusDurabilityProbe extends Instrumentation {
    private MainActivity a;
    private int checks;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private void ok(boolean test,String why){if(!test)throw new AssertionError(why);checks++;}
    private void ui(Runnable work) throws Throwable {
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{work.run();}catch(Throwable ex){error.set(ex);}});
        if(error.get()!=null)throw error.get();
        waitForIdleSync();
    }
    private TextView find(View node,String text){
        if(node instanceof TextView){TextView t=(TextView)node;if(t.isShown()&&t.getText().toString().startsWith(text))return t;}
        if(node instanceof ViewGroup){ViewGroup group=(ViewGroup)node;for(int i=0;i<group.getChildCount();i++){TextView result=find(group.getChildAt(i),text);if(result!=null)return result;}}
        return null;
    }
    private void action(String text){
        TextView t=find(a.content,text);
        ok(t!=null&&t.isClickable(),"Visible action "+text);
        ok(t.performClick(),"Tap "+text);
    }
    private Map<String,String> restored(){return new SaveStore(getTargetContext()).load(Collections.emptyMap(),System.currentTimeMillis());}
    private double bits(Map<String,String> value,String k){return Double.longBitsToDouble(Long.parseLong(value.get(k)));}
    private void same(double actual,double expected,String detail){ok(Math.abs(actual-expected)<.00001,detail);}
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            ok("in.gullytycoon.game.qa.playtestfixes".equals(c.getPackageName())&&Store.FAKE&&!CloudSave.available(),"Isolated fake services");
            ok(c.checkSelfPermission(android.Manifest.permission.INTERNET)!=android.content.pm.PackageManager.PERMISSION_GRANTED,"No network");
            ok(!new File(c.getFilesDir(),"empire_v2.save").exists(),"Disposable save");
            MainActivity.introOn=false;CityView.animations=false;
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Bonus QA").putInt("tutStep",99).putInt("nbhSeen",10).commit();
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            final double[] values=new double[3];
            final int[] ads=new int[1];
            ui(()->{
                ok(a.supplyTrial(),"Stock-gated economy active");
                a.running=false;Arrays.fill(a.owned,0);a.owned[0]=1;a.owned[1]=1;
                a.cash=20_000;a.simulation.runEarned=410;
                Map<String,String> stock=new HashMap<>();
                for(int j=0;j<2;j++){stock.put("suInit"+j,"1");stock.put("su"+j,Long.toString(Double.doubleToLongBits(1700)));}
                a.supplies.load(stock);long now=System.currentTimeMillis();
                a.lastSaved=now-600_000L;a.settleAwayOffer(600,now);a.save();a.showTab(0);
                values[0]=a.cash;values[1]=a.simulation.runEarned;values[2]=a.awaySaleBonus;
                ok(values[2]>=1,"Actual stocked offer earned for 600 seconds");
                same(bits(restored(),"cash"),values[0],"Automatic earnings already saved");
                ads[0]=Ads.shown;
                SaveStore.testFailSave=true;
                try{
                    action("Watch ad for");
                    same(a.cash,values[0],"Failed save leaves wallet unchanged");
                    same(a.simulation.runEarned,values[1],"Failed save leaves run earnings unchanged");
                    same(bits(restored(),"cash"),values[0],"Failed write preserves disk wallet");
                    ok(Ads.shown==ads[0]+1,"One fake optional ad");
                    action("Save earned bonus");
                    ok(Ads.shown==ads[0]+1,"Failed retry does not start another ad");
                    same(a.cash,values[0],"Repeated failure cannot grant");
                }finally{SaveStore.testFailSave=false;}
            });
            ui(()->{Ads.available=false;a.showTab(0);});
            ui(()->{
                TextView retry=find(a.content,"Save earned bonus");
                ok(retry!=null&&retry.getHeight()>=a.dp(48),"Retry remains available without an ad");
                action("Save earned bonus");
                same(a.cash,values[0]+values[2],"Exact game cash paid after save");
                same(a.simulation.runEarned,values[1]+values[2],"Exact run earnings credited");
                Map<String,String> saved=restored();
                same(bits(saved,"cash"),a.cash,"Wallet reload sees committed reward");
                same(bits(saved,"runEarned"),a.simulation.runEarned,"Saved snapshot contains matched run earnings");
                ok(Ads.shown==ads[0]+1,"No second ad after repair");
                a.doubleAway();
                same(a.cash,values[0]+values[2],"No double claim from the same offer");
                ok(find(a.content,"Save earned bonus")==null,"Saved retry control is removed");
            });
            result.putString("stream","\nGULLY_AWAY_BONUS_DURABILITY passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable error){
            result.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");finish(Activity.RESULT_CANCELED,result);
        }finally{SaveStore.testFailSave=false;Ads.available=true;}
    }
}

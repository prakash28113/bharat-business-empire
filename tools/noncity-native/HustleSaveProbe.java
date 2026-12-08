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
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Actual isolated Android Hustles menu and save transactions. */
public final class HustleSaveProbe extends Instrumentation {
    private MainActivity a;
    private int checks;
    @Override public void onCreate(Bundle state){super.onCreate(state);start();}
    private void ok(boolean pass,String label){if(!pass)throw new AssertionError(label);checks++;}
    private void same(double x,double y,String label){ok(Math.abs(x-y)<.00001,label);}
    private void ui(Runnable r) throws Throwable {
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{r.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw error.get();
        waitForIdleSync();
    }
    private TextView find(View root,String prefix){
        if(root instanceof TextView){TextView t=(TextView)root;if(t.isShown()&&t.getText().toString().startsWith(prefix))return t;}
        if(root instanceof ViewGroup){ViewGroup g=(ViewGroup)root;for(int i=0;i<g.getChildCount();i++){TextView t=find(g.getChildAt(i),prefix);if(t!=null)return t;}}
        return null;
    }
    private void tap(String prefix){TextView t=find(a.content,prefix);ok(t!=null&&t.isClickable(),"Visible "+prefix+" action");ok(t.performClick(),"Tap "+prefix);}
    private void onBoard(){ok(a.selectedTab==4&&a.empireView==12,"Stays on Menu Hustles");}
    private Map<String,String> disk(){return new SaveStore(getTargetContext()).load(Collections.emptyMap(),System.currentTimeMillis());}
    private double read(Map<String,String> saved,String key){return Double.longBitsToDouble(Long.parseLong(saved.get(key)));}
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            ok("in.gullytycoon.game.qa.playtestfixes".equals(c.getPackageName())&&Store.FAKE&&!CloudSave.available(),"Isolated offline app");
            ok(c.checkSelfPermission(android.Manifest.permission.INTERNET)!=android.content.pm.PackageManager.PERMISSION_GRANTED,"No Internet");
            ok(!new File(c.getFilesDir(),"empire_v2.save").exists(),"Fresh save only");
            MainActivity.introOn=false;CityView.animations=false;
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Hustle QA").putInt("tutStep",99).putInt("nbhSeen",10).commit();
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            final double[] v=new double[3];
            ui(()->{
                a.running=false;Arrays.fill(a.owned,0);a.owned[0]=1;a.owned[1]=1;
                a.cash=2500;a.xp=50;a.simulation.runEarned=100;
                Hustle h=a.simulation.hustle;
                for(int k=0;k<Hustle.MAX_SLOTS;k++)h.clear(k);
                h.done=0;h.reputation=0;h.biz[0]=0;h.job[0]=0;h.minutes[0]=2;
                h.payout[0]=150;h.cost[0]=30;h.offeredAt[0]=System.currentTimeMillis();
                a.openEmpire(12);a.save();
            });
            ui(()->{
                Hustle h=a.simulation.hustle;
                onBoard();SaveStore.testFailSave=true;
                try{
                    tap("Start ₹");
                    ok(h.hasOffer(0)&&!h.active(0),"Failed start leaves the same offer");
                    same(a.cash,2500,"No charge for failed start");
                    same(read(disk(),"cash"),2500,"Failed start leaves disk unchanged");
                    onBoard();
                    tap("Skip");
                    ok(h.hasOffer(0)&&h.payout[0]==150,"Failed skip cannot delete offer");
                    onBoard();
                }finally{SaveStore.testFailSave=false;}
                tap("Start ₹");
                ok(h.active(0),"Successful start starts the order once");onBoard();
                same(a.cash,2470,"Exact start price charged");
                Map<String,String> s=disk();same(read(s,"cash"),2470,"Start disk balance");
                ok(Long.parseLong(s.get("hus0"))==h.startedAt[0],"Running timer saved in same transaction");
                h.startedAt[0]=System.currentTimeMillis()-121000;
                a.save();a.openEmpire(12);
            });
            ui(()->{
                Hustle h=a.simulation.hustle;
                v[0]=a.cash;v[1]=a.simulation.runEarned;v[2]=a.xp;
                SaveStore.testFailSave=true;
                try{
                    tap("Collect ₹");
                    ok(h.ready(0,System.currentTimeMillis())&&h.done==0&&h.reputation==0,"Failed collection remains ready with no reputation change");
                    same(a.cash,v[0],"Failed collection leaves wallet");
                    same(a.simulation.runEarned,v[1],"Failed collection leaves run earnings");
                    same(a.xp,v[2],"Failed collection leaves XP");
                    ok(Long.parseLong(disk().get("hus0"))==h.startedAt[0],"Failed collection leaves running order on disk");
                    onBoard();
                }finally{SaveStore.testFailSave=false;}
                tap("Collect ₹");
                ok(h.done==1&&!h.active(0),"Paid job removed from active board exactly once");
                ok(a.cash>v[0],"Successful collection pays");same(a.cash-v[0],a.simulation.runEarned-v[1],"Matched run earnings");
                same(a.xp,v[2]+15,"One XP grant");
                Map<String,String> s=disk();same(read(s,"cash"),a.cash,"Reload uses paid balance");
                same(read(s,"runEarned"),a.simulation.runEarned,"Reload uses matched run earnings");
                ok("1".equals(s.get("huDone"))&&"0".equals(s.get("hus0")),"Cleared order and cash written together");
                double cash=a.cash;a.collectHustle(0);same(a.cash,cash,"No collection replay");onBoard();
                tap("Skip");same(a.cash,cash,"Successful skip remains free");onBoard();
            });
            result.putString("stream","\nGULLY_HUSTLE_SAVE passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable t){result.putString("stream","\n"+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,result);}
        finally{SaveStore.testFailSave=false;}
    }
}

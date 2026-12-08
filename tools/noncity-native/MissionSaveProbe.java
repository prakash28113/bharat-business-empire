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

public final class MissionSaveProbe extends Instrumentation {
    private MainActivity a;
    private int checks;
    @Override public void onCreate(Bundle state){super.onCreate(state);start();}
    private void ok(boolean pass,String label){if(!pass)throw new AssertionError(label);checks++;}
    private void eq(double got,double want,String label){ok(Math.abs(got-want)<.00001,label+" expected "+want+" got "+got);}
    private void ui(Runnable action) throws Throwable{
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw error.get();
        waitForIdleSync();
    }
    private View tile(View root,String desc){
        if(root.getContentDescription()!=null&&root.getContentDescription().toString().equals(desc))return root;
        if(root instanceof ViewGroup){ViewGroup g=(ViewGroup)root;for(int i=0;i<g.getChildCount();i++){View found=tile(g.getChildAt(i),desc);if(found!=null)return found;}}
        return null;
    }
    private View claim(View root){
        if(root==null)return null;
        if(root instanceof TextView&&root.isClickable()&&((TextView)root).getText().toString().startsWith("CLAIM "))return root;
        if(root instanceof ViewGroup){ViewGroup g=(ViewGroup)root;for(int i=0;i<g.getChildCount();i++){View found=claim(g.getChildAt(i));if(found!=null)return found;}}
        return null;
    }
    private Map<String,String> disk(){return new SaveStore(getTargetContext()).load(Collections.emptyMap(),System.currentTimeMillis());}
    private void onMissions(){ok(a.selectedTab==4&&a.empireView==3,"Missions remains open");}
    private void readSave(int mask,double cash,double xp){
        Map<String,String> s=disk();
        ok(Integer.toString(mask).equals(s.get("missionMask")),"Expected persisted mission mask");
        ok(Integer.toString(a.utcDay()).equals(s.get("missionDay")),"Expected persisted UTC mission day");
        eq(Simulation.bits(s,"cash"),cash,"Saved cash");eq(Simulation.bits(s,"xp"),xp,"Saved XP");
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            ok("in.gullytycoon.game.qa.playtestfixes".equals(c.getPackageName())&&Store.FAKE&&!CloudSave.available(),"Isolated offline app");
            ok(c.checkSelfPermission(android.Manifest.permission.INTERNET)!=android.content.pm.PackageManager.PERMISSION_GRANTED,"No Internet");
            ok(!new File(c.getFilesDir(),"empire_v2.save").exists(),"Fresh save only");
            MainActivity.introOn=false;CityView.animations=false;
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Mission QA").putInt("tutStep",99).putInt("nbhSeen",10).commit();
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            final double[] quote=new double[1];
            ui(()->{
                a.running=false;
                Arrays.fill(a.owned,0);a.owned[0]=3;a.owned[1]=2;
                a.cash=11000;a.xp=72;
                a.simulation.missionDay=a.utcDay();a.simulation.missionMask=2; // prior mission remains collected
                a.openEmpire(3);a.save();quote[0]=a.missionReward();
            });
            ui(()->{
                String name="Own five businesses";
                View original=claim(tile(a.content,name+", ready to claim"));
                ok(original!=null&&original.isShown(),"Actual first mission button shown");
                ok(tile(a.content,"Have ₹10,000 in cash, ready to claim")!=null,"Cash goal matches what gameplay checks");
                onMissions(); readSave(2,11000,72);
                SaveStore.testFailSave=true;
                try{
                    ok(original.performClick(),"Tap visible claim during forced write failure");
                    ok(original.performClick(),"Repeat failed tap");
                    eq(a.cash,11000,"No credit on failure");
                    eq(a.xp,72,"No XP on failure");
                    ok(a.simulation.missionMask==2,"Other mission retained, first still ready");
                    ok(claim(tile(a.content,name+", ready to claim"))==original,"Same action available for retry");
                    readSave(2,11000,72);
                    onMissions();
                }finally{SaveStore.testFailSave=false;}
                ok(original.performClick(),"Retry mission claim");
                eq(a.cash,11000+quote[0],"Exactly one quoted reward");
                eq(a.xp,122,"Exactly 50 XP added");
                ok(a.simulation.missionMask==3,"First bit set, prior bit retained");
                readSave(3,a.cash,122);
                ok(tile(a.content,name+", collected")!=null,"Real card marks reward collected");
                onMissions();
                original.performClick();
                eq(a.cash,11000+quote[0],"Stale first button cannot replay reward");
                eq(a.xp,122,"Stale first button cannot replay XP");
                View third=claim(tile(a.content,"Have ₹10,000 in cash, ready to claim"));
                ok(third!=null,"Second actionable mission renders");
                a.cash=9400;
                third.performClick();
                eq(a.cash,9400,"Old view cannot claim after cash falls below goal");
                ok(a.simulation.missionMask==3,"Cash-goal bit remains untouched");
                a.cash=11000+quote[0];
                ok(!a.claimDailyMission(2,a.utcDay()-1,"Stale"),"Yesterday's click cannot claim today's mission");
                ok(a.simulation.missionMask==3,"Date-stale callback cannot change mask");
                readSave(3,a.cash,122);
                onMissions();
            });
            result.putString("stream","\nGULLY_MISSION_SAVE passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable err){result.putString("stream","\n"+android.util.Log.getStackTraceString(err)+"\n");finish(Activity.RESULT_CANCELED,result);}
        finally{SaveStore.testFailSave=false;}
    }
}

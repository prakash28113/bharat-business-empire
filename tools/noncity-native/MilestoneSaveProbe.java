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

public final class MilestoneSaveProbe extends Instrumentation {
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
        ok(Integer.toString(mask).equals(s.get("rewardMask")),"Expected persisted Milestone mask");
        ok("1".equals(s.get("missionMask")),"Daily mission state was not modified");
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
            ui(()->{
                a.running=false;Arrays.fill(a.owned,0);a.owned[0]=1;
                Arrays.fill(a.shares,0);a.shares[0]=25;
                a.cash=6000;a.xp=72;a.rewardMask=2;
                a.simulation.missionDay=a.utcDay();a.simulation.missionMask=1;
                a.openEmpire(3);a.save();
            });
            ui(()->{
                String name="First Entrepreneur";
                View original=claim(tile(a.content,name+", ready to claim"));
                ok(original!=null&&original.isShown(),"Actual first milestone button shown");
                onMissions();readSave(2,6000,72);
                SaveStore.testFailSave=true;
                try{
                    ok(original.performClick(),"Tap visible claim during forced write failure");
                    ok(original.performClick(),"Repeat failed tap");
                    eq(a.cash,6000,"No credit on failure");eq(a.xp,72,"No XP on failure");
                    ok(a.rewardMask==2,"Existing milestone bit retained");
                    ok(claim(tile(a.content,name+", ready to claim"))==original,"Same action available for retry");
                    readSave(2,6000,72);onMissions();
                }finally{SaveStore.testFailSave=false;}
                ok(original.performClick(),"Retry milestone claim");
                eq(a.cash,6200,"Exactly 200 game cash");eq(a.xp,147,"Exactly 75 XP");
                ok(a.rewardMask==3,"First bit set, prior bit retained");
                readSave(3,6200,147);
                ok(tile(a.content,name+", claimed")!=null,"Real card marks reward claimed");
                original.performClick();
                eq(a.cash,6200,"Detached first button cannot replay reward");
                eq(a.xp,147,"Detached first button cannot replay XP");
                View third=claim(tile(a.content,"Rising Investor, ready to claim"));
                ok(third!=null,"Rising Investor eligible while holding 25 shares");
                a.shares[0]=24;
                third.performClick();
                eq(a.cash,6200,"Stale card cannot claim after selling qualifying shares");
                readSave(3,6200,147);
                a.shares[0]=25;
                ok(third.performClick(),"Direct retry after re-qualifying");
                eq(a.cash,9200,"Exactly 3,000 stock milestone reward");
                eq(a.xp,222,"Second grant carries only its 75 XP");
                ok(a.rewardMask==7,"Separate milestone bits retained");
                readSave(7,9200,222);
                onMissions();
            });
            result.putString("stream","\nGULLY_MILESTONE_SAVE passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable err){result.putString("stream","\n"+android.util.Log.getStackTraceString(err)+"\n");finish(Activity.RESULT_CANCELED,result);}
        finally{SaveStore.testFailSave=false;}
    }
}

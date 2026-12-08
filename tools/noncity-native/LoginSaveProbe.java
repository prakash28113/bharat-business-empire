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

public final class LoginSaveProbe extends Instrumentation {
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
    private View claim(View root,String label){
        if(root==null)return null;
        if(root instanceof TextView&&root.isClickable()&&((TextView)root).getText().toString().equals(label))return root;
        if(root instanceof ViewGroup){ViewGroup g=(ViewGroup)root;for(int i=0;i<g.getChildCount();i++){View found=claim(g.getChildAt(i),label);if(found!=null)return found;}}
        return null;
    }
    private Map<String,String> disk(){return new SaveStore(getTargetContext()).load(Collections.emptyMap(),System.currentTimeMillis());}
    private void readSave(int day,int streak,double cash,double xp){
        Map<String,String> s=disk();
        ok(Integer.toString(day).equals(s.get("dailyClaimDay")),"Saved login day");
        ok(Integer.toString(streak).equals(s.get("dailyStreak")),"Saved login streak");
        eq(Simulation.bits(s,"cash"),cash,"Saved cash");
        eq(Simulation.bits(s,"xp"),xp,"Saved XP");
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            ok("in.gullytycoon.game.qa.playtestfixes".equals(c.getPackageName())&&Store.FAKE&&!CloudSave.available(),"Isolated offline app");
            ok(c.checkSelfPermission(android.Manifest.permission.INTERNET)!=android.content.pm.PackageManager.PERMISSION_GRANTED,"No Internet");
            ok(!new File(c.getFilesDir(),"empire_v2.save").exists(),"Fresh save only");
            MainActivity.introOn=false;CityView.animations=false;
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Login QA").putInt("tutStep",99).putInt("nbhSeen",10).commit();
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{
                a.running=false;Arrays.fill(a.owned,0);a.owned[0]=1;a.owned[1]=1;
                int today=a.utcDay();
                a.cash=6000;a.xp=72;a.dailyClaimDay=today-1;a.dailyStreak=0;
                a.playerPrefs().edit().putInt("streak",3).putLong("streakDay",today-1).commit();
                ok(a.streakDay(today)==4,"Matching prior save migrates the ongoing streak");
                a.save();readSave(today-1,3,6000,72);
                a.playerPrefs().edit().putInt("streak",2).putLong("streakDay",today-2).commit();
                ok(a.streakDay(today)==1,"A mismatched preference cannot advance a streak");
                a.load();
                ok(a.streakDay(today)==4,"Saved streak wins over stale preference");
                a.openEmpire(12);
                double amount=a.dailyRewardAmount(4);
                String label="CLAIM "+a.money(amount);
                View action=claim(a.content,label);
                ok(action!=null&&action.isShown(),"Real streak award button shown in Hustles and extras");
                ok(!a.claimDaily(today-1),"A displayed award from the previous day is rejected");
                action=claim(a.content,label);
                ok(action!=null,"Stale-day click refreshes to current claim");
                SaveStore.testFailSave=true;
                try{
                    ok(action.performClick(),"Tap Daily reward during write failure");
                    ok(action.performClick(),"Repeated failed tap");
                    eq(a.cash,6000,"No cash before durability");eq(a.xp,72,"No XP before durability");
                    ok(a.dailyClaimDay==today-1&&a.dailyStreak==3,"The claim and streak are still available");
                    ok(a.playerPrefs().getInt("streak",0)==2,"Legacy prefs unchanged");
                    readSave(today-1,3,6000,72);
                }finally{SaveStore.testFailSave=false;}
                ok(action.performClick(),"Retry with the actual button");
                eq(a.cash,6000+amount,"Exactly one day-four reward");eq(a.xp,92,"Exactly 20 XP");
                ok(a.dailyClaimDay==today&&a.dailyStreak==4,"Today marked once");
                readSave(today,4,6000+amount,92);
                ok(claim(a.content,label)==null,"Award disappears only after saving");
                action.performClick();
                eq(a.cash,6000+amount,"Detached button cannot repay");
                a.cash=0;a.xp=0;a.dailyStreak=0;a.dailyClaimDay=-1;
                a.load();
                eq(a.cash,6000+amount,"Actual load restores cash");
                eq(a.xp,92,"Actual load restores XP");
                ok(a.dailyClaimDay==today&&a.streakDay(today+1)==5,"Reloaded streak advances only for tomorrow");
                readSave(today,4,6000+amount,92);
            });
            result.putString("stream","\nGULLY_LOGIN_SAVE passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable err){result.putString("stream","\n"+android.util.Log.getStackTraceString(err)+"\n");finish(Activity.RESULT_CANCELED,result);}
        finally{SaveStore.testFailSave=false;}
    }
}

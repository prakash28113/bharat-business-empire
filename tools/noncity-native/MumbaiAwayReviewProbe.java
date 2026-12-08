package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.concurrent.atomic.AtomicReference;

/** Measures actual Android views and a simulated reward on an isolated offline app. */
public final class MumbaiAwayReviewProbe extends Instrumentation {
    private MainActivity app;
    private int checks;
    @Override public void onCreate(Bundle state){super.onCreate(state);start();}
    private void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    private void ui(Runnable task) throws Throwable {
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{task.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw error.get();
        waitForIdleSync();
    }
    private View text(View root,String prefix){
        if(root instanceof TextView&&((TextView)root).getText().toString().startsWith(prefix))return root;
        if(root instanceof ViewGroup)for(int i=0;i<((ViewGroup)root).getChildCount();i++){
            View result=text(((ViewGroup)root).getChildAt(i),prefix);if(result!=null)return result;
        }
        return null;
    }
    private void visible(View target,String label){
        Rect rect=new Rect();
        check(target!=null&&target.getGlobalVisibleRect(rect)&&rect.height()==target.getHeight()&&rect.width()==target.getWidth(),label);
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            check(c.getPackageName().equals("in.gullytycoon.game.qa.ownerreview23")&&Ads.TEST_MODE&&!CloudSave.available(),"disposable QA only");
            check(!new java.io.File(c.getFilesDir(),"empire_v2.save").exists(),"fresh test save");
            check(c.getResources().getConfiguration().screenWidthDp==320&&c.getResources().getConfiguration().fontScale>=1.29f,"compact 320dp at enlarged text");
            MainActivity.introOn=false;CityView.animations=false;
            app=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{app.running=false;app.showTab(0);});
            ui(()->{
                View start=text(app.content,"START MY EMPIRE");
                visible(start,"full start action above compact viewport end");
                check(start.performClick(),"start the ordinary first-run flow");
            });
            ui(()->{
                visible(text(app.content,"Build Chai Stall •"),"full Chai action below Mumbai");
                visible(app.fullBtn,"map expand target");
                SharedPreferences p=c.getSharedPreferences("mumbai_phase2_preview",0);
                MumbaiDistrict fixture=new MumbaiDistrict();
                long now=System.currentTimeMillis()-120_000L;
                check(fixture.license(0)&&fixture.buy(0,now)&&fixture.completeQaTimer(0,now),"stocked isolated fixture");
                long money=fixture.wallet();
                fixture.advance(now+60_000L,true);
                check(fixture.wallet()==money+300&&fixture.availableAwayBonus()==700,"30% and separate 70%");
                check(p.edit().putString(MumbaiDistrict.RECORD,fixture.serialize()).commit(),"persist test offer");
                app.openEmpire(13);
                View reward=text(app.content,"Optional reward test");
                check(reward!=null,"optional QA control exists");
                Ads.available=false;check(reward.performClick(),"ad unavailable route");
                check(MumbaiDistrict.read(p.getString(MumbaiDistrict.RECORD,null)).availableAwayBonus()==700,"failed ad leaves offer");
                Ads.available=true;check(reward.performClick(),"ad reward granted");
                MumbaiDistrict verified=MumbaiDistrict.read(p.getString(MumbaiDistrict.RECORD,null));
                check(verified.wallet()==money+1000&&verified.availableAwayBonus()==0,"cash and claim commit together");
                check(text(app.content,"Optional reward test")==null,"successful claim removes the offer");
                reward.performClick();
                check(verified.serialize().equals(p.getString(MumbaiDistrict.RECORD,null)),"stale button cannot replay the grant");
            });
            result.putString("stream","\nMUMBAI_AWAY_REVIEW passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable t){result.putString("stream","\n"+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,result);}
    }
}

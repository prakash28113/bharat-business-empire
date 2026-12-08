package in.bharatempire.game;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.VideoView;
import java.util.concurrent.atomic.AtomicReference;

public final class IntroReviewProbe extends Instrumentation {
    MainActivity app;
    int checks;
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    void ok(boolean x,String label){if(!x)throw new AssertionError(label);checks++;}
    void ui(Runnable action) throws Throwable{
        AtomicReference<Throwable> fail=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable t){fail.set(t);}});
        if(fail.get()!=null)throw fail.get();
    }
    View skip(){return app.getWindow().getDecorView().findViewWithTag(FirstRunIntro.SKIP_TAG);}
    VideoView video(View v){
        if(v instanceof VideoView)return (VideoView)v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            VideoView test=video(g.getChildAt(i));if(test!=null)return test;
        }}
        return null;
    }
    boolean waited(long ms, java.util.concurrent.Callable<Boolean> predicate) throws Throwable{
        long end=SystemClock.elapsedRealtime()+ms;
        do{
            AtomicReference<Boolean> answer=new AtomicReference<>(false);
            ui(()->{try{answer.set(predicate.call());}catch(Exception denied){throw new RuntimeException(denied);}});
            if(answer.get())return true;
            SystemClock.sleep(130);
        }while(SystemClock.elapsedRealtime()<end);
        return false;
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            ok(c.getPackageName().equals("in.gullytycoon.game.qa.intro27")&&Store.FAKE&&!CloudSave.available(),"isolated offline app");
            ok(c.checkSelfPermission(android.Manifest.permission.INTERNET)!=android.content.pm.PackageManager.PERMISSION_GRANTED,"no network permission");
            MainActivity.introOn=true;
            CityView.animations=false;
            app=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{
                ok(!app.named(),"actual fresh launch");
                ok(app.playerPrefs().getBoolean(FirstRunIntro.SEEN_KEY,false),"first launch recorded");
                ok(skip()!=null,"Skip exists immediately");
            });
            final AtomicReference<Integer> duration=new AtomicReference<>(0);
            boolean played=waited(5900,()->{
                VideoView v=video(app.getWindow().getDecorView());if(v==null)return false;
                duration.set(v.getDuration());return duration.get()>5900&&v.getCurrentPosition()>=250;
            });
            ok(played,"packaged H.264 video actually advances on Android, duration="+duration.get());
            ui(()->{
                Rect r=new Rect();View button=skip();
                ok(button!=null&&button.getGlobalVisibleRect(r)&&r.height()>=app.dp(46),"visible, large Skip while video plays");
            });
            long start=SystemClock.elapsedRealtime();
            ok(waited(8000,()->skip()==null),"video ends and returns to onboarding");
            ok(SystemClock.elapsedRealtime()-start<7900,"onboarding unblocked within playback watchdog");
            ui(()->{
                ok(app.root.isShown()&&!app.named(),"new-player screen underneath");
                app.intro();ok(skip()==null,"new player can never see it twice without a new install");
                app.playerPrefs().edit().remove(FirstRunIntro.SEEN_KEY).commit();
                app.intro();View button=skip();
                ok(button!=null&&button.performClick(),"native Skip action works");
                ok(skip()==null,"Skip removes video immediately");
                ok(app.playerPrefs().getBoolean(FirstRunIntro.SEEN_KEY,false),"Skip persists");
                app.playerPrefs().edit().remove(FirstRunIntro.SEEN_KEY).commit();
                app.intro();
                ok(skip()!=null&&app.handleBack()&&skip()==null,"Back closes intro without leaving game");
                app.playerPrefs().edit().remove(FirstRunIntro.SEEN_KEY).putString("company","Existing test empire").commit();
                app.intro();ok(skip()==null,"established players skip intro automatically");
            });
            result.putString("stream","\nGULLY_INTRO_NATIVE passed "+checks+" checks\n");finish(-1,result);
        }catch(Throwable t){result.putString("stream",android.util.Log.getStackTraceString(t)+"\nChecks passed before failure: "+checks);finish(1,result);}
    }
}

package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

public final class HomeDockProbe extends Instrumentation {
    private MainActivity a;
    private int checks;
    private static final double CASH=123456.78;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private void ok(boolean pass,String message){if(!pass)throw new AssertionError(message);checks++;}
    private void ui(Runnable action) throws Throwable {
        AtomicReference<Throwable> fail=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable t){fail.set(t);}});
        if(fail.get()!=null)throw fail.get();
        waitForIdleSync();
    }
    private ViewGroup dock(){return (ViewGroup)a.content.findViewWithTag("firstSessionHustles");}
    private void balance(){ok(Math.abs(a.cash-CASH)<.0001&&a.owned[0]==1,"No purchase or game-cash spend through shortcuts");}
    private void verifyDock(ShellLanguage.Language l,boolean starter){
        ViewGroup dock=dock();
        ShellLanguage.Key[] keys=starter?new ShellLanguage.Key[]{ShellLanguage.Key.HOME_HUSTLES,ShellLanguage.Key.MISSIONS}:
            new ShellLanguage.Key[]{ShellLanguage.Key.HOME_HUSTLES,ShellLanguage.Key.HOME_EARN,ShellLanguage.Key.MISSIONS,ShellLanguage.Key.HOME_SHOP};
        ok(dock!=null&&dock.isShown()&&dock.getChildCount()==keys.length,"Shortcut panel exists under map");
        ok(((View)a.cityView.getParent()).getBottom()<=dock.getTop(),"Shortcut panel does not overlap the map");
        Rect last=null;
        for(int i=0;i<keys.length;i++){
            ViewGroup b=(ViewGroup)dock.getChildAt(i);
            TextView label=(TextView)b.getChildAt(1);
            String value=keys[i].in(l);
            ok(value.contentEquals(label.getText())&&b.getContentDescription().toString().startsWith(value),"Actual localized label "+value);
            ok(b.isFocusable()&&b.isClickable()&&b.getWidth()>=a.dp(48)&&b.getHeight()>=a.dp(48),"Independent keyboard and touch target");
            ok(label.getLayout()!=null&&label.getLineCount()<=2&&label.getLayout().getLineEnd(label.getLineCount()-1)>=label.length(),"Whole label is laid out");
            for(int n=0;n<label.getLineCount();n++)
                ok(label.getLayout().getEllipsisCount(n)==0&&label.getLayout().getLineMax(n)<=label.getWidth()-label.getPaddingLeft()-label.getPaddingRight()+.6f,"No cut-off localized shortcut: "+value);
            Rect hit=new Rect();b.getHitRect(hit);
            ok(last==null||!Rect.intersects(hit,last),"No overlapping touch targets");
            last=hit;
        }
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            ok("in.gullytycoon.game.qa.playtestfixes".equals(c.getPackageName())&&Store.FAKE&&!CloudSave.available(),"Isolated fake Play");
            ok(c.checkSelfPermission(android.Manifest.permission.INTERNET)!=android.content.pm.PackageManager.PERMISSION_GRANTED,"No network permission");
            ok(!new File(c.getFilesDir(),"empire_v2.save").exists(),"Disposable fresh save");
            MainActivity.introOn=false;CityView.animations=false;
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Dock QA").putInt("tutStep",99).putInt("nbhSeen",10).commit();
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{
                a.running=false;Arrays.fill(a.owned,0);a.owned[0]=1;a.owned[1]=1;a.cash=CASH;
                ok(a.getResources().getConfiguration().screenWidthDp<=330,"Compact Android width");
                ok(a.getResources().getConfiguration().fontScale>=1.3f,"Larger system text");
            });
            for(ShellLanguage.Language l:ShellLanguage.Language.values()){
                for(int i=0;i<4;i++){
                    final int button=i;
                    ui(()->{
                        ok(a.playerPrefs().edit().putString("revamp_display_language",l.id).commit(),"Set language");
                        a.homePanel=0;a.showTab(0);
                    });
                    ui(()->{
                        verifyDock(l,false);
                        ok(dock().getChildAt(button).performClick(),"Open the actual selected shortcut");
                        if(button==1)ok(a.selectedTab==0&&a.homePanel==1,"Earn stays on Home");
                        else ok(a.selectedTab==4&&a.empireView==(button==0?12:button==2?3:8),"Hustles, Missions and Shop retain their destinations");
                        balance();
                    });
                }
            }
            ui(()->{a.owned[1]=0;a.homePanel=0;a.showTab(0);});
            ui(()->{
                verifyDock(ShellLanguage.Language.HINGLISH,true);
                ok(dock().getChildAt(0).performClick(),"Open starter Hustles");
                ok(a.selectedTab==0&&a.preKirana(),"Starter route is still in Home");
                balance();
            });
            result.putString("stream","\nGULLY_HOME_DOCK passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable error){
            result.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");finish(Activity.RESULT_CANCELED,result);
        }
    }
}

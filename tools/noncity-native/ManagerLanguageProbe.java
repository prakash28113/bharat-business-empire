package in.bharatempire.game;

import android.app.Activity;
import android.app.Dialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.util.concurrent.atomic.AtomicReference;

/** Android measurement and real click callbacks; no Play activity or charges. */
public final class ManagerLanguageProbe extends Instrumentation {
    private int checks;
    private MainActivity a;
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    private void ok(boolean yes,String label){if(!yes)throw new AssertionError(label);checks++;}
    private void ui(Runnable work) throws Throwable{
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{work.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw error.get();
        waitForIdleSync();
    }
    private TextView find(View root,String label){
        if(root instanceof TextView && label.contentEquals(((TextView)root).getText()) && root.isShown())return (TextView)root;
        if(root instanceof ViewGroup){ViewGroup g=(ViewGroup)root;
            for(int i=0;i<g.getChildCount();i++){TextView next=find(g.getChildAt(i),label);if(next!=null)return next;}}
        return null;
    }
    private TextView fit(View root,String label,boolean button){
        TextView v=find(root,label);
        ok(v!=null,"shown text: "+label);
        android.text.Layout layout=v.getLayout();
        ok(layout!=null&&v.getWidth()>0&&v.getHeight()>0,"measured: "+label);
        int count=layout.getLineCount();
        ok(count>0&&layout.getLineEnd(count-1)==label.length(),"all text laid out: "+label);
        ok(layout.getLineBottom(count-1)<=v.getHeight()-v.getCompoundPaddingTop()-v.getCompoundPaddingBottom()+1,"height not clipped: "+label);
        // getLineWidth includes trailing blank advances, which can cross a wrap boundary.
        // Compare actual ink-bearing content instead, while also rejecting ellipses and incomplete text.
        for(int i=0;i<count;i++)ok(layout.getEllipsisCount(i)==0&&layout.getLineMax(i)<=layout.getWidth()+2,
            "line fits: "+label+" ["+layout.getLineMax(i)+"/"+layout.getWidth()+"]");
        if(button)ok(v.isClickable()&&v.isFocusable()&&v.getHeight()>=a.dp(48)&&label.contentEquals(v.getContentDescription()),"visible accessible touch size: "+label);
        return v;
    }
    private View sheet(){
        Dialog d=a.managerPopupShown;
        ok(d!=null&&d.isShowing(),"localized manager sheet showing");
        return d.getWindow().getDecorView();
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            ok("in.gullytycoon.game.qa.playtestfixes".equals(c.getPackageName())&&Store.FAKE&&!CloudSave.available(),"isolated fake services");
            ok(!new File(c.getFilesDir(),"empire_v2.save").exists(),"empty emulator save");
            MainActivity.introOn=false;CityView.animations=false;
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Manager UI QA").putInt("tutStep",99).putInt("nbhSeen",10).commit();
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{
                ok(a.getResources().getConfiguration().screenWidthDp<=340,"compact phone width");
                ok(a.getResources().getConfiguration().fontScale>=1.3f,"large system text");
                a.running=false;a.cash=200000;a.owned[0]=1;a.owned[1]=1;
                ok(a.managedSuppliesEnabled(),"supply revamp enabled");
            });
            for(ShellLanguage.Language language:ShellLanguage.Language.values()){
                ui(()->{
                    ok(a.playerPrefs().edit().putString("revamp_display_language",language.id).commit(),"store temporary QA language");
                    a.openBusinessDetails(0);
                });
                ui(()->{
                    View card=a.content.findViewWithTag("managedAutoRefill");
                    ok(card!=null,"revamp business details has the new manager card");
                    fit(card,ShellLanguage.Key.MGR_SETTINGS.in(language),false);
                    TextView open=fit(card,ShellLanguage.Key.MGR_HIRE_AUTO.in(language),true);
                    double cash=a.cash;int legacy=a.simulation.managers[0];
                    ok(open.performClick(),"details button opens manager sheet");
                    ok(cash==a.cash&&legacy==a.simulation.managers[0]&&!a.managedOptIn[0],"looking at manager does not charge or hire");
                });
                ui(()->{
                    View dialog=sheet();
                    fit(dialog,ShellLanguage.Key.MGR_EXPLAIN.in(language),false);
                    fit(dialog,ShellLanguage.Key.MGR_SALARY.format(language,FinanceDisplay.wallet(a.dailyManagerSalary(0))),false);
                    fit(dialog,ShellLanguage.Key.MGR_HIRE.in(language),true);
                    fit(dialog,ShellLanguage.Key.MGR_BACK.in(language),true);
                    ok(fit(dialog,ShellLanguage.Key.MGR_STORE_LINK.in(language),true).performClick(),"store link uses the visible button");
                });
                ui(()->{
                    ok(a.empireView==8,"opens store without checkout");
                    fit(a.content,ShellLanguage.Key.MGR_TERMS.in(language),false);
                    fit(a.content,ShellLanguage.Key.MGR_BUY.format(language,Store.managerPrice(SupplyManager.productId(0))),true);
                    ok(Store.purchases==0,"no fake or real purchase started");
                    a.openBusinessDetails(1);
                });
            }
            ui(()->{
                double cash=a.cash;int legacy=a.simulation.managers[0];
                a.runBusinessAction(0,3);
                ok(a.managerPopupShown!=null&&a.managerPopupShown.isShowing()&&cash==a.cash&&legacy==a.simulation.managers[0],
                    "stale legacy hire path opens manager controls instead of spending");
                a.managerPopupShown.dismiss();
            });
            result.putString("stream","\nGULLY_MANAGER_LANGUAGE passed "+checks+" checks\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable e){
            result.putString("stream","\n"+android.util.Log.getStackTraceString(e)+"\n");
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}

package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;
import java.util.concurrent.atomic.AtomicReference;

public final class ShellLanguageProbe extends Instrumentation {
    private int checks;
    private MainActivity app;
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    private void ok(boolean value,String what){if(!value)throw new AssertionError(what);checks++;}
    private void ui(Runnable action) throws Exception {
        AtomicReference<Throwable> failure=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable error){failure.set(error);}});
        if(failure.get()!=null)throw new Exception(failure.get());
    }
    private View find(View view,String exact){
        if(view instanceof TextView&&exact.contentEquals(((TextView)view).getText()))return view;
        if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){
            View item=find(group.getChildAt(i),exact);if(item!=null)return item;
        }}
        return null;
    }
    private boolean clickDialog(ShellLanguage.Language language) throws Exception{
        waitForIdleSync();SystemClock.sleep(280);
        AtomicReference<Boolean> selected=new AtomicReference<>(false);
        ui(()->{
            AlertDialog dialog=app.shellLanguagePicker;
            if(dialog==null||!dialog.isShowing())return;
            ListView list=dialog.getListView();
            int index=language.ordinal();
            if(list==null||index>=list.getCount()||!language.label.contentEquals(list.getItemAtPosition(index).toString()))return;
            View row=list.getChildAt(index-list.getFirstVisiblePosition());
            if(row!=null)selected.set(list.performItemClick(row,index,list.getItemIdAtPosition(index)));
        });
        return selected.get();
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context target=getTargetContext();
            target.getSharedPreferences("bbe_profile",0).edit().putString("company","Language QA").putInt("tutStep",99).commit();
            MainActivity.introOn=false;
            CityView.animations=false;
            app=(MainActivity)startActivitySync(new Intent(target,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->app.openEmpire(5));
            for(ShellLanguage.Language language:ShellLanguage.Language.values()){
                String previous=app.playerPrefs().getString("revamp_display_language","en");
                ui(()->{
                    String label=ShellLanguage.Key.LANGUAGE.in(ShellLanguage.Language.parse(previous))+" · "+ShellLanguage.Language.parse(previous).label;
                    View action=find(app.content,label);ok(action!=null&&action.performClick(),"language control visible: "+label);
                });
                ok(clickDialog(language),"selected shown language row "+language.label);
                waitForIdleSync();
                ui(()->{
                    ok(language.id.equals(app.playerPrefs().getString("revamp_display_language","en")),"persisted "+language.id);
                    ok(find(app.root,ShellLanguage.Key.NET_WORTH.in(language))!=null,"header "+language.id);
                    ok(find(app.nav,ShellLanguage.Key.MY_EMPIRE.in(language))!=null,"navigation "+language.id);
                    ok(find(app.content,ShellLanguage.Key.LANGUAGE.in(language)+" · "+language.label)!=null,"settings after change "+language.id);
                    app.openEmpire(0);
                    ok(find(app.content,ShellLanguage.Key.LICENCES.in(language))!=null,"main menu "+language.id);
                    app.openEmpire(5);
                });
            }
            result.putString("stream","\nNON_CITY_SHELL passed "+checks+" checks\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable error){
            result.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");
            finish(Activity.RESULT_CANCELED,result);
        }
    }
}

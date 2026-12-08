package in.bharatempire.game;

import android.app.Activity;
import android.app.Dialog;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.concurrent.atomic.AtomicReference;
import static in.bharatempire.game.ShellLanguage.Key.*;

/** Reads the real bank sheet and storefront in the offline QA app; it never accepts a loan or buys a pack. */
public final class FinanceLanguageProbe extends Instrumentation {
    private int checks;
    @Override public void onCreate(Bundle state){super.onCreate(state);start();}
    private void ok(boolean value,String what){if(!value)throw new AssertionError(what);checks++;}
    private void ui(Runnable action) throws Exception {
        AtomicReference<Throwable> problem=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable error){problem.set(error);}});
        if(problem.get()!=null)throw new Exception(problem.get());
    }
    private boolean shows(View view,String text){
        if(view instanceof TextView && text.contentEquals(((TextView)view).getText()))return true;
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)if(shows(group.getChildAt(i),text))return true;
        }
        return false;
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try{
            Context target=getTargetContext();
            ok("in.gullytycoon.game.qa.phase3travel".equals(target.getPackageName())&&Store.FAKE,"isolated fake store");
            target.getSharedPreferences("bbe_profile",0).edit().putString("company","Finance QA").putInt("tutStep",99).commit();
            CityView.animations=false;MainActivity.introOn=false;
            MainActivity app=(MainActivity)startActivitySync(new Intent(target,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            for(ShellLanguage.Language language:ShellLanguage.Language.values()){
                ui(()->{
                    app.playerPrefs().edit().putString("revamp_display_language",language.id).commit();
                    app.openEmpire(7);
                    ok(shows(app.root,BHARAT_BANK.in(language)),"bank title "+language.id);
                    ok(shows(app.root,BANK_BALANCE.in(language)),"bank balance label "+language.id);
                    ok(shows(app.root,BORROW.in(language))&&shows(app.root,REPAY.in(language)),"transaction actions "+language.id);
                    int loans=app.simulation.loanCount();
                    Dialog sheet=app.bankSheet(app.BANK_BORROW,-1);
                    ok(sheet!=null&&sheet.isShowing(),"borrow sheet visible "+language.id);
                    View content=sheet.getWindow().getDecorView();
                    ok(shows(content,TAKE_LOAN.in(language))&&shows(content,CANCEL.in(language)),"borrow sheet labels "+language.id);
                    String terms=BORROW_TERMS.format(language,app.money(app.simulation.creditLeft(Math.max(0,app.assets()),app.level())));
                    ok(shows(content,terms)&&terms.contains("3%"),"localized borrowing terms and existing rate "+language.id);
                    sheet.dismiss();
                    ok(app.simulation.loanCount()==loans,"did not take out a loan "+language.id);
                    app.openEmpire(8);
                    ok(shows(app.root,STORE_TEST.in(language)),"fake store disclosure "+language.id);
                    ok(shows(app.root,SKIP_PACK.in(language))&&shows(app.root,RESTORE_IAP.in(language)),"pack and restore labels "+language.id);
                    ok(shows(app.root,STORE_RULES.in(language)),"store terms "+language.id);
                });
            }
            out.putString("stream","\nFINANCE_LANGUAGE passed "+checks+" checks\n");finish(Activity.RESULT_OK,out);
        }catch(Throwable error){
            out.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");finish(Activity.RESULT_CANCELED,out);
        }
    }
}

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
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

/** Actual Android view actions, only with a disposable save and no Play/network. */
public final class WalletPropertyProbe extends Instrumentation {
    private MainActivity game;
    private int checks;
    private static final double CASH = 12_345_678.91;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    private void ok(boolean condition,String detail){if(!condition)throw new AssertionError(detail);checks++;}
    private void ui(Runnable action) throws Throwable {
        AtomicReference<Throwable> failure=new AtomicReference<>();
        runOnMainSync(()->{try{action.run();}catch(Throwable ex){failure.set(ex);}});
        if(failure.get()!=null)throw failure.get();
        waitForIdleSync();
    }
    private TextView find(View view,String prefix){
        if(view instanceof TextView&&view.isShown()&&((TextView)view).getText().toString().startsWith(prefix))return (TextView)view;
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;
            for(int i=0;i<g.getChildCount();i++){TextView t=find(g.getChildAt(i),prefix);if(t!=null)return t;}}
        return null;
    }
    private TextView button(View root,String prefix){
        TextView t=find(root,prefix);ok(t!=null&&t.isClickable(),"Find real action: "+prefix);return t;
    }
    private void tap(View root,String prefix){ok(button(root,prefix).performClick(),"Tap "+prefix);}
    private View decor(Dialog d){
        ok(d!=null&&d.isShowing(),"Inspect the displayed app dialog");
        return d.getWindow().getDecorView();
    }
    private void preciseCash(Dialog dialog, String label, String value){
        View root=decor(dialog);
        TextView name=find(root,label);
        TextView amount=find(root,value);
        ok(name!=null&&label.contentEquals(name.getText()),"Cash label: "+label);
        ok(amount!=null&&value.contentEquals(amount.getText())&&amount.getLayout()!=null,"Exact number in the actual cash row");
        ok(name.getParent()==amount.getParent(),"Cash precision belongs to the labeled row");
        android.text.Layout layout=amount.getLayout();
        ok(layout.getLineEnd(layout.getLineCount()-1)>=amount.length(),"Full number laid out");
        for(int line=0;line<layout.getLineCount();line++)
            ok(layout.getEllipsisCount(line)==0&&layout.getLineMax(line)<=amount.getWidth()+.5f,"Full amount fits without ellipsis");
        Rect shown=new Rect();
        ok(amount.getGlobalVisibleRect(shown)&&shown.width()>=amount.getWidth()-1&&shown.height()>=amount.getHeight()-1,"Full cash row is visible at compact size");
    }
    private void dialogAction(Dialog dialog, String label) throws Throwable {
        ui(()->{
            TextView v=button(decor(dialog),label);
            v.requestRectangleOnScreen(new Rect(0,0,v.getWidth(),v.getHeight()),true);
        });
        ui(()->{
            TextView v=button(decor(dialog),label);
            Rect visible=new Rect();
            ok(v.getGlobalVisibleRect(visible)&&visible.height()>=game.dp(40),"Confirmation can be scrolled into view: "+label);
            ok(v.performClick(),"Activate displayed "+label);
        });
    }
    private void wallet(){
        String value=FinanceDisplay.wallet(game.cash);
        ok(game.walletCashView.getText().toString().endsWith(value),"Exact spendable balance in app header");
        ok(!game.moneyView.getText().toString().equals(value),"Net worth and available cash remain distinct");
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try {
            Context c=getTargetContext();
            ok("in.gullytycoon.game.qa.playtestfixes".equals(c.getPackageName())&&Store.FAKE&&!CloudSave.available(),"Isolated app only");
            ok(c.checkSelfPermission(android.Manifest.permission.INTERNET)!=android.content.pm.PackageManager.PERMISSION_GRANTED,"No Internet permission");
            ok(!new File(c.getFilesDir(),"empire_v2.save").exists(),"Fresh disposable save");
            MainActivity.introOn=false;CityView.animations=false;
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Wallet QA")
                .putInt("tutStep",99).putInt("nbhSeen",10).putBoolean("tip_property",true).commit();
            game=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{
                game.running=false;
                Arrays.fill(game.owned,0);game.owned[0]=1;game.owned[1]=1;
                Arrays.fill(game.properties,0);game.simulation.savings=2_000_000.0;game.cash=CASH;
                ok(game.getResources().getConfiguration().screenWidthDp<=330,"Test compact width");
                ok(game.getResources().getConfiguration().fontScale>=1.3f,"Test larger text");
            });
            final Dialog[] modal=new Dialog[1];
            for(ShellLanguage.Language lang:ShellLanguage.Language.values()){
                ui(()->{
                    ok(game.playerPrefs().edit().putString("revamp_display_language",lang.id).commit(),"Set isolated language");
                    game.showTab(0);wallet();modal[0]=game.netWorthSheet();
                });
                ui(()->{preciseCash(modal[0],ShellLanguage.Key.CASH.in(lang),"₹12,345,678.91");modal[0].dismiss();});
            }
            final double[] figures=new double[4];
            ui(()->{
                game.playerPrefs().edit().putString("revamp_display_language","en").commit();
                game.openProperty(0);
                figures[0]=game.propertyPrice(0);figures[1]=Simulation.Property.upgradeCost(MainActivity.PROPERTY_COST[0],0);
                figures[2]=Simulation.Property.sale(MainActivity.PROPERTY_COST[0],1);
            });
            ui(()->{
                TextView buy=button(game.actionBar,"Buy"),sell=button(game.actionBar,"Sell");
                Rect a=new Rect(),b=new Rect();buy.getHitRect(a);sell.getHitRect(b);
                ok(!Rect.intersects(a,b)&&buy.getHeight()>=game.dp(48)&&sell.getHeight()>=game.dp(48),"Compact 48 dp separate property buttons");
                modal[0]=game.propertyBuySheet(0);
            });
            dialogAction(modal[0],"Cancel");
            ui(()->{
                ok(game.cash==CASH&&game.properties[0]==0,"Cancel does not spend cash");
                modal[0]=game.propertyBuySheet(0);
            });
            dialogAction(modal[0],"Confirm purchase");
            ui(()->{
                ok(game.cash==CASH-figures[0]&&game.properties[0]==1,"Property buy applies exactly one quote");wallet();
                tap(game.content,"Manage upgrades");
            });
            ui(()->{ok(game.propertyUpgradeView,"Upgrades view opens");tap(game.content,"Install ·");});
            ui(()->{
                ok(game.simulation.propertyUpgrades[0]==1&&game.cash==CASH-figures[0]-figures[1],"Upgrade uses the displayed cost");wallet();
                game.onBackPressed();
            });
            ui(()->{button(game.actionBar,"Sell");modal[0]=game.propertySellSheet(0);});
            dialogAction(modal[0],"Confirm sale");
            ui(()->{
                figures[3]=CASH-figures[0]-figures[1]+figures[2];
                ok(Math.abs(game.cash-figures[3])<.0001&&game.properties[0]==0&&game.simulation.propertyUpgrades[0]==0,"Sale pays quote and last-unit state resets");
                wallet();modal[0]=game.netWorthSheet();
            });
            ui(()->{preciseCash(modal[0],"Cash",FinanceDisplay.wallet(figures[3]));modal[0].dismiss();});
            out.putString("stream","\nGULLY_WALLET_PROPERTY passed "+checks+" checks\n");
            finish(Activity.RESULT_OK,out);
        }catch(Throwable error){
            out.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");
            finish(Activity.RESULT_CANCELED,out);
        }
    }
}

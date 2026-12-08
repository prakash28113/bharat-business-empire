package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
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
    private AccessibilityNodeInfo descendant(AccessibilityNodeInfo node,String label,boolean exact,boolean clickable){
        if(node==null)return null;
        CharSequence text=node.getText();
        if(text!=null&&(exact?label.contentEquals(text):text.toString().startsWith(label))
                &&node.isVisibleToUser()&&(!clickable||node.isClickable()))return node;
        for(int i=0;i<node.getChildCount();i++){
            AccessibilityNodeInfo child=node.getChild(i);
            AccessibilityNodeInfo result=descendant(child,label,exact,clickable);
            if(result!=null){if(result!=child&&child!=null)child.recycle();return result;}
            if(child!=null)child.recycle();
        }
        return null;
    }
    private boolean scrollModal(AccessibilityNodeInfo node){
        if(node==null)return false;
        if(node.isScrollable()&&node.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD))return true;
        for(int i=0;i<node.getChildCount();i++){
            AccessibilityNodeInfo child=node.getChild(i);
            boolean moved=scrollModal(child);
            if(child!=null)child.recycle();
            if(moved)return true;
        }
        return false;
    }
    private AccessibilityNodeInfo node(String label,boolean exact,boolean clickable){
        long deadline=SystemClock.uptimeMillis()+12000;
        do {
            AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();
            AccessibilityNodeInfo n=descendant(root,label,exact,clickable);
            if(n==null&&clickable)scrollModal(root);
            if(root!=null&&root!=n)root.recycle();
            if(n!=null)return n;
            SystemClock.sleep(180);
        }while(SystemClock.uptimeMillis()<deadline);
        throw new AssertionError("Missing visible Android content: "+label);
    }
    private void visible(String label){
        AccessibilityNodeInfo n=node(label,true,false);
        Rect bounds=new Rect();n.getBoundsInScreen(bounds);n.recycle();
        ok(bounds.width()>0&&bounds.height()>0,"Visible on screen: "+label);
    }
    private void dialogAction(String label){
        AccessibilityNodeInfo n=node(label,false,true);
        ok(n.performAction(AccessibilityNodeInfo.ACTION_CLICK),"Activate "+label);
        n.recycle();waitForIdleSync();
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
            for(ShellLanguage.Language lang:ShellLanguage.Language.values()){
                ui(()->{
                    ok(game.playerPrefs().edit().putString("revamp_display_language",lang.id).commit(),"Set isolated language");
                    game.showTab(0);wallet();
                    ok(game.worthTouchTarget.performClick(),"Open the real Net Worth panel");
                });
                visible(ShellLanguage.Key.CASH.in(lang));
                visible("₹12,345,678.91");
                sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitForIdleSync();
            }
            final double[] figures=new double[4];
            ui(()->{
                game.playerPrefs().edit().putString("revamp_display_language","en").commit();
                game.openProperty(0);
                figures[0]=game.propertyPrice(0);figures[1]=Simulation.Property.upgradeCost(MainActivity.PROPERTY_COST[0],0);
                figures[2]=Simulation.Property.sale(MainActivity.PROPERTY_COST[0],1);
                TextView buy=button(game.actionBar,"Buy"),sell=button(game.actionBar,"Sell");
                Rect a=new Rect(),b=new Rect();buy.getHitRect(a);sell.getHitRect(b);
                ok(!Rect.intersects(a,b)&&buy.getHeight()>=game.dp(48)&&sell.getHeight()>=game.dp(48),"Compact 48 dp separate property buttons");
                tap(game.actionBar,"Buy");
            });
            dialogAction("Cancel");
            ui(()->{
                ok(game.cash==CASH&&game.properties[0]==0,"Cancel does not spend cash");
                tap(game.actionBar,"Buy");
            });
            dialogAction("Confirm purchase");
            ui(()->{
                ok(game.cash==CASH-figures[0]&&game.properties[0]==1,"Property buy applies exactly one quote");wallet();
                tap(game.content,"Manage upgrades");
            });
            ui(()->{ok(game.propertyUpgradeView,"Upgrades view opens");tap(game.content,"Install ·");});
            ui(()->{
                ok(game.simulation.propertyUpgrades[0]==1&&game.cash==CASH-figures[0]-figures[1],"Upgrade uses the displayed cost");wallet();
                game.onBackPressed();
            });
            ui(()->tap(game.actionBar,"Sell"));
            dialogAction("Confirm sale");
            ui(()->{
                figures[3]=CASH-figures[0]-figures[1]+figures[2];
                ok(Math.abs(game.cash-figures[3])<.0001&&game.properties[0]==0&&game.simulation.propertyUpgrades[0]==0,"Sale pays quote and last-unit state resets");
                wallet();
                ok(game.worthTouchTarget.performClick(),"Reopen breakdown after transactions");
            });
            visible(FinanceDisplay.wallet(figures[3]));
            sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);waitForIdleSync();
            out.putString("stream","\nGULLY_WALLET_PROPERTY passed "+checks+" checks\n");
            finish(Activity.RESULT_OK,out);
        }catch(Throwable error){
            out.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");
            finish(Activity.RESULT_CANCELED,out);
        }
    }
}

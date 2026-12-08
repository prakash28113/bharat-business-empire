package in.bharatempire.game;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Layout;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public final class OwnerMumbaiAuditProbe extends Instrumentation {
    private MainActivity a; private int checks;
    @Override public void onCreate(Bundle state){super.onCreate(state);start();}
    private void ok(boolean condition,String message){if(!condition)throw new AssertionError(message);checks++;}
    interface Step{void run() throws Throwable;}
    private void ui(Step step) throws Throwable {
        AtomicReference<Throwable> fail=new AtomicReference<>();
        runOnMainSync(()->{try{step.run();}catch(Throwable t){fail.set(t);}});
        if(fail.get()!=null)throw fail.get();waitForIdleSync();SystemClock.sleep(280);
    }
    private View find(View root,String exact,boolean label){
        if(root.getVisibility()!=View.VISIBLE)return null;
        CharSequence x=label?root.getContentDescription():root instanceof TextView?((TextView)root).getText():null;
        if(x!=null&&exact.contentEquals(x))return root;
        if(root instanceof ViewGroup){
            ViewGroup g=(ViewGroup)root;
            for(int i=0;i<g.getChildCount();i++){
                View v=find(g.getChildAt(i),exact,label);if(v!=null)return v;
            }
        }
        return null;
    }
    private String copy(ShellLanguage.Key key){return a.shell(key);}
    private void click(String exact,boolean label){
        View button=find(a.root,exact,label);
        ok(button!=null&&button.performClick(),"tap "+exact);
    }
    private void textLayout(TextView view,String key){
        Layout l=view.getLayout();ok(l!=null&&l.getLineCount()>0,key+" laid out");
        int w=view.getWidth()-view.getCompoundPaddingLeft()-view.getCompoundPaddingRight();
        int h=view.getHeight()-view.getCompoundPaddingTop()-view.getCompoundPaddingBottom();
        ok(l.getHeight()<=h+2,key+" height "+l.getHeight()+"/"+h);
        for(int i=0;i<l.getLineCount();i++)ok(l.getEllipsisCount(i)==0&&l.getLineWidth(i)<=w+2,key+" fits line "+i);
    }
    private void marketGeometry(){
        String[] labels={copy(ShellLanguage.Key.ALL_STOCKS),copy(ShellLanguage.Key.MY_STOCKS),
                copy(ShellLanguage.Key.TRADE_HISTORY),copy(ShellLanguage.Key.STOCK_RISING),
                copy(ShellLanguage.Key.STOCK_FALLING),copy(ShellLanguage.Key.WATCHLIST)};
        List<View> actions=new ArrayList<>();
        for(String label:labels){
            View v=find(a.content,label,false);
            ok(v instanceof TextView,label+" drawn");
            ok(v.getHeight()>=a.dp(48),label+" accessible target");
            ok(v.getBackground() instanceof IvoryEnamel.ButtonFace,label+" current design");
            textLayout((TextView)v,label);
            actions.add(v);
        }
        for(int i=0;i<actions.size();i++)for(int j=i+1;j<actions.size();j++){
            int[] u=new int[2],v=new int[2];View b=actions.get(i),c=actions.get(j);
            b.getLocationOnScreen(u);c.getLocationOnScreen(v);
            Rect r1=new Rect(u[0],u[1],u[0]+b.getWidth(),u[1]+b.getHeight());
            Rect r2=new Rect(v[0],v[1],v[0]+c.getWidth(),v[1]+c.getHeight());
            if(r1.top<r2.bottom&&r2.top<r1.bottom)
                ok(Math.max(r2.left-r1.right,r1.left-r2.right)>=a.dp(8),labels[i]+" and "+labels[j]+" horizontal gap");
            else ok(Math.max(r2.top-r1.bottom,r1.top-r2.bottom)>=a.dp(8),labels[i]+" and "+labels[j]+" vertical gap");
        }
    }
    private void pointer(View view) throws Throwable {
        ui(()->view.requestRectangleOnScreen(new Rect(0,0,view.getWidth(),view.getHeight()),true));
        ui(()->{
            Rect box=new Rect();
            ok(view.getGlobalVisibleRect(box)&&box.height()>=a.dp(28),"touch visible in the app");
            int[] origin=new int[2], target=new int[2];a.root.getLocationOnScreen(origin);view.getLocationOnScreen(target);
            long t=SystemClock.uptimeMillis();
            float x=target[0]-origin[0]+view.getWidth()/2f,y=target[1]-origin[1]+view.getHeight()/2f;
            MotionEvent down=MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,x,y,0);
            MotionEvent up=MotionEvent.obtain(t,t+12,MotionEvent.ACTION_UP,x,y,0);
            try{ok(a.root.dispatchTouchEvent(down)&&a.root.dispatchTouchEvent(up),"the reviewed app owns the touch target");}
            finally{down.recycle();up.recycle();}
        });
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            ok(c.getPackageName().equals("in.gullytycoon.game.qa.ownerreview25")&&Store.FAKE&&!CloudSave.available(),"isolated QA");
            ok(c.checkSelfPermission(android.Manifest.permission.INTERNET)!=PackageManager.PERMISSION_GRANTED,"offline permission");
            ok(BuildConfig.MUMBAI_PHASE2_BUILD&&!BuildConfig.MUMBAI_PHASE3_BUILD,"Mumbai only flags");
            MainActivity.introOn=false;CityView.animations=false;
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Audit Mumbai").putInt("tutStep",99).putInt("nbhSeen",10).putBoolean("tip_market",true).putBoolean("tip_bank",true).putBoolean("tip_tax",true).putBoolean("tip_property",true).putBoolean("tip_luxury",true).commit();
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{a.running=false;a.cash=15_000_000.78;a.owned[0]=1;a.owned[1]=1;
                a.playerPrefs().edit().putInt("reveal",4).commit();a.showTab(0);});
            ui(()->{
                int px=a.worthTouchTarget.getHeight();
                if(a.root.getWidth()>0&&a.root.getHeight()>0){
                    android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(a.root.getWidth(),a.root.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
                    a.root.draw(new android.graphics.Canvas(b));
                    try(java.io.OutputStream out=getTargetContext().openFileOutput("review25-header.png",0)){b.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}finally{b.recycle();}
                }
                ok(px>=a.dp(48)&&px<=a.dp(56),"compact Net Worth touch target: "+px+" px (48dp="+a.dp(48)+",56dp="+a.dp(56)+", visibility="+a.header.getVisibility()+", named="+a.named()+")");
                textLayout((TextView)((ViewGroup)a.moneyView.getParent()).getChildAt(0),"net worth label");textLayout(a.moneyView,"net worth");textLayout(a.walletCashView,"cash");
                ok(a.walletCashView.getText().toString().contains("1,50,00,000.78")||a.walletCashView.getText().toString().contains("15,000,000.78"),"exact spendable cash");
                ok(a.cityView.isShown(),"Mumbai board present");
                ok(a.content.findViewWithTag("firstSessionHustles")!=null,"below-map options");
                a.openEmpire(0);
            });
            ui(()->{
                ok(find(a.content,copy(ShellLanguage.Key.CRYPTO),false)==null,"Crypto unavailable in Menu");
                ok(find(a.content,"Hyderabad preview",false)==null,"no Hyderabad route from Menu");
                a.openEmpire(18);ok(a.empireView==0,"city navigation is guarded");
                click(copy(ShellLanguage.Key.STOCKS),true);
                ok(a.selectedTab==2,"Stock Market opens from Menu");
            });
            for(ShellLanguage.Language language:ShellLanguage.Language.values()){
                ui(()->{
                    a.playerPrefs().edit().putString("revamp_display_language",language.id).commit();
                    a.marketFilter=0;a.stockDetail=-1;a.showTab(2);
                });
                ui(this::marketGeometry);
            }
            ui(()->{a.playerPrefs().edit().putString("revamp_display_language","en").commit();a.showTab(2);});
            AtomicReference<View> v=new AtomicReference<>();
            ui(()->v.set(find(a.content,copy(ShellLanguage.Key.TRADE_HISTORY),false)));
            pointer(v.get());
            ui(()->{
                ok(a.marketFilter==5&&a.selectedTab==2,"physical trade history tap opens only history");
                a.marketFilter=0;a.openStock(0);
            });
            ui(()->{
                View buy=find(a.actionBar,copy(ShellLanguage.Key.BUY_ACTION),false);
                View sell=find(a.actionBar,copy(ShellLanguage.Key.SELL_ACTION),false);
                ok(buy instanceof TextView&&sell instanceof TextView,"buy/sell actions visible");
                ok(buy.getLeft()-sell.getRight()>=a.dp(8),"buy/sell gap");
                textLayout((TextView)buy,"buy");textLayout((TextView)sell,"sell");
                double cash=a.cash;int shares=a.shares[0];
                a.onBackPressed();ok(a.stockDetail==-1,"Back returns to market list");
                ok(a.cash==cash&&a.shares[0]==shares,"navigation did not trade");
                a.openEmpire(0);click(copy(ShellLanguage.Key.REAL_ESTATE),true);ok(a.selectedTab==3,"real estate route");
                a.openEmpire(0);click(copy(ShellLanguage.Key.BANK),true);ok(a.empireView==7,"bank route");
                a.openEmpire(0);click(copy(ShellLanguage.Key.LICENCES),true);ok(a.empireView==9,"licenses route");
                a.openEmpire(0);click(copy(ShellLanguage.Key.TAXES),true);ok(a.empireView==6,"taxes route");
                a.openEmpire(0);click(copy(ShellLanguage.Key.LUXURIES),true);ok(a.empireView==1,"luxuries route");
                a.openEmpire(0);click(copy(ShellLanguage.Key.STORE),true);ok(a.empireView==8,"store route");
                a.openEmpire(0);click(copy(ShellLanguage.Key.SETTINGS),false);ok(a.empireView==5,"settings route");
            });
            result.putString("stream","\nOwnerMumbaiAudit passed "+checks+" checks\n");finish(-1,result);
        }catch(Throwable t){result.putString("stream",android.util.Log.getStackTraceString(t)+"\nChecks before failure "+checks);finish(1,result);}
    }
}

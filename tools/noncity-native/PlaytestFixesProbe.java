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
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Actual Android views and callbacks on an isolated, offline QA installation. */
public final class PlaytestFixesProbe extends Instrumentation {
    private int checks;
    private MainActivity a;
    @Override public void onCreate(Bundle state){super.onCreate(state);start();}
    private void ok(boolean pass,String label){if(!pass)throw new AssertionError(label);checks++;}
    private void ui(Runnable r) throws Throwable {
        AtomicReference<Throwable> error=new AtomicReference<>();
        runOnMainSync(()->{try{r.run();}catch(Throwable t){error.set(t);}});
        if(error.get()!=null)throw error.get();
        waitForIdleSync();
    }
    private View find(View v,String text,boolean description){
        CharSequence label=description?v.getContentDescription():v instanceof TextView?((TextView)v).getText():null;
        if(label!=null&&label.toString().startsWith(text)&&v.isShown())return v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){View child=find(g.getChildAt(i),text,description);if(child!=null)return child;}
        }
        return null;
    }
    private void click(View root,String label,boolean description){
        View button=find(root,label,description);
        ok(button!=null,"visible "+label);
        ok(button.performClick(),"tap "+label);
    }
    private View sheet(){return a.supplyPopupShown.getWindow().getDecorView();}
    private void putStock(double stock){
        Map<String,String> state=new HashMap<>();state.put("suInit0","1");
        state.put("su0",Long.toString(Double.doubleToLongBits(stock)));a.supplies.load(state);
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            ok("in.gullytycoon.game.qa.playtestfixes".equals(c.getPackageName())&&Store.FAKE&&!CloudSave.available(),"isolated fake Play");
            ok(!new File(c.getFilesDir(),"empire_v2.save").exists(),"disposable fresh save");
            MainActivity.introOn=false;CityView.animations=false;
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Playtest QA").putInt("tutStep",99).putInt("nbhSeen",10).commit();
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{
                a.running=false;
                Arrays.fill(a.owned,0);a.owned[0]=1;a.owned[1]=1;
                a.cash=123456.78;a.showTab(0);
                ok(!a.preKirana(),"post-Kirana save");
            });
            ui(()->{
                ok(a.walletCashView.getText().toString().equals("Cash ₹123,456.78"),"exact live separate wallet");
                View dock=a.content.findViewWithTag("firstSessionHustles");
                ok(dock!=null,"dock under map");
                for(String label:new String[]{"Hustles","Earn","Missions","Shop"})ok(find(dock,label,true)!=null,"shortcut "+label);
                View mapContainer=(View)a.cityView.getParent();
                ok(mapContainer.getBottom()<=dock.getTop(),"dock does not overlap map");
                Rect map=new Rect();a.cityView.getHitRect(map);
                Rect top=new Rect();((View)a.mapWorthPocket.getParent()).getHitRect(top);
                Rect bottom=new Rect();((View)a.fullBtn.getParent()).getHitRect(bottom);
                ok(map.top==0&&map.bottom==mapContainer.getHeight(),"map art reaches both edges without cream gutters");
                ok(!Rect.intersects(top,bottom)&&map.contains(top)&&map.contains(bottom),"separate controls stay inside the painted card");
                click(dock,"Missions",true);
                ok(a.selectedTab==4&&a.empireView==3,"Missions opens");
                a.showTab(0);a.enterFullMap();
            });
            ui(()->{
                ok(a.fullMoney.getText().toString().contains("Cash ₹123,456.78"),"immersive cash");
                a.exitFullMap(true);
                a.showTab(4); click(a.content,"Hustles",false);
                ok(a.selectedTab==4&&a.empireView==12,"Menu opens Hustles");
                click(a.content,"Start ₹",false);
                ok(a.selectedTab==4&&a.empireView==12&&a.simulation.hustle.active(0),"Start keeps Menu Hustles");
                click(a.content,"Skip",false);
                ok(a.selectedTab==4&&a.empireView==12,"Skip keeps Menu Hustles");
                a.simulation.hustle.startedAt[0]=System.currentTimeMillis()-a.simulation.hustle.minutes[0]*60000L-1000;
                a.updateHeader();
            });
            ui(()->{
                click(a.content,"Collect ₹",false);
                ok(a.selectedTab==4&&a.empireView==12&&a.simulation.hustle.done==1,"Collect keeps Menu Hustles");
                a.showTab(0);a.cash=5000;putStock(500);a.cityHost.lotTapped(0);
                ok(a.supplyPopupShown.isShowing(),"map opens refill");
                double quote=a.supplies.refillPrice(0,a.supplies.refillCredits(0,1));
                a.supplies.consume(0,1,30);
                ok(a.supplies.refillPrice(0,a.supplies.refillCredits(0,1))>quote,"rounded live price drift reproduced");
                click(sheet(),"Refill supplies",false);
                ok(a.supplyPopupShown.isShowing(),"refilled in same dialog");
                ok(a.cash==5000-quote&&a.supplies.available(0,1)==1770,"old displayed bundle charged exactly");
                Map<String,String> saved=new SaveStore(getTargetContext()).load(java.util.Collections.emptyMap(),System.currentTimeMillis());
                BusinessSupplies reopened=new BusinessSupplies();reopened.load(saved);
                ok(reopened.available(0,1)==1770,"refill persists stock");
                a.supplyPopupShown.dismiss();
                a.cash=0;putStock(0);a.cityHost.lotTapped(0);
                click(sheet(),"Refill supplies",false);
                ok(a.cash==0&&a.supplies.available(0,1)==0,"short wallet responds but never debits");
                a.supplyPopupShown.dismiss();
                a.cash=123456.78;a.properties[0]=1;a.openProperty(0);
            });
            ui(()->{
                ok(a.actionBar.isShown(),"property Buy/Sell remain reachable");
                View sell=find(a.actionBar,"Sell",false),buy=find(a.actionBar,"Buy",false);
                Rect sr=new Rect(),br=new Rect(); ok(sell!=null&&buy!=null,"property buttons");
                sell.getHitRect(sr);buy.getHitRect(br);
                ok(!Rect.intersects(sr,br)&&sell.getHeight()>=a.dp(48)&&buy.getHeight()>=a.dp(48),"separate 48dp targets");
                click(a.content,"Manage upgrades",false);
                ok(a.selectedTab==3&&a.propertyUpgradeView&&find(a.content,"Install ·",false)!=null,"property upgrade action works");
            });
            ui(()->{
                a.showTab(0);
                a.cash=5000;putStock(0);
                final long now=System.currentTimeMillis();
                a.lastSaved=now-60000;
                SaveStore.testFailSave=true;
                try{ok(!a.changeManager(0,true)&&!a.managedOptIn[0],"failed opt-in save cannot activate salary");}
                finally{SaveStore.testFailSave=false;}
                ok(a.changeManager(0,true)&&a.managedOptIn[0],"salaried manager opts in");
                a.settleAwayOffer(60,now);
                ok(a.supplies.available(0,1)>1700,"manager replenished in-game stock");
                ok(a.managerProfitDay[0]==ManagerProfit.day(now-1)&&a.managerDailyProfit[0]>0,"positive daily net profit accrues");
                double expectedNet=(a.simulation.businessGross(0,MainActivity.RATE[0],1)-a.simulation.businessCosts(0,MainActivity.RATE[0],1))
                    *a.prestigeBonus()*BusinessSupplies.OFFLINE_AUTOMATIC*60
                    - a.supplies.refillPrice(0,BusinessSupplies.MAX_SECONDS)*60.0/BusinessSupplies.MAX_SECONDS;
                ok(Math.abs(expectedNet-a.managerDailyProfit[0])<.001,"salary base reflects realized sales minus supply costs");
                ok(a.cash<5000,"manager spends normal game cash");
                Map<String,String> saved=new SaveStore(getTargetContext()).load(java.util.Collections.emptyMap(),now);
                ok("1".equals(saved.get("smOn0"))&&Long.parseLong(saved.get("smDay0"))==a.managerProfitDay[0]
                    &&Double.longBitsToDouble(Long.parseLong(saved.get("smProfit0")))==a.managerDailyProfit[0],"manager profit persists");
                ok(Long.parseLong(saved.get("saved"))==now,"same save commits the processed clock watermark");
                ok(a.changeManager(0,false)&&!a.managedOptIn[0],"manager pauses without deleting the daily profit record");
                a.openEmpire(8);
                String price=Store.managerPrice(SupplyManager.productId(0));
                click(a.content,a.shellFormat(ShellLanguage.Key.MGR_BUY,price),false);
                ok(a.hasPermanentManager(0)&&!a.hasPermanentManager(1),"fake purchase only grants Chai manager");
                Store.buyManager(a,SupplyManager.productId(1),Store.managerPrice(SupplyManager.productId(1)));
                ok(a.hasPermanentManager(0)&&a.hasPermanentManager(1),"separate purchase grants second manager");
                int count=Store.purchases;
                Store.buyManager(a,SupplyManager.productId(0),price);
                ok(Store.purchases==count,"permanent product cannot be bought twice");
                a.playerPrefs().edit().remove("ent_"+SupplyManager.productId(0)).commit();
                Store.restore();
                ok(a.hasPermanentManager(0)&&a.hasPermanentManager(1),"restore rehydrates both exact entitlements");
            });
            result.putString("stream","\nGULLY_PLAYTEST_FIXES passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable error){result.putString("stream","\n"+android.util.Log.getStackTraceString(error)+"\n");finish(Activity.RESULT_CANCELED,result);}
    }
}

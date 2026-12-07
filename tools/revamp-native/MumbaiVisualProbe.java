package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.MotionEvent;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.HashMap;

public final class MumbaiVisualProbe extends Instrumentation {
    int checks,pics;
    String phase="setup";
    MainActivity a;
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    void ok(boolean c,String m){checks++;if(!c)throw new AssertionError(phase+": "+m);}
    void step(String name){phase=name;Bundle b=new Bundle();b.putString("step",phase);sendStatus(1,b);}
    void ui(Runnable r){runOnMainSync(r);SystemClock.sleep(300);}
    View find(View v,String name){
        CharSequence desc=v.getContentDescription();
        if(desc!=null&&(desc.toString().equals(name)||desc.toString().startsWith(name+".")||desc.toString().startsWith(name+",")))return v;
        if(v instanceof TextView&&((TextView)v).getText().toString().equals(name))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View m=find(g.getChildAt(i),name);if(m!=null)return m;}}
        return null;
    }
    boolean node(AccessibilityNodeInfo n,String name){
        if(n==null)return false;
        if(n.getText()!=null&&name.contentEquals(n.getText()))return true;
        for(int i=0;i<n.getChildCount();i++)if(node(n.getChild(i),name))return true;
        return false;
    }
    void tap(View v){
        ok(v!=null,"missing tap target");
        int[] xy=new int[2];
        ui(()->{v.getLocationOnScreen(xy);xy[0]+=v.getWidth()/2;xy[1]+=v.getHeight()/2;});
        long t=SystemClock.uptimeMillis();
        for(int k:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent e=MotionEvent.obtain(t,SystemClock.uptimeMillis(),k,xy[0],xy[1],0);
            ok(getUiAutomation().injectInputEvent(e,true),"tap injection");e.recycle();
        }
        SystemClock.sleep(680);
    }
    void back(){
        long t=SystemClock.uptimeMillis();
        for(int k:new int[]{KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP})getUiAutomation().injectInputEvent(new KeyEvent(t,SystemClock.uptimeMillis(),k,KeyEvent.KEYCODE_BACK,0),true);
        SystemClock.sleep(620);
    }
    void shot(String name)throws Exception{
        Bitmap b=getUiAutomation().takeScreenshot();
        ok(b!=null,"no screenshot");
        try(FileOutputStream f=getTargetContext().openFileOutput(name+".png",0)){ok(b.compress(Bitmap.CompressFormat.PNG,100,f),"PNG");}
        pics++;b.recycle();
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try{
            MainActivity.introOn=false;CityView.animations=false;CityView.forceDay=true;
            getTargetContext().getSharedPreferences("bbe_profile",0).edit().putString("company","Sharma Traders").putLong("firstSeen",1).putInt("theme",1)
                .putBoolean("tip_market",true).putBoolean("tip_property",true).putInt("tutStep",0).commit();
            HashMap<String,Object> f=new HashMap<>();f.put("cash",Double.doubleToRawLongBits(1000d));f.put("saved",System.currentTimeMillis());
            ok(new SaveStore(getTargetContext()).save(f,System.currentTimeMillis()),"test save");
            Intent i=new Intent(getTargetContext(),MainActivity.class);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            a=(MainActivity)startActivitySync(i);ok(a!=null,"launch");
            step("First session and tab order");
            ui(()->{ok(a.selectedTab==0&&a.cityView!=null,"city home");ok(a.nav.getChildCount()==3,"3 tabs");
                String[] expect={"Businesses","My Empire","Menu"};
                for(int p=0;p<3;p++)ok(a.nav.getChildAt(p).getContentDescription().toString().startsWith(expect[p]),"tab ordering");
                ok(find(a.header,"NET WORTH")!=null,"Net Worth");ok(a.incomeView==null,"old income HUD");
            });
            shot("01-mumbai-intro");
            step("Tap Net Worth; verify detail and modal Back");
            tap((View)a.moneyView.getParent());
            for(String label:new String[]{"Net Worth","Cash","Bank savings","Businesses","Real estate","Stocks","Loans due","Tax bills due","Done"})
                ok(node(getUiAutomation().getRootInActiveWindow(),label),"missing line: "+label);
            shot("02-net-worth");back();ok(a.selectedTab==0,"modal Back left map");
            step("City chooser");
            tap(find(a.content,"Mumbai. Open cities"));
            for(String label:new String[]{"Mumbai","Hyderabad","Bangalore","Delhi","Back to Mumbai"})ok(node(getUiAutomation().getRootInActiveWindow(),label),"missing city: "+label);
            shot("03-city-chooser");back();
            step("Seed established test save and verify unchanged gate values");
            ui(()->{
                a.playerPrefs().edit().putInt("tutStep",99).commit();a.owned[0]=1;a.owned[1]=1;
                Arrays.fill(a.plotOf,-1);a.plotOf[0]=0;a.plotOf[1]=1;
                a.cash=1500000;a.simulation.savings=1200;a.simulation.debt=900;
                a.properties[0]=1;a.shares[0]=5;a.prices[0]=100;
                long now=System.currentTimeMillis();a.simulation.tax.addBill(0,250,now);
                double legacy=a.assets();
                double[] p=a.worthParts(now);
                ok(p[0]==1500000&&p[1]==1200&&p[4]==500&&p[5]==-900&&p[6]==-250,"independent assets minus dues");
                ok(Math.abs(MainActivity.sumWorth(p)-(a.cash+legacy-250))<.001,"display totals don't reconcile");
                a.showTab(0);ok(a.cityView.plotOfLot(0)==0&&a.cityView.plotOfLot(1)==1,"plot IDs changed");
            });
            shot("04-mumbai-two-businesses");
            step("Menu doors and property/stock Back");
            tap(a.nav.getChildAt(2));ok(a.selectedTab==4&&a.empireView==0,"Menu routing");
            for(String label:new String[]{"Bank","Stocks","Real Estate","Luxuries","Missions","Store","Business Licenses","Cryptocurrency","Taxes"})ok(find(a.content,label)!=null,"menu tile missing "+label);
            shot("05-menu");
            tap(find(a.content,"Stocks"));ok(a.selectedTab==2,"Stocks route");back();ok(a.selectedTab==4&&a.empireView==0,"Stocks Back");
            tap(find(a.content,"Real Estate"));ok(a.selectedTab==3,"Real Estate route");back();ok(a.selectedTab==4&&a.empireView==0,"Property Back");
            tap(find(a.content,"Missions"));ok(a.selectedTab==4&&a.empireView==3,"Missions route");back();ok(a.empireView==0,"Missions Back");
            tap(find(a.content,"Cryptocurrency"));ok(a.empireView==0&&a.selectedTab==4,"Unimplemented route navigated");
            tap(a.nav.getChildAt(0));ok(a.selectedTab==1,"Businesses route");
            tap(a.nav.getChildAt(1));ok(a.selectedTab==0&&a.cityView!=null,"My Empire route");
            out.putString("result","REVAMP_UI "+checks+" assertions; "+pics+" screenshots");finish(Activity.RESULT_OK,out);
        }catch(Throwable e){out.putString("error",phase+": "+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,out);}
    }
}

package in.bharatempire.game;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import java.io.FileOutputStream;
import java.util.HashMap;

public final class HudProbe extends Instrumentation {
    int checks;
    Throwable uiError;
    void ui(Runnable r){uiError=null;runOnMainSync(()->{try{r.run();}catch(Throwable t){uiError=t;}});if(uiError!=null)throw new AssertionError(uiError);}
    MainActivity a;
    void ok(boolean c,String m){checks++;if(!c)throw new AssertionError(m);}
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    View find(View v,String name){
        CharSequence d=v.getContentDescription();
        if(d!=null&&(d.toString().equals(name)||d.toString().startsWith(name)))return v;
        if(v instanceof TextView&&((TextView)v).getText().toString().equals(name))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View m=find(g.getChildAt(i),name);if(m!=null)return m;}}
        return null;
    }
    boolean node(AccessibilityNodeInfo n,String name){
        if(n==null)return false;
        if(n.getText()!=null&&name.equalsIgnoreCase(n.getText().toString().trim()))return true;
        for(int i=0;i<n.getChildCount();i++)if(node(n.getChild(i),name))return true;
        return false;
    }
    boolean see(String name){for(int i=0;i<10;i++){if(node(getUiAutomation().getRootInActiveWindow(),name))return true;SystemClock.sleep(300);}return false;}
    void click(View target){ok(target!=null,"missing control");ui(()->ok(target.performClick(),"no click handler"));SystemClock.sleep(700);}
    void back(){long t=SystemClock.uptimeMillis();for(int k:new int[]{KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP})
        getUiAutomation().injectInputEvent(new KeyEvent(t,SystemClock.uptimeMillis(),k,KeyEvent.KEYCODE_BACK,0),true);
        SystemClock.sleep(520);
    }
    void shot(String name)throws Exception{
        Bitmap b=getUiAutomation().takeScreenshot();ok(b!=null,"no screenshot");
        try(FileOutputStream io=getTargetContext().openFileOutput(name+".png",0)){ok(b.compress(Bitmap.CompressFormat.PNG,100,io),"PNG");}
        b.recycle();
    }
    void phase(String s){Bundle b=new Bundle();b.putString("phase",s);sendStatus(1,b);}
    @Override public void onStart(){
        Bundle ret=new Bundle();
        try{
            MainActivity.introOn=false;CityView.animations=false;
            getTargetContext().getSharedPreferences("bbe_profile",0).edit()
              .putString("company","Mumbai Test Traders").putLong("firstSeen",1).putInt("theme",1)
              .putInt("tutStep",0).putBoolean("reminders",false).commit();
            HashMap<String,Object> f=new HashMap<>();
            f.put("cash",Double.doubleToRawLongBits(1000d));f.put("saved",System.currentTimeMillis());
            ok(new SaveStore(getTargetContext()).save(f,System.currentTimeMillis()),"seed test save");
            phase("Launch HUD revision");
            a=(MainActivity)startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            SystemClock.sleep(850);
            shot("starter-screen");
            phase("Verify visible profile, Net Worth and separate Chai guidance");
            ui(()->{
                ok(a.supplyTrial(),"wrong build");
                ok(a.nav.getChildCount()==3,"navigation changed");
                ok(a.moneyView.isShown()&&a.moneyView.getWidth()>0,"Net Worth number hidden");
                View p=find(a.header,"Profile"),w=(View)a.moneyView.getParent(),b=find(a.content,"Build Chai Stall for");
                Rect pr=new Rect(),wr=new Rect(),br=new Rect(),mr=new Rect();
                ok(p!=null&&p.getGlobalVisibleRect(pr),"profile not visible");
                ok(w.getGlobalVisibleRect(wr)&&pr.right<wr.left,"profile/worth overlap");
                ok(p.getWidth()>=a.dp(48)&&w.getHeight()>=a.dp(48),"touch targets small");
                ok(b!=null&&b.getGlobalVisibleRect(br)&&br.height()>=a.dp(45),"build action off-screen: "+br);
                ok(a.cityView.getGlobalVisibleRect(mr)&&mr.bottom<br.top,"task still overlays map");
                int plot=a.cityView.highlightPlot;
                ok(plot>=0,"wrong plot index");
                float radius=a.dp(10), x=CityView.MAP_PLOTS[plot][0]*a.cityView.getWidth()*CityView.WORLD_W*a.cityView.zoom+a.cityView.panX;
                ok(x>radius&&x<a.cityView.getWidth()-radius,"marked plot is cut off");
            });
            phase("Open profile and balance breakdown");
            click(find(a.header,"Profile"));ok(see("Your profile"),"profile sheet didn't open");
            ok(see("Choose your portrait"),"portrait picker missing");shot("profile-sheet");back();
            click((View)a.moneyView.getParent());ok(see("Net Worth")&&see("Businesses")&&see("Tax bills due"),"worth detail missing");
            shot("worth-sheet");back();
            phase("Build Chai using the relocated control");
            double price=a.chaiPrice(),before=a.cash;
            click(find(a.content,"Build Chai Stall for"));
            ui(()->{ok(a.building(0)||a.owned[0]>0,"Chai build did not begin");
                ok(Math.abs((before-a.cash)-price)<1,"cash debit changed");});
            shot("after-build");
            ret.putString("result","MUMBAI_HUD "+checks+" verified checks; four real Android captures");
            finish(Activity.RESULT_OK,ret);
        }catch(Throwable t){ret.putString("error",android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,ret);}
    }
}

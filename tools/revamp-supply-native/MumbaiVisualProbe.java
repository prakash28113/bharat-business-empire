package in.bharatempire.game;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;

public final class MumbaiVisualProbe extends Instrumentation {
    int checks;Throwable problem;
    void ok(boolean c,String m){checks++;if(!c)throw new AssertionError(m);}
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    View find(View x,String text){
        if(x instanceof TextView&&((TextView)x).getText().toString().startsWith(text))return x;
        if(x instanceof ViewGroup){ViewGroup g=(ViewGroup)x;for(int i=0;i<g.getChildCount();i++){View y=find(g.getChildAt(i),text);if(y!=null)return y;}}
        return null;
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try{
            MainActivity.introOn=false;CityView.animations=false;
            getTargetContext().getSharedPreferences("bbe_profile",0).edit().putString("company","Mumbai Test Traders")
              .putLong("firstSeen",1).putInt("theme",1).putInt("tutStep",99).commit();
            HashMap<String,Object> f=new HashMap<>();
            f.put("cash",Double.doubleToRawLongBits(500000d));f.put("saved",System.currentTimeMillis());
            ok(new SaveStore(getTargetContext()).save(f,System.currentTimeMillis()),"test save");
            sendStatus(1,bundle("stage","Launch separate supply pilot"));
            Intent it=new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            MainActivity a=(MainActivity)startActivitySync(it);
            runOnMainSync(()->{
                try{
                    ok(a.supplyTrial(),"trial disabled");a.running=false;CityView.animations=false;
                    Arrays.fill(a.properties,0);Arrays.fill(a.shares,0);Arrays.fill(a.simulation.building,0);
                    for(int j=0;j<a.owned.length;j++){
                        Arrays.fill(a.owned,0);a.owned[j]=1;a.supplies.load(Collections.emptyMap());
                        double rate=a.simulation.businessGross(j,GameContent.BUSINESS_RATE[j],1)
                                    -a.simulation.businessCosts(j,GameContent.BUSINESS_RATE[j],1);
                        double before=a.cash;
                        double away=a.advance(3600,true);
                        String n=GameContent.BUSINESS_NAMES[j];
                        ok(Math.abs(away-rate*600*.6)<.01,n+" away pay not stock-capped: "+away);
                        ok(Math.abs(a.cash-before-away)<.01,n+" credit");
                        ok(Math.abs(a.advance(60,false))<1e-5,n+" earned online without stock");
                        ok(Math.abs(a.advance(3600,true))<1e-5,n+" earned offline without stock");
                        ok(a.bubbleValue(j)==0,n+" gave alternate unstocked payout");
                    }
                    Arrays.fill(a.owned,0);a.owned[0]=1;a.owned[1]=1;a.cash=100000;
                    a.supplies.load(Collections.emptyMap());
                    a.supplies.activate(0,1);a.supplies.consume(0,1,600);
                    a.supplies.activate(1,1);a.supplies.consume(1,1,600);
                    a.showTab(0);a.cityHost.lotTapped(0);
                    ok(a.supplyPopupShown!=null&&a.supplyPopupShown.isShowing(),"map tap did not open supply sheet");
                    View v=a.supplyPopupShown.getWindow().getDecorView();
                    ok(find(v,"Out of supplies")!=null,"zero stock unclear");
                    ok(find(v,"Net sales • ₹0/min")!=null,"zero sale rate unclear");
                    View refill=find(v,"Refill supplies • ");
                    ok(refill!=null&&refill.isEnabled(),"no available refill");
                    ok(refill.performClick(),"refill click failed");
                    ok(a.supplies.available(0,1)>0&&a.supplies.available(1,1)==0,"refill affected wrong business");
                    ok(find(v,"Selling")!=null,"sales did not visibly resume");
                }catch(Throwable t){problem=t;}
            });
            if(problem!=null)throw new AssertionError(problem);
            android.os.SystemClock.sleep(700);
            Bitmap b=getUiAutomation().takeScreenshot();
            ok(b!=null,"no screenshot");
            try(FileOutputStream io=getTargetContext().openFileOutput("01-chai-stocked.png",0)){ok(b.compress(Bitmap.CompressFormat.PNG,100,io),"PNG not saved");}
            b.recycle();
            out.putString("result","SUPPLY_REVAMP "+checks+" assertions");
            finish(Activity.RESULT_OK,out);
        }catch(Throwable e){out.putString("error",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,out);}
    }
    private Bundle bundle(String k,String v){Bundle b=new Bundle();b.putString(k,v);return b;}
}

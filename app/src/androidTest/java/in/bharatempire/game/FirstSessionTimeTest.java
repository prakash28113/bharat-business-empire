package in.bharatempire.game;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.uiautomator.*;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Measures real time to reach Kirana from a fresh save using only visible, free actions: build Chai, start and collect hustles. No tips, ads, packs or gifts. */
@RunWith(AndroidJUnit4.class)
public class FirstSessionTimeTest extends FirstSessionBase {
 @Test public void measureAdFreeTimeToKirana()throws Exception{
  freshSave(1);long cap=75L;
  try(ActivityScenario<MainActivity> sc=ActivityScenario.launch(MainActivity.class)){
   assertTrue(tap("START MY EMPIRE",15000));long t0=System.currentTimeMillis();
   assertTrue(tap("Build Chai Stall",8000));int started=0,collected=0;boolean opened=false;long tAff=-1,tBuy=-1,tBuilt=-1;long lastLog=0;boolean shotShort=false;
   while(System.currentTimeMillis()-t0<cap*60_000L){
    dismissSystemDialogs();
    if(tAff<0){final boolean[] aff={false};sc.onActivity(app->aff[0]=app.cash>=app.kiranaPrice());if(aff[0]){tAff=System.currentTimeMillis()-t0;System.out.println("QA_AFFORDABLE seconds="+tAff/1000);}}
    if(tap("Open Kirana • ",300)){opened=true;tBuy=System.currentTimeMillis()-t0;System.out.println("QA_BOUGHT seconds="+tBuy/1000);break;}
    if(has("Collect ₹")){final double[] c0={0};sc.onActivity(app->c0[0]=app.cash);UiObject2 o=device.findObject(By.textStartsWith("Collect ₹"));String label=o==null?"?":o.getText();if(tap("Collect ₹",300)){collected++;final double[] c1={0};sc.onActivity(app->c1[0]=app.cash);System.out.println("QA_COLLECT '"+label+"' cashBefore="+c0[0]+" cashAfter="+c1[0]+" min="+((System.currentTimeMillis()-t0)/60000.0));}continue;}
    if(has("Start hustle")){UiObject2 o=device.findObject(By.textStartsWith("Start hustle"));String label=o==null?"?":o.getText();if(tap("Start hustle",300)){started++;System.out.println("QA_START '"+label+"' min="+((System.currentTimeMillis()-t0)/60000.0));}continue;}
    if(!shotShort&&has("more to open Kirana")){shot("time-shortfall-start");shotShort=true;}
    long now=System.currentTimeMillis();
    if(now-lastLog>120_000){lastLog=now;final double[] c={0};sc.onActivity(app->c[0]=app.cash);System.out.println("QA_PROGRESS min="+((now-t0)/60000.0)+" cash="+c[0]+" started="+started+" collected="+collected);}
    Thread.sleep(3000);
   }
   if(opened){long limit=System.currentTimeMillis()+6*60_000L;while(System.currentTimeMillis()<limit){final boolean[] done={false};sc.onActivity(app->done[0]=app.owned[1]>0&&!app.building(1));if(done[0]){tBuilt=System.currentTimeMillis()-t0;break;}Thread.sleep(1000);}System.out.println("QA_BUILT seconds="+(tBuilt<0?-1:tBuilt/1000));System.out.println("QA_KIRANA_TIMES affordable="+(tAff<0?-1:tAff/1000)+"s bought="+tBuy/1000+"s construction_finished="+(tBuilt<0?-1:tBuilt/1000)+"s");}
   long sec=(System.currentTimeMillis()-t0)/1000;
   System.out.println("QA_KIRANA opened="+opened+" seconds="+sec+" hustlesStarted="+started+" hustlesCollected="+collected);
   shot(opened?"time-kirana-affordable":"time-kirana-not-reached");
   assertTrue("Kirana not reached within "+cap+" min (see QA_KIRANA)",opened);
  }
 }
}

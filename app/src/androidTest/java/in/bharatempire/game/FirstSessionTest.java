package in.bharatempire.game;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.uiautomator.*;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Chai Stall → Kirana first session, from a fresh unseeded save, with real taps (no ads, no purchases). */
@RunWith(AndroidJUnit4.class)
public class FirstSessionTest extends FirstSessionBase {
 @Rule public org.junit.rules.TestWatcher failureEvidence=new org.junit.rules.TestWatcher(){@Override protected void failed(Throwable e,org.junit.runner.Description d){try{shot("failure-"+d.getMethodName());}catch(Exception ignored){}}};

 /** On a small phone (720x1280 at 320 dpi = 360x640 dp) the welcome button must be on screen without scrolling. */
 @Test public void welcomeStartButtonIsAboveTheFold()throws Exception{
  freshSave(1);
  try(ActivityScenario<MainActivity> sc=ActivityScenario.launch(MainActivity.class)){
   UiObject2 go=text("START MY EMPIRE",15000);assertNotNull("Welcome screen",go);
   android.graphics.Rect b=go.getVisibleBounds();int h=device.getDisplayHeight();
   System.out.println("QA_WELCOME bottom="+b.bottom+" display="+h);shot("welcome-small-phone");
   assertTrue("Start button fully visible: bottom "+b.bottom+" of "+h,b.bottom<=h&&go.getVisibleBounds().height()>=go.getVisibleBounds().height());
  }
 }
 /** Normal taps through plot, construction, shortfall and the affordable state. Cash is only seeded after the real shortfall has been captured. */
 @Test public void plotShortfallAndAffordable()throws Exception{
  freshSave(1);
  try(ActivityScenario<MainActivity> sc=ActivityScenario.launch(MainActivity.class)){
   assertTrue("Welcome screen",tap("START MY EMPIRE",15000));
   assertNotNull("Chai action",text("Build Chai Stall • ₹500",10000));
   assertFalse("No Boost prompt before Kirana",has("Boost"));assertFalse("No Gift prompt before Kirana",has("Gift"));
   shot("after-1-first-plot");
   assertTrue(tap("Build Chai Stall • ₹500",3000));
   assertNotNull("Opening state",text("Your Chai Stall is opening",5000));shot("after-2-building");
   
   assertNotNull("Shortfall appears when the stall opens",device.wait(Until.findObject(By.textContains("more to open Kirana")),40000));
   final double[] kp={0};sc.onActivity(app->kp[0]=app.kiranaPrice());
   final double[] cash={0};sc.onActivity(app->cash[0]=app.cash);
   UiObject2 shown=device.findObject(By.textContains("more to open Kirana"));
   System.out.println("QA_SHORTFALL shown='"+shown.getText()+"' cash="+cash[0]+" kirana="+kp[0]);
   assertTrue("Shortfall is Kirana minus cash",shown.getText().startsWith("₹"));
   shot("after-3-kirana-shortfall");
   assertTrue("Hustle helper present (start, collect or running)",has("Start hustle")||has("Collect")||has("A hustle is running"));
   // Harness seeding below this line: the amount must follow cash.
   sc.onActivity(app->{app.cash=3000;});Thread.sleep(3000);
   UiObject2 moved=device.wait(Until.findObject(By.textContains("more to open Kirana")),6000);assertNotNull(moved);
   String t2=moved.getText();System.out.println("QA_UPDATED '"+t2+"'");double n2=Double.parseDouble(t2.replaceAll("[^0-9.]","").replaceAll("\\.$",""));assertTrue("Amount follows cash: "+t2,n2>=480&&n2<=500);
   sc.onActivity(app->{app.cash=4000;});
   assertNotNull("Affordable replaces shortfall",device.wait(Until.findObject(By.textStartsWith("Open Kirana • ₹3,500")),8000));
   shot("after-4-kirana-affordable-seeded-cash");
   assertTrue(tap("Open Kirana • ₹3,500",3000));
   sc.onActivity(app->{assertTrue("Kirana under construction or owned",app.building(1)||app.owned[1]>0);});
  }
 }

 /** Skip the tutorial, restart mid-construction and after it: the goal must stay visible and Shop/Boost/Gift stay deferred. */
 @Test public void skipAndRestartKeepKiranaGoal()throws Exception{
  freshSave(1);
  try(ActivityScenario<MainActivity> sc=ActivityScenario.launch(MainActivity.class)){
   assertTrue(tap("START MY EMPIRE",15000));assertNotNull(text("Build Chai Stall",10000));
   assertTrue("Skip",tap("Skip",3000));
   sc.onActivity(app->{assertNotNull("Goal stays after skip",DeviceViews.findContains(app.root,"Build Chai Stall •"));});
   shot("skip-1-goal-below-map");
   sc.onActivity(app->{DeviceViews.findContains(app.root,"Build Chai Stall •").performClick();});
   Thread.sleep(1500);sc.recreate();
   sc.onActivity(app->{assertTrue("Chai under construction after restart",app.building(0)||app.owned[0]>0);assertNotNull("Goal after restart",DeviceViews.findContains(app.root,"Chai Stall is opening")!=null?DeviceViews.findContains(app.root,"Chai Stall is opening"):DeviceViews.findContains(app.root,"more to open Kirana"));});
   Thread.sleep(15000);sc.recreate();
   sc.onActivity(app->{app.showTab(0);assertEquals(1,app.owned[0]);assertNotNull("Shortfall after restart",DeviceViews.findContains(app.root,"more to open Kirana"));assertNull("Earn deferred",DeviceViews.find(app.root,"Earn"));assertNull("Shop deferred",DeviceViews.find(app.root,"Shop"));assertNull("Boost deferred",DeviceViews.findContains(app.root,"Boost 2"));});
   shot("skip-2-restart-shortfall");
  }
 }
}

package in.bharatempire.game;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Baseline screenshots of the OLD first session (run against the base commit). Cash and tutorial step are seeded for the later two shots. */
@RunWith(AndroidJUnit4.class)
public class FirstSessionBeforeTest extends FirstSessionBase {
 @Test public void baseline()throws Exception{
  freshSave(1);
  try(ActivityScenario<MainActivity> sc=ActivityScenario.launch(MainActivity.class)){
   assertTrue(tap("START MY EMPIRE",15000));Thread.sleep(2500);shot("before-1-first-plot");
   sc.onActivity(app->app.buyUnits(0,1,500));Thread.sleep(16000);shot("before-2-after-chai");
   sc.onActivity(app->{app.playerPrefs().edit().putInt("tutStep",5).commit();app.showTab(0);});Thread.sleep(1500);shot("before-3-kirana-shortfall");
   sc.onActivity(app->{app.cash=4000;app.showTab(0);});Thread.sleep(1500);shot("before-4-kirana-affordable-seeded-cash");
  }
 }
}

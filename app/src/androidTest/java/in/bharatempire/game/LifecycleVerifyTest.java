package in.bharatempire.game;
import androidx.test.ext.junit.runners.AndroidJUnit4;import androidx.test.platform.app.InstrumentationRegistry;import androidx.test.core.app.ActivityScenario;
import org.junit.Test;import org.junit.runner.RunWith;import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class) public class LifecycleVerifyTest {
 static{CityView.animations=false;}
 @Test public void verify(){assertTrue("QA variant",InstrumentationRegistry.getInstrumentation().getTargetContext().getPackageName().endsWith(".qa"));try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{assertTrue("Cash after force-stop restart: "+app.cash+" income="+app.income()+" debt="+app.simulation.debt,app.cash>=123456);assertEquals(3,app.owned[0]);assertEquals(4,app.shares[0]);assertEquals(1,app.properties[0]);assertEquals(2,app.tapLevel);assertEquals(1,app.rewardMask);});}}
}

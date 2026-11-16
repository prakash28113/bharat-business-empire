package in.bharatempire.game;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.core.app.ActivityScenario;
import org.junit.Test;import org.junit.runner.RunWith;import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class) public class LifecycleSeedTest {
 @Test public void seed(){assertTrue(InstrumentationRegistry.getInstrumentation().getTargetContext().getPackageName().endsWith(".qa"));try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.cash=123456;app.xp=9000;app.owned[0]=3;app.shares[0]=4;app.properties[0]=1;app.tapLevel=2;app.rewardMask=1;app.lastSaved=System.currentTimeMillis();app.save();});}}
}

package in.bharatempire.game;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.core.app.ActivityScenario;
import org.junit.Test;import org.junit.runner.RunWith;import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class) public class LifecycleSeedTest {
 static{CityView.animations=false;}
 @Test public void seed(){assertTrue(InstrumentationRegistry.getInstrumentation().getTargetContext().getPackageName().endsWith(".qa"));android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();for(String name:new String[]{"empire_v2.save","empire_v2.previous"})new android.util.AtomicFile(new java.io.File(context.getFilesDir(),name)).delete();assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().clear().commit());
  java.util.Map<String,Object> clean=new java.util.HashMap<>();clean.put("cash",Double.doubleToRawLongBits(1000));clean.put("xp",Double.doubleToRawLongBits(0));clean.put("saved",System.currentTimeMillis());assertTrue("Clean seed save",new SaveStore(InstrumentationRegistry.getInstrumentation().getTargetContext()).save(clean,System.currentTimeMillis()));
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{assertTrue("Seed starts without debt",app.simulation.debt==0);assertTrue("Seed income is non-negative",app.income()>=0||app.owned[0]==0);app.cash=123456;app.xp=9000;app.owned[0]=3;app.shares[0]=4;app.properties[0]=1;app.tapLevel=2;app.rewardMask=1;app.lastSaved=System.currentTimeMillis();app.save();});}}
}

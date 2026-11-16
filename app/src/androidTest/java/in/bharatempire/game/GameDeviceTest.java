package in.bharatempire.game;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.UiDevice;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class GameDeviceTest {
 Context context;
 @Before public void isolatedFixture()throws Exception {context=InstrumentationRegistry.getInstrumentation().getTargetContext();assertTrue("Tests require disposable QA variant",context.getPackageName().endsWith(".qa"));
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"}){new android.util.AtomicFile(new File(context.getFilesDir(),name)).delete();}
  assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().clear().commit());
 }
 static View find(View view,String prefix){if(view instanceof TextView&&((TextView)view).getText().toString().startsWith(prefix))return view;if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=find(group.getChildAt(i),prefix);if(found!=null)return found;}}return null;}
 static void click(MainActivity app,String prefix){View target=find(app.root,prefix);assertNotNull("Missing control "+prefix,target);assertTrue(target.performClick());}
 void fixture(){Map<String,Object> state=new HashMap<>();state.put("cash",Double.doubleToRawLongBits(100000000));state.put("xp",Double.doubleToRawLongBits(40000));state.put("saved",System.currentTimeMillis());assertTrue(new SaveStore(context).save(state,System.currentTimeMillis()));}
 void screenshot(String name)throws Exception {File folder=new File(context.getExternalFilesDir(null),"qa-screenshots");assertTrue(folder.isDirectory()||folder.mkdirs());assertTrue(UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).takeScreenshot(new File(folder,name+".png")));}
 @Test public void dashboardNavigationAndScreenshots()throws Exception {fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){for(int tab=0;tab<5;tab++){final int selected=tab;scenario.onActivity(app->{app.showTab(selected);assertEquals(selected,app.selectedTab);assertTrue(app.moneyView.isShown());assertTrue(app.nav.getHeight()>0);});screenshot("tab-"+tab);}scenario.onActivity(app->{app.showTab(3);app.onBackPressed();assertEquals(0,app.selectedTab);});}}
 @Test public void businessPurchaseAndHustleUpgradePersist(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.showTab(1);click(app,"BUY BUSINESS");assertEquals(1,app.owned[0]);assertEquals(.5,app.income(),.001);app.showTab(0);click(app,"UPGRADE");assertEquals(1,app.tapLevel);assertEquals("Upgrade must be durable before pause", "1",new SaveStore(context).load(Collections.emptyMap(),System.currentTimeMillis()).get("tapLevel"));});scenario.recreate();scenario.onActivity(app->{assertEquals(1,app.owned[0]);assertEquals(1,app.tapLevel);});}}
 @Test public void stockAndPropertyConfirmation(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.showTab(2);click(app,"BUY 1");});UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());assertTrue(device.wait(androidx.test.uiautomator.Until.hasObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))),3000));device.findObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))).click();scenario.onActivity(app->{assertEquals(1,app.shares[0]);click(app,"SELL 1");});assertTrue(device.wait(androidx.test.uiautomator.Until.hasObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))),3000));device.findObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))).click();scenario.onActivity(app->{assertEquals(0,app.shares[0]);app.showTab(3);click(app,"BUY PROPERTY");});assertTrue(device.wait(androidx.test.uiautomator.Until.hasObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))),3000));device.findObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))).click();scenario.onActivity(app->{assertEquals(1,app.properties[0]);app.save();});scenario.recreate();scenario.onActivity(app->assertEquals(1,app.properties[0]));}}
 @Test public void dailyRewardAndAchievementCannotRepeat(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.showTab(0);click(app,"CLAIM ₹1,000");assertEquals(app.utcDay(),app.dailyClaimDay);assertNull(find(app.root,"CLAIM ₹1,000"));app.owned[0]=1;app.showTab(4);click(app,"CLAIM REWARD");assertEquals(1,app.rewardMask&1);app.save();});scenario.recreate();scenario.onActivity(app->assertEquals(1,app.rewardMask&1));}}
 @Test public void corruptedPrimaryRecoversPrevious()throws Exception {SaveStore store=new SaveStore(context);Map<String,Object> state=new HashMap<>();state.put("b0",3);assertTrue(store.save(state,1000));state.put("b0",4);assertTrue(store.save(state,1000));try(FileOutputStream out=new FileOutputStream(new File(context.getFilesDir(),"empire_v2.save"))){out.write(new byte[]{1,2});}assertEquals("3",store.load(Collections.emptyMap(),1000).get("b0"));}
 @Test public void offlineCapAndPassiveIncome(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.owned[0]=10;assertEquals(5,app.income(),0);assertEquals(72000,Economy.offline(app.income(),0,86400000),0);assertEquals(0,Economy.offline(app.income(),10000,0),0);});}}

 @Test public void interruptedAtomicWriteRecoversCommittedProgress()throws Exception {
  SaveStore store=new SaveStore(context);Map<String,Object> state=new HashMap<>();state.put("b0",7);
  assertTrue(store.save(state,System.currentTimeMillis()));
  android.util.AtomicFile atomic=new android.util.AtomicFile(new File(context.getFilesDir(),"empire_v2.save"));
  // Simulate process loss after a partial write, before finishWrite/failWrite.
  try(FileOutputStream output=atomic.startWrite()){output.write(new byte[]{1,2,3});output.flush();}
  assertEquals("7",new SaveStore(context).load(Collections.emptyMap(),System.currentTimeMillis()).get("b0"));
 }
 @Test public void legacyPreferencesMigrateOnRealDevice()throws Exception {
  assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().putLong("cash",Double.doubleToRawLongBits(54321)).putInt("b0",2).putInt("tapLevel",3).putLong("saved",System.currentTimeMillis()).commit());
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{assertEquals(2,app.owned[0]);assertEquals(3,app.tapLevel);assertTrue(app.cash>=54321);assertTrue(new File(context.getFilesDir(),"empire_v2.save").isFile());});
  }
  assertEquals(2,context.getSharedPreferences("empire_save_v1",0).getInt("b0",0));
 }
}

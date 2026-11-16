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
 @Rule public org.junit.rules.TestWatcher failureEvidence=new org.junit.rules.TestWatcher(){@Override protected void failed(Throwable error,org.junit.runner.Description description){try{screenshot("failure-"+description.getMethodName());UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).dumpWindowHierarchy(new File(context.getExternalFilesDir(null),"qa-screenshots/failure-window.xml"));java.io.StringWriter stack=new java.io.StringWriter();error.printStackTrace(new PrintWriter(stack));for(String line:stack.toString().split("\n"))System.out.println("QA_FAILURE "+description.getMethodName()+" "+line);}catch(Exception capture){System.out.println("QA_FAILURE capture "+capture);}}};
 @Before public void isolatedFixture()throws Exception {context=InstrumentationRegistry.getInstrumentation().getTargetContext();assertTrue("Tests require disposable QA variant",context.getPackageName().endsWith(".qa"));
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"}){new android.util.AtomicFile(new File(context.getFilesDir(),name)).delete();}
  assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().clear().commit());
 }
 static View find(View view,String prefix){if(view instanceof TextView&&((TextView)view).getText().toString().startsWith(prefix))return view;if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=find(group.getChildAt(i),prefix);if(found!=null)return found;}}return null;}
 static void click(MainActivity app,String prefix){View target=find(app.root,prefix);assertNotNull("Missing control "+prefix,target);assertTrue(target.performClick());}
 void chooseDialogItem(String prefix,String label)throws Exception{
  try{
   androidx.test.espresso.ViewInteraction action=androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withText(org.hamcrest.CoreMatchers.startsWith(prefix)))
    .inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog());
   action.check(androidx.test.espresso.assertion.ViewAssertions.matches(androidx.test.espresso.matcher.ViewMatchers.isDisplayed()));
   screenshot("dialog-"+label.replace(' ','-'));
   action.perform(androidx.test.espresso.action.ViewActions.click());
   InstrumentationRegistry.getInstrumentation().waitForIdleSync();
  }catch(RuntimeException|AssertionError error){
   try{screenshot("dialog-failure-"+label.replace(' ','-'));}catch(Exception capture){System.out.println("QA_FAILURE dialog capture "+capture);}
   throw error;
  }
 }
 void fixture(){Map<String,Object> state=new HashMap<>();state.put("cash",Double.doubleToRawLongBits(100000000));state.put("xp",Double.doubleToRawLongBits(40000));state.put("saved",System.currentTimeMillis());assertTrue(new SaveStore(context).save(state,System.currentTimeMillis()));}
 void screenshot(String name)throws Exception {InstrumentationRegistry.getInstrumentation().waitForIdleSync();UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();File folder=new File(context.getExternalFilesDir(null),"qa-screenshots");assertTrue(folder.isDirectory()||folder.mkdirs());File target=new File(folder,name+".png");assertTrue(UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).takeScreenshot(target));android.graphics.Bitmap original=android.graphics.BitmapFactory.decodeFile(target.getAbsolutePath());android.graphics.Bitmap preview=android.graphics.Bitmap.createScaledBitmap(original,270,Math.max(1,original.getHeight()*270/original.getWidth()),true);ByteArrayOutputStream image=new ByteArrayOutputStream();preview.compress(android.graphics.Bitmap.CompressFormat.JPEG,65,image);String encoded=android.util.Base64.encodeToString(image.toByteArray(),android.util.Base64.NO_WRAP);int parts=(encoded.length()+2999)/3000;for(int part=0;part<parts;part++)System.out.println("QA_IMAGE_"+name+"_"+part+"_"+parts+"="+encoded.substring(part*3000,Math.min(encoded.length(),(part+1)*3000)));preview.recycle();if(original!=preview)original.recycle();}
 @Test public void dashboardNavigationAndScreenshots()throws Exception {fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){for(int tab=0;tab<5;tab++){final int selected=tab;scenario.onActivity(app->{app.showTab(selected);assertEquals(selected,app.selectedTab);assertTrue(app.moneyView.isShown());assertTrue(app.nav.getHeight()>0);});screenshot("tab-"+tab);}scenario.onActivity(app->{app.showTab(3);app.onBackPressed();assertEquals(0,app.selectedTab);});}}
 @Test public void businessPurchaseAndHustleUpgradePersist(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.showTab(1);click(app,"BUY BUSINESS");assertEquals(1,app.owned[0]);assertEquals(.44,app.income(),.001);app.showTab(0);click(app,"UPGRADE");assertEquals(1,app.tapLevel);assertEquals("Upgrade must be durable before pause", "1",new SaveStore(context).load(Collections.emptyMap(),System.currentTimeMillis()).get("tapLevel"));});scenario.recreate();scenario.onActivity(app->{assertEquals(1,app.owned[0]);assertEquals(1,app.tapLevel);});}}
 @Test public void stockAndPropertyConfirmation(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.showTab(2);click(app,"BUY 1");});UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());assertTrue(device.wait(androidx.test.uiautomator.Until.hasObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))),3000));device.findObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))).click();scenario.onActivity(app->{assertEquals(1,app.shares[0]);click(app,"SELL 1");});assertTrue(device.wait(androidx.test.uiautomator.Until.hasObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))),3000));device.findObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))).click();scenario.onActivity(app->{assertEquals(0,app.shares[0]);app.showTab(3);click(app,"BUY PROPERTY");});assertTrue(device.wait(androidx.test.uiautomator.Until.hasObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))),3000));device.findObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))).click();scenario.onActivity(app->{assertEquals(1,app.properties[0]);app.save();});scenario.recreate();scenario.onActivity(app->assertEquals(1,app.properties[0]));}}
 @Test public void dailyRewardAndAchievementCannotRepeat(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.showTab(0);click(app,"CLAIM ₹1,000");assertEquals(app.utcDay(),app.dailyClaimDay);assertNull(find(app.root,"CLAIM ₹1,000"));app.owned[0]=1;app.showTab(4);click(app,"CLAIM REWARD");assertEquals(1,app.rewardMask&1);app.save();});scenario.recreate();scenario.onActivity(app->assertEquals(1,app.rewardMask&1));}}
 @Test public void corruptedPrimaryRecoversPrevious()throws Exception {SaveStore store=new SaveStore(context);Map<String,Object> state=new HashMap<>();state.put("b0",3);assertTrue(store.save(state,1000));state.put("b0",4);assertTrue(store.save(state,1000));try(FileOutputStream out=new FileOutputStream(new File(context.getFilesDir(),"empire_v2.save"))){out.write(new byte[]{1,2});}assertEquals("3",store.load(Collections.emptyMap(),1000).get("b0"));}
 @Test public void offlineCapAndPassiveIncome(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.owned[0]=10;assertEquals(4.4,app.income(),.00001);assertEquals(63360,Economy.offline(app.income(),0,86400000),.00001);assertEquals(0,Economy.offline(app.income(),10000,0),0);});}}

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

 @Test public void responsiveLayoutsAndLargeFonts()throws Exception {
  fixture();UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
  int density=context.getResources().getDisplayMetrics().densityDpi;
  try{
   int[][] modes={{960,1600,480},{1080,2400,420},{1920,1080,480}};
   for(int mode=0;mode<modes.length;mode++){
    int[] size=modes[mode];device.executeShellCommand("wm size "+size[0]+"x"+size[1]);device.executeShellCommand("wm density "+size[2]);device.executeShellCommand("settings put system font_scale "+(mode==2?"1.3":"1.5"));
    try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
     device.waitForIdle();for(int tab=0;tab<5;tab++){final int selected=tab;scenario.onActivity(app->app.showTab(selected));device.waitForIdle();scenario.onActivity(app->{android.graphics.Rect visible=new android.graphics.Rect();assertTrue(app.nav.getGlobalVisibleRect(visible));assertEquals(app.nav.getHeight(),visible.height());assertTrue("Content viewport too small",app.scroll.getHeight()>=app.dp(48));for(int i=0;i<5;i++){assertTrue(app.nav.getChildAt(i).getHeight()>=app.dp(48));TextView label=(TextView)((ViewGroup)app.nav.getChildAt(i)).getChildAt(1);assertNotNull(label.getLayout());for(int line=0;line<label.getLineCount();line++){assertEquals("Navigation label ellipsized",0,label.getLayout().getEllipsisCount(line));assertTrue("Navigation label clipped: "+label.getText()+" width="+label.getWidth()+" line="+label.getLayout().getLineWidth(line)+" font="+app.getResources().getConfiguration().fontScale,label.getLayout().getLineWidth(line)<=label.getWidth()+1);}}assertTrue(app.moneyView.getWidth()>0);});screenshot("layout-"+mode+"-tab-"+tab);}
    }
   }
  }finally{device.executeShellCommand("settings put system font_scale 1.0");device.executeShellCommand("wm size 1080x2400");device.executeShellCommand("wm density "+density);}
 }
 @Test public void employeeBankAndPropertyProgressSurviveRecreation()throws Exception {
  fixture();UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.owned[0]=2;app.properties[0]=1;app.save();});device.waitForIdle();scenario.onActivity(app->{app.businessActions(0);});
   chooseDialogItem("Recruit employee","recruit employee");
   scenario.onActivity(app->{assertEquals("Recruit callback completed",1,app.simulation.staff[0]);app.banking();});
   chooseDialogItem("View financial statement","financial statement");
   chooseDialogItem("Close","statement close");
   scenario.onActivity(app->app.banking());
   chooseDialogItem("Deposit ₹1,000","deposit savings");
   scenario.onActivity(app->{assertTrue("Deposit callback completed",app.simulation.savings>=1000);assertTrue("Deposit is immediately durable",Simulation.bits(new SaveStore(context).load(Collections.emptyMap(),System.currentTimeMillis()),"savings")>=1000);app.propertyActions(0);});
   chooseDialogItem("Upgrade •","upgrade property");
   scenario.recreate();scenario.onActivity(app->{assertEquals(1,app.simulation.staff[0]);assertTrue(app.simulation.savings>=1000);assertEquals(1,app.simulation.propertyUpgrades[0]);});
  }
 }
 @Test public void sustainedNavigationProbe()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());device.executeShellCommand("dumpsys gfxinfo "+context.getPackageName()+" reset");for(int round=0;round<30;round++){final int tab=round%5;scenario.onActivity(app->{long start=android.os.SystemClock.elapsedRealtimeNanos();app.showTab(tab);System.out.println("QA_NAV tab="+tab+" build_ms="+((android.os.SystemClock.elapsedRealtimeNanos()-start)/1000000.0));});device.waitForIdle(250);scenario.onActivity(app->app.scroll.scrollTo(0,Math.min(app.content.getHeight(),600)));}
   scenario.onActivity(app->{assertTrue(app.root.isShown());assertTrue(app.cash>=0);});screenshot("sustained-navigation");String frames=device.executeShellCommand("dumpsys gfxinfo "+context.getPackageName());String memory=device.executeShellCommand("dumpsys meminfo "+context.getPackageName());for(String line:(frames+"\n"+memory).split("\n"))if(line.contains("Total frames")||line.contains("Janky frames")||line.contains("percentile")||line.contains("TOTAL PSS")||line.contains("TOTAL RSS"))System.out.println("QA_PERF "+line);File dir=new File(context.getExternalFilesDir(null),"qa-screenshots");try(PrintWriter writer=new PrintWriter(new File(dir,"sustained-performance.txt"))){writer.println(frames);writer.println(memory);}
  }
 }

 @Test public void hugeCurrencyFitsHeader()throws Exception {fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.cash=1e100;app.xp=1e100;app.showTab(0);});UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();scenario.onActivity(app->{assertFalse(app.moneyView.getText().toString().contains("Infinity"));assertTrue(app.moneyView.getLayout().getLineWidth(0)<=app.moneyView.getWidth()+1);});screenshot("large-numbers");}}

 @Test public void marketTickPreservesChartAndScroll(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.showTab(2);MainActivity.MarketChartView chart=app.marketChart;app.marketMove();assertSame(chart,app.marketChart);assertEquals(app.prices[0],app.history[app.history.length-1],0);});}}
 @Test public void movedStockQuoteCannotChargePlayer()throws Exception {fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.tradeStock(0,true);app.prices[0]*=1.01;});UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());assertTrue(device.wait(androidx.test.uiautomator.Until.hasObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))),10000));device.findObject(androidx.test.uiautomator.By.text(java.util.regex.Pattern.compile("(?i)confirm"))).click();device.waitForIdle();scenario.onActivity(app->assertEquals(0,app.shares[0]));}}
}

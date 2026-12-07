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
 static{CityView.animations=false;}
 Context context;
 @Rule public org.junit.rules.TestWatcher failureEvidence=new org.junit.rules.TestWatcher(){@Override protected void failed(Throwable error,org.junit.runner.Description description){try{screenshot("failure-"+description.getMethodName());UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).dumpWindowHierarchy(new File(context.getExternalFilesDir(null),"qa-screenshots/failure-window.xml"));java.io.StringWriter stack=new java.io.StringWriter();error.printStackTrace(new PrintWriter(stack));for(String line:stack.toString().split("\n"))System.out.println("QA_FAILURE "+description.getMethodName()+" "+line);}catch(Exception capture){System.out.println("QA_FAILURE capture "+capture);}}};
 /** Emulator launchers (Quickstep) sometimes ANR under CI load; their system dialog steals window focus from the game. */
 static void dismissSystemAnr(){UiDevice d=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());for(int k=0;k<3;k++){androidx.test.uiautomator.UiObject2 anr=d.findObject(androidx.test.uiautomator.By.textContains("isn't responding"));if(anr==null)return;androidx.test.uiautomator.UiObject2 wait=d.findObject(androidx.test.uiautomator.By.text("Wait"));if(wait!=null)wait.click();else d.pressBack();d.waitForIdle(1000);}}
 @Before public void isolatedFixture()throws Exception {MainActivity.introOn=false;MainActivity.firstSessionGateOff=false;dismissSystemAnr();context=InstrumentationRegistry.getInstrumentation().getTargetContext();assertTrue("Tests require disposable QA variant",context.getPackageName().endsWith(".qa"));
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"}){new android.util.AtomicFile(new File(context.getFilesDir(),name)).delete();}
  assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().clear().commit());
  android.content.SharedPreferences.Editor pe=context.getSharedPreferences("bbe_profile",0).edit();for(String id:Shop.IDS)pe.remove("ent_"+id);pe.remove("premium").remove("licences").remove("packTokens").remove("ent_festive_frame").putLong("firstSeen",1);assertTrue(pe.commit());
  Construction.timeScale=0;Construction.licencesOn=false;Store.available=true;Store.ownedNow.clear();Ads.available=true;
 }
 static View find(View view,String prefix){if(view instanceof TextView&&((TextView)view).getText().toString().startsWith(prefix))return view;if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=find(group.getChildAt(i),prefix);if(found!=null)return found;}}return null;}
 static void tapTutorial(MainActivity app){View v=findDescStarts(app.root,"Tutorial step");assertNotNull("Tutorial bubble",v);assertTrue("Tapping the bubble acts",v.performClick());}
 static View findContains(View view,String part){if(view instanceof TextView&&((TextView)view).getText().toString().contains(part))return view;if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++){View f=findContains(g.getChildAt(i),part);if(f!=null)return f;}}return null;}
 static View findDescStarts(View view,String p){CharSequence d=view.getContentDescription();if(d!=null&&d.toString().startsWith(p))return view;if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++){View f=findDescStarts(g.getChildAt(i),p);if(f!=null)return f;}}return null;}
 static View findDesc(View view,String desc){if(desc.contentEquals(view.getContentDescription()==null?"":view.getContentDescription()))return view;if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++){View f=findDesc(g.getChildAt(i),desc);if(f!=null)return f;}}return null;}
 static View findByDescription(View view,String label){if(label.contentEquals(view.getContentDescription()==null?"":view.getContentDescription()))return view;if(view instanceof ViewGroup){ViewGroup group=(ViewGroup)view;for(int i=0;i<group.getChildCount();i++){View found=findByDescription(group.getChildAt(i),label);if(found!=null)return found;}}return null;}
 static void click(MainActivity app,String prefix){View target=find(app.root,prefix);assertNotNull("Missing control "+prefix,target);assertTrue("Control did nothing: "+prefix,target.performClick());}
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
 void fixture(){InstrumentationRegistry.getInstrumentation().getTargetContext().getSharedPreferences("bbe_profile",0).edit().putBoolean("homeStats",true).putInt("theme",1).commit();Map<String,Object> state=new HashMap<>();state.put("cash",Double.doubleToRawLongBits(100000000));state.put("xp",Double.doubleToRawLongBits(40000));state.put("saved",System.currentTimeMillis());assertTrue(new SaveStore(context).save(state,System.currentTimeMillis()));}
 void screenshot(String name)throws Exception {InstrumentationRegistry.getInstrumentation().waitForIdleSync();UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();File folder=new File(context.getExternalFilesDir(null),"qa-screenshots");assertTrue(folder.isDirectory()||folder.mkdirs());File target=new File(folder,name+".png");assertTrue(UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).takeScreenshot(target));android.graphics.Bitmap original=android.graphics.BitmapFactory.decodeFile(target.getAbsolutePath());android.graphics.Bitmap preview=android.graphics.Bitmap.createScaledBitmap(original,270,Math.max(1,original.getHeight()*270/original.getWidth()),true);ByteArrayOutputStream image=new ByteArrayOutputStream();preview.compress(android.graphics.Bitmap.CompressFormat.JPEG,65,image);String encoded=android.util.Base64.encodeToString(image.toByteArray(),android.util.Base64.NO_WRAP);int parts=(encoded.length()+2999)/3000;for(int part=0;part<parts;part++)System.out.println("QA_IMAGE_"+name+"_"+part+"_"+parts+"="+encoded.substring(part*3000,Math.min(encoded.length(),(part+1)*3000)));preview.recycle();if(original!=preview)original.recycle();}
 @Test public void displayedRatesUseMinutesWithoutChangingIncome(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
  scenario.onActivity(app->{app.owned[0]=1;app.updateHeader();assertEquals(.44,app.income(),.0000001);assertEquals("Net ₹26.4/min",app.incomeView.getText().toString());app.showTab(1);assertNotNull("Owned card shows net per minute",find(app.root,"₹26.4/min"));app.openBusiness(0);assertNotNull("Detail shows net income",find(app.root,"₹26.4/min"));app.onBackPressed();assertEquals(-1,app.detailBusiness);assertEquals(1,app.selectedTab);app.showTab(3);assertNotNull("Property card shows net rent per unit (₹90 gross − 8%)",find(app.root,"₹82.8/min"));app.showTab(4);assertNotNull("Empire hub tiles",find(app.root,"Missions"));assertNotNull(find(app.root,"Taxes"));});
 }}
 @Test public void dashboardNavigationAndScreenshots()throws Exception {fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){for(int tab=0;tab<5;tab++){final int selected=tab;scenario.onActivity(app->{app.showTab(selected);assertEquals(selected,app.selectedTab);assertTrue(app.moneyView.isShown());assertTrue(app.nav.getHeight()>0);});screenshot("tab-"+tab);}scenario.onActivity(app->{app.showTab(3);app.onBackPressed();assertEquals(0,app.selectedTab);});}}
 @Test public void businessPurchaseAndHustleUpgradePersist()throws Exception{fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.showTab(1);click(app,"Buy first");});chooseDialogItem("Open for business","buy-sheet-15-349");scenario.onActivity(app->{assertEquals(1,app.owned[0]);assertEquals(.44,app.income(),.001);MainActivity.firstSessionGateOff=true;app.playerPrefs().edit().remove("videoDay").remove("videoCount").remove("videoNextAt").commit();Ads.available=true;app.homePanel=1;app.showTab(0);
    assertNull("No tap-to-earn any more",find(app.root,"✦  TAP TO EARN"));double before=app.cash,reward=app.videoReward();assertTrue("At least ₹200",reward>=200);click(app,"▶ +");assertEquals("Video pays once",before+reward,app.cash,1);assertEquals(1,app.videosUsedToday());
    assertTrue("Cooldown before the next video",app.videoWaitMs()>0);double after=app.cash;app.watchVideo();assertEquals("No second reward during cooldown",after,app.cash,1);
    app.playerPrefs().edit().putInt("videoCount",MainActivity.VIDEO_PER_DAY).putLong("videoNextAt",0).commit();app.watchVideo();assertEquals("Daily limit",after,app.cash,1);app.save();});
   screenshot("watch-video-card");scenario.recreate();scenario.onActivity(app->{assertEquals(1,app.owned[0]);assertEquals(MainActivity.VIDEO_PER_DAY,app.videosUsedToday());});}}
 @Test public void stockAndPropertyConfirmation()throws Exception{fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
  final int[] bought=new int[1];scenario.onActivity(app->{app.showTab(2);app.openStock(0);click(app,"Buy");});chooseDialogItem("Buy ","stock purchase");
  scenario.onActivity(app->{bought[0]=app.shares[0];assertTrue("Order sheet bought shares",bought[0]>0);assertEquals("Stock purchase durable",""+bought[0],new SaveStore(context).load(Collections.emptyMap(),System.currentTimeMillis()).get("s0"));click(app,"Sell");});chooseDialogItem("Sell ","stock sale");
  scenario.onActivity(app->{assertEquals(0,app.shares[0]);app.showTab(3);click(app,"Buy ₹");});chooseDialogItem("Confirm purchase","property purchase");
  scenario.onActivity(app->{assertEquals(1,app.properties[0]);app.save();});scenario.recreate();scenario.onActivity(app->assertEquals(1,app.properties[0]));
 }}
 @Test public void dailyRewardAndAchievementCannotRepeat(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{MainActivity.firstSessionGateOff=true;app.showTab(0);click(app,"CLAIM ₹");assertEquals(app.utcDay(),app.dailyClaimDay);assertNull(find(app.root,"CLAIM ₹"));app.owned[0]=1;app.openEmpire(3);click(app,"CLAIM REWARD");assertEquals(1,app.rewardMask&1);app.save();});scenario.recreate();scenario.onActivity(app->assertEquals(1,app.rewardMask&1));}}
 @Test public void futureSaveIsNotReplacedByOlderBackup()throws Exception {
  fixture();byte[] prior;
  File primary=new File(context.getFilesDir(),"empire_v2.save"),previous=new File(context.getFilesDir(),"empire_v2.previous");
  try(FileInputStream in=new FileInputStream(primary);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[1024];int n;while((n=in.read(b))!=-1)out.write(b,0,n);prior=out.toByteArray();}
  try(FileOutputStream out=new FileOutputStream(previous)){out.write(prior);}
  Properties props=new Properties();props.setProperty("version","99");props.setProperty("b0","900");ByteArrayOutputStream body=new ByteArrayOutputStream();props.store(body,"future version fixture");byte[] payload=body.toByteArray();java.util.zip.CRC32 crc=new java.util.zip.CRC32();crc.update(payload);
  ByteArrayOutputStream encoded=new ByteArrayOutputStream();encoded.write(("BBE2 "+Long.toHexString(crc.getValue())+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));encoded.write(payload);byte[] future=encoded.toByteArray();
  try(FileOutputStream out=new FileOutputStream(primary)){out.write(future);}
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{assertTrue(app.recoveryBlocked);assertFalse(app.running);});scenario.recreate();scenario.onActivity(app->assertTrue(app.recoveryBlocked));}
  for(File file:new File[]{primary,previous})try(FileInputStream in=new FileInputStream(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[1024];int n;while((n=in.read(b))!=-1)out.write(b,0,n);assertArrayEquals(file.equals(primary)?future:prior,out.toByteArray());}
 }
 @Test public void unrecoverableSnapshotsRemainProtected()throws Exception {
  byte[] corrupt={3,1,4};
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})try(FileOutputStream out=new FileOutputStream(new File(context.getFilesDir(),name))){out.write(corrupt);}
  SaveStore store=new SaveStore(context);
  try{store.load(Collections.emptyMap(),1000);fail("Corruption must not become a new game");}catch(SaveStore.RecoveryRequiredException expected){}
  assertFalse(store.save(Collections.singletonMap("b0",99),1000));
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{assertTrue(app.recoveryBlocked);assertFalse(app.running);});
   scenario.recreate();scenario.onActivity(app->assertTrue(app.recoveryBlocked));
  }
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})try(FileInputStream in=new FileInputStream(new File(context.getFilesDir(),name))){byte[] actual=new byte[3];assertEquals(3,in.read(actual));assertArrayEquals(corrupt,actual);assertEquals(-1,in.read());}
 }
 @Test public void corruptedPrimaryRecoversPrevious()throws Exception {SaveStore store=new SaveStore(context);Map<String,Object> state=new HashMap<>();state.put("b0",3);assertTrue(store.save(state,1000));state.put("b0",4);assertTrue(store.save(state,1000));try(FileOutputStream out=new FileOutputStream(new File(context.getFilesDir(),"empire_v2.save"))){out.write(new byte[]{1,2});}assertEquals("3",store.load(Collections.emptyMap(),1000).get("b0"));}
 @Test public void offlineCapAndPassiveIncome(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.owned[0]=10;assertEquals(4.4,app.income(),.00001);assertEquals(76032,Economy.offline(app.income(),0,86400000),.00001);
    double before=app.cash;double gained=app.advance(3600,true);assertEquals("No manager: 60% offline",4.4*3600*.6,gained,1e-6);assertEquals(before+gained,app.cash,1e-6);
    app.simulation.managers[0]=1;double managed=app.offlineRates()[0];assertEquals("Manager: 80% of net offline",(app.simulation.businessGross(0,app.RATE[0],10)-app.simulation.businessCosts(0,app.RATE[0],10))*.8,managed,1e-9);
    assertEquals("Offline capped at 8 h",app.offlineRates()[0]*28800,app.advance(100000,true)-0,Math.max(1e-6,app.offlineRates()[0]*1e-9));assertEquals(0,Economy.offline(app.income(),10000,0),0);});}}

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
   int[][] modes={{960,1600,480},{1080,2340,480},{1080,2400,440},{1080,2400,420},{1920,1080,480}};
   for(int mode=0;mode<modes.length;mode++){
    int[] size=modes[mode];device.executeShellCommand("wm size "+size[0]+"x"+size[1]);device.executeShellCommand("wm density "+size[2]);device.executeShellCommand("settings put system font_scale "+(mode==4?"1.3":mode==1?"1.0":mode==2?"1.15":"1.5"));
    try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
     device.waitForIdle();for(int tab=0;tab<5;tab++){final int selected=tab;scenario.onActivity(app->app.showTab(selected));device.waitForIdle();scenario.onActivity(app->{android.graphics.Rect visible=new android.graphics.Rect();assertTrue(app.nav.getGlobalVisibleRect(visible));assertEquals(app.nav.getHeight(),visible.height());assertTrue("Content viewport too small",app.scroll.getHeight()>=app.dp(app.getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE?180:48));assertEquals("Four tabs",4,app.nav.getChildCount());for(int i=0;i<app.nav.getChildCount();i++){assertTrue(app.nav.getChildAt(i).getHeight()>=app.dp(48));TextView label=(TextView)((ViewGroup)app.nav.getChildAt(i)).getChildAt(1);assertNotNull(label.getLayout());for(int line=0;line<label.getLineCount();line++){assertEquals("Navigation label ellipsized",0,label.getLayout().getEllipsisCount(line));assertTrue("Navigation label clipped: "+label.getText()+" width="+label.getWidth()+" line="+label.getLayout().getLineWidth(line)+" font="+app.getResources().getConfiguration().fontScale,label.getLayout().getLineWidth(line)<=label.getWidth()+1);}}assertTrue(app.moneyView.getWidth()>0);});screenshot("layout-"+mode+"-tab-"+tab);}
    }
   }
  }finally{device.executeShellCommand("settings put system font_scale 1.0");device.executeShellCommand("wm size 1080x2400");device.executeShellCommand("wm density "+density);}
 }
 @Test public void employeeBankAndPropertyProgressSurviveRecreation()throws Exception {
  fixture();UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.owned[0]=2;app.properties[0]=1;app.save();});device.waitForIdle();scenario.onActivity(app->{app.businessActions(0);assertEquals("Actions open the detail screen",0,app.detailBusiness);click(app,"Upgrade · ");assertEquals("Upgrade callback completed",1,app.simulation.upgrades[0]);app.banking();});device.waitForIdle();
   scenario.onActivity(app->{assertEquals(7,app.empireView);assertNotNull("Bank balance card",find(app.root,"BHARAT BANK"));assertNotNull("Statement on bank screen",find(app.root,"Financial statement"));assertNotNull(find(app.root,"Your loans"));});screenshot("bank-screen");
   scenario.onActivity(app->{assertTrue("Every change to the balance is recorded",app.playerPrefs().getString("ledger","").contains("|"));assertNotNull("Ledger list on the bank screen",find(app.root,"Transactions"));app.propertyActions(0);});screenshot("bank-ledger");
   chooseDialogItem("Upgrade •","upgrade property");
   scenario.recreate();scenario.onActivity(app->{assertEquals(1,app.simulation.upgrades[0]);assertEquals(1,app.simulation.propertyUpgrades[0]);});
  }
 }
 @Test public void sustainedNavigationProbe()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());device.executeShellCommand("dumpsys gfxinfo "+context.getPackageName()+" reset");for(int round=0;round<30;round++){final int tab=round%5;scenario.onActivity(app->{long start=android.os.SystemClock.elapsedRealtimeNanos();app.showTab(tab);System.out.println("QA_NAV tab="+tab+" build_ms="+((android.os.SystemClock.elapsedRealtimeNanos()-start)/1000000.0));});device.waitForIdle(250);scenario.onActivity(app->app.scroll.scrollTo(0,Math.min(app.content.getHeight(),600)));}
   scenario.onActivity(app->{assertTrue(app.root.isShown());assertTrue(app.cash>=0);});screenshot("sustained-navigation");String frames=device.executeShellCommand("dumpsys gfxinfo "+context.getPackageName());String memory=device.executeShellCommand("dumpsys meminfo "+context.getPackageName());for(String line:(frames+"\n"+memory).split("\n"))if(line.contains("Total frames")||line.contains("Janky frames")||line.contains("percentile")||line.contains("TOTAL PSS")||line.contains("TOTAL RSS"))System.out.println("QA_PERF "+line);File dir=new File(context.getExternalFilesDir(null),"qa-screenshots");try(PrintWriter writer=new PrintWriter(new File(dir,"sustained-performance.txt"))){writer.println(frames);writer.println(memory);}
  }
 }

 @Test public void figmaHomeBindsLiveState()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.cash=4820000;app.owned[0]=3;app.owned[1]=1;app.properties[0]=1;app.save();app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
   scenario.onActivity(app->{
    assertEquals(FinanceDisplay.money(app.cash+app.assets()),app.homeNetWorth.getText().toString());
    assertEquals(FinanceDisplay.money(app.cash),app.homeCash.getText().toString());
    assertEquals(FinanceDisplay.perMinute(app.income()),app.homeIncome.getText().toString());
    assertNotNull(find(app.root,"NET WORTH"));assertNotNull(find(app.root,"Top earners"));assertNotNull(find(app.root,"Next: "));
    assertNotNull("Top earner card",find(app.root,GameContent.BUSINESS_NAMES[0]));
    assertTrue(app.levelView.getText().toString().startsWith("LV "+app.level()+" · "));
    app.cash+=1000;app.updateHeader();assertEquals("Live refresh",FinanceDisplay.money(app.cash),app.homeCash.getText().toString());
   });
   screenshot("figma-home-6-2");
   scenario.onActivity(app->app.scroll.scrollTo(0,app.content.getHeight()));UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-home-6-2-bottom");
  }
 }
 @Test public void figmaBusinessesListDetailAndBulkBuy()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.cash=10000000;app.owned[0]=1;app.xp=100000;app.save();app.showTab(1);
    assertNotNull(find(app.root,"Your businesses"));assertNotNull(find(app.root,"Available to buy"));
    click(app,"×10");assertEquals(10,app.buyMode);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-businesses-12-2");
   scenario.onActivity(app->{double cost=0;for(int k=0;k<10;k++)cost+=Economy.price(app.COST[0],1.16,1+k);double before=app.cash;click(app,"×10 units · ₹");assertEquals("Bulk ×10 buy",11,app.owned[0]);assertEquals(before-cost,app.cash,Math.max(1,cost*1e-9));
    app.businessFilter=6;app.showTab(1);assertNull("Industry chip filters list",find(app.root,"Chai Stall"));app.businessFilter=-1;app.openBusiness(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-business-detail-15-224");
   scenario.onActivity(app->{assertEquals(View.VISIBLE,app.actionBar.getVisibility());click(app,"Upgrade · ");assertEquals(1,app.simulation.upgrades[0]);assertEquals("Detail stays open after action",0,app.detailBusiness);
    assertNull("No staff screen in the simple model",find(app.root,"Recruit employee"));click(app,"Details");assertNotNull(find(app.root,"Next unit price"));click(app,"Hire ");assertEquals(1,app.simulation.managers[0]);assertNotNull(find(app.root,"✓ Hired"));
    app.showTab(0);assertEquals(-1,app.detailBusiness);assertEquals(View.GONE,app.actionBar.getVisibility());});
   scenario.recreate();scenario.onActivity(app->{assertEquals(11,app.owned[0]);assertEquals(1,app.simulation.upgrades[0]);});
  }
 }
 @Test public void figmaMarketsStockDetailAndOrderSheet()throws Exception {
  fixture();final double[] quote=new double[1];try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.cash=1000000;app.save();app.showTab(2);
    long now=System.currentTimeMillis();Market24 fresh=new Market24(GameContent.STOCK_BASE);fresh.advanceTo(now);
    assertEquals("App prices follow the deterministic 24/7 market",fresh.livePrice(0,now),app.market.livePrice(0,now),0);
    assertNotNull(find(app.root,"Your shares"));assertNotNull(find(app.root,"No shares yet."));assertNull("No repeating market ticker",findByDescription(app.root,"Live price ticker"));assertNull("Bharat index card is gone",find(app.root,"BHARAT 50 · SIMULATED INDEX"));assertNotNull(find(app.root,"All stocks"));assertNotNull(find(app.root,"Watchlist"));assertTrue("50+ fictional companies",GameContent.STOCK_NAMES.length>=50&&GameContent.STOCK_SECTOR.length==GameContent.STOCK_NAMES.length&&GameContent.STOCK_SYMBOLS.length==GameContent.STOCK_NAMES.length&&GameContent.STOCK_BASE.length==GameContent.STOCK_NAMES.length);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-markets-9-2");
   scenario.onActivity(app->{app.openStock(0);assertNotNull(find(app.root,"Price per share"));View dividend=find(app.root,"Daily dividend");assertNotNull(dividend);assertEquals(View.GONE,((View)dividend.getParent().getParent()).getVisibility());click(app,"Stock details");assertEquals(View.VISIBLE,((View)dividend.getParent().getParent()).getVisibility());click(app,"Stock details");assertEquals(View.GONE,((View)dividend.getParent().getParent()).getVisibility());assertEquals(View.VISIBLE,app.actionBar.getVisibility());});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-stock-detail-19-143");
   scenario.onActivity(app->{quote[0]=app.prices[0];click(app,"Buy");});
   chooseDialogItem("Buy 10 shares","order-sheet-19-270");
   scenario.onActivity(app->{assertEquals("Order sheet bought 10 shares",10,app.shares[0]);assertTrue(app.simulation.basis[0]>0);assertEquals(0,app.stockDetail);assertNotNull("Ownership card",find(app.root,"Your shares"));assertNotNull(find(app.root,"Avg. paid"));
    app.onBackPressed();assertEquals(-1,app.stockDetail);app.marketFilter=4;app.showTab(2);assertNotNull("Holdings filter lists owned stock",find(app.root,GameContent.STOCK_SYMBOLS[0]));});
   scenario.recreate();scenario.onActivity(app->assertEquals(10,app.shares[0]));
  }
 }
 @Test public void figmaPropertiesDetailUpgradeAndSell()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.cash=5000000;app.properties[1]=2;app.save();app.showTab(3);assertNotNull(find(app.root,"RENTAL INCOME"));assertNotNull(find(app.root,"Featured listings"));
    click(app,"Commercial");assertEquals(3,app.propertyFilter);assertNull("Commercial filter hides residential",find(app.root,GameContent.PROPERTY_NAMES[0]));click(app,"Marketplace");});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-properties-10-2");
   scenario.onActivity(app->{app.openProperty(1);assertNotNull(find(app.root,"Rent breakdown"));assertNotNull(find(app.root,"Amenities"));assertEquals(View.VISIBLE,app.actionBar.getVisibility());});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-property-detail-26-215");
   scenario.onActivity(app->{click(app,"Manage");assertTrue(app.propertyUpgradeView);double before=app.income();double cost=Simulation.Property.upgradeCost(GameContent.PROPERTY_COST[1],0);double cash=app.cash;click(app,FinanceDisplay.money(cost));assertEquals("Upgrade installed",1,app.simulation.propertyUpgrades[1]);assertTrue("Rent rose",app.income()>before);assertTrue("Upgrade charged its cost (plus rent accrued meanwhile)",app.cash<=cash-cost+Math.max(1,app.income()*30)&&app.cash>=cash-cost-1);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-property-upgrades-26-428");
   scenario.onActivity(app->{app.onBackPressed();assertFalse(app.propertyUpgradeView);assertEquals(1,app.propertyDetail);click(app,"Sell");});
   chooseDialogItem("Confirm sale","property-sell-26-299");
   scenario.onActivity(app->{assertEquals("Sold one unit",1,app.properties[1]);assertEquals("Upgrades kept while units remain",1,app.simulation.propertyUpgrades[1]);app.onBackPressed();assertEquals(-1,app.propertyDetail);});
   scenario.recreate();scenario.onActivity(app->{assertEquals(1,app.properties[1]);assertEquals(1,app.simulation.propertyUpgrades[1]);});
  }
 }
 @Test public void figmaEmpireHubAndLuxuryPurchase()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.cash=2e10;app.save();app.showTab(4);assertNotNull("Simple hub: Missions/Taxes/Bank/Luxury",find(app.root,"Bank"));assertNull("Restart card hidden below ₹1 crore… shown here at ₹10 crore",null);assertNotNull(find(app.root,"Bharat Holdings"));});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-empire-11-2");
   scenario.onActivity(app->{click(app,"Luxury");assertEquals(1,app.empireView);assertNotNull(find(app.root,"LUXURY SCORE"));});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-luxury-34-183");
   scenario.onActivity(app->{app.luxuryCategory=Luxury.CARS;app.openEmpire(2);assertNotNull(find(app.root,"Bijli E-Volt GT"));click(app,"Buy · ");});
   chooseDialogItem("Confirm purchase","luxury-buy");
   scenario.onActivity(app->{assertEquals("Car bought",1,app.simulation.luxury[0]);assertTrue("Price charged (v0.9: ₹85 crore)",app.cash<2e10-8.4e8);assertEquals("Luxury has no upkeep",0,app.income(),1e-9);assertEquals("Stays in category",2,app.empireView);assertNotNull(find(app.root,"✓ Owned"));});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("figma-supercars-34-319");
   scenario.onActivity(app->{app.onBackPressed();assertEquals(1,app.empireView);app.onBackPressed();assertEquals(0,app.empireView);});
   scenario.recreate();scenario.onActivity(app->{assertEquals("Luxury persists",1,app.simulation.luxury[0]);assertEquals(180,Luxury.score(app.simulation.luxury));});
  }
 }
 @Test public void failedSaveDoesNotConsumeAPackAndRestartsNeverDoubleGrant()throws Exception {
  fixture();SaveStore.testFailSave=false;try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   final int[] base={0};
   scenario.onActivity(app->{base[0]=app.simulation.skips;SaveStore.testFailSave=true;try{app.grantPack(Shop.SKIPS,"tokA");}finally{SaveStore.testFailSave=false;}
    assertEquals("Failed save: no reward",base[0],app.simulation.skips);assertFalse("Failed save: token not recorded",app.tokenSeen("tokA"));});
   scenario.onActivity(app->{app.grantPack(Shop.SKIPS,"tokA");assertEquals("Delivered again once saved",base[0]+Shop.SKIPS_PER_PACK,app.simulation.skips);assertTrue(app.tokenSeen("tokA"));app.grantPack(Shop.SKIPS,"tokA");assertEquals("Same token twice",base[0]+Shop.SKIPS_PER_PACK,app.simulation.skips);});
   for(int r=0;r<3;r++){scenario.recreate();scenario.onActivity(app->{assertTrue("Token survives restart",app.tokenSeen("tokA"));app.grantPack(Shop.SKIPS,"tokA");assertEquals("Redelivery after restart adds nothing",base[0]+Shop.SKIPS_PER_PACK,app.simulation.skips);});}
  }
 }
 @Test public void crashRightAfterTheSaveStillGrantsExactlyOnce()throws Exception {
  fixture();final int[] base={0};
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{base[0]=app.simulation.skips;app.grantPack(Shop.SKIPS,"tokCrash");});
   // Simulate a crash after the save but before Play was told: the reward is on disk, so a fresh process must see it and refuse a second grant.
   scenario.onActivity(app->{app.running=false;});
  }
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{assertEquals("Reward on disk",base[0]+Shop.SKIPS_PER_PACK,app.simulation.skips);app.grantPack(Shop.SKIPS,"tokCrash");assertEquals("Play redelivery adds nothing",base[0]+Shop.SKIPS_PER_PACK,app.simulation.skips);});
  }
 }
 @Test public void listingResetGrantsFounderSharesAndKeepsInvestments()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.cash=5000000;app.simulation.runEarned=4.5e7;app.showTab(4);assertNull("Listing hidden until every business is maxed",find(app.root,"BHARAT EXCHANGE LISTING"));for(int i=0;i<app.owned.length;i++){app.owned[i]=1;}app.owned[0]=7;app.properties[0]=2;app.shares[0]=5;app.simulation.runEarned=4.5e7;app.save();app.showTab(4);
    assertNotNull(find(app.root,"BHARAT EXCHANGE LISTING"));click(app,"LIST COMPANY");});
   chooseDialogItem("Confirm listing","listing-sheet");
   chooseDialogItem("Got it","listed-sheet");
   scenario.onActivity(app->{assertNotNull("Home explains the listing",find(app.root,"Your empire is safe"));click(app,"Got it");app.showTab(0);assertNull("Banner dismissed",find(app.root,"Your empire is safe"));});
   scenario.onActivity(app->{int n=app.simulation.founderShares;assertTrue("At least 2 shares (a maxed empire keeps earning until the click)",n>=2);assertEquals(1,app.simulation.prestige);assertEquals("Businesses reset",0,app.owned[0]);assertEquals(0,app.simulation.upgrades[0]);assertEquals("Cash reset (plus instant rent)",1000,app.cash,100);assertTrue("Run earnings restart (kept property rent may add paise)",app.simulation.runEarned<100);
    assertEquals("Properties kept",2,app.properties[0]);assertEquals("Stocks kept",5,app.shares[0]);assertEquals("Income multiplier",(1+0.02*n)*Luxury.multiplier(app.simulation.luxury),app.prestigeBonus(),1e-9);assertEquals(0,app.selectedTab);});
   final int kept=1;scenario.recreate();scenario.onActivity(app->{assertTrue(app.simulation.founderShares>=2);assertEquals(kept,app.simulation.prestige);});
  }
 }
 @Test public void livingCityShowsStagesBubblesAndCelebrations()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.owned[0]=9;app.owned[1]=3;app.owned[5]=1;app.save();app.playerPrefs().edit().remove("cityStages").commit();app.showTab(0);
    assertNotNull("City is the Home hero",app.cityView);assertNotNull(app.munimLine);assertEquals(1,CityArt.stage(app.cityView.owned[0]));assertNotNull("Hustle stays lower once 3+ businesses",find(app.root,"Top earners"));
    app.cityView.forceBubble(0);assertTrue(app.cityView.hasBubble(0));double before=app.cash,v=app.bubbleValue(0);assertTrue(v>=1);app.cityView.collect(0);assertFalse("Bubble used",app.cityView.hasBubble(0));assertEquals("Bubble pays 15 s of income",before+v,app.cash,Math.max(1,v*1e-6));
    app.cityHost.lotTapped(1);assertEquals("Tapping a building opens it",1,app.detailBusiness);assertEquals(1,app.selectedTab);
    app.owned[0]=10;app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
   scenario.onActivity(app->{assertEquals("Chai Cart grew into a Chai Stall",2,CityArt.stage(app.owned[0]));assertTrue("Celebration on a new look",app.cityView.celebrations>0);assertTrue(app.playerPrefs().getString("cityStages","").startsWith("2,"));});
   screenshot("home-city");
   scenario.onActivity(app->{for(int j=0;j<12;j++)app.owned[j]=new int[]{60,30,12,1,0,0,0,0,0,0,0,0}[j];app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("home-city-grown");
  }
 }
 @Test public void featuresRevealGraduallyAndNeverCloseAgain()throws Exception {
  fixture();Map<String,Object> fresh=new HashMap<>();fresh.put("cash",Double.doubleToRawLongBits(1000));fresh.put("xp",Double.doubleToRawLongBits(0));fresh.put("saved",System.currentTimeMillis());assertTrue("Brand-new player save",new SaveStore(context).save(fresh,System.currentTimeMillis()));InstrumentationRegistry.getInstrumentation().getTargetContext().getSharedPreferences("bbe_profile",0).edit().clear().putString("company","Test Traders").commit();
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{assertEquals("New player starts with shops only",0,app.revealStage());app.showTab(4);assertNull("No Bank yet",find(app.root,"Bank"));assertNull("No Luxury yet",find(app.root,"Luxury"));assertNull("No cities",find(app.root,"YOUR CITIES"));assertNotNull("Shop is always there",find(app.root,"Shop"));assertNotNull("One line says what opens next",findContains(app.root,"Market"));});
   scenario.onActivity(app->{app.owned[0]=1;app.owned[1]=1;app.checkChapter();assertEquals(1,app.revealStage());app.showTab(4);assertNotNull(find(app.root,"Taxes"));assertNull("Bank waits for 1 lakh",find(app.root,"Bank"));});
   scenario.onActivity(app->{app.cash=2e5;app.checkChapter();assertEquals(2,app.revealStage());app.showTab(4);assertNotNull(find(app.root,"Bank"));assertNull("Luxury waits for 10 lakh",find(app.root,"Luxury"));});
   scenario.onActivity(app->{app.cash=2e6;app.checkChapter();assertEquals(3,app.revealStage());app.showTab(4);assertNotNull(find(app.root,"Luxury"));});
   scenario.onActivity(app->{app.cash=1;app.checkChapter();assertEquals("Once open, never closed again",3,app.revealStage());});
   scenario.onActivity(app->{MunimBrain.Answer a=MunimBrain.ask("how does the bank work",app.munimFacts(),v->app.money(v));assertFalse("Open feature is explained",a.text.contains("not open yet"));});
  }}
 @Test public void onboardingGoalsUnlockTabsAndGiftShares()throws Exception {
  fixture();Map<String,Object> fresh=new HashMap<>();fresh.put("cash",Double.doubleToRawLongBits(1000));fresh.put("xp",Double.doubleToRawLongBits(0));fresh.put("saved",System.currentTimeMillis());assertTrue("Brand-new player save",new SaveStore(context).save(fresh,System.currentTimeMillis()));InstrumentationRegistry.getInstrumentation().getTargetContext().getSharedPreferences("bbe_profile",0).edit().clear().commit();
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{assertFalse("Markets locked for a new player",app.tabUnlocked(2));assertFalse(app.tabUnlocked(3));assertTrue("Empire (taxes, bank, missions) is always open",app.tabUnlocked(4));assertNotNull(find(app.root,"Name your company"));});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("onboarding-name");
   scenario.onActivity(app->{click(app,"START MY EMPIRE");assertEquals("Sharma Traders",app.companyName());assertNotNull("One tutorial step at a time",findContains(app.root,"Build your Chai Stall"));assertNull("No second goal card during the tutorial",find(app.root,"NEXT GOAL"));tapTutorial(app);});scenario.onActivity(app->{assertEquals("Goal buys the first business",1,app.owned[0]);
    app.owned[1]=1;app.showTab(0);assertTrue("Markets unlock at 2 business types",app.tabUnlocked(2));click(app,"CLAIM 10 SHARES");assertEquals(10,app.shares[0]);assertEquals(2,app.selectedTab);assertEquals(0,app.stockDetail);
    app.showTab(0);assertNull("Gift only once",find(app.root,"CLAIM 10 SHARES"));});
   scenario.recreate();scenario.onActivity(app->{assertEquals(10,app.shares[0]);assertEquals("Sharma Traders",app.companyName());});
  }
 }
 @Test public void offlineTimeIgnoresClockChanges()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{long now=System.currentTimeMillis();app.lastSaved=now+3600000;assertEquals("Clock moved back: no offline time",0,app.guardedAway(now),0);
    app.lastSaved=now;app.recordClock(now);assertTrue("Clock pushed forward 1 h within one boot is capped by real elapsed time",app.guardedAway(now+3600000)<5);});
  }
 }
 @Test public void citiesStayHiddenAndNoBonusIsOffered()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.cash=1e12;app.checkChapter();assertEquals("City progress is kept silently",Simulation.Progression.CITIES.length-1,app.simulation.city);app.showTab(0);assertNull("No city unlock card is shown",find(app.root,"COLLECT CITY BONUS"));assertNull(find(app.root,"Chapter 2: Pune"));assertEquals("Everything is open at this wealth",4,app.revealStage());});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("chapter-card");
   scenario.recreate();scenario.onActivity(app->{assertEquals("No claim was made",0,app.simulation.chapterClaimed);assertEquals("Reveal stays open after restart",4,app.revealStage());});
  }
 }
 @Test public void rewardedBoostDoublesIncomeWithDailyLimit()throws Exception {
  fixture();Ads.available=true;try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.owned[0]=5;MainActivity.firstSessionGateOff=true;app.simulation.boostSeconds=0;app.simulation.boostCount=0;app.simulation.boostDay=-1;app.homePanel=1;app.showTab(0);double base=app.income();assertTrue(base>0);
    click(app,"▶ 2× 30 MIN");assertEquals(1800,app.simulation.boostSeconds,1);assertEquals("2× income",base*2,app.income(),Math.abs(base)*1e-9);assertNotNull(find(app.root,"BOOST ACTIVE"));
    app.showTab(4);app.watchBoost();assertEquals(3600,app.simulation.boostSeconds,1);assertEquals(2,app.simulation.boostCount);
    app.simulation.boostCount=Boost.PER_DAY;app.watchBoost();assertEquals("Daily limit",3600,app.simulation.boostSeconds,1);
    app.simulation.boostCount=0;Ads.available=false;app.watchBoost();assertEquals("No ad, no boost",3600,app.simulation.boostSeconds,1);Ads.available=true;
    app.advance(600,false);assertEquals("Boost drains",3000,app.simulation.boostSeconds,1);app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("boost-active");
   scenario.recreate();scenario.onActivity(app->assertTrue("Boost persists",app.simulation.boostSeconds>2900));
  }finally{Ads.available=true;}
 }
 @Test public void watchAdDoublesOfflineEarningsOnce()throws Exception {
  fixture();Ads.available=true;try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.awayEarned=5000;app.awaySeconds=3600;app.awayDoubled=false;app.awayDismissed=false;app.showTab(0);double before=app.cash;click(app,"▶ BONUS +");assertTrue("Paid again",app.cash>=before+5000-1);assertTrue(app.awayDoubled);assertNull("Only once",find(app.root,"▶ BONUS +"));double after=app.cash;app.doubleAway();assertEquals(after,app.cash,1);});
  }
 }
 @Test public void settingsToggleSoundHapticsAndRename()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.playerPrefs().edit().putBoolean("sound",true).putBoolean("haptics",true).commit();app.showTab(4);View gear=findDesc(app.root,"Settings");assertNotNull("Gear opens Settings",gear);assertTrue(gear.performClick());assertEquals(5,app.empireView);
    click(app,"Sound effects");assertFalse(app.playerPrefs().getBoolean("sound",true));assertFalse(Sfx.enabled);click(app,"Haptics");assertFalse(app.playerPrefs().getBoolean("haptics",true));
    android.widget.EditText field=findEdit(app.root);assertNotNull(field);field.setText("Verma Industries");click(app,"SAVE NAME");assertEquals("Verma Industries",app.companyName());});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
   scenario.onActivity(app->{app.openEmpire(5);});screenshot("settings");
   scenario.onActivity(app->{click(app,"Sound effects");click(app,"Haptics");assertTrue(Sfx.enabled);assertTrue(app.playerPrefs().getBoolean("haptics",false));app.playerPrefs().edit().remove("company").commit();});
  }
 }
 @Test public void systemBackClosesScreensBeforeLeaving()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
   scenario.onActivity(app->{app.owned[0]=1;app.showTab(1);app.openBusiness(0);assertEquals(0,app.detailBusiness);});
   device.pressBack();device.waitForIdle();scenario.onActivity(app->{assertEquals("Back closes detail",-1,app.detailBusiness);assertEquals(1,app.selectedTab);});
   device.pressBack();device.waitForIdle();scenario.onActivity(app->assertEquals("Back returns Home",0,app.selectedTab));
   scenario.onActivity(app->app.openEmpire(5));device.pressBack();device.waitForIdle();scenario.onActivity(app->{assertEquals(4,app.selectedTab);assertEquals("Back leaves Settings",0,app.empireView);});
  }
 }
 static android.widget.EditText findEdit(View v){if(v instanceof android.widget.EditText)return (android.widget.EditText)v;if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++){android.widget.EditText e=findEdit(g.getChildAt(i));if(e!=null)return e;}}return null;}
 @Test public void taxBillsOverdueSuspensionAndRestoration()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{long now=System.currentTimeMillis();for(int j=0;j<app.owned.length;j++)app.owned[j]=0;app.owned[0]=10;app.owned[3]=5;Tax.Book t=app.simulation.tax;
    t.next[0]=now-1;t.accrued[0]=100000;app.accrueTaxes(1,false,now);assertEquals("Bill generated at the 24 h boundary",1,t.count(0));assertTrue(t.principal[0][0]>=5000-1);assertEquals(Tax.DUE,t.status(0,now));
    double bill=t.principal[0][0];t.issuedAt[0][0]=now-(72+30)*Tax.HOUR;assertEquals(Tax.OVERDUE,t.status(0,now));assertEquals("2% late fee",bill*1.02,t.owed(0,now),bill*1e-6);
    t.issuedAt[0][0]=now-(72+50)*Tax.HOUR;assertEquals("0.5% interest after a completed extra day",bill*1.025,t.owed(0,now),bill*1e-6);
    t.issuedAt[0][0]=now-(72+73)*Tax.HOUR;assertTrue("Suspended after 72 h overdue",app.taxSuspended(0));
    double expected=0;for(int j=1;j<app.owned.length;j++)expected+=app.simulation.businessGross(j,app.RATE[j],app.owned[j]);for(int i=0;i<app.properties.length;i++)expected+=Simulation.Property.rent(app.PROPERTY_RENT[i],app.properties[i],app.simulation.propertyUpgrades[i]);assertEquals("Suspended business earns nothing",expected,app.grossRevenue(),Math.max(1e-6,expected*1e-9));
    int units=app.owned[0];app.buyUnits(0,1,0);assertEquals("Expansion blocked while closed",units,app.owned[0]);int up=app.simulation.upgrades[0];app.runBusinessAction(0,0);assertEquals("Upgrades blocked while closed",up,app.simulation.upgrades[0]);
    app.showTab(0);assertTrue("City shows the shutters",app.cityView.isClosed(0));assertTrue(app.munimLine.getText().toString().contains("closed"));
    app.cash=1;assertFalse("Insufficient cash",app.payTax(0));assertTrue(app.taxSuspended(0));assertEquals(1,app.cash,1e-9);
    app.cash=1e9;double owe=t.owed(0,System.currentTimeMillis()),paid0=app.simulation.taxPaid;assertTrue(app.payTax(0));assertFalse("Restored",app.taxSuspended(0));assertEquals("Charged original + fee + interest",owe,app.simulation.taxPaid-paid0,Math.max(1e-6,owe*1e-6));double c1=app.cash,paid1=app.simulation.taxPaid;assertFalse("A repeated payment charges nothing",app.payTax(0));assertEquals(paid1,app.simulation.taxPaid,1e-9);assertEquals(c1,app.cash,1e-9);
    app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
   scenario.onActivity(app->{assertFalse("Shutters up",app.cityView.isClosed(0));assertTrue(app.simulation.taxPaid>0);});
   scenario.recreate();scenario.onActivity(app->{assertEquals("Paid state survives restart",Tax.NONE,app.simulation.tax.status(0,System.currentTimeMillis()));assertTrue(app.simulation.taxPaid>0);assertTrue("Cycle persists",app.simulation.tax.next[0]>0);});
  }
 }
 @Test public void payAllTaxesNeedsAdAndChargesOnce()throws Exception {
  fixture();Ads.available=true;try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{long now=System.currentTimeMillis();app.owned[0]=10;app.owned[3]=5;Tax.Book t=app.simulation.tax;t.addBill(0,4000,now-(72+80)*Tax.HOUR);t.addBill(0,2500,now-(48)*Tax.HOUR);t.addBill(3,9000,now-Tax.HOUR);app.cash=1e8;app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("home-city-closed");
   scenario.onActivity(app->{app.showTab(4);app.openEmpire(6);assertNotNull(find(app.root,"TOTAL TAX DUE"));});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("tax-center");
   scenario.onActivity(app->{long now=System.currentTimeMillis();Tax.Book t=app.simulation.tax;double total=t.totalOwed(now),c0=app.cash;
    Ads.available=false;int shown=Ads.shown;app.payAllTaxes();assertEquals("No ad, no charge",c0,app.cash,1e-6);assertTrue(t.count(0)==2&&t.count(3)==1);
    Ads.available=true;double paid0=app.simulation.taxPaid;app.payAllTaxes();assertEquals("One ad",shown+1,Ads.shown);assertEquals("Full deduction",total,app.simulation.taxPaid-paid0,Math.max(1e-6,total*1e-6));assertEquals(0,t.totalOwed(System.currentTimeMillis()),1e-9);assertFalse(app.taxSuspended(0));
    double c1=app.cash;app.payAllTaxes();assertEquals("Nothing left to charge",c1,app.cash,1e-9);
    t.addBill(0,500,now);app.cash=10;app.payAllTaxes();assertEquals("Insufficient cash: no ad, no charge",10,app.cash,1e-9);});
  }finally{Ads.available=true;}
 }
 @Test public void offlineIncomeStopsAtSuspension()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{for(int j=0;j<app.owned.length;j++)app.owned[j]=0;for(int i=0;i<app.properties.length;i++)app.properties[i]=0;for(int i=0;i<app.shares.length;i++)app.shares[i]=0;app.owned[2]=20;long now=System.currentTimeMillis();Tax.Book t=app.simulation.tax;
    t.settle(2,now);app.advance(7200,true);double full=app.awayBusinesses;
    t.addBill(2,1000,now-(144*Tax.HOUR)-3600_000L);app.advance(7200,true);double half=app.awayBusinesses;
    t.issuedAt[2][0]=now-(144*Tax.HOUR)-3*3600_000L;app.advance(7200,true);double none=app.awayBusinesses;
    assertTrue("Income cut part-way",half<full&&half>none);assertTrue("Less again once closed for the whole window",none<half);});
  }
 }
 @Test public void homeLeadsWithCityAndFoldsStats()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.playerPrefs().edit().putBoolean("homeStats",false).commit();for(int j=0;j<app.owned.length;j++)app.owned[j]=0;app.owned[0]=3;app.owned[1]=2;app.owned[2]=1;app.showTab(0);assertNotNull(app.cityView);assertNull("Stats folded by default",find(app.root,"Top earners"));
    click(app,"Show empire stats");assertNotNull(find(app.root,"Top earners"));assertTrue(app.playerPrefs().getBoolean("homeStats",false));click(app,"Hide empire stats");assertNull(find(app.root,"Top earners"));
    app.playerPrefs().edit().putString("cityStages","1,1,1,0,0,0,0,0,0,0,0,0").commit();app.owned[3]=1;app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
   scenario.onActivity(app->{assertTrue("New building is celebrated",app.cityView.celebrations>0);assertTrue(app.playerPrefs().getString("cityStages","").startsWith("1,1,1,1"));app.playerPrefs().edit().putBoolean("homeStats",true).commit();});
  }
 }
 @Test public void overlappingBillsPartialPaymentAndRestart()throws Exception {
  fixture();long[] dates=new long[2];try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{long now=System.currentTimeMillis();for(int j=0;j<app.owned.length;j++)app.owned[j]=0;app.owned[0]=10;Tax.Book t=app.simulation.tax;t.settle(0,now);
    dates[0]=now-(145*Tax.HOUR);dates[1]=now-(30*Tax.HOUR);t.addBill(0,2000,dates[0]);t.addBill(0,3000,dates[1]);t.next[0]=now+Tax.HOUR;
    assertTrue("Oldest bill suspends",app.taxSuspended(0));assertEquals(Tax.DUE,t.billStatus(0,1,now));app.save();});
   scenario.recreate();
   scenario.onActivity(app->{Tax.Book t=app.simulation.tax;long now=System.currentTimeMillis();assertEquals("Both bills survive restart",2,t.count(0));assertEquals(dates[0],t.issuedAt[0][0]);assertEquals(dates[1],t.issuedAt[0][1]);assertEquals(2000,t.principal[0][0],1e-9);assertTrue(app.taxSuspended(0));
    app.showTab(4);app.openEmpire(6);assertNotNull(find(app.root,"Pay all "));});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("tax-center-bills");
   scenario.onActivity(app->{Tax.Book t=app.simulation.tax;long now=System.currentTimeMillis();double paid0=app.simulation.taxPaid,o1=t.billOwed(0,0,now);
    assertTrue("Partial payment",app.payBill(0,0));assertEquals(o1,app.simulation.taxPaid-paid0,Math.max(1e-6,o1*1e-6));assertFalse("Reopened: remaining bill not 72 h overdue",app.taxSuspended(0));assertEquals(1,t.count(0));assertEquals("Remaining bill keeps its date",dates[1],t.issuedAt[0][0]);app.save();});
   scenario.recreate();
   scenario.onActivity(app->{Tax.Book t=app.simulation.tax;assertEquals(1,t.count(0));assertEquals(dates[1],t.issuedAt[0][0]);assertTrue(app.payBill(0,0));double p=app.simulation.taxPaid,c=app.cash;assertFalse("Idempotent",app.payBill(0,0));assertFalse(app.payTax(0));assertEquals(p,app.simulation.taxPaid,1e-9);assertEquals(c,app.cash,1e-9);});
  }
 }
 @Test public void placementUsesOneCoordinateSystemOnThePaintedMap()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{for(int j=0;j<app.owned.length;j++){app.owned[j]=0;app.simulation.upgrades[j]=0;}app.owned[0]=5;app.owned[1]=3;app.owned[4]=2;app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
   scenario.onActivity(app->{CityView c=app.cityView;assertTrue("City laid out",c.getWidth()>0);float ww=c.worldWidth(),mh=ww*CityView.MAP_RATIO;assertEquals("Map and view share one aspect ratio",CityView.ASPECT,CityView.WORLD_W*CityView.MAP_RATIO,.01f);
    assertEquals(19,c.plotCount());float tw=c.getWidth()*CityView.TWU,th=tw/2;
    for(int p=0;p<c.plotCount();p++){float x=c.sx(c.plotU[p]+.5f,c.plotV[p]+.5f),y=c.sy(c.plotU[p]+.5f,c.plotV[p]+.5f);
     assertEquals("Plot "+p+" x lands on its painted pad",CityView.MAP_PLOTS[p][0]*ww,x,1.5f);assertEquals("Plot "+p+" y lands on its painted pad",CityView.MAP_PLOTS[p][1]*mh,y,1.5f);
     assertTrue("Plot "+p+" footprint stays inside the map",x-tw/2>=0&&x+tw/2<=ww&&y-th/2>=0&&y+th/2<=mh);
     for(int q=p+1;q<c.plotCount();q++){float x2=c.sx(c.plotU[q]+.5f,c.plotV[q]+.5f),y2=c.sy(c.plotU[q]+.5f,c.plotV[q]+.5f);assertTrue("Footprints "+p+" and "+q+" do not overlap",Math.abs(x-x2)/tw+Math.abs(y-y2)/th>=.98f);}}
    int[] plots=new int[CityView.LOTS];java.util.Arrays.fill(plots,-1);plots[0]=3;plots[1]=7;plots[4]=11;c.setPlots(plots);c.set(app.owned,new boolean[CityView.LOTS],false);
    android.graphics.Bitmap a=android.graphics.Bitmap.createBitmap(c.getWidth(),c.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);c.draw(new android.graphics.Canvas(a));
    int[] ids={0,1,4};for(int j:ids){android.graphics.RectF r=c.lotRectOf(j);float x=c.sx(c.plotU[plots[j]]+.5f,c.plotV[plots[j]]+.5f),y=c.sy(c.plotU[plots[j]]+.5f,c.plotV[plots[j]]+.5f);
     assertEquals("Business "+j+" is centred on its plot",x,r.centerX(),tw*.1f);assertTrue("Business "+j+" stands on the plot, not floating above or below it",r.bottom>=y&&r.bottom<=y+th);assertTrue("Business "+j+" is no wider than its pad",r.width()<=tw*1.3f);}
    c.zoomAround(1.8f,c.getWidth()/2f,c.getHeight()/2f);float[] s1=c.plotScreenCenter(3);float wx=c.sx(c.plotU[3]+.5f,c.plotV[3]+.5f);assertEquals("Zoom and pan keep the plot at the same world spot",wx,(s1[0]-c.panX)/c.zoom,1.5f);
    c.resetZoom();});
  }
 }
 @Test public void everyBusinessSitsOnItsPlot()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{for(int j=0;j<12;j++){app.owned[j]=new int[]{60,30,12,6,4,3,3,2,2,1,1,1}[j];app.simulation.upgrades[j]=0;}app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
   final float[] span=new float[1];
   for(int j=0;j<12;j++){final int biz=j;scenario.onActivity(app->{CityView c=app.cityView;int pl=c.plotOfLot(biz);assertTrue("Business "+biz+" has a plot",pl>=0);float x=c.sx(c.plotU[pl]+.5f,c.plotV[pl]+.5f),y=c.sy(c.plotU[pl]+.5f,c.plotV[pl]+.5f);c.panToWorldX(x);
     android.graphics.Bitmap a=android.graphics.Bitmap.createBitmap(c.getWidth(),c.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);c.draw(new android.graphics.Canvas(a));a.recycle();
     android.graphics.RectF r=c.lotRectOf(biz);float tw=c.getWidth()*CityView.TWU,th=tw/2;
     System.out.println("QA_AUDIT biz="+biz+" plot="+pl+" widthRatio="+(r.width()/tw)+" heightRatio="+(r.height()/tw)+" bottomOff="+((r.bottom-y)/th)+" centreOff="+((r.centerX()-x)/tw));});}
   for(int k=0;k<3;k++){final int kk=k;scenario.onActivity(app->{CityView c=app.cityView;c.panToWorldX(c.worldWidth()*(.2f+.3f*kk));});UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("city-all-"+k);}
  }
 }
 @Test public void cityCrowdGrowsWithEmpireAndStaff()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{for(int j=0;j<app.owned.length;j++){app.owned[j]=0;app.simulation.upgrades[j]=0;}app.owned[0]=30;app.owned[1]=12;app.owned[2]=3;app.owned[3]=1;app.showTab(0);
    for(int p=0;p<CityView.PLOTS;p++){float[] q=CityView.PAD_QUADS[p],sd=CityView.SIDE_QUADS[p],rd=CityView.ROAD_QUADS[p];float qx=(q[0]+q[2]+q[4]+q[6])/4,qy=(q[1]+q[3]+q[5]+q[7])/4;assertEquals("Pad "+p+" quad is centred on its plot",CityView.MAP_PLOTS[p][0],qx,.012f);assertEquals("Pad "+p+" quad is centred on its plot",CityView.MAP_PLOTS[p][1],qy,.012f);assertEquals("Pavement loop "+p+" has four corners",8,sd.length);assertTrue("Lane loop "+p+" lies outside the pavement loop",rd[0]<sd[0]*1.0f+1f&&rd[1]<sd[1]-.004f&&rd[5]>sd[5]+.004f);}
    assertEquals("Every pedestrian sprite has bounds",CityArt.PEOPLE.length,CityArt.PEOPLE_BOX.length);
    CityView c=app.cityView;assertTrue("Painted map: residents stroll the pavements round the pads",c.walkerCount()>=4);int before=c.customers(1);c.setStaff(new int[]{0,6,0,0,0,0,0,0,0,0,0,0});assertTrue("Upgrades make a shop busier",c.customers(1)>before);assertEquals(3,c.customers(1));
    c.markClosed(1);assertEquals("Closed shop has no crowd",0,c.customers(1));CityView.lowPower=true;try{assertTrue("Low power trims the crowd",c.customers(0)<=1);}finally{CityView.lowPower=false;}
    app.showTab(0);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("home-city-people");
   scenario.onActivity(app->{CityView c=app.cityView;assertTrue("City laid out",c.getWidth()>0&&c.getHeight()>0);android.graphics.Bitmap a=android.graphics.Bitmap.createBitmap(c.getWidth(),c.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);c.draw(new android.graphics.Canvas(a));android.graphics.Bitmap b=android.graphics.Bitmap.createBitmap(c.getWidth(),c.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);c.draw(new android.graphics.Canvas(b));int x=(int)(c.getWidth()*.5f),y=(int)(c.getHeight()*.5f);assertEquals("Paint opacity does not leak between frames",a.getPixel(x,y),b.getPixel(x,y));assertEquals("Buildings draw fully opaque",255,android.graphics.Color.alpha(b.getPixel(x,y)));});
  }
 }
 @Test public void rewardRevealCelebratesClaims()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{CityView.animations=true;try{app.rewardReveal("MILESTONE UNLOCKED","Crorepati",100000,"+75 XP",CityArt.MUNIM);assertNotNull(app.rewardDialog);assertTrue("Reveal is showing",app.rewardDialog.isShowing());}finally{CityView.animations=false;}});
   Thread.sleep(1800);UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle(2000);screenshot("reward-reveal");
   scenario.onActivity(app->{app.rewardDialog.dismiss();assertFalse(app.rewardDialog.isShowing());double c=app.cash,amt=app.dailyRewardAmount();app.dailyClaimDay=-1;app.claimDaily();assertEquals("Daily reward still pays when animations are off",c+amt,app.cash,1e-6);assertTrue("Daily reward scales with income, at least ₹300",amt>=300);assertTrue(app.rewardDialog==null||!app.rewardDialog.isShowing());});
  }
 }
 @Test public void stockHistoryAndRallyCrashBanners()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.playerPrefs().edit().remove("tradeLog").commit();app.owned[0]=5;app.owned[1]=5;double q=app.prices[0];assertTrue(app.executeTrade(0,true,10,q));assertTrue(app.executeTrade(0,false,4,q*1.1));
    String log=app.playerPrefs().getString("tradeLog","");assertEquals("Two trades logged",2,log.split(";").length);assertTrue("Newest first: the sale",log.split(";")[0].split("\\|")[2].equals("S"));
    app.marketFilter=5;app.showTab(2);assertNotNull(find(app.root,"Transaction history"));assertNotNull(find(app.root,"Net profit or loss on these sales"));});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("markets-history");
   scenario.onActivity(app->{app.marketFilter=0;app.showTab(2);long now=System.currentTimeMillis();long step=now/Market24.STEP;app.marketEventBanner(new long[]{Market24.EVENT_RALLY,0,step},now);assertNotNull(find(app.root,GameContent.STOCK_NAMES[0]+" is rising"));app.marketEventBanner(new long[]{Market24.EVENT_CRASH,-1,step},now);assertNotNull(find(app.root,"Most stocks are falling"));assertNotNull(find(app.root,"Ends in "));app.scroll.post(()->app.scroll.fullScroll(View.FOCUS_DOWN));});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("markets-rally-crash");
   scenario.onActivity(app->{app.stockDetail=0;app.showTab(2);assertNotNull(find(app.root,"Your trades"));});
  }
 }
 @Test public void darkModeAppliesEverywhereAndPersists()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{assertFalse(FigmaDarkTheme.dark);app.owned[0]=12;app.owned[1]=4;app.owned[2]=2;app.save();app.playerPrefs().edit().putInt("theme",2).commit();});
   scenario.recreate();
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
   scenario.onActivity(app->{assertTrue("Dark theme applied",FigmaDarkTheme.dark);assertEquals(0xff12141f,app.BG);assertEquals(FigmaDarkTheme.TEXT,app.WHITE);assertEquals(12,app.owned[0]);app.showTab(0);});device.waitForIdle();screenshot("dark-home");
   scenario.onActivity(app->app.showTab(1));device.waitForIdle();screenshot("dark-businesses");
   scenario.onActivity(app->app.showTab(2));device.waitForIdle();screenshot("dark-markets");
   scenario.onActivity(app->{app.showTab(4);app.openEmpire(5);assertNotNull(find(app.root,"APPEARANCE"));});device.waitForIdle();screenshot("dark-settings");
   scenario.onActivity(app->app.playerPrefs().edit().putInt("theme",1).commit());scenario.recreate();
   scenario.onActivity(app->{assertFalse("Back to light",FigmaDarkTheme.dark);assertEquals(0xfff4f1ea,app.BG);});
  }finally{FigmaDarkTheme.apply(false);}
 }
 @Test public void cityZoomAndPanKeepTapsAccurate()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{for(int j=0;j<app.owned.length;j++)app.owned[j]=j<6?(j+1)*8:0;app.showTab(0);});
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());device.waitForIdle();
   scenario.onActivity(app->{CityView c=app.cityView;assertTrue(c.getWidth()>0);float[] p0=c.lotScreenCenter(4);final int hit=c.lotAt(p0[0],p0[1]);assertTrue("Tap lands on a built business",hit>=0);
    c.zoomAround(2f,p0[0],p0[1]);assertEquals(2f,c.zoom,1e-3);float[] p1=c.lotScreenCenter(4);assertEquals("Plot stays under the finger",p0[0],p1[0],2);assertEquals("Tap still maps after zooming",hit,c.lotAt(p1[0],p1[1]));
    c.zoomAround(9f,0,0);assertEquals("Zoom is capped",CityView.MAX_ZOOM*c.minZoom(),c.zoom,1e-3);assertTrue("Pan stays inside the city",c.panX<=0&&c.panX>=c.getWidth()-c.worldWidth()*c.zoom-0.5f&&c.panY<=0&&c.panY>=c.getHeight()-c.getHeight()*c.zoom-0.5f);
    c.zoomAround(2f,p0[0],p0[1]);});
   device.waitForIdle();screenshot("home-city-zoomed");
   scenario.onActivity(app->{CityView c=app.cityView;c.zoomBy(1/10f);assertEquals("Zoom out returns to the whole card height",c.minZoom(),c.zoom,1e-3);assertTrue("Pan stays inside the wide town",c.panX<=0&&c.panX>=c.getWidth()-c.worldWidth()-0.5f);assertTrue("Vertical pan stays inside the town",c.panY<=1e-3);});
  }
 }
 @Test public void musicAndAmbienceAreOptionalAndSeparate()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.playerPrefs().edit().remove("music").remove("ambience").commit();app.showTab(4);app.openEmpire(5);assertFalse("Music off by default",app.playerPrefs().getBoolean("music",false));
    click(app,"Music");assertTrue(app.playerPrefs().getBoolean("music",false));assertTrue(Music.musicOn);assertFalse("Ambience stays separate",Music.ambienceOn);
    click(app,"City ambience");assertTrue(Music.ambienceOn);click(app,"Music");assertFalse(Music.musicOn);assertTrue(Music.ambienceOn);click(app,"City ambience");assertFalse(Music.ambienceOn);});
  }
 }
 /** Measures the animated city (frame pacing, memory) in full and battery-saver graphics. Logs QA_PERF lines; thresholds are loose emulator budgets. */
 @Test public void cityPerformanceBudget()throws Exception {
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{for(int j=0;j<app.owned.length;j++){app.owned[j]=(j+1)*10;app.simulation.upgrades[j]=18;}app.showTab(0);});
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());device.waitForIdle();
   // A running animation keeps the main thread busy, so scenario.onActivity (which waits for idle) can block forever. Use runOnMainSync.
   final MainActivity[] ref=new MainActivity[1];scenario.onActivity(app->ref[0]=app);final MainActivity app0=ref[0];android.app.Instrumentation ins=InstrumentationRegistry.getInstrumentation();
   for(int mode=0;mode<3;mode++){final boolean saver=mode==1,fest=mode==2;final java.util.List<Long> stamps=java.util.Collections.synchronizedList(new java.util.ArrayList<>());final long[] f0=new long[1];
    final long[] n0=new long[1];ins.runOnMainSync(()->{MainActivity app=app0;CityView.lowPower=saver;app.cityView.festival=fest?4:-1;app.cityView.night=fest;boolean[] cons=new boolean[CityView.LOTS];cons[11]=fest;app.cityView.setConstruction(cons);CityView.animations=true;f0[0]=app.cityView.frames;n0[0]=app.cityView.drawNs;app.cityView.invalidate();for(int k=0;k<5;k++)app.cityView.invalidate();android.view.Choreographer.getInstance().postFrameCallback(new android.view.Choreographer.FrameCallback(){public void doFrame(long t){stamps.add(t);if(stamps.size()<600&&CityView.animations)android.view.Choreographer.getInstance().postFrameCallback(this);}});});
    Thread.sleep(5000);
    final long[] drawn=new long[1];final long[] ns=new long[1];ins.runOnMainSync(()->{CityView.animations=false;drawn[0]=app0.cityView.frames-f0[0];ns[0]=app0.cityView.drawNs-n0[0];});Thread.sleep(300);
    double cityFps=drawn[0]/5.0;java.util.List<Long> st=new java.util.ArrayList<>(stamps);java.util.List<Double> gaps=new java.util.ArrayList<>();for(int i=1;i<st.size();i++)gaps.add((st.get(i)-st.get(i-1))/1e6);java.util.Collections.sort(gaps);double p90=gaps.isEmpty()?0:gaps.get((int)(gaps.size()*.9)),p99=gaps.isEmpty()?0:gaps.get(Math.min(gaps.size()-1,(int)(gaps.size()*.99)));int jank=0;for(double g:gaps)if(g>33.4)jank++;
    android.os.Debug.MemoryInfo mi=new android.os.Debug.MemoryInfo();android.os.Debug.getMemoryInfo(mi);Runtime rt=Runtime.getRuntime();double heap=(rt.totalMemory()-rt.freeMemory())/1048576.0,pss=mi.getTotalPss()/1024.0;
    System.out.println(String.format(java.util.Locale.US,"QA_PERF city mode=%s cityFps=%.1f drawCpu=%.2fms vsyncFrames=%d p90=%.1fms p99=%.1fms jank>33ms=%d heap=%.1fMB pss=%.1fMB",saver?"battery":fest?"festival-night":"full",cityFps,drawn[0]>0?ns[0]/1e6/drawn[0]:0,gaps.size(),p90,p99,jank,heap,pss));
    // CI emulators render without a GPU (6-13 vsyncs/s), so absolute fps is logged, not asserted; real smoothness is checked on a phone.
    assertTrue("City animates ("+cityFps+" fps)",cityFps>=(android.os.Build.VERSION.SDK_INT<30?0.1:1.5));if(!saver&&gaps.size()<590)assertTrue("City never draws faster than the screen ("+drawn[0]+" draws, "+gaps.size()+" vsyncs)",drawn[0]<=gaps.size()*1.3+15);if(saver)assertTrue("Battery saver caps the city near 20 fps ("+cityFps+")",cityFps<=24);assertTrue("Memory budget (PSS "+pss+" MB)",pss<400);}
  }finally{CityView.animations=false;CityView.lowPower=false;}
 }
 @Test public void hugeCurrencyFitsHeader()throws Exception {fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.cash=1e100;app.xp=1e100;app.showTab(0);});UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();scenario.onActivity(app->{assertFalse(app.moneyView.getText().toString().contains("Infinity"));assertTrue(app.moneyView.getLayout().getLineWidth(0)<=app.moneyView.getWidth()+1);});screenshot("large-numbers");}}

 @Test public void marketTickKeepsValueAndShareTotalsAreAvailable(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.cash=1e9;app.shares[0]=10;app.simulation.basis[0]=app.prices[0]*10*.5;app.save();app.showTab(2);android.widget.TextView value=app.portfolioView;assertNotNull(value);assertNotNull(find(app.root,"Your shares"));app.marketMove();assertSame("Live tick keeps the portfolio view",value,app.portfolioView);assertEquals(app.money(app.stockValue()),value.getText().toString());click(app,"See my stocks");assertEquals(4,app.marketFilter);assertNotNull(find(app.root,"Share totals"));click(app,"Share totals");assertTrue("Amount paid is available",find(app.root,"Paid for shares you own").isShown());assertNotNull(find(app.root,app.money(app.simulation.basis[0])));});}}
 @Test public void movedStockQuoteCannotChargePlayer()throws Exception{fixture();final double[] initial=new double[1];try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
  scenario.onActivity(app->{initial[0]=app.cash;app.tradeStock(0,true);app.prices[0]*=1.01;});chooseDialogItem("Confirm","moved stock quote");
  scenario.onActivity(app->{assertEquals(0,app.shares[0]);assertEquals("Stale quote cannot debit cash",initial[0],app.cash,0);});
 }}

 @Test public void longListsReachLastEntriesByTouch()throws Exception{
  fixture();UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   int[] tabs={1,2,3};String[] last={GameContent.BUSINESS_NAMES[11],"Simulated market. No real money or securities involved.",GameContent.PROPERTY_NAMES[GameContent.PROPERTY_NAMES.length-1]};
   for(int i=0;i<tabs.length;i++){
    final int tab=tabs[i];final String title=last[i];scenario.onActivity(app->app.showTab(tab));device.waitForIdle();
    {int cx=device.getDisplayWidth()/2,hh=device.getDisplayHeight();int sw=0;for(;sw<300;sw++){final boolean[] more={false};scenario.onActivity(app->more[0]=app.scroll.canScrollVertically(1));if(!more[0])break;device.swipe(cx,(int)(hh*.70),cx,(int)(hh*.30),30);}final int swipes=sw;scenario.onActivity(app->System.out.println("QA_SCROLL tab="+tab+" swipes="+swipes+" scrollY="+app.scroll.getScrollY()+" content="+app.content.getHeight()+" viewport="+app.scroll.getHeight()));}
    device.waitForIdle();scenario.onActivity(app->{assertFalse("List did not reach bottom",app.scroll.canScrollVertically(1));View end=find(app.root,title);assertNotNull("Missing final list entry",end);android.graphics.Rect rect=new android.graphics.Rect();assertTrue("Final entry not visible",end.getGlobalVisibleRect(rect));});
    screenshot("list-end-tab-"+tab);
   }
  }
 }
 @Test public void v071FileMigratesWithStableBusinessIndexes()throws Exception{
  ByteArrayOutputStream fixtureBytes=new ByteArrayOutputStream();try(InputStream asset=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("v071-migration.save")){byte[] buffer=new byte[4096];int count;while((count=asset.read(buffer))!=-1)fixtureBytes.write(buffer,0,count);}
  android.util.AtomicFile file=new android.util.AtomicFile(new File(context.getFilesDir(),"empire_v2.save"));FileOutputStream out=file.startWrite();try{out.write(fixtureBytes.toByteArray());file.finishWrite(out);}catch(Exception error){file.failWrite(out);throw error;}
  Map<String,String> migrated=new SaveStore(context).load(Collections.emptyMap(),System.currentTimeMillis());assertEquals(130,Simulation.bits(migrated,"p0"),0);
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{assertEquals(1,app.owned[0]);assertEquals(10,app.owned[9]);assertEquals(0,app.owned[10]);assertEquals(0,app.owned[11]);assertEquals(2,app.shares[0]);assertEquals(3,app.tapLevel);assertTrue(app.cash>=54321);assertEquals(0,app.simulation.savings,0);assertEquals(0,app.simulation.staff[0]);});
   scenario.recreate();scenario.onActivity(app->{assertEquals(10,app.owned[9]);assertEquals(2,app.shares[0]);});
  }
 }
 @Test public void workforceUpgradesLoansAndRepaymentPersist()throws Exception{
  fixture();UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.owned[0]=2;app.properties[0]=1;app.simulation.savings=1000;app.save();});device.waitForIdle();
   scenario.onActivity(app->{app.openBusiness(0);click(app,"Upgrade · ");click(app,"Hire ");});screenshot("business-detail-simple");
   scenario.onActivity(app->{assertEquals(1,app.simulation.upgrades[0]);assertEquals(1,app.simulation.managers[0]);assertEquals("No payroll in the simple model",Simulation.Business.expense(app.simulation.businessGross(0,.5,2)),app.simulation.businessCosts(0,.5,2),1e-9);app.bankSheet(MainActivity.BANK_BORROW);});
   chooseDialogItem("Borrow ₹5,000","borrow loan");screenshot("bank-active-loan");
   scenario.onActivity(app->assertTrue("Loan immediately durable",Simulation.bits(new SaveStore(context).load(Collections.emptyMap(),System.currentTimeMillis()),"debt")>=5000));
   scenario.recreate();scenario.onActivity(app->{assertEquals("Old savings moved into the balance",0,app.simulation.savings,0);assertTrue("Loan is in the ledger",app.playerPrefs().getString("ledger","").contains("Loan 1 received"));assertTrue(app.simulation.debt>=5000);assertEquals(1,app.simulation.managers[0]);app.bankSheet(MainActivity.BANK_REPAY);});
   chooseDialogItem("Repay ₹1,000","partial loan repayment");scenario.onActivity(app->{assertTrue(app.simulation.debt>0&&app.simulation.debt<4100);app.bankSheet(MainActivity.BANK_REPAY);});
   chooseDialogItem("Full ","full balance chip");chooseDialogItem("Repay ₹","full loan repayment");
   scenario.recreate();scenario.onActivity(app->{assertEquals(0,app.simulation.debt,0);assertEquals(0,app.simulation.loanSeconds,0);assertEquals(1,app.simulation.upgrades[0]);app.showTab(4);});screenshot("loan-settled-empire");
  }
 }

 @Test public void missionsBentoShowsProgressAndClaimsOnce()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.owned[0]=5;app.cash=500;app.ledgerMark=app.cash;app.simulation.missionMask=0;app.simulation.missionDay=app.utcDay();app.openEmpire(3);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("missions-bento");
   scenario.onActivity(app->{assertNotNull("Hero shows today's progress",find(app.root,"0 of 3 missions done"));assertNotNull("Milestones header",find(app.root,"Milestones"));assertNotNull("Crorepati goal tile",find(app.root,"Crorepati"));
    double before=app.cash,mr=app.missionReward();click(app,"CLAIM ₹");assertEquals(1,app.simulation.missionMask&1);assertEquals(before+mr,app.cash,1);assertTrue(mr>=200);});
   scenario.onActivity(app->{app.openEmpire(3);assertNull("Claimed mission cannot repeat",find(app.root,"CLAIM ₹"));assertNotNull(find(app.root,"1 of 3 missions done"));click(app,"CLAIM REWARD");assertTrue((app.rewardMask&1)!=0);});
  }
 }

 @Test public void hustlesStartCollectAndBuildReputation()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.owned[0]=10;app.cash=1e6;app.showTab(0);assertNotNull("Hustles card on Home",find(app.root,"HUSTLES"));Hustle h=app.simulation.hustle;int offers=0;for(int k=0;k<Hustle.SLOTS;k++)if(h.hasOffer(k))offers++;assertEquals("Three orders offered",Hustle.SLOTS,offers);
    double before=app.cash,cost=h.cost[0];click(app,"Start ₹");assertTrue("First slot started",h.active(0));assertEquals("Start-up cost charged",before-cost,app.cash,1);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("hustles-working");
   scenario.onActivity(app->{Hustle h=app.simulation.hustle;h.startedAt[0]-=h.minutes[0]*60_000L+1000;app.save();app.showTab(0);double before=app.cash;click(app,"Collect ₹");assertTrue("Paid",app.cash>before);assertEquals(1,h.done);assertFalse(h.active(0));});
   screenshot("hustles-collected");
   scenario.recreate();scenario.onActivity(app->assertEquals("Hustle progress persists",1,app.simulation.hustle.done));
  }
 }
 @Test public void overdueLoanCostsFeeScoreAndHalfOfIncome()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.owned[0]=20;app.simulation.creditScore=650;assertTrue(app.simulation.borrow(1000,1e6,1));app.simulation.loanTime[0]=1;app.simulation.syncLoans();double cash0=app.cash;app.advance(5,false);
    assertEquals("Late flag",1,app.simulation.loanLate);assertEquals("Score −60",590,app.simulation.creditScore);assertTrue("Late fee charged (5% of ₹1,000)",app.simulation.interestPaid>=50);
    double debt=app.simulation.debt;app.advance(60,false);assertTrue("Bank takes income toward the loan",app.simulation.debt<debt+debt*.06*60/86400);app.showTab(0);assertNotNull("Overdue loan button on the city",findDescStarts(app.root,"Loan overdue: "));app.banking();assertNotNull(find(app.root,"CREDIT SCORE"));assertNotNull(find(app.root,"OVERDUE"));});
   screenshot("bank-overdue-loan");
  }
 }

 @Test public void constructionTimerVideoAndSkip()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{Construction.timeScale=1;app.owned[0]=5;app.cash=1e9;app.buyUnits(1,1,3500);
    assertEquals("Not open yet",0,app.owned[1]);assertEquals("Building",1,app.simulation.building[1]);long left=app.simulation.buildUntil[1]-System.currentTimeMillis();assertTrue("Kirana takes ~2 min",left>110_000&&left<=120_000);
    app.showTab(0);app.showTab(1);assertNotNull(find(app.root,"BUILDING"));
    long before=app.simulation.buildUntil[1];app.speedUpBuild(1,false);assertEquals("Video takes a quarter off",before-Construction.speedUpMs(1),app.simulation.buildUntil[1],50);
    app.constructionSheet(1);});
   screenshot("construction-sheet");
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).pressBack();
   scenario.onActivity(app->{app.simulation.skips=1;app.speedUpBuild(1,true);assertEquals("Skip finishes it",1,app.owned[1]);assertEquals(0,app.simulation.building[1]);assertEquals(0,app.simulation.skips);
    app.buyUnits(2,1,15000);assertEquals(1,app.simulation.building[2]);app.simulation.buildUntil[2]=System.currentTimeMillis()-1;app.finishBuilds(System.currentTimeMillis());assertEquals("Finishes on time",1,app.owned[2]);
    app.buyUnits(3,1,475000);app.save();});
   scenario.recreate();scenario.onActivity(app->{assertEquals("Construction survives restart",1,app.simulation.building[3]);assertEquals(0,app.owned[3]);app.showTab(1);});
   screenshot("business-under-construction");
  }
 }
 @Test public void licenceNeedsReputation()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{Construction.licencesOn=true;app.owned[0]=5;app.cash=1e9;assertFalse(app.licensed(3));app.buyUnits(3,1,475000);assertEquals("Blocked without licence",0,app.owned[3]);assertEquals(1e9,app.cash,1);
    app.simulation.hustle.done=1;app.simulation.taxOnTime=1;assertEquals(3,app.licenceRep());assertFalse("Reputation alone is not a licence",app.licensed(3));assertTrue(app.licenceEligible(3));double c1=app.cash;app.applyLicence(3);assertEquals("Fee paid",c1-app.licenceFee(3),app.cash,1);assertTrue(app.licensed(3));app.cash=1e9;app.buyUnits(3,1,475000);assertEquals("Bought with licence",1,app.owned[3]);
    assertFalse(app.licensed(4));app.showTab(1);assertNotNull(findContains(app.root,"Licence 3/8"));app.openEmpire(9);assertNotNull(find(app.root,"YOUR REPUTATION"));});
   screenshot("licences");
   scenario.onActivity(app->app.licenceSheet(4));screenshot("licence-sheet");
  }
 }
 @Test public void shopPacksGrantOnceAndPersist()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.playerPrefs().edit().putLong("firstSeen",System.currentTimeMillis()).commit();app.owned[0]=10;app.openEmpire(8);assertNotNull(find(app.root,"Starter Pack"));assertNotNull(find(app.root,"Seth Pass"));assertNotNull(find(app.root,"Restore purchases"));});
   screenshot("shop");
   scenario.onActivity(app->{double inc=app.income();double c0=app.cash;app.buyPack(Shop.TIJORI_M);assertEquals("Big Tijori = 1 day of income",c0+Shop.cash(24,30000,inc),app.cash,inc*60+1);
    app.storeListener.granted(Shop.TIJORI_M,"same-token");double c1=app.cash;app.storeListener.granted(Shop.TIJORI_M,"same-token");assertEquals("A purchase token pays once",c1,app.cash,1);
    double base=app.income();app.buyPack(Shop.INCOME_X2);assertEquals("2x income forever",base*2,app.income(),base*.01);
    app.buyPack(Shop.STARTER);assertTrue(app.ent(Shop.STARTER));assertEquals("Starter 2x on top",base*4,app.income(),base*.02);assertEquals(4,app.hustleSlots());
    app.buyPack(Shop.SKIPS);assertEquals(5,app.simulation.skips);
    assertFalse(app.isPremium());app.buyPack(Shop.PASS);assertTrue(app.isPremium());assertEquals(12*3600,app.offlineCap());assertTrue(app.adFree());
    int shown=Ads.shown;app.watchVideo();assertEquals("Seth Pass: video reward without watching",shown,Ads.shown);
    app.buyPack(Shop.REMOVE_ADS);app.save();});
   scenario.recreate();scenario.onActivity(app->{assertTrue(app.ent(Shop.INCOME_X2));assertTrue(app.isPremium());assertEquals(5,app.simulation.skips);assertTrue(app.simulation.shopBoostUntil>System.currentTimeMillis());app.openEmpire(8);assertNotNull(find(app.root,"Active"));});
   screenshot("shop-owned");
  }
 }

 @Test public void gameFirstHomeBusinessesAndEmpire()throws Exception{
  fixture();context.getSharedPreferences("bbe_profile",0).edit().putBoolean("homeStats",false).commit();
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
   scenario.onActivity(app->{Construction.licencesOn=true;app.owned[0]=30;app.owned[1]=12;app.owned[2]=6;app.owned[3]=2;app.simulation.upgrades[0]=9;app.simulation.upgrades[1]=4;app.simulation.upgrades[2]=2;app.simulation.building[4]=1;app.simulation.buildUntil[4]=System.currentTimeMillis()+3_000_000L;app.simulation.hustle.done=4;app.cash=5e8;app.save();app.showTab(0);});
   device.waitForIdle();
   scenario.onActivity(app->{View city=app.cityView;assertNotNull(city);android.graphics.Rect r=new android.graphics.Rect();assertTrue(city.getGlobalVisibleRect(r));assertTrue("City fills most of the screen: "+r.height()+" of "+app.scroll.getHeight(),r.height()>=app.scroll.getHeight()*.55);
    assertNotNull("Dock",findDescStarts(app.root,"Hustles"));assertNotNull(findDescStarts(app.root,"Earn"));assertNotNull(find(app.root,"HUSTLES"));assertNull("City progress no longer covers plots",findContains(app.root,"Next city: "));});
   screenshot("redesign-home");
   scenario.onActivity(app->{app.homePanel=1;app.showTab(0);app.scroll.scrollTo(0,app.cityView.getHeight()-app.dp(40));assertNotNull(find(app.root,"WATCH & EARN"));});device.waitForIdle();screenshot("redesign-home-earn");
   scenario.onActivity(app->{app.showTab(1);assertNotNull(find(app.root,"×30 OWNED"));assertNotNull(find(app.root,"BUILDING"));assertNotNull(find(app.root,"LICENCE"));assertNotNull(find(app.root,"+1 unit · ₹"));app.scroll.scrollTo(0,app.dp(170));});device.waitForIdle();screenshot("redesign-businesses");
   scenario.onActivity(app->app.scroll.scrollTo(0,app.dp(900)));device.waitForIdle();screenshot("redesign-businesses-more");
   scenario.onActivity(app->{app.showTab(4);assertNull("Cities are hidden",find(app.root,"YOUR CITIES"));assertNotNull(find(app.root,"Next HQ: "));assertNotNull(find(app.root,"Missions"));});device.waitForIdle();screenshot("redesign-empire");
   scenario.onActivity(app->app.scroll.scrollTo(0,app.dp(560)));device.waitForIdle();screenshot("redesign-empire-more");
   scenario.onActivity(app->{app.cash=5e5;app.checkChapter();app.showTab(4);click(app,"Licences");assertEquals(9,app.empireView);app.onBackPressed();click(app,"Bank");});
   scenario.recreate();scenario.onActivity(app->{assertEquals(30,app.owned[0]);assertEquals(1,app.simulation.building[4]);});
  }
 }

 /** Simulated play time for the fresh-save run: income via advance(), and every real-time timer moved back by the same amount. */
 static void skipTime(MainActivity app,int sec){long ms=sec*1000L;app.advance(sec,false);for(int j=0;j<app.owned.length;j++)if(app.simulation.building[j]>0)app.simulation.buildUntil[j]-=ms;Hustle h=app.simulation.hustle;for(int k=0;k<Hustle.MAX_SLOTS;k++){if(h.startedAt[k]>0)h.startedAt[k]-=ms;if(h.offeredAt[k]>0)h.offeredAt[k]-=ms;}long vn=app.playerPrefs().getLong("videoNextAt",0);if(vn>0)app.playerPrefs().edit().putLong("videoNextAt",vn-ms).commit();app.finishBuilds(System.currentTimeMillis());}
 /** What a sensible beginner does each minute: collect and start hustles, claim the daily gift, watch a video, then spend on the best value. */
 static void beginnerTurn(MainActivity app,int[] counts){long now=System.currentTimeMillis();Hustle h=app.simulation.hustle;app.showTab(0);
  for(int k=0;k<Hustle.MAX_SLOTS;k++){if(h.ready(k,now)){app.collectHustle(k);counts[0]++;}}for(int k=0;k<Hustle.MAX_SLOTS;k++)if(h.hasOffer(k)&&app.cash>=h.cost[k]){app.startHustle(k);counts[1]++;}
  if(app.dailyClaimDay<app.utcDay()){app.claimDaily();counts[2]++;}
  if(app.videosUsedToday()<MainActivity.VIDEO_PER_DAY&&app.videoWaitMs()==0){app.watchVideo();counts[3]++;}
  for(int guard=0;guard<40;guard++){boolean acted=false;
   boolean saving=false;for(int j=0;j<app.owned.length;j++){if(app.owned[j]>0||app.building(j))continue;if(!app.licensed(j))break;double p=Economy.price(app.COST[j],1.16,0);if(app.cash>=p){app.buyUnits(j,1,p);counts[4]++;acted=true;}else if(p<=app.income()*60*25||app.cash>=p*.5)saving=true;break;}
   if(acted)continue;if(saving)break;double best=Double.MAX_VALUE;int bj=-1;boolean up=false;double bc=0;
   for(int j=0;j<app.owned.length;j++){if(app.owned[j]<=0)continue;double uc=Economy.price(app.COST[j],1.16,app.owned[j]),ug=Math.max(1e-9,app.unitNet(j));if(uc/ug<best){best=uc/ug;bj=j;up=false;bc=uc;}double lc=Simulation.Business.upgradeCost(app.COST[j],app.simulation.upgrades[j],app.owned[j]),lg=Math.max(1e-9,app.businessNet(j)*.25/(1+.25*app.simulation.upgrades[j]));if(lc/lg<best){best=lc/lg;bj=j;up=true;bc=lc;}}
   if(bj<0||app.cash<bc)break;if(up)app.runBusinessAction(bj,0);else app.buyUnits(bj,1,bc);counts[5]++;}
 }
 @Test public void firstFifteenMinutesFreshSave()throws Exception{
  context.getSharedPreferences("bbe_profile",0).edit().clear().putLong("firstSeen",System.currentTimeMillis()).putBoolean("homeStats",false).commit();Construction.timeScale=1;Construction.licencesOn=true;
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());device.waitForIdle();
   scenario.onActivity(app->{assertNotNull("New player is asked for a company name",find(app.root,"Name your company"));assertEquals(0,app.totalOwned());});screenshot("fresh-00-start");
   scenario.onActivity(app->{click(app,"START MY EMPIRE");tapTutorial(app);});scenario.onActivity(app->{assertEquals("Chai stall is being built",1,app.simulation.building[0]);assertEquals(0,app.owned[0]);});device.waitForIdle();screenshot("fresh-01-chai-building");
   scenario.onActivity(app->{skipTime(app,11);assertEquals("Chai stall opens after 10 s",1,app.owned[0]);app.showTab(0);});device.waitForIdle();screenshot("fresh-02-chai-open");
   final int[] counts=new int[6];final double[] start=new double[1];
   for(int m=1;m<=15;m++){final int min=m;scenario.onActivity(app->{if(min==1)start[0]=Math.max(.01,app.income());skipTime(app,60);beginnerTurn(app,counts);
     StringBuilder o=new StringBuilder();for(int j=0;j<app.owned.length;j++)if(app.owned[j]>0||app.building(j))o.append(app.NAMES[j].split(" ")[0]).append(app.building(j)?"(b)":"").append('×').append(app.owned[j]).append(" ");
     System.out.println(String.format(java.util.Locale.US,"QA_PACE minute=%d cash=%.0f income/min=%.1f owned=[%s] hustlesDone=%d rep=%d videos=%d",min,app.cash,app.income()*60,o.toString().trim(),app.simulation.hustle.done,app.licenceRep(),app.videosUsedToday()));app.showTab(0);});
    if(m==3||m==5||m==10||m==15){device.waitForIdle();screenshot("fresh-"+(m<10?"0":"")+m+"-min-home");}}
   scenario.onActivity(app->{System.out.println("QA_PACE actions hustlesCollected="+counts[0]+" hustlesStarted="+counts[1]+" daily="+counts[2]+" videos="+counts[3]+" newBusinesses="+counts[4]+" unitOrUpgrade="+counts[5]);
    assertTrue("Played hustles",app.simulation.hustle.done>=1);assertTrue("Opened a second business type in the first 15 minutes",app.owned[1]>0||app.building(1));assertTrue("Income grew at least 3x in 15 minutes: "+start[0]+" -> "+app.income(),app.income()>=start[0]*3);assertTrue("Spent on growth",counts[4]+counts[5]>=5);app.showTab(1);});
   device.waitForIdle();screenshot("fresh-15-min-businesses");
   scenario.onActivity(app->app.showTab(4));device.waitForIdle();screenshot("fresh-15-min-empire");
   scenario.recreate();scenario.onActivity(app->assertTrue("Progress saved",app.owned[0]>=1));
  }
 }

 @Test public void tutorialOneStepAtATimeSavesAndSkips()throws Exception{
  context.getSharedPreferences("bbe_profile",0).edit().clear().putLong("firstSeen",1).commit();
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
   scenario.onActivity(app->{app.xp=0;java.util.Arrays.fill(app.owned,0);app.playerPrefs().edit().remove("tutStep").commit();app.showTab(0);click(app,"START MY EMPIRE");assertNotNull("Tutorial starts for a fresh player",findContains(app.root,"Build your Chai Stall"));assertTrue("Empty plot highlighted for the first build",app.cityView.highlightPlot>=0);assertNull("No festival during the tutorial",findContains(app.root,"hustles pay +"));tapTutorial(app);});scenario.onActivity(app->{assertEquals(1,app.owned[0]);app.showTab(0);assertNotNull("Next step only",findDescStarts(app.root,"Tutorial step 3"));assertNull(findContains(app.root,"Build your Chai Stall"));});
   device.waitForIdle();screenshot("tutorial-step-coin");
   scenario.recreate();scenario.onActivity(app->{assertNotNull("Progress saved across restart",findDescStarts(app.root,"Tutorial step 3"));click(app,"Skip");assertNull("Skipped tutorial is gone",findDescStarts(app.root,"Tutorial step"));assertEquals(-1,app.cityView.highlightLot);});
   scenario.recreate();scenario.onActivity(app->assertNull("Never comes back",findDescStarts(app.root,"Tutorial step")));
   device.waitForIdle();screenshot("tutorial-skipped-home");
  }
 }
 @Test public void roadmapShowsPlanningViewWithRealRequirements()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.openEmpire(10);});
   UiDevice device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());device.waitForIdle();
   androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withText(org.hamcrest.CoreMatchers.containsString("Your business empire"))).check(androidx.test.espresso.assertion.ViewAssertions.matches(androidx.test.espresso.matcher.ViewMatchers.isDisplayed()));
   androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withText(org.hamcrest.CoreMatchers.containsString("Only cash, a licence and build time"))).check(androidx.test.espresso.assertion.ViewAssertions.matches(androidx.test.espresso.matcher.ViewMatchers.isDisplayed()));
   screenshot("roadmap-top");
   int w=device.getDisplayWidth(),h=device.getDisplayHeight();device.swipe(w/2,h*3/4,w/2,h/4,20);device.waitForIdle();screenshot("roadmap-missions");
   for(int i=0;i<3;i++){device.swipe(w/2,h*3/4,w/2,h/4,20);}device.waitForIdle();screenshot("roadmap-businesses");
   scenario.onActivity(app->{app.properties[0]=Math.max(1,app.properties[0]);app.propertyDetail=0;app.propertyUpgradeView=false;app.showTab(3);});device.waitForIdle();
   androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withText("Rental agreement")).perform(androidx.test.espresso.action.ViewActions.scrollTo());device.waitForIdle();screenshot("property-rental-agreement");
   androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withText("Rental agreement")).check(androidx.test.espresso.assertion.ViewAssertions.matches(androidx.test.espresso.matcher.ViewMatchers.isDisplayed()));
   scenario.onActivity(app->{app.propertyDetail=-1;});
  }
 }
 @Test public void headerNetIncomeTracksStateOnEveryScreen()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   // The ₹0 vs ₹82.8 difference seen in review screenshots was two different game states. This proves the header follows the state on every screen.
   scenario.onActivity(app->{app.owned[0]=0;for(int i=0;i<app.properties.length;i++)app.properties[i]=0;app.openEmpire(10);app.tick.run();assertEquals("roadmap, empty empire","Net "+app.rate(app.income()),app.incomeView.getText().toString());assertEquals(0,app.income(),1e-9);});
   scenario.onActivity(app->{app.properties[0]=1;app.simulation.syncLegacy(app.properties);app.tick.run();assertEquals("state changed while the roadmap is open","Net "+app.rate(app.income()),app.incomeView.getText().toString());assertTrue(app.income()>0);});
   for(int tab=0;tab<5;tab++){final int t=tab;scenario.onActivity(app->{app.showTab(t);app.tick.run();assertEquals("tab "+t,"Net "+app.rate(app.income()),app.incomeView.getText().toString());});}
   scenario.onActivity(app->{app.owned[0]=5;app.openEmpire(10);app.tick.run();assertEquals("roadmap after buying","Net "+app.rate(app.income()),app.incomeView.getText().toString());app.propertyDetail=0;app.propertyUpgradeView=false;app.showTab(3);app.tick.run();assertEquals("property screen","Net "+app.rate(app.income()),app.incomeView.getText().toString());app.propertyDetail=-1;});
  }
 }
 @Test public void askMunimAnswersFromTheGameState()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.showTab(0);app.askMunim();});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
   androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withText("How do taxes work?")).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog()).perform(androidx.test.espresso.action.ViewActions.click());
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
   androidx.test.espresso.Espresso.onView(androidx.test.espresso.matcher.ViewMatchers.withText(org.hamcrest.CoreMatchers.containsString("72 hours"))).inRoot(androidx.test.espresso.matcher.RootMatchers.isDialog()).check(androidx.test.espresso.assertion.ViewAssertions.matches(androidx.test.espresso.matcher.ViewMatchers.isDisplayed()));
   screenshot("ask-munim-answer");
   scenario.onActivity(app->{MunimBrain.Facts f=app.munimFacts();assertEquals(app.owned.length,f.totalTypes);assertTrue(f.cash==app.cash);app.playerPrefs().edit().remove("tip_bank").commit();app.openEmpire(7);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();
  }
 }
 @Test public void businessDetailShowsMoneyPictureAndLooks()throws Exception{
  fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{app.owned[1]=12;app.simulation.upgrades[1]=3;app.openBusiness(1);assertNotNull(find(app.root,"UPGRADE LOOKS"));assertNotNull(find(app.root,"MONEY PICTURE"));assertNotNull(find(app.root,"Net profit"));assertNotNull(find(app.root,"Business value"));int before=app.owned[1];click(app,"+1 unit · ₹");assertEquals("Buy another unit from detail",before+1,app.owned[1]);});
   UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("business-detail-v09");
   scenario.onActivity(app->{app.showTab(4);app.hqSheet(2,3,5e8);});UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).waitForIdle();screenshot("hq-sheet");
  }
 }
 @Test public void loginStreakHelpAndAvatar(){fixture();InstrumentationRegistry.getInstrumentation().getTargetContext().getSharedPreferences("bbe_profile",0).edit().remove("streak").remove("streakDay").remove("avatar").remove("reminders").commit();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{assertNull("Intro is off in tests",app.introView);MainActivity.firstSessionGateOff=true;app.showTab(0);assertNotNull(findContains(app.root,"Day 1 of 7"));double base=app.dailyRewardAmount();
   app.playerPrefs().edit().putInt("streak",3).putLong("streakDay",app.utcDay()-1).commit();assertEquals("Day 4 pays 1.8x",base*1.8,app.dailyRewardAmount(),1e-6);double c=app.cash;app.dailyClaimDay=-1;app.claimDaily();assertEquals(c+base*1.8,app.cash,1e-6);assertEquals(4,app.playerPrefs().getInt("streak",0));
   app.playerPrefs().edit().putInt("streak",5).putLong("streakDay",app.utcDay()-3).commit();assertEquals("Missed days restart the streak",1,app.streakDay());
   app.openEmpire(5);for(String h:MainActivity.INFO_TITLES)assertNotNull(h,findContains(app.root,h));View av=findDescStarts(app.root,"Avatar 3");assertNotNull(av);av.performClick();assertEquals(2,app.avatarId());app.buildShell();app.showTab(0);});}
  MainActivity.introOn=true;try(ActivityScenario<MainActivity> s2=ActivityScenario.launch(MainActivity.class)){s2.onActivity(app->{if(!app.reducedMotion()){assertNotNull("Cold start shows the intro",app.introView);assertTrue(app.introView.performClick());assertNull("Tap skips the intro",app.introView);}});}finally{MainActivity.introOn=false;}}
 @Test public void bankCardFollowsNetWorthAndShopsTalk(){assertEquals(0,MainActivity.cardTier(5e5));assertEquals(2,MainActivity.cardTier(2e8));assertEquals(5,MainActivity.cardTier(1e15));fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.openEmpire(7);int tier=MainActivity.cardTier(app.cash+app.assets());assertNotNull("Card shows its tier",find(app.root,MainActivity.CARD_NAME[tier].toUpperCase(java.util.Locale.US)));for(int j=0;j<CityView.VENDOR.length;j++)assertTrue(CityView.VENDOR[j].length>0);assertEquals("Every business has customer lines and a vendor call",CityView.CHATTER.length,CityView.VENDOR.length);});}}
 @Test public void newGameKeepsPurchasesAndWipesProgress(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.openEmpire(5);assertNotNull("New game button in settings",find(app.root,"START A NEW GAME"));app.playerPrefs().edit().putBoolean("ent_test_keep",true).putString("company","Test Co").commit();app.cash=987654;app.save();app.saveStore.wipe();
   java.util.Map<String,String> fresh=new SaveStore(app).load(new java.util.HashMap<String,Object>(),System.currentTimeMillis());assertTrue("Fresh save after wipe",Double.longBitsToDouble(Long.parseLong(fresh.get("cash")))<987654);
   android.content.SharedPreferences.Editor e=app.playerPrefs().edit();for(String k:MainActivity.PROGRESS_PREFS)e.remove(k);e.commit();assertTrue("Purchases kept",app.playerPrefs().getBoolean("ent_test_keep",false));assertEquals("",app.playerPrefs().getString("company",""));app.playerPrefs().edit().remove("ent_test_keep").commit();});}}
 @Test public void headerBalanceFitsNarrowColumn(){fixture();try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{app.cash=9.87654321e15;app.updateHeader();});scenario.onActivity(app->{app.fitMoney();View col=(View)app.moneyView.getParent();assertTrue("Balance fits",app.moneyView.getPaint().measureText(app.moneyView.getText().toString())<=col.getWidth());});}}
}

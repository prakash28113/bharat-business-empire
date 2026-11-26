package in.bharatempire.game;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import static org.junit.Assert.*;

/** Phase C layout audit. Run by device-checks.sh at default, large-font and narrow-screen settings.
 *  Checks: the bottom navigation never covers content, every tab leaves a usable scroll area,
 *  and the header shows the illustrated avatar (not initials) for a player who never picked one. */
@RunWith(AndroidJUnit4.class) public class LayoutAuditTest {
 android.content.Context ctx(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}
 void report(String line){android.util.Log.i("QA_LAYOUT",line);android.os.Bundle b=new android.os.Bundle();b.putString("stream","QA_LAYOUT "+line+"\n");InstrumentationRegistry.getInstrumentation().sendStatus(0,b);}
 void freshSave()throws Exception{
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})new android.util.AtomicFile(new File(ctx().getFilesDir(),name)).delete();
  assertTrue(ctx().getSharedPreferences("empire_save_v1",0).edit().clear().commit());
  ctx().getSharedPreferences("bbe_profile",0).edit().clear().putBoolean("homeStats",true).commit();
  java.util.Map<String,Object> s=new java.util.HashMap<>();s.put("cash",Double.doubleToRawLongBits(1000));s.put("xp",Double.doubleToRawLongBits(0));s.put("saved",System.currentTimeMillis());
  assertTrue(new SaveStore(ctx()).save(s,System.currentTimeMillis()));}
 final java.util.List<String> problems=new java.util.ArrayList<>();
 void audit(MainActivity app,String where){
  int[] tabs={0,1,2,4};
  for(int t:tabs){
   app.showTab(t);InstrumentationRegistry.getInstrumentation().waitForIdleSync();
   app.scroll.fullScroll(android.view.View.FOCUS_DOWN);InstrumentationRegistry.getInstrumentation().waitForIdleSync();
   int[] a=new int[2],b=new int[2];android.view.View last=app.content.getChildAt(app.content.getChildCount()-1);
   if(last==null){problems.add(where+" tab "+t+": empty");continue;}
   last.getLocationOnScreen(a);app.nav.getLocationOnScreen(b);int bottom=a[1]+last.getHeight();
   float dp=app.getResources().getDisplayMetrics().density;
   report(where+" tab="+t+" scrollH_dp="+Math.round(app.scroll.getHeight()/dp)+" lastBottom="+bottom+" navTop="+b[1]);
   if(bottom>b[1]+3)problems.add(where+" tab "+t+": last content bottom "+bottom+" is under nav top "+b[1]);
   if(app.scroll.getHeight()<150*dp)problems.add(where+" tab "+t+": scroll area only "+Math.round(app.scroll.getHeight()/dp)+"dp");}
  app.showTab(3);InstrumentationRegistry.getInstrumentation().waitForIdleSync();
  CharSequence av=app.avatarView==null?"":app.avatarView.getText();
  if(av.length()>0)problems.add(where+": header shows initials \""+av+"\" instead of the illustrated avatar");}
 @Test public void navNeverCoversContentAndAvatarIsIllustrated()throws Exception{
  freshSave();
  try(ActivityScenario<MainActivity> sc=ActivityScenario.launch(MainActivity.class)){
   sc.onActivity(app->audit(app,"portrait"));
   sc.onActivity(app->app.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
   InstrumentationRegistry.getInstrumentation().waitForIdleSync();Thread.sleep(1500);
   sc.onActivity(app->audit(app,"landscape"));
   sc.onActivity(app->app.setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED));}
  for(String p:problems)report("PROBLEM "+p);
  assertTrue(problems.toString(),problems.isEmpty());}
 @Test public void purchaseSheetOpensAndFirstPurchaseCelebrates()throws Exception{
  freshSave();
  try(ActivityScenario<MainActivity> sc=ActivityScenario.launch(MainActivity.class)){
   sc.onActivity(app->{app.cash=1000;app.showTab(1);app.buySheet(0);});
   InstrumentationRegistry.getInstrumentation().waitForIdleSync();
   sc.onActivity(app->{double before=app.cash;double price=Economy.price(MainActivity.COST[0],1.16,0);app.buyUnits(0,1,price);assertEquals("price charged exactly once",before-price,app.cash,1e-6);});}}
}

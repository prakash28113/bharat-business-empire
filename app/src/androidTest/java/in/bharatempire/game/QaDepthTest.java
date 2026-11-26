package in.bharatempire.game;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.io.File;
import java.io.RandomAccessFile;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.*;

/** Phase C QA depth: offline earnings on their own, mission rewards across restart and an interrupted write, the celebration with animations ON, and the QA-only milestone prototype against offline earnings. */
@RunWith(AndroidJUnit4.class) public class QaDepthTest {
 void freshSave(android.content.Context context)throws Exception{
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})new android.util.AtomicFile(new File(context.getFilesDir(),name)).delete();
  assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().clear().commit());
  java.util.Map<String,Object> clean=new java.util.HashMap<>();clean.put("cash",Double.doubleToRawLongBits(1000));clean.put("xp",Double.doubleToRawLongBits(0));clean.put("saved",System.currentTimeMillis());
  assertTrue(new SaveStore(context).save(clean,System.currentTimeMillis()));}
 android.content.Context ctx(){return InstrumentationRegistry.getInstrumentation().getTargetContext();}

 @Test public void offlineEarningsMatchTheRatesAndTheEightHourCap()throws Exception{
  CityView.animations=false;freshSave(ctx());
  try(ActivityScenario<MainActivity> s=ActivityScenario.launch(MainActivity.class)){
   s.onActivity(app->{
    java.util.Arrays.fill(app.owned,0);java.util.Arrays.fill(app.properties,0);app.owned[0]=10;app.simulation.managers[0]=0;app.simulation.milestones=false;
    double[] r=app.offlineRates();double perSec=r[0]+r[1];assertTrue("business earns offline",perSec>0);
    double c0=app.cash;app.advance(5*3600,true);double got=app.cash-c0;assertEquals("5 hours offline",perSec*5*3600,got,perSec*5*3600*.03);
    c0=app.cash;app.advance(24*3600,true);got=app.cash-c0;assertEquals("24 hours offline is capped",perSec*app.offlineCap(),got,perSec*app.offlineCap()*.03);
    assertEquals("cap is 8 hours",8*3600,app.offlineCap(),1);
    app.simulation.managers[0]=1;double[] m=app.offlineRates();assertTrue("a manager raises offline earnings",m[0]>r[0]);assertEquals("manager efficiency 80% vs 60% (and +15% revenue)",r[0]*(0.8/0.6)*1.15,m[0],r[0]*.01);
   });
  }
 }

 @Test public void milestonePrototypeCannotBeExploitedOffline()throws Exception{
  CityView.animations=false;freshSave(ctx());
  try(ActivityScenario<MainActivity> s=ActivityScenario.launch(MainActivity.class)){
   s.onActivity(app->{
    java.util.Arrays.fill(app.owned,0);java.util.Arrays.fill(app.properties,0);app.owned[0]=30;app.simulation.milestones=false;double off=app.offlineRates()[0];
    app.simulation.milestones=true;double on=app.offlineRates()[0];assertEquals("milestones only scale the rate",off*2,on,off*1e-6);
    double c0=app.cash;app.advance(100*3600,true);assertEquals("still capped at 8 hours with milestones",on*app.offlineCap(),app.cash-c0,on*app.offlineCap()*.03);
    app.owned[0]=24;double below=app.offlineRates()[0];assertTrue("selling back under the milestone loses it (no gain)",below<on/2*1.01);
    app.simulation.milestones=false;
   });
  }
 }

 @Test public void missionRewardSurvivesRestartAndAnInterruptedWrite()throws Exception{
  CityView.animations=false;android.content.Context c=ctx();freshSave(c);final double[] xpAfter={0};
  try(ActivityScenario<MainActivity> s=ActivityScenario.launch(MainActivity.class)){
   s.onActivity(app->{app.owned[0]=1;app.owned[1]=1;Progress p=app.simulation.progress;long now=System.currentTimeMillis();
    int id=Progress.T_FACTORY;app.owned[4]=1;assertTrue(p.startTask(id,app.owned,now-3*3600_000L));p.tickTasks(now);assertTrue(p.taskDone(id));
    app.save();double before=app.xp;app.claimMission(id);xpAfter[0]=app.xp;assertEquals("+50 XP",before+Progress.MISSION_XP,app.xp,1e-6);
    app.claimMission(id);assertEquals("second claim pays nothing",xpAfter[0],app.xp,1e-6);app.save();});
  }
  // normal restart
  try(ActivityScenario<MainActivity> s=ActivityScenario.launch(MainActivity.class)){
   s.onActivity(app->{assertEquals("XP kept after restart",xpAfter[0],app.xp,1e-6);assertTrue(app.simulation.progress.rewardClaimed(Progress.T_FACTORY));app.claimMission(Progress.T_FACTORY);assertEquals("no repeat after restart",xpAfter[0],app.xp,1e-6);});
  }
  // interrupted write: cut the newest save file in half, as if power died mid-write
  File f=new File(c.getFilesDir(),"empire_v2.save");
  if(f.exists()&&f.length()>64){try(RandomAccessFile raf=new RandomAccessFile(f,"rw")){raf.setLength(f.length()/2);}}
  try(ActivityScenario<MainActivity> s=ActivityScenario.launch(MainActivity.class)){
   s.onActivity(app->{boolean claimed=app.simulation.progress.rewardClaimed(Progress.T_FACTORY);
    // Either the whole claim survived or none of it did. A claim bit without XP, or XP without a claim bit, would be a bug.
    if(claimed)assertEquals("claimed means paid",xpAfter[0],app.xp,1e-6);else assertTrue("not claimed means not paid twice: "+app.xp,app.xp<=xpAfter[0]-Progress.MISSION_XP+1e-6);
    app.claimMission(Progress.T_FACTORY);assertTrue("never more than one payout",app.xp<=xpAfter[0]+1e-6);});
  }
 }

 @Test public void celebrationShowsWithAnimationsEnabled()throws Exception{
  shell("settings put global animator_duration_scale 1");CityView.animations=true;android.content.Context c=ctx();freshSave(c);
  try(ActivityScenario<MainActivity> s=ActivityScenario.launch(MainActivity.class)){
   s.onActivity(app->{app.owned[0]=1;app.owned[1]=1;app.owned[4]=1;Progress p=app.simulation.progress;long now=System.currentTimeMillis();assertTrue(p.startTask(Progress.T_FACTORY,app.owned,now-3*3600_000L));p.tickTasks(now);app.claimMission(Progress.T_FACTORY);});
   onView(withText("MISSION COMPLETE")).inRoot(isDialog()).check(matches(isDisplayed()));
   onView(withText("+50 XP")).inRoot(isDialog()).check(matches(isDisplayed()));
   Thread.sleep(1500);
   onView(withText("MISSION COMPLETE")).inRoot(isDialog()).check(matches(isDisplayed()));
  }finally{CityView.animations=false;shell("settings put global animator_duration_scale 0");}
 }
 static android.widget.ScrollView findScroll(android.view.View v){if(v instanceof android.widget.ScrollView)return (android.widget.ScrollView)v;if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++){android.widget.ScrollView s=findScroll(g.getChildAt(i));if(s!=null)return s;}}return null;}
 /** Measures frame pacing while scrolling the roadmap and the business list with animations ON, plus memory after visiting every tab. Emulators render in software, so these are relative numbers, not a phone's real FPS. */
 void report(String line){android.util.Log.i("QA_PERF",line);android.os.Bundle b=new android.os.Bundle();b.putString("stream","QA_PERF "+line+"\n");InstrumentationRegistry.getInstrumentation().sendStatus(0,b);}
 @Test public void scrollFramePacingAndMemory()throws Exception{
  org.junit.Assume.assumeTrue("sustained-redraw measurement takes the software-rendered emulator offline about one run in three; run it only with -e perf true, and measure on a physical phone",Boolean.parseBoolean(InstrumentationRegistry.getArguments().getString("perf","false")));
  CityView.animations=true;shell("settings put global animator_duration_scale 1");freshSave(ctx());
  try(ActivityScenario<MainActivity> s=ActivityScenario.launch(MainActivity.class)){
   s.onActivity(app->{java.util.Arrays.fill(app.owned,1);app.owned[11]=0;app.cash=1e12;});
   int[][] screens={{4,10},{1,-1},{3,-1}};String[] names={"roadmap","business","property"};
   for(int k=0;k<screens.length;k++){final int[] sc=screens[k];final String nm=names[k];
    s.onActivity(app->{if(sc[1]>=0)app.openEmpire(sc[1]);else app.showTab(sc[0]);});
    Thread.sleep(600);
    final java.util.ArrayList<Long> frames=new java.util.ArrayList<>();final java.util.concurrent.CountDownLatch done=new java.util.concurrent.CountDownLatch(1);
    s.onActivity(app->{final android.widget.ScrollView sv=findScroll(app.getWindow().getDecorView());final long[] last={0};final int[] n={0};final int[] dir={1};
     android.view.Choreographer.getInstance().postFrameCallback(new android.view.Choreographer.FrameCallback(){public void doFrame(long t){if(last[0]!=0)frames.add((t-last[0])/1000000);last[0]=t;n[0]++;if(sv!=null){int dy=(int)(app.getResources().getDisplayMetrics().density*14)*dir[0];sv.scrollBy(0,dy);if(!sv.canScrollVertically(dir[0]))dir[0]=-dir[0];}
      if(n[0]<120)android.view.Choreographer.getInstance().postFrameCallback(this);else done.countDown();}});});
    assertTrue("scroll run finished",done.await(30,java.util.concurrent.TimeUnit.SECONDS));
    java.util.ArrayList<Long> sorted=new java.util.ArrayList<>(frames);java.util.Collections.sort(sorted);int nn=sorted.size();long p50=sorted.get(nn/2),p90=sorted.get(nn*9/10),p99=sorted.get(Math.min(nn-1,nn*99/100));int j33=0;for(long f:sorted)if(f>33)j33++;
    report("scroll "+nm+" frames="+nn+" p50_ms="+p50+" p90_ms="+p90+" p99_ms="+p99+" over33ms_pct="+(100*j33/nn));
    assertTrue("frames recorded",nn>100);}
   android.os.Debug.MemoryInfo mi=new android.os.Debug.MemoryInfo();android.os.Debug.getMemoryInfo(mi);
   report("memory total_pss_mb="+(mi.getTotalPss()/1024)+" java_heap_mb="+(Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory())/1048576);
   assertTrue("memory under 400 MB PSS: "+mi.getTotalPss()/1024,mi.getTotalPss()/1024<400);
  }finally{CityView.animations=false;shell("settings put global animator_duration_scale 0");}
 }
 void shell(String cmd)throws Exception{try(java.io.InputStream in=new android.os.ParcelFileDescriptor.AutoCloseInputStream(InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(cmd))){while(in.read()>=0){}}}
}

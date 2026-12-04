package in.bharatempire.game;
import android.content.Context;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.UiDevice;
import org.junit.*;
import org.junit.runner.RunWith;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;

/** Visits every main screen and sheet of a mid-game save and writes full-size screenshots for the PDF tour. Not a pass/fail gate for layout. */
@RunWith(AndroidJUnit4.class)
public class ScreenTourTest {
 static{CityView.animations=false;}
 Context context;UiDevice device;int n=0;
 @Before public void setUp()throws Exception{MainActivity.introOn=false;context=InstrumentationRegistry.getInstrumentation().getTargetContext();assertTrue(context.getPackageName().endsWith(".qa"));device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})new android.util.AtomicFile(new File(context.getFilesDir(),name)).delete();
  assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().clear().commit());
  android.content.SharedPreferences.Editor pe=context.getSharedPreferences("bbe_profile",0).edit();for(String id:Shop.IDS)pe.remove("ent_"+id);pe.remove("premium").remove("licences").remove("packTokens").putLong("firstSeen",1).putBoolean("homeStats",true).remove("company").putBoolean("tip_bank",true).putBoolean("tip_luxury",true).putBoolean("tip_market",true).putBoolean("tip_property",true).putBoolean("tip_tax",true);assertTrue(pe.commit());
  Construction.timeScale=0;Construction.licencesOn=false;Store.available=true;Store.ownedNow.clear();Ads.available=true;}
 void shot(String name){try{InstrumentationRegistry.getInstrumentation().waitForIdleSync();device.waitForIdle();Thread.sleep(500);File f=new File(context.getExternalFilesDir(null),"qa-screenshots");f.mkdirs();device.takeScreenshot(new File(f,String.format(Locale.US,"%03d-%s.png",n++,name)));}catch(Throwable t){System.out.println("QA_FAILURE tour "+name+" "+t);}}
 /** Top of the screen plus up to three scroll pages. */
 void pages(ActivityScenario<MainActivity> sc,String name){shot(name);final int[] dims=new int[2];for(int k=1;k<=3;k++){sc.onActivity(a->{try{dims[0]=a.content.getHeight();dims[1]=a.scroll.getHeight();}catch(Throwable t){dims[0]=0;}});if(dims[0]<=dims[1]*k)break;final int y=Math.max(0,Math.min(dims[0]-dims[1],(int)(dims[1]*0.9*k)));sc.onActivity(a->a.scroll.scrollTo(0,y));shot(name+"-scroll"+k);}sc.onActivity(a->a.scroll.scrollTo(0,0));}
 void run(ActivityScenario<MainActivity> sc,String name,java.util.function.Consumer<MainActivity> action){try{sc.onActivity(a->{try{action.accept(a);}catch(Throwable t){System.out.println("QA_FAILURE tour action "+name+" "+t);}});device.waitForIdle();pages(sc,name);}catch(Throwable t){System.out.println("QA_FAILURE tour "+name+" "+t);}}
 void dismiss(){try{device.pressBack();device.waitForIdle();}catch(Throwable t){}}
 @Test public void tour()throws Exception{
  try(ActivityScenario<MainActivity> sc=ActivityScenario.launch(MainActivity.class)){
   device.waitForIdle();shot("welcome-new-player");
   sc.onActivity(a->{a.playerPrefs().edit().putString("company","Gully Holdings").commit();a.cash=250000000;a.xp=60000;for(int i=0;i<a.owned.length;i++){a.owned[i]=Math.max(1,12-i);}for(int i=0;i<a.shares.length;i++)a.shares[i]=40+i*10;for(int i=0;i<a.properties.length;i++)a.properties[i]=i<5?1:0;a.save();a.showTab(0);});device.waitForIdle();
   for(int tab=0;tab<5;tab++){final int t=tab;run(sc,"tab-"+tab,a->a.showTab(t));}
   run(sc,"home-full-map",a->a.enterFullMap());sc.onActivity(a->a.exitFullMap(true));
   sc.onActivity(a->a.showTab(1));
   int nb=12;for(int j=0;j<nb;j++){final int b=j;run(sc,"business-"+b,a->a.openBusiness(b));}
   for(int j=0;j<nb;j+=3){final int b=j;run(sc,"business-"+b+"-actions",a->a.businessActions(b));}
   run(sc,"buy-sheet",a->{a.showTab(1);a.buySheet(0);});dismiss();
   run(sc,"construction-sheet",a->a.constructionSheet(1));dismiss();
   run(sc,"licence-sheet",a->a.licenceSheet(4));dismiss();
   sc.onActivity(a->a.showTab(2));
   for(int i=0;i<4;i++){final int s=i;run(sc,"stock-"+s,a->a.openStock(s));}
   run(sc,"stock-order",a->a.orderSheet(0,true));dismiss();
   sc.onActivity(a->a.showTab(3));
   for(int j=0;j<4;j++){final int p=j;run(sc,"property-"+p,a->a.openProperty(p));}
   run(sc,"property-actions",a->a.propertyActions(0));dismiss();
   for(int v:new int[]{1,3,4,5,6,7,8,9,10}){final int view=v;run(sc,"empire-view-"+view,a->a.openEmpire(view));}
   for(int k=0;k<4;k++){final int cat=k;run(sc,"luxury-category-"+cat,a->{a.luxuryCategory=cat;a.luxuryFilter=0;a.openEmpire(2);});}
   run(sc,"bank-borrow",a->{a.openEmpire(7);a.bankSheet(MainActivity.BANK_BORROW);});dismiss();
   run(sc,"bank-repay",a->a.bankSheet(MainActivity.BANK_REPAY));dismiss();
   run(sc,"hq-sheet",a->a.hqSheet(2,3,5e8));dismiss();
   run(sc,"listing-sheet",a->{a.simulation.runEarned=5e12;a.openEmpire(0);a.listingSheet();});dismiss();
  }
 }
}

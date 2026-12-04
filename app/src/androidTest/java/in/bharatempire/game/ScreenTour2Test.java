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
public class ScreenTour2Test {
 static{CityView.animations=false;}
 Context context;UiDevice device;int n=0;
 @Before public void setUp()throws Exception{MainActivity.introOn=false;context=InstrumentationRegistry.getInstrumentation().getTargetContext();assertTrue(context.getPackageName().endsWith(".qa"));device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})new android.util.AtomicFile(new File(context.getFilesDir(),name)).delete();
  assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().clear().commit());
  android.content.SharedPreferences.Editor pe=context.getSharedPreferences("bbe_profile",0).edit();for(String id:Shop.IDS)pe.remove("ent_"+id);pe.remove("premium").remove("licences").remove("packTokens").putLong("firstSeen",1).putBoolean("homeStats",true).remove("company").putBoolean("tip_bank",true).putBoolean("tip_luxury",true).putBoolean("tip_market",true).putBoolean("tip_property",true).putBoolean("tip_tax",true);assertTrue(pe.commit());
  Construction.timeScale=0;Construction.licencesOn=false;Store.available=true;Store.ownedNow.clear();Ads.available=true;}
 void shot(String name){try{InstrumentationRegistry.getInstrumentation().waitForIdleSync();device.waitForIdle();Thread.sleep(500);File f=new File(context.getExternalFilesDir(null),"qa-screenshots");f.mkdirs();device.takeScreenshot(new File(f,String.format(Locale.US,"t2-%03d-%s.png",n++,name)));}catch(Throwable t){System.out.println("QA_FAILURE tour "+name+" "+t);}}
 /** Top of the screen plus up to three scroll pages. */
 void pages(ActivityScenario<MainActivity> sc,String name){shot(name);final int[] dims=new int[2];for(int k=1;k<=3;k++){sc.onActivity(a->{try{dims[0]=a.content.getHeight();dims[1]=a.scroll.getHeight();}catch(Throwable t){dims[0]=0;}});if(dims[0]<=dims[1]*k)break;final int y=Math.max(0,Math.min(dims[0]-dims[1],(int)(dims[1]*0.9*k)));sc.onActivity(a->a.scroll.scrollTo(0,y));shot(name+"-scroll"+k);}sc.onActivity(a->a.scroll.scrollTo(0,0));}
 void run(ActivityScenario<MainActivity> sc,String name,java.util.function.Consumer<MainActivity> action){try{sc.onActivity(a->{try{action.accept(a);}catch(Throwable t){System.out.println("QA_FAILURE tour action "+name+" "+t);}});device.waitForIdle();pages(sc,name);}catch(Throwable t){System.out.println("QA_FAILURE tour "+name+" "+t);}}
 void dismiss(){try{device.pressBack();device.waitForIdle();}catch(Throwable t){}}

 void own(MainActivity a,int count){a.playerPrefs().edit().putString("company","Gully Holdings").commit();for(int i=0;i<a.owned.length;i++)a.owned[i]=i<count?Math.max(1,3+(count-i)):0;a.cash=count==0?1500:Math.max(5000,count*8000000.0);a.xp=count*3000;a.save();}
 @Test public void tour()throws Exception{
  try(ActivityScenario<MainActivity> sc=ActivityScenario.launch(MainActivity.class)){
   device.waitForIdle();
   // Clean home screens: city map with the empire stats folded away, at several stages of growth
   for(int cnt:new int[]{0,1,2,4,6,9,12}){final int c=cnt;sc.onActivity(a->{own(a,c);a.dailyClaimDay=-1;a.homePanel=0;a.playerPrefs().edit().putBoolean("homeStats",false).commit();a.showTab(0);});device.waitForIdle();shot("home-city-"+c+"-businesses");sc.onActivity(a->a.scroll.scrollTo(0,0));
    if(c==4||c==12){run(sc,"home-city-"+c+"-earn-panel",a->{a.homePanel=1;a.showTab(0);});run(sc,"home-city-"+c+"-stats-open",a->{a.homePanel=0;a.playerPrefs().edit().putBoolean("homeStats",true).commit();a.showTab(0);});}}
   sc.onActivity(a->{own(a,12);a.playerPrefs().edit().putBoolean("homeStats",false).commit();a.showTab(0);});
   run(sc,"full-map-12",a->a.enterFullMap());sc.onActivity(a->a.exitFullMap(true));
   sc.onActivity(a->{own(a,5);a.showTab(0);});run(sc,"full-map-5",a->a.enterFullMap());sc.onActivity(a->a.exitFullMap(true));
   // Dialogs and help
   sc.onActivity(a->{own(a,12);a.showTab(0);});
   for(int k=0;k<4;k++){final int kk=k;final boolean[] ok={true};run(sc,"info-page-"+kk,a->{if(kk>=a.INFO_TITLES.length){ok[0]=false;return;}a.infoPage(kk);});dismiss();}
   run(sc,"ask-munim",a->a.askMunim());dismiss();
   run(sc,"advice",a->a.showAdvice(new String[]{"Tip","Keep a cash cushion","Upgrade your best earner first"}));dismiss();
   run(sc,"notification-settings",a->a.openNotificationSettings());dismiss();
   run(sc,"daily-reward",a->{a.dailyClaimDay=-1;a.showTab(0);});
   // Sheets
   for(int j=0;j<3;j++){final int p=j;run(sc,"property-buy-"+p,a->{a.showTab(3);a.propertyBuySheet(p);});dismiss();}
   run(sc,"property-sell",a->a.propertySellSheet(0));dismiss();
   for(int i=0;i<3;i++){final int l=i;run(sc,"luxury-buy-"+l,a->{a.openEmpire(1);a.luxuryBuySheet(l);});dismiss();}
   run(sc,"luxury-sell",a->a.luxurySellSheet(0));dismiss();
   run(sc,"bank-deposit",a->{a.openEmpire(7);a.bankSheet(MainActivity.BANK_DEPOSIT);});dismiss();
   run(sc,"bank-withdraw",a->a.bankSheet(MainActivity.BANK_WITHDRAW));dismiss();
   run(sc,"stock-sell-order",a->{a.showTab(2);a.orderSheet(0,false);});dismiss();
   run(sc,"business-sheet",a->{a.showTab(1);a.businessSheet(0,a.progressFacts());});dismiss();
   // Market and business list states
   run(sc,"market-range-week",a->{a.marketRange=1;a.showTab(2);});
   run(sc,"market-filter",a->{a.marketFilter=1;a.showTab(2);});
   run(sc,"business-list-owned",a->{a.businessSort=1;a.showTab(1);});
   run(sc,"properties-owned-filter",a->{a.propertyFilter=1;a.showTab(3);});
   run(sc,"empire-hq-low",a->{own(a,2);a.showTab(4);});
   run(sc,"empire-hq-mid",a->{own(a,7);a.showTab(4);});
   run(sc,"empire-hq-top",a->{own(a,12);a.cash=9e12;a.showTab(4);});
  }
 }
}

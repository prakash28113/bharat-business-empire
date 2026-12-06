package in.bharatempire.game;
import android.content.Context;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.*;
import java.io.File;
import static org.junit.Assert.*;

/** Shared helpers for the Chai Stall → Kirana first-session checks: fresh unseeded save, real taps, screenshots. */
abstract class FirstSessionBase {
 static{CityView.animations=false;}
 Context context;UiDevice device;
 void freshSave(double timeScale)throws Exception{
  MainActivity.introOn=false;context=InstrumentationRegistry.getInstrumentation().getTargetContext();device=UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
  assertTrue("Tests require the disposable QA variant",context.getPackageName().endsWith(".qa"));
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"}){new android.util.AtomicFile(new File(context.getFilesDir(),name)).delete();}
  assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().clear().commit());
  assertTrue(context.getSharedPreferences("bbe_profile",0).edit().clear().commit());
  Construction.timeScale=timeScale;Construction.licencesOn=false;Store.available=true;Store.ownedNow.clear();Ads.available=true;}
 void shot(String name)throws Exception{InstrumentationRegistry.getInstrumentation().waitForIdleSync();device.waitForIdle();File dir=new File(context.getExternalFilesDir(null),"qa-screenshots");dir.mkdirs();File f=new File(dir,name+".png");device.takeScreenshot(f);System.out.println("QA_SHOT "+name);}
 UiObject2 text(String prefix,long ms){return device.wait(Until.findObject(By.textStartsWith(prefix)),ms);}
 boolean tap(String prefix,long ms){UiObject2 o=text(prefix,ms);
  if(o==null&&ms>=3000){try{new UiScrollable(new UiSelector().scrollable(true)).scrollIntoView(new UiSelector().textStartsWith(prefix));}catch(Exception ignored){}o=text(prefix,1500);if(o!=null)System.out.println("QA_NOTE needed a scroll to reach "+prefix);}
  if(o==null){if(ms<3000)return false;try{shot("tapfail-"+prefix.replaceAll("[^A-Za-z]",""));}catch(Exception ignored){}return false;}
  o.click();InstrumentationRegistry.getInstrumentation().waitForIdleSync();return true;}
 boolean has(String prefix){return device.hasObject(By.textStartsWith(prefix));}
 void dismissSystemDialogs(){for(String t:new String[]{"Wait","Close app","OK"}){UiObject2 d=device.findObject(By.textContains("isn't respond"));if(d!=null){UiObject2 b=device.findObject(By.text("Wait"));if(b!=null)b.click();}}}
}

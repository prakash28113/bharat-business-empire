package in.bharatempire.game;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.FileOutputStream;
import java.util.HashMap;
import java.util.Locale;

public final class KiranaProbe extends Instrumentation {
 int checks;
 Throwable error;
 MainActivity a;
 void ok(boolean test,String why){checks++;if(!test)throw new AssertionError(why);}
 void ui(Runnable action){error=null;runOnMainSync(()->{try{action.run();}catch(Throwable t){error=t;}});if(error!=null)throw new AssertionError(error);}
 void phase(String text){Bundle b=new Bundle();b.putString("phase",text);sendStatus(1,b);}
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 View find(View v,String prefix){
  CharSequence desc=v.getContentDescription();
  if(desc!=null&&desc.toString().startsWith(prefix))return v;
  if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(prefix))return v;
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View m=find(g.getChildAt(i),prefix);if(m!=null)return m;}}
  return null;
 }
 void click(View v){ok(v!=null,"target missing");ui(()->ok(v.performClick(),"not clickable"));SystemClock.sleep(560);}
 void back(){long t=SystemClock.uptimeMillis();for(int k:new int[]{KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP})getUiAutomation().injectInputEvent(new KeyEvent(t,SystemClock.uptimeMillis(),k,KeyEvent.KEYCODE_BACK,0),true);SystemClock.sleep(420);}
 void shot(String name)throws Exception{
  Bitmap b=getUiAutomation().takeScreenshot();ok(b!=null,"no screenshot");
  try(FileOutputStream f=getTargetContext().openFileOutput(name+".png",0)){ok(b.compress(Bitmap.CompressFormat.PNG,100,f),"capture failed");}b.recycle();
 }
 void requireVisible(String prefix){
  ui(()->{View hit=find(a.content,prefix);Rect r=new Rect();ok(hit!=null&&hit.getGlobalVisibleRect(r)&&r.height()>=a.dp(46),"goal action clipped: "+prefix+" "+r);});
 }
 @Override public void onStart(){
  Bundle out=new Bundle();
  try{
   MainActivity.introOn=false;CityView.animations=false;
   getTargetContext().getSharedPreferences("bbe_profile",0).edit().putString("company","Mumbai Test Traders")
    .putLong("firstSeen",1).putInt("theme",1).putInt("tutStep",0).putBoolean("reminders",false).commit();
   HashMap<String,Object> f=new HashMap<>();f.put("cash",Double.doubleToRawLongBits(1000d));f.put("saved",System.currentTimeMillis());
   ok(new SaveStore(getTargetContext()).save(f,System.currentTimeMillis()),"test save");
   phase("Build Chai from a fresh QA save");
   a=(MainActivity)startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   ui(()->{a.running=false;CityView.animations=false;ok(a.supplyTrial(),"trial not enabled");});
   click(find(a.content,"Build Chai Stall for"));
   ui(()->{
    ok(a.building(0)&&a.cash==500,"Chai cost/construction changed");
    a.finishBuilds(a.simulation.buildUntil[0]+1);
    ok(a.owned[0]==1&&a.owned[1]==0,"Chai did not open");
    ok(a.supplies.available(0,1)==600,"starter stock not granted once");
   });
   requireVisible("Go to Hustles");shot("chai-selling");
   phase("Empty Chai stock using the normal elapsed-sales settlement");
   ui(()->{
    double old=a.cash;
    a.advance(600,false);ok(a.cash>old&&a.supplies.available(0,1)==0,"stock did not sell and deplete");
    double after=a.cash;a.advance(120,false);ok(Math.abs(a.cash-after)<1e-5,"empty stall kept earning");
    a.updateHeader();
    ok(find(a.content,"Chai Stall out of stock")!=null,"no paused sales message");
   });
   requireVisible("Review Chai Supplies");shot("chai-out");
   click(find(a.content,"Review Chai Supplies"));
   ok(a.supplyPopupShown!=null&&a.supplyPopupShown.isShowing(),"supply sheet did not open");
   View panel=a.supplyPopupShown.getWindow().getDecorView();double before=a.cash;
   click(find(panel,"Refill supplies •"));
   ui(()->{
    ok(Math.abs(before-a.cash-a.supplies.refillPrice(0,1800))<.001,"charged wrong refill amount");
    ok(a.supplies.available(0,1)==1800,"did not refill");
   });
   shot("chai-refilled");back();
   phase("Earn with first Hustle and open Kirana without ads");
   click(find(a.content,"Go to Hustles"));
   View dock=a.content.findViewWithTag("firstSessionHustles");ok(dock!=null,"no Hustle destination");
   SystemClock.sleep(550);
   ui(()->ok(a.scroll.getScrollY()>a.dp(20),"Hustle destination did not scroll"));
   final int[] first={-1};
   ui(()->{Hustle h=a.simulation.hustle;for(int k=0;k<Hustle.MAX_SLOTS;k++)if(h.hasOffer(k)){first[0]=k;break;}ok(first[0]>=0,"no beginner Hustle");});
   click(find(a.content,"Start ₹"));
   ui(()->{
    Hustle h=a.simulation.hustle;int k=first[0];ok(h.active(k),"Hustle didn't start");
    h.startedAt[k]=System.currentTimeMillis()-h.minutes[k]*60_000L-500;
    a.showTab(0);
   });
   click(find(a.content,"Collect ₹"));
   ui(()->{
    ok(a.simulation.hustle.done==1,"Hustle reward not collected");
    ok(a.playerPrefs().getBoolean("seedGiven",false)&&a.cash>=a.kiranaPrice(),"Kirana remained unaffordable after route");
    a.scroll.scrollTo(0,0);
   });
   requireVisible("Open Kirana •");shot("kirana-ready");
   double funds=a.cash;
   click(find(a.content,"Open Kirana •"));
   ui(()->{
    final double price=a.kiranaPrice();
    ok(a.building(1)&&Math.abs(funds-a.cash-price)<.001,"Kirana build/cost wrong");
    ok(a.tutorialStep()==99,"starter objective not finished");
    a.finishBuilds(a.simulation.buildUntil[1]+1);
    ok(a.owned[1]==1&&a.supplies.available(1,1)==600,"Kirana did not receive its own stock");
   });
   shot("kirana-open");
   out.putString("result",String.format(Locale.US,"STARTER_SALES %d checks, 5 captures, real screen callbacks; accelerated construction, income and Hustle deadlines; no ads, direct Chai or Kirana cash injection, or pacing claim",checks));
   finish(Activity.RESULT_OK,out);
  }catch(Throwable e){out.putString("error",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,out);}
 }
}

package in.bharatempire.game;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.TextView;
import java.io.FileOutputStream;
import java.util.HashMap;

public final class BusinessDashboardProbe extends Instrumentation {
 int checks;
 Throwable error;
 MainActivity app;
 void expect(boolean test,String why){checks++;if(!test)throw new AssertionError(why);}
 void onUi(Runnable action){error=null;runOnMainSync(()->{try{action.run();}catch(Throwable t){error=t;}});if(error!=null)throw new AssertionError(error);}
 void phase(String t){Bundle b=new Bundle();b.putString("phase",t);sendStatus(1,b);}
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 View find(View v,String prefix,boolean exact){
  CharSequence d=v.getContentDescription();
  if(d!=null&&(exact?d.toString().equals(prefix):d.toString().startsWith(prefix)))return v;
  if(v instanceof TextView){String label=((TextView)v).getText().toString();if(exact?label.equals(prefix):label.startsWith(prefix))return v;}
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View m=find(g.getChildAt(i),prefix,exact);if(m!=null)return m;}}
  return null;
 }
 boolean node(AccessibilityNodeInfo n,String text){
  if(n==null)return false;
  if(n.getText()!=null&&n.getText().toString().trim().toLowerCase(java.util.Locale.ROOT).startsWith(text.toLowerCase(java.util.Locale.ROOT)))return true;
  for(int i=0;i<n.getChildCount();i++)if(node(n.getChild(i),text))return true;return false;
 }
 boolean see(String s){for(int i=0;i<8;i++){if(node(getUiAutomation().getRootInActiveWindow(),s))return true;SystemClock.sleep(250);}return false;}
 void click(View v){expect(v!=null,"view missing");onUi(()->expect(v.performClick(),"click failed"));SystemClock.sleep(520);}
 void back(){long t=SystemClock.uptimeMillis();for(int k:new int[]{KeyEvent.ACTION_DOWN,KeyEvent.ACTION_UP})getUiAutomation().injectInputEvent(new KeyEvent(t,SystemClock.uptimeMillis(),k,KeyEvent.KEYCODE_BACK,0),true);SystemClock.sleep(450);}
 void shot(String name)throws Exception{
  SystemClock.sleep(1400);
  Bitmap b=getUiAutomation().takeScreenshot();expect(b!=null,"screen not captured");
  try(FileOutputStream f=getTargetContext().openFileOutput(name+".png",0)){expect(b.compress(Bitmap.CompressFormat.PNG,100,f),"PNG failed");}b.recycle();
 }
 @Override public void onStart(){
  Bundle out=new Bundle();
  try{
   MainActivity.introOn=false;CityView.animations=false;
   getTargetContext().getSharedPreferences("bbe_profile",0).edit().putString("company","Mumbai Test Traders").putLong("firstSeen",1)
     .putInt("theme",1).putInt("tutStep",99).putBoolean("reminders",false).commit();
   HashMap<String,Object> data=new HashMap<>();data.put("cash",Double.doubleToRawLongBits(26000d));
   data.put("saved",System.currentTimeMillis());expect(new SaveStore(getTargetContext()).save(data,System.currentTimeMillis()),"fixture save");
   phase("Show selling, out-of-stock and under-construction shops together");
   app=(MainActivity)startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   onUi(()->{
     expect(app.supplyTrial(),"wrong QA flavor");app.running=false;CityView.animations=false;
     app.owned[0]=1;app.owned[1]=1;
     app.supplies.activate(0,1);app.supplies.activate(1,1);app.supplies.consume(1,1,600);
     app.simulation.building[2]=1;app.simulation.buildUntil[2]=System.currentTimeMillis()+125000;
     app.showTab(1);
     expect(find(app.content,"NET SHOP SALES",true)!=null,"no sales summary");
     expect(find(app.content,"1 selling",true)!=null&&find(app.content,"1 paused",true)!=null&&find(app.content,"1 building",true)!=null,"wrong summary counts");
     expect(find(app.content,"Out of stock",true)!=null&&find(app.content,"Sales paused",true)!=null,"out of stock not clear");
     expect(find(app.content,"View construction — Food Truck",true)!=null,"no construction action");
     expect(Math.abs(app.sellingNet(0)-app.businessNet(0))<.0001&&app.sellingNet(1)==0,"incorrect net figures");
   });
   shot("businesses-overview");
   phase("Restock from the card; update counts and income in place");
   click(find(app.content,"Restock — Kirana Shop",true));
   expect(app.supplyPopupShown!=null&&app.supplyPopupShown.isShowing(),"no restock sheet");
   expect(see("Out of supplies"),"paused business message not present");shot("business-stock-out");
   View panel=app.supplyPopupShown.getWindow().getDecorView();double before=app.cash;
   click(find(panel,"Refill supplies •",false));
   onUi(()->{
     expect(app.cash<before&&app.supplies.available(1,1)==1800,"refill not applied");
     expect(find(app.content,"2 selling",true)!=null&&find(app.content,"0 paused",true)!=null,"old summary after refill");
     expect(find(app.content,"Supplies — Kirana Shop",true)!=null,"CTA stayed stale after refill");
   });
   shot("business-stock-refilled");back();
   phase("Open a construction card without buying; keep it in Yours");
   click(find(app.content,"View construction — Food Truck",true));
   expect(see("Food Truck"),"construction sheet did not open for the right shop");shot("business-construction");back();
   click(find(app.content,"Yours",true));
   onUi(()->{
    expect(app.businessFilter==0,"Yours filter not set");
    expect(find(app.content,"View construction — Food Truck",true)!=null,"Yours excludes construction");
    expect(find(app.content,"Open a new business",true)==null,"Yours includes purchase catalogue");
   });
   shot("business-owned-filter");
   phase("Keep expansion quantity and permit cancellation");
   double balance=app.cash;click(find(app.content,"Expand Chai Stall",true));
   expect(see("Expand Chai Stall")&&see("Cash after expansion"),"expansion preview missing");
   expect(see("×10")&&see("Max"),"bulk-purchase selectors missing");
   back();expect(app.cash==balance&&app.owned[0]==1,"cancelling expansion charged or built");
   phase("Overdue tax pauses sales and routes to Taxes");
   onUi(()->{
    app.simulation.tax.addBill(0,250,System.currentTimeMillis()-7*Tax.DAY);
    app.updateHeader();
    expect(find(app.content,"Closed for taxes",true)!=null&&app.sellingNet(0)==0,"tax-closed shop was shown as selling");
    expect(find(app.content,"Review taxes — Chai Stall",true)!=null,"wrong tax action");
    expect(find(app.content,"0 paused",true)==null,"tax-closed shop not included in paused count");
   });
   click(find(app.content,"Review taxes — Chai Stall",true));
   expect(app.selectedTab==4&&app.empireView==6,"tax action did not open tax center");
   out.putString("result","BUSINESS_STATUS "+checks+" Android assertions and five native captures");
   finish(Activity.RESULT_OK,out);
  }catch(Throwable t){out.putString("error",android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,out);}
 }
}

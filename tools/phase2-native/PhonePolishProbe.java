package in.bharatempire.game;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.concurrent.atomic.AtomicReference;

public final class PhonePolishProbe extends Instrumentation {
 MainActivity app; int checks;
 interface Step {void go()throws Exception;}
 @Override public void onCreate(Bundle args){super.onCreate(args);start();}
 void ok(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
 Object field(Object root,String name)throws Exception{Field f=root.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(root);}
 void ui(Step stage)throws Exception{
  AtomicReference<Throwable> error=new AtomicReference<>();
  runOnMainSync(()->{try{stage.go();}catch(Throwable e){error.set(e);}});
  if(error.get()!=null)throw new Exception(error.get());
 }
 Rect bounds(View v){Rect r=new Rect();v.getGlobalVisibleRect(r);return r;}
 void snapshot(String name,View v)throws Exception{
  SystemClock.sleep(750);
  AtomicReference<Bitmap> out=new AtomicReference<>();
  ui(()->{ok(v.getWidth()>0&&v.getHeight()>0,"laid out "+name);
   Bitmap b=Bitmap.createBitmap(v.getWidth(),v.getHeight(),Bitmap.Config.ARGB_8888); v.draw(new Canvas(b));out.set(b);});
  try(FileOutputStream f=getTargetContext().openFileOutput(name+".png",0)){ok(out.get().compress(Bitmap.CompressFormat.PNG,100,f),"wrote "+name);}
  out.get().recycle();
 }
 @Override public void onStart(){Bundle report=new Bundle();
  try{
   Context c=getTargetContext();
   c.getSharedPreferences("bbe_profile",0).edit().putString("company","Mumbai QA").putInt("tutStep",99).commit();
   MumbaiDistrict d0=new MumbaiDistrict(); d0.topUp(); d0.shops[0].level=1;d0.shops[0].licence=true;
   c.getSharedPreferences("mumbai_phase2_preview",0).edit().putString(MumbaiDistrict.RECORD,d0.serialize()).commit();
   MainActivity.introOn=false;CityView.animations=false;
   Intent i=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   app=(MainActivity)startActivitySync(i);SystemClock.sleep(850);
   ui(()->{
    app.owned[0]=1;app.cash=76543210;app.supplies.activate(0,1);app.supplies.consume(0,1,600);
    app.showTab(0);
   });
   SystemClock.sleep(850);
   ui(()->{
    ok(app.avatarView.getParent()==app.header,"one directly clickable avatar; no square outer frame");
    ok(app.avatarView.getClipToOutline()&&app.avatarView.isClickable(),"round avatar clips content and stays tappable");
    ok(app.avatarRing.getShape()==GradientDrawable.OVAL,"single circular profile frame");
    ViewGroup box=(ViewGroup)app.worthTouchTarget;View chart=box.getChildAt(0);
    ok(chart.getWidth()>=app.dp(28),"larger Net Worth icon");
    ok(!Rect.intersects(bounds(chart),bounds(app.moneyView)),"logo and money take separate columns");
    ok((app.cityView.getContentDescription()+"").contains("out of supplies"),"accessible map reports dry business");
    ok((Integer)field(app.cityView,"supplyWarningMask")==1,"only the operating out-of-stock business warns");
    app.cityView.draw(new Canvas(Bitmap.createBitmap(app.cityView.getWidth(),app.cityView.getHeight(),Bitmap.Config.ARGB_8888)));
    RectF[] badgeHits=(RectF[])field(app.cityView,"supplyWarningHits");
    ok(!badgeHits[0].isEmpty(),"painted warning is visible over Chai Stall");
    float z=app.cityView.zoom, px=app.cityView.panX, py=app.cityView.panY;
    int[] origin=new int[2];app.cityView.getLocationOnScreen(origin);
    RectF b=badgeHits[0];
    Rect warningBounds=new Rect((int)(origin[0]+z*b.left+px),(int)(origin[1]+z*b.top+py),
      (int)(origin[0]+z*b.right+px),(int)(origin[1]+z*b.bottom+py));
    ok(!Rect.intersects(warningBounds,bounds(app.fullBtn)),"stock warning tap area stays clear of map resize");

   });
   snapshot("main-hud",app.root);
   ui(()->{app.enterFullMap();});SystemClock.sleep(850);
   ui(()->{
    ViewGroup row=(ViewGroup)app.mapWorthPocket.getParent();
    Rect money=bounds(app.fullMoney),city=bounds(row.getChildAt(row.getChildCount()-1));
    ok(!money.isEmpty()&&!city.isEmpty()&&!Rect.intersects(money,city),"full-map Net Worth and Mumbai do not overlap");
    ok(app.fullMoney.getText().toString().startsWith("Net Worth "),"fullscreen balance keeps its visible label");
    if(row.getChildCount()==3)ok(!Rect.intersects(money,bounds(row.getChildAt(0))),"full-map helper has its own slot");
    ok(!Rect.intersects(money,bounds(app.fullBtn)),"resize stays clear of the top controls");
   });
   snapshot("full-hud",app.fullMapLayer);
   ui(()->{
    app.exitFullMap(true);app.supplies.refill(0,300);app.cityView.refreshSupplyWarnings();
    ok((Integer)field(app.cityView,"supplyWarningMask")==0,"restocking clears the map warning immediately");
    app.openEmpire(13);
   });SystemClock.sleep(850);
   AtomicReference<View> boardOut=new AtomicReference<>();
   ui(()->{
    Object screen=field(app,"vadaTrial");Object board=field(screen,"activeBoard");
    MumbaiDistrict district=(MumbaiDistrict)field(screen,"district");
    ok(board!=null,"painted expansion map opened");
    ok((Integer)field(board,"warningMask")==1,"out-of-stock expansion plot warns; empty plots do not");
    TextView[] labels=(TextView[])field(board,"warningText");ok(labels[0].getText().toString().contains("Out of supplies"),"expansion warning has spoken/text equivalent");
    // The actions in the account sandbox are measured as separate rows, with an actual gap.
    boolean spaced=false;
    for(int k=0;k<app.content.getChildCount();k++){
      View child=app.content.getChildAt(k);if(!(child instanceof ViewGroup))continue;
      ViewGroup g=(ViewGroup)child;
      for(int j=1;j<g.getChildCount();j++){
       View first=g.getChildAt(j-1), second=g.getChildAt(j);
       if(first instanceof TextView&&second instanceof TextView&&((TextView)first).getText().toString().startsWith("District accounts")){
        spaced=second.getTop()-first.getBottom()>=app.dp(8);break;
       }
      }
    }
    ok(spaced,"stacked district action buttons have eight dp between them");boardOut.set((View)board);
   });
   snapshot("district-warning",boardOut.get());
   ui(()->{
    Object screen=field(app,"vadaTrial");MumbaiDistrict district=(MumbaiDistrict)field(screen,"district");
    district.shops[0].stock=60000;((MumbaiDistrictScreen)screen).tick(System.currentTimeMillis());
    ok((Integer)field(boardOut.get(),"warningMask")==0,"district warning clears after restock on current screen");
    for(int kind=0;kind<3;kind++)for(boolean rear:new boolean[]{true,false}){
     float w=MumbaiTraffic.displayWidth(kind,rear,130,18);
     ok(w>130*new float[]{.091f,.128f,.107f}[kind],"larger road vehicle "+kind);
     float wide=MumbaiTraffic.roadWidth(kind,rear,130,18,.25f,.65f);
     float narrow=MumbaiTraffic.roadWidth(kind,rear,130,18,463/MumbaiTraffic.SURVEY_W,282/MumbaiTraffic.SURVEY_H);
     ok(wide==w&&narrow<=wide&&narrow>0,"curb size cap is local to the pinch point "+kind);
    }
   });
   report.putString("stream","GULLY_PHONE_POLISH "+checks+" Android assertions passed\n");finish(Activity.RESULT_OK,report);
  }catch(Throwable t){report.putString("stream",android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,report);}
 }
}

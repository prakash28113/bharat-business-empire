package in.bharatempire.game;
import android.app.*;import android.content.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.TextView;import java.io.*;import java.lang.reflect.*;import java.util.*;import java.util.concurrent.atomic.AtomicReference;
public final class FullPhaseProbe extends Instrumentation {
 MainActivity a;int checks;
 interface Step{void go()throws Exception;}
 @Override public void onCreate(Bundle b){super.onCreate(b);start();}
 void ok(boolean c,String n){checks++;if(!c)throw new AssertionError(n);}
 Object get(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
 void ui(Step fn)throws Exception{AtomicReference<Throwable> err=new AtomicReference<>();runOnMainSync(()->{try{fn.go();}catch(Throwable t){err.set(t);}});if(err.get()!=null)throw new Exception(err.get());}
 View find(View v,String s){
  CharSequence d=v.getContentDescription();if(d!=null&&d.toString().startsWith(s))return v;
  if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(s))return v;
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){View h=find(g.getChildAt(i),s);if(h!=null)return h;}}
  return null;
 }
 void click(String s){View v=find(a.content,s);ok(v!=null&&v.performClick(),"click "+s);}
 void write(String name,Bitmap b)throws IOException{try(FileOutputStream f=getTargetContext().openFileOutput(name+".png",0)){ok(b.compress(Bitmap.CompressFormat.PNG,100,f),"capture "+name);}}
 void allArt()throws Exception{
  Context c=getTargetContext();int[] pixels=new int[480*640];RectF target=new RectF(0,0,480,640);
  for(int i=0;i<17;i++)for(int j:new int[]{1,5,10}){
   int res=MumbaiDistrictArt.resource(c,i,j);String n=MumbaiDistrictArt.KEYS[i]+"_"+j;ok(res!=0,"art "+n);
   Bitmap b=BitmapFactory.decodeResource(c.getResources(),res);ok(b!=null&&b.getWidth()==480&&b.getHeight()==640&&b.hasAlpha(),"alpha "+n);
   MumbaiSpriteProjection g=MumbaiSpriteProjection.of(i,j);ok(g.projectY(240,486)==486,"ground pin "+n);
   Bitmap image=Bitmap.createBitmap(480,640,Bitmap.Config.ARGB_8888);MumbaiSpriteRenderer renderer=new MumbaiSpriteRenderer(g);
   renderer.draw(new Canvas(image),b,target,new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG));
   image.getPixels(pixels,0,480,0,0,480,640);int l=480,t=640,r=-1,v=-1;
   for(int k=0;k<pixels.length;k++)if((pixels[k]>>>24)>=145){int x=k%480,y=k/480;l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);v=Math.max(v,y);}
   ok(l>=4&&t>=4&&r<=475&&v<=635&&r-l>95&&v-t>120,"bounded silhouette "+n);
   write("paint_"+n,image);b.recycle();image.recycle();
  }
 }
 void snapshot(String filename,String view) throws Exception{
  SystemClock.sleep(650);
  AtomicReference<Bitmap> shot=new AtomicReference<>();
  ui(()->{View v=view==null?a.content:find(a.content,view);ok(v!=null&&v.getWidth()>0&&v.getHeight()>0,"measured "+filename);
   Bitmap b=Bitmap.createBitmap(v.getWidth(),Math.min(1550,v.getHeight()),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);c.drawColor(0xfffff5dc);v.draw(c);shot.set(b);
  });write(filename,shot.get());shot.get().recycle();
 }
 @Override public void onStart(){Bundle result=new Bundle();
  try{
   ok(BuildConfig.MUMBAI_PHASE2_BUILD,"isolated QA target");
   MumbaiDistrict fixture=new MumbaiDistrict();fixture.topUp();
   for(int i=0;i<17;i++){MumbaiDistrict.Shop s=fixture.shops[i];s.level=new int[]{1,5,10}[i%3];s.licence=true;s.stock=600_000;}
   String[] encoded=fixture.serialize().split("\\n");encoded[0]="2"+encoded[0].substring(1);
   String prior=String.join("\n",Arrays.copyOf(encoded,MumbaiDistrict.SIZE+1));
   getTargetContext().getSharedPreferences("mumbai_phase2_preview",0).edit().putString(MumbaiDistrict.RECORD,prior).commit();
   MainActivity.introOn=false;CityView.animations=false;
   Intent i=new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);a=(MainActivity)startActivitySync(i);
   ui(()->{
    a.playerPrefs().edit().putString("company","Mumbai QA Fixture").commit();
    double legacy=a.cash;int[] owned=a.owned.clone();String receipts=a.packTokens;
    a.openEmpire(0);click("Mumbai expansion preview");
    MumbaiDistrict d=(MumbaiDistrict)get(get(a,"vadaTrial"),"district");
    ok(d.shops[0].level==1&&d.shops[1].level==5&&d.shops[2].level==10&&d.shops[16].level==5,"schema 2 business states kept");
    click("District accounts");click("Open Investments");click("Buy Koli Basket");ok(d.investments.held[0]==1,"stock position");
    click("Sell Koli Basket");ok(d.investments.held[0]==0&&d.investments.proceeds>0,"stock exit");
    click("Crypto");click("Buy Tide Token");ok(d.investments.held[3]==1,"fictional crypto position");
    click("Properties");click("Buy Chawl Apartment");ok(d.investments.held[5]==1,"property ownership");
    click("Improve amenities");ok(d.investments.amenity[0]==1,"property amenities");
    click("Luxuries");ok(find(a.content,"Buy Touring Car")==null,"prestige luxury gate");
    int[] old=new int[17];for(int j=0;j<17;j++){old[j]=d.shops[j].level;d.shops[j].level=10;}
    a.showTab(4);long spent=d.spent;click("Buy Touring Car");ok(d.investments.held[8]==1&&d.spent-spent==MumbaiDistrictInvestments.BASE[8],"luxury cash debit");
    long nonLuxuryAssets=d.investments.price(3)+d.investments.assetValue(5);
    ok(d.worth()==d.wallet()+d.operatingAssets()+nonLuxuryAssets-d.debt()-d.taxDebt(),"luxuries don't add net worth");
    ok(find(a.content,"Sell Touring Car")==null,"no resale of luxury");
    for(int j=0;j<17;j++)d.shops[j].level=old[j];
    MumbaiDistrict restored=MumbaiDistrict.read(a.getSharedPreferences("mumbai_phase2_preview",0).getString(MumbaiDistrict.RECORD,""));
    ok(restored!=null&&restored.investments.held[3]==1&&restored.investments.held[8]==1,"portfolio persists independently");
    ok(a.cash==legacy&&Arrays.equals(a.owned,owned)&&receipts.equals(a.packTokens),"legacy wallet, ownership and receipts unchanged");
    click("Back to accounts");click("Back to expansion map");
    click("Missions and construction credits");
    click("Claim: Open your first business");
    ok(d.missions.credits==1&&find(a.content,"Claim: Open your first business")==null,"exactly one milestone reward");
    Ads.available=false;click("Optional reward test");ok(d.missions.credits==1,"unavailable ad grants nothing");
    Ads.available=true;click("Optional reward test");ok(d.missions.credits==2&&find(a.content,"Optional reward test")==null,"optional reward only once");
    click("Back to expansion map");click("Vada Pav Stall. Open expansion plot.");
    for(int level=2;level<=5;level++)click("Upgrade to level "+level);
    ok(d.shops[0].target==5,"timed upgrade active");click("Use construction credit");
    ok(d.shops[0].level==5&&d.missions.credits==1,"credit and completion persist");
    click("Back to expansion map");
   });
   snapshot("district-painted","Painted Mumbai expansion map.");
   ui(()->{
    View board=find(a.content,"Painted Mumbai expansion map.");float s=board.getWidth()/(float)MumbaiDistrictLayout.WIDTH;
    long t=SystemClock.uptimeMillis();MotionEvent down=MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,MumbaiDistrictLayout.x(16)*s,MumbaiDistrictLayout.y(16)*s,0);board.dispatchTouchEvent(down);down.recycle();
    MotionEvent up=MotionEvent.obtain(t,t+20,MotionEvent.ACTION_UP,MumbaiDistrictLayout.x(16)*s,MumbaiDistrictLayout.y(16)*s,0);board.dispatchTouchEvent(up);up.recycle();
    ok(a.empireView==14&&find(a.content,"Container Port painted stage ")!=null,"painted port opens plot 17");
   });
   allArt();
   result.putString("stream","MUMBAI_FULL_PHASE2 "+checks+" Android assertions passed\n");finish(Activity.RESULT_OK,result);
  }catch(Throwable t){result.putString("stream",android.util.Log.getStackTraceString(t));finish(Activity.RESULT_CANCELED,result);}
 }
}

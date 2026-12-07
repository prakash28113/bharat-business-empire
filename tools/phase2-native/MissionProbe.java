package in.bharatempire.game;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.TextView;
import java.lang.reflect.*;
import java.util.concurrent.atomic.AtomicReference;
public final class MissionProbe extends Instrumentation {
 MainActivity a;int checks;
 @Override public void onCreate(Bundle b){super.onCreate(b);start();}
 void ok(boolean c,String m){checks++;if(!c)throw new AssertionError(m);}
 Object get(Object o,String k)throws Exception{Field f=o.getClass().getDeclaredField(k);f.setAccessible(true);return f.get(o);}
 View find(View v,String s){
  CharSequence c=v.getContentDescription();if(c!=null&&c.toString().startsWith(s))return v;if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(s))return v;
  if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int j=0;j<g.getChildCount();j++){View x=find(g.getChildAt(j),s);if(x!=null)return x;}}return null;
 }
 void click(String s){View v=find(a.content,s);ok(v!=null&&v.performClick(),"click "+s);}
 @Override public void onStart(){
  Bundle r=new Bundle();
  try {
   MainActivity.introOn=false;CityView.animations=false;Intent i=new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);a=(MainActivity)startActivitySync(i);
   AtomicReference<Throwable> err=new AtomicReference<>();
   runOnMainSync(()->{try{
    ok(BuildConfig.MUMBAI_PHASE2_BUILD&&Ads.TEST_MODE,"existing QA ad sandbox");
    a.openEmpire(13);MumbaiDistrict d=(MumbaiDistrict)get(get(a,"vadaTrial"),"district");
    ok(d!=null&&d.investments.held[3]==1&&d.investments.held[5]==1&&d.investments.held[8]==1,"install-over portfolio preserved");
    ok(d.shops[0].level==1&&d.shops[16].level==5,"original QA businesses preserved");double prior=a.cash;
    click("Missions and construction credits");click("Claim: Open your first business");
    ok(d.missions.credits==1&&find(a.content,"Claim: Open your first business")==null,"single mission credit");
    Ads.available=false;click("Optional reward test");ok(d.missions.credits==1,"unavailable ad no grant");
    Ads.available=true;click("Optional reward test");ok(d.missions.credits==2&&find(a.content,"Optional reward test")==null,"only one optional daily credit");
    click("Back to expansion map");click("Vada Pav Stall. Open expansion plot.");
    for(int j=2;j<=5;j++)click("Upgrade to level "+j);
    ok(d.shops[0].target==5,"pending stage timer");
    click("Use construction credit");
    ok(d.shops[0].level==5&&d.missions.credits==1,"credit and stage saved together");
    MumbaiDistrict saved=MumbaiDistrict.read(a.getSharedPreferences("mumbai_phase2_preview",0).getString(MumbaiDistrict.RECORD,""));
    ok(saved!=null&&saved.shops[0].level==5&&saved.missions.credits==1,"reloaded exactly-once state");
    ok(a.cash==prior,"legacy wallet untouched");
   }catch(Throwable t){err.set(t);}});if(err.get()!=null)throw new Exception(err.get());
   r.putString("stream","MUMBAI_MISSIONS "+checks+" Android assertions passed\n");finish(Activity.RESULT_OK,r);
  }catch(Throwable e){r.putString("stream",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,r);}
 }
}

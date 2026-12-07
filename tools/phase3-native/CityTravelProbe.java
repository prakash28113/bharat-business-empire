package in.bharatempire.game;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import static in.bharatempire.game.CityTravelState.City.*;

public final class CityTravelProbe extends Instrumentation {
    MainActivity app;
    int checks;
    interface Step{void go()throws Exception;}
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    void ok(boolean value,String name){checks++;if(!value)throw new AssertionError(name);}
    void ui(Step fn)throws Exception{
        AtomicReference<Throwable> failure=new AtomicReference<>();
        runOnMainSync(()->{try{fn.go();}catch(Throwable t){failure.set(t);}});
        if(failure.get()!=null)throw new Exception(failure.get());
    }
    View find(View v,String text){
        if(v instanceof TextView&&((TextView)v).getText().toString().startsWith(text))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            View match=find(g.getChildAt(i),text);if(match!=null)return match;
        }}
        return null;
    }
    void click(String text){View v=find(app.content,text);ok(v!=null&&v.performClick(),"tap "+text);}
    CityTravelState state(){return CityTravelState.decode(new CityTravelFileStore(app.getFilesDir()).read());}
    void snap()throws Exception{
        AtomicReference<Bitmap> image=new AtomicReference<>();
        ui(()->{
            View root=app.root;ok(root.getWidth()>0&&root.getHeight()>0,"actual root measured");
            Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(b));image.set(b);
        });
        try(FileOutputStream f=app.openFileOutput("travel-review.png",0)){ok(image.get().compress(Bitmap.CompressFormat.PNG,100,f),"capture live QA dashboard");}
        image.get().recycle();
    }
    @Override public void onStart(){Bundle out=new Bundle();
      try{
        Context c=getTargetContext();
        ok(BuildConfig.MUMBAI_PHASE3_BUILD&&c.getPackageName().equals("in.gullytycoon.game.qa.phase3travel"),"isolated package and QA feature");
        c.getSharedPreferences("bbe_profile",0).edit().putString("company","Travel QA").putInt("tutStep",99).commit();
        MainActivity.introOn=false;
        app=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        ui(()->{
            app.openEmpire(0);
            ok(find(app.content,"Mumbai expansion preview")!=null,"Phase 2 preview stays available");
            click("Four-city travel lab");
            ok(find(app.content,"Travel lab")!=null&&find(app.content,"Mumbai · Active")!=null,"first city and QA labeling");
            ok(find(app.content,"Visit Hyderabad")==null,"Hyderabad not selectable before Prestige");
            ok(state().account(MUMBAI).businesses==0,"fresh proof does not seed live Mumbai");
            double cash=app.cash;int units=app.owned[0];String receipts=app.packTokens;
            click("Load Mumbai Prestige test fixture");
            ok(state().account(MUMBAI).prestige==17,"loaded isolated Prestige example");
            ok(find(app.content,"Visit Bengaluru")==null,"city progression cannot skip Hyderabad");
            click("Start a test booster in Mumbai");
            ok(state().unusedBoosters==1&&state().account(MUMBAI).boostLeft()>0,"booster consumed only once");
            click("Visit Hyderabad");
            ok(state().active==HYDERABAD&&find(app.content,"Hyderabad · Active")!=null,"actual city switch saved and visible");
            ok(state().account(HYDERABAD).cash==0&&state().account(HYDERABAD).obligations==0,"no funds or debt transferred");
            ok(state().account(MUMBAI).cash==1_000_000&&state().account(MUMBAI).obligations==250_000,"Mumbai lab ledger kept");
            ok(state().summary().combinedNetWorth==1_150_000,"combined read-only balance");
            ok(app.cash==cash&&app.owned[0]==units&&receipts.equals(app.packTokens),"legacy game wallet, ownership and receipts untouched");
        });
        SystemClock.sleep(750);
        long frozen=state().account(MUMBAI).boostLeft(), clock=state().account(MUMBAI).activeMillis;
        snap();
        ui(()->{
            click("Visit Mumbai");
            CityTravelState back=state();
            ok(back.active==MUMBAI,"free return restored Mumbai");
            ok(back.account(MUMBAI).activeMillis==clock&&back.account(MUMBAI).boostLeft()==frozen,"inactive clock and active power frozen");
            ok(back.account(HYDERABAD).activeMillis>0&&back.unusedBoosters==1,"only visited city elapsed; shared stock conserved");
            CityTravelFileStore file=new CityTravelFileStore(app.getFilesDir());
            String old=file.read();
            ok(!file.replaceIfUnchanged("stale",old),"real file rejects stale update");
            ok(!file.replaceIfUnchanged(old,"corrupt"),"real file rejects corrupt replacement");
            File raw=new File(app.getFilesDir(),"phase3_travel_lab_v1.txt");
            try(FileOutputStream f=new FileOutputStream(raw)){f.write("UNKNOWN_TRAVEL_SCHEMA".getBytes(StandardCharsets.UTF_8));}
            app.openEmpire(18);
            ok(find(app.content,"Travel data could not be opened")!=null,"unknown save shows recovery notice");
            ok(file.read().equals("UNKNOWN_TRAVEL_SCHEMA"),"corrupt save bytes were not replaced");
        });
        out.putString("stream","MUMBAI_TRAVEL_LAB "+checks+" native assertions passed\n");finish(Activity.RESULT_OK,out);
      }catch(Throwable e){out.putString("stream",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,out);}
    }
}

package in.bharatempire.game;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.TextView;
import java.io.File;
import java.util.concurrent.atomic.AtomicReference;

public final class MumbaiManagerReviewProbe extends Instrumentation {
    private MainActivity app;
    private int checks;
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    private void check(boolean yes,String message){if(!yes)throw new AssertionError(message);checks++;}
    private void ui(Runnable r) throws Throwable {
        AtomicReference<Throwable> problem=new AtomicReference<>();
        runOnMainSync(()->{try{r.run();}catch(Throwable t){problem.set(t);}});
        if(problem.get()!=null)throw problem.get();
        waitForIdleSync();
    }
    private View find(View view,String prefix,boolean description){
        CharSequence label=description?view.getContentDescription():view instanceof TextView?((TextView)view).getText():null;
        if(label!=null&&label.toString().startsWith(prefix))return view;
        if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){
            View child=find(((ViewGroup)view).getChildAt(i),prefix,description);if(child!=null)return child;
        }
        return null;
    }
    private void click(String title,boolean description){
        View target=find(app.content,title,description);
        check(target!=null&&target.isEnabled(),"Visible control "+title);
        target.requestRectangleOnScreen(new android.graphics.Rect(0,0,target.getWidth(),target.getHeight()),true);
        check(target.performClick(),"Click "+title);
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context c=getTargetContext();
            check(c.getPackageName().equals("in.gullytycoon.game.qa.ownerreview23")&&BuildConfig.MUMBAI_PHASE2_BUILD&&Store.FAKE&&!CloudSave.available(),"isolated QA only");
            check(!new File(c.getFilesDir(),"empire_v2.save").exists(),"fresh local save");
            SharedPreferences p=c.getSharedPreferences("mumbai_phase2_preview",0);
            check(p.getString(MumbaiDistrict.RECORD,null)==null,"no existing district");
            long before=System.currentTimeMillis()-80_000L;
            MumbaiDistrict d=MumbaiDistrict.freshHyderabadReview(before);
            check(p.edit().putString(MumbaiDistrict.RECORD,d.serialize()).commit(),"disposable exact fixture");
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Manager QA").putBoolean("reminders",false).commit();
            MainActivity.introOn=false;CityView.animations=false;
            app=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            final double[] originalCash={0};
            ui(()->{app.running=false;originalCash[0]=app.cash;app.openEmpire(13);});
            ui(()->click("Vada Pav Stall. Open expansion plot.",true));
            ui(()->click("Hire manager",false));
            ui(()->{
                MumbaiDistrict saved=MumbaiDistrict.read(p.getString(MumbaiDistrict.RECORD,null));
                check(saved!=null&&saved.shops[0].salariedManager&&!saved.shops[1].salariedManager,"hire only the selected shop");
                check(saved.spent==0,"opting in did not debit the wallet");
                saved.clock=System.currentTimeMillis()-60_000L;
                check(p.edit().putString(MumbaiDistrict.RECORD,saved.serialize()).commit(),"advance the disposable test clock");
                app.openEmpire(14);
            });
            ui(()->{
                app.onPause();
                MumbaiDistrict saved=MumbaiDistrict.read(p.getString(MumbaiDistrict.RECORD,null));
                check(saved!=null&&saved.spent==saved.restockQuote(0),"first refill only; no upfront salary");
                check(saved.earned>0&&saved.shops[0].managerDailyProfit>0,"salary accrued from this shop’s sales");
                long used=MumbaiDistrict.STOCK-saved.shops[0].stock;
                long sales=(used*saved.rate(0)*10)/MumbaiDistrict.DEN;
                long share=ManagerProfit.cutPaise(saved.shops[0].managerDailyProfit);
                check(share>0&&saved.earned==sales-share,"half of positive net profit withheld before pause: earned "+saved.earned+", sales "+sales+", share "+share);
                check(saved.shops[0].stock>0&&saved.shops[1].stock==0,"independent automatic stock");
                check(app.cash==originalCash[0],"legacy wallet unchanged");
                app.openEmpire(14);
            });
            ui(()->click("Pause auto-refill",false));
            ui(()->{
                MumbaiDistrict saved=MumbaiDistrict.read(p.getString(MumbaiDistrict.RECORD,null));
                check(saved!=null&&!saved.shops[0].salariedManager&&saved.shops[0].managerProfitDay>0,"pause persists without deleting the daily record");
            });
            result.putString("stream","\nMUMBAI_MANAGER_REVIEW passed "+checks+" checks\n");finish(Activity.RESULT_OK,result);
        }catch(Throwable t){result.putString("stream","\n"+android.util.Log.getStackTraceString(t)+"\n");finish(Activity.RESULT_CANCELED,result);}
    }
}

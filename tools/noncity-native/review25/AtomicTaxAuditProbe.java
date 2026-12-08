package in.bharatempire.game;

import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public final class AtomicTaxAuditProbe extends Instrumentation {
    int checks;
    MainActivity a;
    @Override public void onCreate(Bundle b){super.onCreate(b);start();}
    private void ok(boolean x,String detail){if(!x)throw new AssertionError(detail);checks++;}
    private void close(double x,double y,String detail){ok(Math.abs(x-y)<.01,detail+" ("+x+" vs "+y+")");}
    private void ui(Runnable r) throws Throwable {
        AtomicReference<Throwable> fail=new AtomicReference<>();
        runOnMainSync(()->{try{r.run();}catch(Throwable t){fail.set(t);}});
        if(fail.get()!=null)throw fail.get();waitForIdleSync();
    }
    private TextView findText(View v,String exact){
        if(v instanceof TextView&&exact.contentEquals(((TextView)v).getText()))return (TextView)v;
        if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){TextView t=findText(g.getChildAt(i),exact);if(t!=null)return t;}
        }
        return null;
    }
    @Override public void onStart(){
        Bundle b=new Bundle();
        try{
            Context c=getTargetContext();
            ok(c.getPackageName().equals("in.gullytycoon.game.qa.ownerreview25")&&Store.FAKE&&!CloudSave.available(),"isolated QA");
            c.getSharedPreferences("bbe_profile",0).edit().putString("company","Audit Mumbai").putInt("tutStep",99).putInt("nbhSeen",10).commit();
            MainActivity.introOn=false;CityView.animations=false;
            a=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            ui(()->{
                a.running=false;Construction.licencesOn=true;
                int shop=3;a.simulation.hustle.done=Construction.licenceNeed(shop);
                double fee=a.licenceFee(shop),reward=a.videoReward();
                a.cash=fee+500;a.save();double before=a.cash,xp0=a.xp,re0=a.simulation.runEarned;
                try{
                    SaveStore.testFailSave=true;
                    ok(!a.claimWatchAndEarn(),"failed save does not claim video");
                    a.applyLicence(shop);
                    close(a.cash,before,"cash unchanged on failure");
                    ok(!a.licenceGranted(shop)&&a.videosUsedToday()==0&&a.videoWaitMs()==0,"licence and quota did not change");
                    close(xp0,a.xp,"XP unchanged");
                    close(re0,a.simulation.runEarned,"earned unchanged");
                }finally{SaveStore.testFailSave=false;}
                a.applyLicence(shop);ok(a.licenceGranted(shop),"licence grants after valid save");close(a.cash,before-fee,"charged exact licence fee");
                a.applyLicence(shop);close(a.cash,before-fee,"no duplicate licence debit");
                a.watchVideo();close(a.cash,before-fee+reward,"video cash once");
                ok(a.videosUsedToday()==1&&a.videoWaitMs()>0,"quota and cooldown recorded");
                close(a.xp,xp0+10,"video XP once");
                ok(!a.claimWatchAndEarn(),"no duplicate video reward");
                Map<String,String> saved=new SaveStore(c).load(Collections.emptyMap(),System.currentTimeMillis());
                close(Simulation.bits(saved,"cash"),a.cash,"cash already on disk before pause");
                ok(Simulation.longOf(saved,"licences")==1<<shop&&Simulation.longOf(saved,"videoCount")==1,"one durable save for both operations");
                Construction.licencesOn=false;
                // No owned businesses, but historic tax is still payable from Menu.
                java.util.Arrays.fill(a.owned,0);a.cash=500;
                a.simulation.tax.addBill(0,25,System.currentTimeMillis());
                a.openEmpire(0);
                String taxLabel=a.shell(ShellLanguage.Key.TAXES);
                int prior=a.empireView;
                View tile=findDescription(a.content,taxLabel);
                ok(tile!=null&&tile.performClick(),"tax route still accessible without current businesses");
                ok(a.empireView==6&&a.empireView!=prior,"outstanding tax not locked");
                ok(findText(a.content,MainActivity.NAMES[0])!=null,"sold-shop bill visible");
                Ads.dismissNextForTest=true;
                int start=Ads.shown;
                a.payAllTaxes();
                ok(Ads.shown==start+1&&!a.payAllInFlight&&a.simulation.tax.count(0)==1,"dismissed ad does not charge or lock Pay All");
                close(a.cash,500,"dismissed ad does not debit cash");
                a.payAllTaxes();
                ok(Ads.shown==start+2&&!a.payAllInFlight&&a.simulation.tax.count(0)==0,"reward retry pays exactly once");
                close(a.cash,475,"reward retry pays exact bill");
                a.simulation.tax.addBill(0,15,System.currentTimeMillis());
                ok(a.payBill(0,0)&&Ads.shown==start+2,"individual tax payment never requests an ad");
                close(a.cash,460,"individual sold-business payment debits once");
            });
            b.putString("stream","\nAtomicTaxAudit passed "+checks+" checks\n");finish(-1,b);
        }catch(Throwable ex){b.putString("stream",android.util.Log.getStackTraceString(ex)+"\nChecks before failure "+checks);finish(1,b);}
    }
    private View findDescription(View v,String text){
        if(v.getContentDescription()!=null&&text.contentEquals(v.getContentDescription()))return v;
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++){
            View t=findDescription(g.getChildAt(i),text);if(t!=null)return t;
        }}
        return null;
    }
}

package in.bharatempire.game;

import static org.junit.Assert.*;
import android.content.Intent;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class AtomicEconomyActionsDeviceTest extends FirstSessionBase {
    private Intent app(){return new Intent(context,MainActivity.class);}
    @Test public void licenceAndVideoAreAllOrNothingAndSurviveRelaunch() throws Exception{
        freshSave(1);Construction.licencesOn=true;
        final int business=3;
        final double[] cashAfter={0};
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(app())){
            scenario.onActivity(a->{
                a.running=false;a.simulation.hustle.done=Construction.licenceNeed(business);
                double fee=a.licenceFee(business),reward=a.videoReward();
                a.cash=fee+500;a.save();double before=a.cash,xp0=a.xp,run0=a.simulation.runEarned;
                try{
                    SaveStore.testFailSave=true;
                    assertFalse(a.claimWatchAndEarn());
                    a.applyLicence(business);
                    assertEquals(before,a.cash,0);assertFalse(a.licenceGranted(business));
                    assertEquals(xp0,a.xp,0);assertEquals(run0,a.simulation.runEarned,0);
                    assertEquals(0,a.videosUsedToday());assertEquals(0,a.videoWaitMs());
                    java.util.Map<String,String> persisted=new SaveStore(context).load(
                        java.util.Collections.emptyMap(),System.currentTimeMillis());
                    assertEquals(before,Simulation.bits(persisted,"cash"),0);
                    assertEquals(0,Simulation.longOf(persisted,"licences"));
                    assertEquals(0,Simulation.longOf(persisted,"videoCount"));
                }finally{SaveStore.testFailSave=false;}
                a.applyLicence(business);assertTrue(a.licenceGranted(business));
                assertEquals(before-fee,a.cash,0);
                a.applyLicence(business);assertEquals(before-fee,a.cash,0);
                a.watchVideo(); // The isolated QA billing/ad integrations never make external purchases.
                assertEquals(before-fee+reward,a.cash,0);assertEquals(1,a.videosUsedToday());
                assertTrue(a.videoWaitMs()>0);assertEquals(xp0+10,a.xp,0);assertEquals(run0+reward,a.simulation.runEarned,0);
                assertFalse(a.claimWatchAndEarn());cashAfter[0]=a.cash;
                // Read back before Activity.onPause can produce a fresh snapshot.
                java.util.Map<String,String> persisted=new SaveStore(context).load(
                    java.util.Collections.emptyMap(),System.currentTimeMillis());
                assertEquals(a.cash,Simulation.bits(persisted,"cash"),0);
                assertEquals(1<<business,Simulation.longOf(persisted,"licences"));
                assertEquals(1,Simulation.longOf(persisted,"videoCount"));
            });
            scenario.recreate();
            scenario.onActivity(a->{
                a.running=false;
                assertTrue(a.licenceGranted(business));assertEquals(cashAfter[0],a.cash,0);
                assertEquals(1,a.videosUsedToday());assertTrue(a.videoWaitMs()>0);
            });
        }finally{Construction.licencesOn=false;}
    }
    @Test public void upgradeMigratesLegacyLicenseAndDailyLimit() throws Exception {
        freshSave(1);
        android.content.SharedPreferences profile=context.getSharedPreferences("bbe_profile",0);
        assertTrue(profile.edit().putInt("licences",1<<3).putInt("videoDay",(int)(System.currentTimeMillis()/86_400_000L))
            .putInt("videoCount",MainActivity.VIDEO_PER_DAY).commit());
        try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(app())){
            scenario.onActivity(a->{
                assertTrue(a.licenceGranted(3));assertEquals(MainActivity.VIDEO_PER_DAY,a.videosUsedToday());
                assertFalse(a.claimWatchAndEarn());a.save();
            });
            assertTrue(profile.edit().remove("licences").remove("videoCount").remove("videoDay").commit());
            scenario.recreate();
            scenario.onActivity(a->{
                assertTrue(a.licenceGranted(3));assertEquals(MainActivity.VIDEO_PER_DAY,a.videosUsedToday());
            });
        }
    }
}

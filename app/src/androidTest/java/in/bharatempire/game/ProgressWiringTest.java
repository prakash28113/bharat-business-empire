package in.bharatempire.game;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.core.app.ActivityScenario;
import org.junit.Test;import org.junit.runner.RunWith;import static org.junit.Assert.*;
import java.io.*;

/** Phase B wiring on a real device: shares, rental agreement, first rent, missions, duplicate rewards, dependency check and the grandfathered B 1.10 rent. Gates and the property flag stay off in the shipped game; the test switches them on only for the running test instance. */
@RunWith(AndroidJUnit4.class) public class ProgressWiringTest {
 static{CityView.animations=false;}
 void freshSave(android.content.Context context)throws Exception{
  for(String name:new String[]{"empire_v2.save","empire_v2.previous"})new android.util.AtomicFile(new File(context.getFilesDir(),name)).delete();
  assertTrue(context.getSharedPreferences("empire_save_v1",0).edit().clear().commit());
  java.util.Map<String,Object> clean=new java.util.HashMap<>();clean.put("cash",Double.doubleToRawLongBits(1000));clean.put("xp",Double.doubleToRawLongBits(0));clean.put("saved",System.currentTimeMillis());
  assertTrue(new SaveStore(context).save(clean,System.currentTimeMillis()));}
 @Test public void wiringWorksAndRewardsPayOnce()throws Exception{
  android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();assertTrue(context.getPackageName().endsWith(".qa"));freshSave(context);
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{
    Progress p=app.simulation.progress;assertFalse("shipped gates are off",p.enforce);
    // Stock milestone: only bought shares count.
    app.cash=1e9;int before=p.sharesBought;app.shares[0]+=3;assertEquals("a gift or existing share does not count",before,p.sharesBought);
    assertTrue(app.executeTrade(0,true,2,app.prices[0]));assertTrue(app.executeTrade(1,true,3,app.prices[1]));
    assertEquals(before+5,p.sharesBought);assertEquals(2,p.companies());
    // Rental agreement and first rent need an owned property and 30 minutes.
    app.properties[0]=1;app.simulation.syncLegacy(app.properties);app.signAgreement(0);assertEquals(1,p.agreements());
    app.collectFirstRent();assertEquals("first rent not ready yet",0,p.rentClaimed);
    p.agreementAt-=31*Progress.MIN;app.collectFirstRent();assertEquals(1,p.rentClaimed);
    // Missions: need owned businesses, run by the clock, pay once.
    app.owned[4]=1;double xp0=app.xp;app.startMission(Progress.T_FACTORY);assertTrue(p.taskStart[Progress.T_FACTORY]>0);
    app.claimMission(Progress.T_FACTORY);assertEquals("no reward while running",xp0,app.xp,0);
    p.taskStart[Progress.T_FACTORY]-=61*Progress.MIN;app.settle();assertTrue(p.taskDone(Progress.T_FACTORY));
    double xp1=app.xp;app.claimMission(Progress.T_FACTORY);assertEquals(xp1+Progress.MISSION_XP,app.xp,0.001);
    for(int i=0;i<5;i++)app.claimMission(Progress.T_FACTORY);assertEquals("repeat claims pay nothing",xp1+Progress.MISSION_XP,app.xp,0.001);
    app.openEmpire(10);app.openEmpire(0);app.save();});
   scenario.recreate();
   scenario.onActivity(app->{Progress p=app.simulation.progress;assertEquals(1,p.rentClaimed);assertTrue(p.taskDone(Progress.T_FACTORY));double x=app.xp;app.claimMission(Progress.T_FACTORY);assertEquals("claim survives restart",x,app.xp,0);assertTrue(p.sharesBought>=5);});
  }
  // The save file written by the app carries the claim.
  java.util.Map<String,String> disk=new SaveStore(context).load(java.util.Collections.emptyMap(),System.currentTimeMillis());assertNotEquals("0",disk.get("pgClaim"));
 }
 @Test public void dependencyCheckBlocksOnlyWhenEnforcedAndNeverRelocks()throws Exception{
  android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();freshSave(context);
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){scenario.onActivity(app->{
   Progress p=app.simulation.progress;app.owned[0]=1;
   assertTrue("gates off: Kirana is buildable with no hustle",p.canBuild(1,app.progressFacts()));
   p.enforce=true;assertFalse("gates on (test only): Kirana blocked until a hustle is finished",p.canBuild(1,app.progressFacts()));
   app.cash=1e12;app.startBuild(1);assertEquals("blocked build starts nothing",0,app.owned[1]+app.simulation.building[1]);
   app.simulation.hustle.done=1;assertTrue("opens after a hustle",p.canBuild(1,app.progressFacts()));p.refresh(app.progressFacts());app.simulation.hustle.done=0;
   assertTrue("latched: stays open once cleared",p.canBuild(1,app.progressFacts()));
   p.enforce=false;assertTrue(p.canBuild(1,app.progressFacts()));});}
 }
 @Test public void grandfatheredPropertyRentOnDevice()throws Exception{
  android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();freshSave(context);
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{
    assertTrue("B 1.10 is active in the shipped game (owner approved 28 Nov 2026)",app.simulation.tierRent);app.simulation.tierRent=false;
    for(int i=0;i<app.properties.length;i++)app.properties[i]=3+i;app.simulation.syncLegacy(app.properties);app.cash=1e15;
    double base=app.income();double price=app.propertyPrice(3);double[] off0=app.offlineRates();
    app.simulation.tierRent=true;assertEquals("switching it on changes nothing for owned units",base,app.income(),Math.abs(base)*1e-9);
    double[] off1=app.offlineRates();for(int k=0;k<off0.length;k++)assertEquals("offline earnings rates unchanged at activation ["+k+"]",off0[k],off1[k],Math.abs(off0[k])*1e-9);
    app.buyProperty(3,price);assertEquals(7,app.properties[3]);assertEquals(6,app.simulation.legacyUnits[3]);
    double unit=Simulation.Property.rent(GameContent.PROPERTY_RENT[3],1,app.simulation.propertyUpgrades[3])*.92*app.prestigeBonus();
    assertEquals("the new unit earns 1/1.10^3 of a legacy unit",unit*Simulation.Property.unitFactor(3),app.income()-base,Math.abs(unit)*1e-6);
    assertEquals("price unchanged by the flag",Economy.price(GameContent.PROPERTY_COST[3],1.22,6),price,price*1e-12);
    app.save();});
   java.util.Map<String,String> disk=new SaveStore(context).load(java.util.Collections.emptyMap(),System.currentTimeMillis());
   assertEquals("legacy record is written to the save","6",disk.get("prL3"));assertEquals("1",disk.get("prLv"));
   scenario.recreate();
   scenario.onActivity(app->{assertTrue("flag is not saved, it is configuration (on by default)",app.simulation.tierRent);assertEquals(7,app.properties[3]);});}
 }

 /** Gate test: with gates ON, a brand-new player can reach every business from Chai Stall to EV Manufacturing without a dead end. Counts how often a business is locked while cash is no problem. */
 @Test public void gatedJourneyReachesEveryBusiness()throws Exception{
  android.content.Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();freshSave(context);
  try(ActivityScenario<MainActivity> scenario=ActivityScenario.launch(MainActivity.class)){
   scenario.onActivity(app->{
    Progress p=app.simulation.progress;p.enforce=true;java.util.Arrays.fill(app.owned,0);app.owned[0]=1;long clock=System.currentTimeMillis();
    int rounds=0,lockedEncounters=0,missionsRun=0;double cashFree=1e30;app.cash=cashFree;
    for(int i=0;i<app.shares.length;i++)app.executeTrade(i,true,3,app.prices[i]);
    app.simulation.hustle.done=3;for(int i:new int[]{Progress.STOCK_PHARMA,Progress.STOCK_MOTORS}){int q=(int)Math.ceil(Progress.HOLD_RUPEES/app.prices[i])+1;app.executeTrade(i,true,q,app.prices[i]);}
    app.properties[0]=1;app.properties[1]=1;app.simulation.syncLegacy(app.properties);app.signAgreement(0);app.signAgreement(1);p.agreementAt-=31*Progress.MIN;app.collectFirstRent();
    while(rounds<60){rounds++;app.cash=cashFree;p.refresh(app.progressFacts());boolean opened=false;
     for(int j=1;j<app.owned.length;j++){if(app.owned[j]>0)continue;if(p.canBuild(j,app.progressFacts())){app.owned[j]=1;p.refresh(app.progressFacts());opened=true;}else lockedEncounters++;}
     boolean all=true;for(int o:app.owned)if(o<=0)all=false;if(all)break;
     if(!opened){boolean started=false;for(Progress.Task t:Progress.TASKS)if(!p.taskDone(t.id)&&p.taskStart[t.id]==0&&p.canStartTask(t.id,app.owned,clock)){if(p.startTask(t.id,app.owned,clock)){started=true;missionsRun++;}}
      clock+=60*Progress.MIN;p.tickTasks(clock);p.refresh(app.progressFacts());
      if(!started&&rounds>50)break;}}
    boolean all=true;StringBuilder miss=new StringBuilder();for(int j=0;j<app.owned.length;j++)if(app.owned[j]<=0){all=false;miss.append(j).append(' ');}
    assertTrue("dead end, still locked: "+miss+" after "+rounds+" rounds",all);
    android.util.Log.i("GateJourney","rounds="+rounds+" lockedEncounters="+lockedEncounters+" missionsRun="+missionsRun);
   });
  }
 }
}

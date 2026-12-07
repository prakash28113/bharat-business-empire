package in.bharatempire.game;

import org.junit.Test;
import java.util.Random;

import static in.bharatempire.game.CityTravelState.City.*;
import static in.bharatempire.game.CityTravelState.Result.*;
import static org.junit.Assert.*;

public class CityTravelStateTest {
    private static final class FakeStore implements CityTravelState.Store {
        String record,replacementDuringCommit;
        int writes;
        boolean fail;
        FakeStore(CityTravelState s){record=s.encode();}
        public String read(){return record;}
        public boolean replaceIfUnchanged(String expected,String replacement){
            writes++;
            if(replacementDuringCommit!=null){record=replacementDuringCommit;replacementDuringCommit=null;}
            if(fail||!record.equals(expected))return false;
            record=replacement;
            return true;
        }
    }
    private static CityTravelState starter(){return CityTravelState.start(1000L);}
    private static CityTravelState ready(){return starter().withActiveAccount(10_000,5000,3000,17,17,1);}

    @Test public void cityOrderUsesFullPrestigeInsteadOfOnlyOpeningBusinesses(){
        CityTravelState opened=starter().withActiveAccount(30,1,0,17,16,0);
        FakeStore disk=new FakeStore(opened);
        assertFalse(opened.available(HYDERABAD)); assertFalse(opened.available(BENGALURU));
        assertEquals(LOCKED,CityTravelState.travel(disk,HYDERABAD,3000).result);
        assertEquals(0,disk.writes); assertEquals(opened.encode(),disk.record);
        disk.record=ready().encode();
        assertEquals(LOCKED,CityTravelState.travel(disk,DELHI,2300).result);
        CityTravelState h=CityTravelState.travel(disk,HYDERABAD,2500).state;
        assertEquals(HYDERABAD,h.active); assertFalse(h.available(BENGALURU));
        disk.record=h.withActiveAccount(1,0,0,17,17,0).encode();
        CityTravelState b=CityTravelState.travel(disk,BENGALURU,2501).state;
        assertEquals(BENGALURU,b.active); assertFalse(b.available(DELHI));
        disk.record=b.withActiveAccount(0,3,1,17,17,2).encode();
        assertEquals(DELHI,CityTravelState.travel(disk,DELHI,2900).state.active);
    }
    @Test public void independentLedgersAndReadOnlyDashboardDoNotCountLuxury(){
        FakeStore disk=new FakeStore(ready());
        CityTravelState h=CityTravelState.travel(disk,HYDERABAD,2500).state;
        assertEquals(0,h.account(HYDERABAD).netWorth());
        h=h.withActiveAccount(100,40,150,2,1,0);
        CityTravelState.Summary s=h.summary();
        assertEquals(-10,h.account(HYDERABAD).netWorth());
        assertEquals(12_000,h.account(MUMBAI).netWorth()); assertEquals(11_990,s.combinedNetWorth);
        assertEquals(19,s.businesses); assertEquals(18,s.prestige); assertEquals(1,s.luxuries);
        assertEquals(68,CityTravelState.ALL_SHOPS);
        disk.record=h.encode();
        CityTravelState m=CityTravelState.travel(disk,MUMBAI,3000).state;
        assertEquals(10_000,m.account(MUMBAI).cash);
        assertEquals(150,m.account(HYDERABAD).obligations); assertEquals(11_990,m.summary().combinedNetWorth);
    }
    @Test public void returningNeverChargesOrTicksAnInactiveCity(){
        FakeStore disk=new FakeStore(ready());
        CityTravelState h=CityTravelState.travel(disk,HYDERABAD,3000).state;
        assertEquals(2000,h.account(MUMBAI).activeMillis); assertEquals(0,h.account(HYDERABAD).activeMillis);
        h=h.tick(14000);
        assertEquals(2000,h.account(MUMBAI).activeMillis); assertEquals(11_000,h.account(HYDERABAD).activeMillis);
        disk.record=h.encode();
        CityTravelState m=CityTravelState.travel(disk,MUMBAI,20_000).state;
        assertEquals(2000,m.account(MUMBAI).activeMillis);
        assertEquals(17_000,m.account(HYDERABAD).activeMillis);
        m=m.tick(21_023); assertEquals(3023,m.account(MUMBAI).activeMillis);
        assertEquals(ALREADY_THERE,CityTravelState.travel(disk,MUMBAI,22_000).result);
        assertEquals(2,disk.writes);
    }
    @Test public void clockRollbackDoesNotRecountElapsedTime(){
        CityTravelState first=ready().tick(17_000);
        assertSame(first,first.tick(4L));
        FakeStore disk=new FakeStore(first);
        CityTravelState h=CityTravelState.travel(disk,HYDERABAD,5).state;
        assertEquals(17_000,h.lastWallMillis);
        assertEquals(0,h.tick(17_000).account(HYDERABAD).activeMillis);
        assertEquals(1000,h.tick(18_000).account(HYDERABAD).activeMillis);
        assertEquals(16_000,h.tick(18_000).account(MUMBAI).activeMillis);
    }
    @Test public void onlyActiveCityPowerCountdownMovesAndUnusedInventoryIsShared(){
        FakeStore disk=new FakeStore(ready().withUnusedBoosters(2));
        CityTravelState m=CityTravelState.activateBooster(disk,1000).state;
        assertEquals(1,m.unusedBoosters); assertEquals(3_600_000,m.account(MUMBAI).boostLeft());
        CityTravelState h=CityTravelState.travel(disk,HYDERABAD,2000).state;
        assertEquals(3_599_000,h.account(MUMBAI).boostLeft());
        assertEquals(0,h.account(HYDERABAD).boostLeft()); assertEquals(1,h.unusedBoosters);
        h=CityTravelState.activateBooster(disk,60_000).state;
        assertEquals(0,h.unusedBoosters); assertEquals(3_600_000,h.account(HYDERABAD).boostLeft());
        m=CityTravelState.travel(disk,MUMBAI,62_000).state;
        assertEquals(3_598_000,m.account(HYDERABAD).boostLeft());
        assertEquals(3_599_000,m.account(MUMBAI).boostLeft());
        assertEquals(m.encode(),CityTravelState.decode(disk.record).encode());
    }
    @Test public void boostRefusesStackAndCanBeUsedAgainAfterExpiry(){
        FakeStore disk=new FakeStore(ready().withUnusedBoosters(2));
        CityTravelState.activateBooster(disk,10_000);
        String stored=disk.record;
        assertEquals(ALREADY_ACTIVE,CityTravelState.activateBooster(disk,10_800).result);
        assertEquals(stored,disk.record);
        assertEquals(0,CityTravelState.activateBooster(disk,10_000+CityTravelState.BOOST_MS).state.unusedBoosters);
        assertEquals(NO_POWER,CityTravelState.activateBooster(disk,10_000+2*CityTravelState.BOOST_MS).result);
    }
    @Test public void failedAndStaleWritesLeaveNoDisplayedSwitchOrPowerGrant(){
        CityTravelState m=ready().withUnusedBoosters(1);
        FakeStore disk=new FakeStore(m); disk.fail=true;
        assertEquals(STALE_OR_FAILED,CityTravelState.travel(disk,HYDERABAD,1001).result);
        CityTravelState.Action boost=CityTravelState.activateBooster(disk,1200);
        assertEquals(STALE_OR_FAILED,boost.result);
        assertEquals(1,boost.state.unusedBoosters); assertEquals(0,boost.state.account(MUMBAI).boostLeft());
        assertEquals(m.encode(),disk.record);
        disk.fail=false;disk.replacementDuringCommit=m.tick(1400).encode();
        assertEquals(STALE_OR_FAILED,CityTravelState.travel(disk,HYDERABAD,1450).result);
        assertEquals(m.tick(1400).encode(),disk.record);
    }
    @Test public void unsupportedCorruptOrOutOfOrderRecordsAreNotOverwritten(){
        FakeStore disk=new FakeStore(ready());
        String valid=disk.record;
        String[] bad={null,"",valid+"\n",valid.replace("GT_TRAVEL_1","GT_TRAVEL_2"),
                valid.replace("HYDERABAD|","UNRELEASED|"),valid.replace("MUMBAI|1000","DELHI|1000"),
                valid.replace("|10000|","|+10000|"),valid.replace("|10000|","|-2|"),
                "GT_TRAVEL_1|MUMBAI|1000|0\nMUMBAI|0|0|0|0|0|0|0|0",
                starter().encode().replace("HYDERABAD|0|0|0","HYDERABAD|1|0|0")};
        for(String input:bad){
            disk.record=input;
            assertEquals(INVALID_SAVE,CityTravelState.travel(disk,HYDERABAD,1001).result);
            assertEquals(INVALID_SAVE,CityTravelState.activateBooster(disk,1001).result);
            assertEquals(input,disk.record);
        }
        assertEquals(0,disk.writes);
    }
    @Test public void activeTimeDoesNotOverflowOrCreateAnUnspendableCharge(){
        CityTravelState m=CityTravelState.start(0).tick(Long.MAX_VALUE).withUnusedBoosters(1);
        assertEquals(Long.MAX_VALUE,m.account(MUMBAI).activeMillis);
        FakeStore disk=new FakeStore(m);
        assertEquals(INVALID_SAVE,CityTravelState.activateBooster(disk,Long.MAX_VALUE).result);
        assertEquals(1,CityTravelState.decode(disk.record).unusedBoosters);
    }
    @Test public void highestPermittedLedgersReconcileWithoutOverflow(){
        long top=CityTravelState.MAX_AMOUNT;
        FakeStore disk=new FakeStore(starter());
        CityTravelState s=starter();
        for(CityTravelState.City city:CityTravelState.City.values()){
            if(s.active!=city){disk.record=s.encode();s=CityTravelState.travel(disk,city,1000).state;}
            s=s.withActiveAccount(top,top,0,17,17,4);
        }
        assertEquals(top*8,s.summary().combinedNetWorth);
        assertEquals(68,s.summary().prestige);
        assertEquals(16,s.summary().luxuries);
        assertEquals(s.encode(),CityTravelState.decode(s.encode()).encode());
    }
    @Test public void restoreKeepsEarnedPrestigeAndRejectsUnapprovedLuxury(){
        assertThrows(IllegalArgumentException.class,()->ready().withActiveAccount(1,0,0,17,16,0));
        assertThrows(IllegalArgumentException.class,()->starter().withActiveAccount(1,0,0,17,16,1));
        assertThrows(IllegalArgumentException.class,()->starter().withUnusedBoosters(-1));
    }
    @Test public void alternatingTravelAndReadbackConservesElapsedTimeAcross4000Reopens(){
        final long start=1000L;long t=start;
        FakeStore disk=new FakeStore(ready());
        Random random=new Random(23458);
        for(int j=0;j<4000;j++){
            t+=random.nextInt(100_000)+1;
            CityTravelState prev=CityTravelState.decode(disk.record);
            CityTravelState.City next=prev.active==MUMBAI?HYDERABAD:MUMBAI;
            assertEquals(APPLIED,CityTravelState.travel(disk,next,t).result);
            CityTravelState restored=CityTravelState.decode(disk.record);
            assertEquals(t-start,restored.account(MUMBAI).activeMillis+restored.account(HYDERABAD).activeMillis);
            assertEquals(0,restored.account(DELHI).activeMillis);
            assertEquals(12_000,restored.summary().combinedNetWorth);
        }
    }
}

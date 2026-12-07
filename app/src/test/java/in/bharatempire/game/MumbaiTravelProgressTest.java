package in.bharatempire.game;

import java.util.Objects;
import org.junit.Test;
import static org.junit.Assert.*;

public final class MumbaiTravelProgressTest {
    static final CityTravelState.City MUMBAI=CityTravelState.City.MUMBAI;
    static final CityTravelState.City HYDERABAD=CityTravelState.City.HYDERABAD;
    static final long START=1_800_000_000_000L;
    static final class Store implements CityTravelState.Store {
        String record;
        boolean reject;
        Store(){}
        Store(String record){this.record=record;}
        public String read(){return record;}
        public boolean replaceIfUnchanged(String expected,String next){
            if(reject||!Objects.equals(expected,record))return false;
            record=next;
            return true;
        }
    }
    static MumbaiDistrict at16(){
        MumbaiDistrict m=new MumbaiDistrict();
        m.clock=START;
        m.funds=MumbaiDistrict.LIMIT;
        for(int i=0;i<17;i++){
            m.shops[i].licence=true;
            m.shops[i].level=i==16?9:10;
        }
        assertTrue(m.borrow());
        assertTrue(m.sampleBill(0,START));
        return m;
    }
    @Test public void ordinaryFinalUpgradeUnlocksOnlyOnPersistedCompletion(){
        Store travel=new Store();
        MumbaiDistrict city=at16();
        String in=city.serialize();
        CityTravelState before=MumbaiTravelProgress.sync(travel,in,START);
        assertNotNull(before);
        assertEquals(16,before.account(MUMBAI).prestige);
        assertEquals(city.worth(),before.account(MUMBAI).netWorth());
        assertEquals(CityTravelState.Result.LOCKED,CityTravelState.travel(travel,HYDERABAD,START).result);
        MumbaiDistrict ordinary=MumbaiDistrict.read(in);
        assertTrue(ordinary.buy(16,START));
        long due=ordinary.shops[16].due;
        assertTrue(due>START);
        String queued=ordinary.serialize();
        CityTravelState during=MumbaiTravelProgress.sync(travel,queued,due-1);
        assertNotNull(during);
        assertFalse(during.available(HYDERABAD));
        ordinary.advance(due,false);
        assertTrue(ordinary.allPrestige());
        // In-memory progress must not unlock travel before the expansion writes it.
        assertFalse(MumbaiTravelProgress.sync(travel,queued,due).available(HYDERABAD));
        String committed=ordinary.serialize();
        CityTravelState after=MumbaiTravelProgress.sync(travel,committed,due);
        assertNotNull(after);
        assertTrue(after.available(HYDERABAD));
        assertEquals(17,after.account(MUMBAI).prestige);
        assertEquals(ordinary.worth(),after.account(MUMBAI).netWorth());
        Store restart=new Store(travel.record);
        CityTravelState.Action visit=CityTravelState.travel(restart,HYDERABAD,due+1);
        assertEquals(CityTravelState.Result.APPLIED,visit.result);
        assertEquals(ordinary.wallet(),visit.state.account(MUMBAI).cash);
        assertEquals(0L,visit.state.account(HYDERABAD).cash);
        assertNotNull(MumbaiTravelProgress.sync(restart,committed,due+2));
    }
    @Test public void malformedXAndStaleWritesDoNotUnlock(){
        Store store=new Store();
        assertNull(MumbaiTravelProgress.sync(store,"broken",START));
        assertNull(store.record);
        store.reject=true;
        assertNull(MumbaiTravelProgress.sync(store,at16().serialize(),START));
        assertNull(store.record);
        store.reject=false;
        CityTravelState fresh=MumbaiTravelProgress.sync(store,null,START);
        assertNotNull(fresh);
        assertFalse(fresh.available(HYDERABAD));
        String before=store.record;
        assertNull(MumbaiTravelProgress.sync(store,"broken",START));
        assertEquals(before,store.record);
    }
    @Test public void constructionDoesNotAdvanceWhileRegionalCityIsInactive(){
        MumbaiDistrict city=at16();
        assertTrue(city.buy(16,START));
        long due=city.shops[16].due;
        city.advance(due,false);
        Store travel=new Store();
        String committed=city.serialize();
        assertNotNull(MumbaiTravelProgress.sync(travel,committed,due));
        CityTravelState start=CityTravelState.travel(travel,HYDERABAD,due+1000).state;
        RegionalDistrict region=new RegionalDistrict(HYDERABAD,start.account(HYDERABAD).activeMillis);
        long initialCash=region.cash;
        assertTrue(region.buy(0));
        assertEquals(1,region.shops[0].target);
        long remaining=region.shops[0].due-region.clock;
        assertTrue(remaining>10);
        CityTravelState paid=start.withActiveAccount(region.cash,region.assets(),0,region.opened(),region.prestige(),0);
        assertTrue(travel.replaceIfUnchanged(travel.record,paid.encode()));
        CityTravelState.Action leave=CityTravelState.travel(travel,MUMBAI,due+1010);
        assertEquals(CityTravelState.Result.APPLIED,leave.result);
        long frozen=leave.state.account(HYDERABAD).activeMillis;
        long returnWall=due+1010+remaining*2;
        CityTravelState.Action back=CityTravelState.travel(travel,HYDERABAD,returnWall);
        assertEquals(CityTravelState.Result.APPLIED,back.result);
        assertEquals(frozen,back.state.account(HYDERABAD).activeMillis);
        assertEquals(initialCash-region.quote(0),back.state.account(HYDERABAD).cash);
        assertEquals(city.wallet(),back.state.account(MUMBAI).cash);
        region.advance(frozen);
        assertEquals(1,region.shops[0].target);
        region.advance(back.state.tick(returnWall+remaining).account(HYDERABAD).activeMillis);
        assertEquals(0,region.shops[0].target);
        assertEquals(1,region.shops[0].level);
    }
}

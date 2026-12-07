package in.bharatempire.game;

import org.junit.Test;
import java.util.HashSet;
import java.util.Set;
import static in.bharatempire.game.CityTravelState.City.*;
import static org.junit.Assert.*;

public class RegionalDistrictTest {
    private static final CityTravelState.City[] REGIONS={HYDERABAD,BENGALURU,DELHI};

    @Test public void planContainsDistinctNamespacedBusinessesAndPlots(){
        Set<String> ids=new HashSet<>(),plots=new HashSet<>();
        for(CityTravelState.City city:REGIONS){
            RegionalCatalogue.Spec[] rows=RegionalCatalogue.forCity(city);
            assertEquals(17,rows.length);
            for(RegionalCatalogue.Spec row:rows){
                assertTrue(ids.add(row.id));assertTrue(plots.add(row.plot));
                assertEquals(10,row.costs.length);assertEquals(10,row.rates.length);assertEquals(10,row.minutes.length);
                for(int level=0;level<10;level++){
                    assertTrue(row.costs[level]>0);assertTrue(row.rates[level]>0);
                    assertEquals(level==0||level==4||level==9,row.minutes[level]>0);
                }
            }
        }
        assertEquals(51,ids.size());assertEquals(51,plots.size());
        assertEquals("Chai Stall",RegionalCatalogue.forCity(HYDERABAD)[0].title);
        assertEquals("Filter Coffee Stall",RegionalCatalogue.forCity(BENGALURU)[0].title);
        assertEquals("Chole Bhature Stall",RegionalCatalogue.forCity(DELHI)[0].title);
    }

    @Test public void all510StagesAreReachableUsingOnlyLegalActions(){
        for(CityTravelState.City city:REGIONS){
            RegionalDistrict d=new RegionalDistrict(city,0);assertTrue(d.addQaFunds());
            for(int shop=0;shop<17;shop++){
                if(shop>0)assertTrue(d.eligible(shop));
                for(int tier=1;tier<=10;tier++){
                    assertTrue(d.buy(shop));
                    RegionalDistrict.Shop s=d.shops[shop];
                    if(s.target>0){
                        assertEquals(tier,s.target);assertFalse(d.buy(shop));
                        d.advance(s.due-1);assertEquals(tier-1,s.level);d.advance(s.due);
                    }
                    assertEquals(tier,s.level);
                    if(d.licenseLocked(shop))assertTrue(d.buyLicense(shop)); // Test-only QA quote.
                    assertEquals(d.encode(),RegionalDistrict.decode(city,d.encode()).encode());
                }
            }
            assertEquals(17,d.opened());assertEquals(17,d.prestige());
        }
    }

    @Test public void lockedAndUnfundedActionsDontDebit(){
        RegionalDistrict d=new RegionalDistrict(HYDERABAD,90);
        String packed=d.encode();assertFalse(d.buy(1));assertFalse(d.restock(0));assertEquals(packed,d.encode());
        for(int i=0;i<4;i++){assertTrue(d.buy(0));d.advance(Math.max(d.clock,d.shops[0].due));}
        d.cash=0;packed=d.encode();assertFalse(d.buy(0));assertEquals(packed,d.encode());assertFalse(d.eligible(1));
    }

    @Test public void scheduledCompletionOnlyEarnsAfterTheDueTime(){
        RegionalDistrict d=new RegionalDistrict(HYDERABAD,0);assertTrue(d.buy(0));
        long due=d.shops[0].due, before=d.cash;
        d.advance(due-1);assertEquals(before,d.cash);assertEquals(0,d.shops[0].stock);
        d.advance(due+30_000);assertEquals(before+400,d.cash);assertEquals(570_000,d.shops[0].stock);
        d.advance(due+900_000);assertEquals(before+8000,d.cash);assertEquals(0,d.shops[0].stock);
        d.advance(due+1000_000);assertEquals(before+8000,d.cash);
        assertTrue(d.restock(0));long stocked=d.cash;d.advance(due+1060_000);
        assertEquals(stocked+800,d.cash);assertEquals(540_000,d.shops[0].stock);
    }

    @Test public void inactiveCityDueTimeDoesntMoveWhileVisitingMumbai(){
        Memory s=new Memory(CityTravelState.start(1_000).withActiveAccount(10,0,0,17,17,0));
        CityTravelState hy=CityTravelState.travel(s,HYDERABAD,2_000).state;
        RegionalDistrict d=new RegionalDistrict(HYDERABAD,hy.account(HYDERABAD).activeMillis);
        assertTrue(d.buy(0));long due=d.shops[0].due;
        CityTravelState.travel(s,MUMBAI,3_000);
        CityTravelState restored=CityTravelState.travel(s,HYDERABAD,2_000_000).state;
        d.advance(restored.account(HYDERABAD).activeMillis);
        assertEquals(0,d.shops[0].level);assertEquals(due,d.shops[0].due);assertEquals(1000,d.clock);
        d.advance(restored.tick(2_000_000+due-1000).account(HYDERABAD).activeMillis);
        assertEquals(1,d.shops[0].level);
    }

    @Test public void malformedAndOtherCityRecordsFailClosed(){
        RegionalDistrict d=new RegionalDistrict(DELHI,0);assertTrue(d.buy(0));
        String a=d.encode();
        assertNull(RegionalDistrict.decode(BENGALURU,a));
        assertNull(RegionalDistrict.decode(DELHI,a.replace("GT_REGIONAL_1","GT_REGIONAL_2")));
        assertNull(RegionalDistrict.decode(DELHI,a.replace("delhi:chole-bhature-stall","delhi:paratha-shop")));
        assertNull(RegionalDistrict.decode(DELHI,a.replaceFirst("\\|0\\|1\\|[0-9]+\\|0\\|0","|0|9|0|0|0")));
        assertNull(RegionalDistrict.decode(DELHI,a+"\n"));
    }

    private static final class Memory implements CityTravelState.Store{
        String record;
        Memory(CityTravelState s){record=s.encode();}
        public String read(){return record;}
        public boolean replaceIfUnchanged(String a,String b){if(!a.equals(record))return false;record=b;return true;}
    }
}

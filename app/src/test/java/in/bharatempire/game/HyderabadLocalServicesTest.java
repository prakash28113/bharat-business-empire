package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class HyderabadLocalServicesTest {
    static final CityTravelState.City H=CityTravelState.City.HYDERABAD;
    @Test public void transferRoundTripsAndDoesNotChangeNetWorth(){
        RegionalDistrict d=new RegionalDistrict(H,123);
        d.workforceActive=false; // legacy v1/v2 compatibility fixture
        long before=d.cash+d.netWorthAssets();
        String legacy=d.encode();
        assertTrue(legacy.startsWith("GT_REGIONAL_1|"));
        assertTrue(d.changeSavings(100_000,true));
        assertEquals(100_000,d.savings);
        assertEquals(before,d.cash+d.netWorthAssets());
        String updated=d.encode();
        assertTrue(updated.startsWith("GT_REGIONAL_2|"));
        d=RegionalDistrict.decode(H,updated);
        assertNotNull(d);
        assertEquals(updated,d.encode());
        assertFalse(d.changeSavings(100_001,false));
        assertFalse(d.changeSavings(Long.MAX_VALUE,true));
        assertTrue(d.changeSavings(100_000,false));
        assertEquals(legacy,d.encode());
    }
    @Test public void closureSurvivesSaveAndSuppressesSalesWithoutRemovingStock(){
        RegionalDistrict d=new RegionalDistrict(H,0);
        assertFalse(d.toggleClosed(0));
        d.shops[0].level=1;d.shops[0].stock=60_000;
        long cash=d.cash;
        assertTrue(d.toggleClosed(0));
        d=RegionalDistrict.decode(H,d.encode());
        assertNotNull(d);
        assertTrue(d.isClosed(0));
        assertFalse(d.buy(0));
        d.advance(10_000);
        assertEquals(60_000,d.shops[0].stock);
        assertEquals(cash,d.cash);
        assertTrue(d.toggleClosed(0));
        d.advance(20_000);
        assertEquals(50_000,d.shops[0].stock);
        assertTrue(cash<d.cash);
    }
    @Test public void corruptedOrOutOfScopeRecordsAreRejected(){
        RegionalDistrict d=new RegionalDistrict(H,1);
        d.workforceActive=false; // generate the previous Hyderabad services format
        assertTrue(d.changeSavings(100_000,true));
        String v2=d.encode();
        assertNull(RegionalDistrict.decode(H,v2.replace("|100000|0","|-100000|0")));
        assertNull(RegionalDistrict.decode(H,v2.replace("|100000|0","|100000|1")));
        assertNull(RegionalDistrict.decode(CityTravelState.City.BENGALURU,v2.replace("HYDERABAD","BENGALURU")));
        RegionalDistrict future=new RegionalDistrict(CityTravelState.City.DELHI,1);
        assertFalse(future.changeSavings(100_000,true));
        assertFalse(future.toggleClosed(0));
    }
    @Test public void walletCapIsSharedWithSavingsAndFutureCitiesAreDeferredInQa(){
        RegionalDistrict d=new RegionalDistrict(H,0);
        d.cash=RegionalDistrict.LIMIT;
        assertTrue(d.changeSavings(100_000,true));
        assertFalse(d.addQaFunds());
        assertTrue(d.changeSavings(100_000,false));
        assertEquals(RegionalDistrict.LIMIT,d.cash);
        assertFalse(CityTravelPreview.laterCity(CityTravelState.City.MUMBAI));
        assertFalse(CityTravelPreview.laterCity(H));
        assertTrue(CityTravelPreview.laterCity(CityTravelState.City.BENGALURU));
        assertTrue(CityTravelPreview.laterCity(CityTravelState.City.DELHI));
    }
}

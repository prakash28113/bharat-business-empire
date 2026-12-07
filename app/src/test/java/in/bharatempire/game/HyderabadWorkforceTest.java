package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class HyderabadWorkforceTest {
    static final CityTravelState.City H=CityTravelState.City.HYDERABAD;
    @Test public void chaiLicenseGateDoesNotRemoveStaffOrClosure(){
        RegionalDistrict d=new RegionalDistrict(H,0);
        assertTrue(d.addQaFunds());assertFalse(d.buyLicense(0));
        d.shops[0].level=7;d.shops[0].stock=RegionalDistrict.STOCK;
        assertTrue(d.licenseWarning(0));assertFalse(d.licenseLocked(0));
        assertTrue(d.changeStaff(0,0,false));assertEquals(1,d.staffLevel(0,0));
        assertTrue(d.buy(0));assertTrue(d.licenseLocked(0));
        long stock=d.shops[0].stock,cash=d.cash;
        d.advance(50000);
        assertEquals(stock,d.shops[0].stock);assertEquals(cash,d.cash);
        assertFalse(d.changeStaff(0,0,false));assertFalse(d.buy(0));
        assertTrue(d.toggleClosed(0));
        assertTrue(d.buyLicense(0));assertFalse(d.buyLicense(0));assertTrue(d.isClosed(0));
        assertEquals(1,d.staffLevel(0,0));assertEquals(cash-d.licenseQuote(0),d.cash);
        assertTrue(d.toggleClosed(0));assertFalse(d.licenseLocked(0));
    }
    @Test public void staffContributionAndBulkAreCityLocalAtomicAndPersisted(){
        RegionalDistrict d=new RegionalDistrict(H,12);
        d.shops[0].level=6;assertTrue(d.addQaFunds());
        long rate=d.rate(0),cash=d.cash;
        long cost=d.staffQuote(0,0);
        assertEquals(2,d.staffCapacity(0));
        d.cash=cost*2-1;assertFalse(d.bulkStaff(0,true));assertEquals(0,d.staffLevel(0,0));
        d.cash=cash;assertTrue(d.bulkStaff(0,true));assertEquals(cash-2*cost,d.cash);
        assertEquals(1,d.staffLevel(0,0));assertEquals(1,d.staffLevel(0,1));
        assertTrue(d.rate(0)>rate);assertEquals(Math.max(1000L,rate),d.restockCost(0));
        assertTrue(d.bulkStaff(0,false));assertEquals(2,d.staffLevel(0,0));
        assertTrue(d.changeStaff(0,1,true));assertEquals(0,d.staffLevel(0,1));
        String packed=d.encode();assertTrue(packed.startsWith("GT_REGIONAL_3|"));
        assertEquals(packed,RegionalDistrict.decode(H,packed).encode());
        assertNull(RegionalDistrict.decode(H,packed.replaceFirst("\\|2\\n","|15\n")));
    }
    @Test public void olderRecordsKeepOperatingAndFutureDistrictsDontChange(){
        RegionalDistrict d=new RegionalDistrict(H,0);d.workforceActive=false;assertTrue(d.addQaFunds());
        d.shops[0].level=8;d.shops[1].level=3;
        String old=d.encode();
        d=RegionalDistrict.decode(H,old);
        assertNotNull(d);assertEquals(old,d.encode());assertFalse(d.licenseLocked(0));
        assertTrue(d.changeStaff(1,0,false));
        assertTrue(d.licensed(0));assertTrue(d.licensed(1));assertFalse(d.licenseLocked(1));
        RegionalDistrict f=new RegionalDistrict(CityTravelState.City.BENGALURU,0);
        assertTrue(f.encode().startsWith("GT_REGIONAL_1|"));
        assertFalse(f.buyLicense(0));assertFalse(f.changeStaff(0,0,false));
    }
}

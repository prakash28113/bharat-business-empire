package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;
public class HyderabadMissionsTest {
    @Test public void rewardAndTimedCreditAreExactOnce(){
        CityTravelState.City h=CityTravelState.City.HYDERABAD;
        RegionalDistrict d=new RegionalDistrict(h,0);d.addQaFunds();
        assertFalse(d.missions.claim(d,0)); assertFalse(d.missions.use(d,0));
        assertTrue(d.buy(0)); d.advance(d.shops[0].due);
        long cash=d.cash;
        assertTrue(d.missions.claim(d,0));assertEquals(cash+5000,d.cash);
        assertFalse(d.missions.claim(d,0));assertEquals(1,d.missions.credits);
        for(int i=0;i<4;i++)assertTrue(d.buy(0));
        assertEquals(5,d.shops[0].target);
        assertTrue(d.missions.use(d,0));assertEquals(5,d.shops[0].level);
        assertFalse(d.missions.use(d,0));assertEquals(0,d.missions.credits);
        String packed=d.encode();assertTrue(packed.startsWith("GT_REGIONAL_5|"));
        assertEquals(packed,RegionalDistrict.decode(h,packed).encode());
        assertNull(RegionalDistrict.decode(h,packed.replace("missions|1|0","missions|1|10")));
    }
}

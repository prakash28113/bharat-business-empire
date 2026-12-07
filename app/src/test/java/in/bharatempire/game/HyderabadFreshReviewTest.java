package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class HyderabadFreshReviewTest {
    @Test public void syntheticMumbaiRecordPassesTheRealPrestigeGateWithoutFakeHyderabadProgress(){
        MumbaiDistrict district=MumbaiDistrict.freshHyderabadReview(12345);
        MumbaiDistrict roundTrip=MumbaiDistrict.read(district.serialize());
        assertNotNull(roundTrip);
        assertEquals(12345,roundTrip.clock);
        for(MumbaiDistrict.Shop shop:roundTrip.shops){
            assertEquals(10,shop.level);
            assertTrue(shop.licence);
            assertEquals(0,shop.stock);
        }
        assertEquals(district.serialize(),roundTrip.serialize());
    }
}

package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class HyderabadFreshReviewTest {
    @Test public void initialAutosaveDoesNotBlockFixtureButProgressDoes(){
        MumbaiDistrict automatic=new MumbaiDistrict();automatic.advance(12345,true);
        assertTrue(MumbaiDistrict.isUnplayedReviewSave(automatic.serialize()));
        assertTrue(MumbaiDistrict.isUnplayedReviewSave(null));
        assertFalse(MumbaiDistrict.isUnplayedReviewSave("malformed"));
        assertTrue(automatic.license(0)); // A free licence still counts as played.
        assertFalse(MumbaiDistrict.isUnplayedReviewSave(automatic.serialize()));
        MumbaiDistrict toppedUp=new MumbaiDistrict();assertTrue(toppedUp.topUp());
        assertFalse(MumbaiDistrict.isUnplayedReviewSave(toppedUp.serialize()));
        assertFalse(MumbaiDistrict.isUnplayedReviewSave(MumbaiDistrict.freshHyderabadReview(12345).serialize()));
    }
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

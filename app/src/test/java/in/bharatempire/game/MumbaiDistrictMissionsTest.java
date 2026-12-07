package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiDistrictMissionsTest {
    @Test public void milestonesAndOptionalAdCreditAreExactlyOnceThroughRestarts(){
        long t=100000;
        MumbaiDistrict d=new MumbaiDistrict();
        assertFalse(d.missions.claim(d,0));
        assertTrue(d.license(0));assertTrue(d.buy(0,t));assertTrue(d.completeQaTimer(0,t));
        long before=d.wallet();
        assertTrue(d.missions.claim(d,0));assertFalse(d.missions.claim(d,0));
        assertEquals(before+5000,d.wallet());assertEquals(1,d.missions.credits);
        assertTrue(d.missions.optionalTestReward(10));assertFalse(d.missions.optionalTestReward(10));
        d=MumbaiDistrict.read(d.serialize());assertNotNull(d);assertEquals(2,d.missions.credits);
        assertFalse(d.missions.optionalTestReward(9));assertFalse(d.missions.claim(d,0));
        assertFalse(d.missions.useCredit(d,0,t));assertEquals(2,d.missions.credits);
        for(int step=2;step<=5;step++)assertTrue(d.buy(0,t));
        assertTrue(d.missions.useCredit(d,0,t));assertFalse(d.missions.useCredit(d,0,t));
        assertEquals(1,d.missions.credits);assertEquals(5,d.shops[0].level);
        assertTrue(d.missions.claim(d,2));assertEquals(3,d.missions.credits);
        assertEquals(d.serialize(),MumbaiDistrict.read(d.serialize()).serialize());
    }
}

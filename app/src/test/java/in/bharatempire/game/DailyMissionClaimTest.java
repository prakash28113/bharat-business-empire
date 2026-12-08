package in.bharatempire.game;
import static org.junit.Assert.*;
import org.junit.Test;

public class DailyMissionClaimTest {
    @Test public void firstAndSecondMissionPreserveOtherBits() {
        assertEquals(1,DailyMissionClaim.nextMask(0,47,47,47,0,true));
        assertEquals(5,DailyMissionClaim.nextMask(2,47,47,47,1,true));
        assertEquals(-1,DailyMissionClaim.nextMask(0,47,47,47,5,true));
    }
    @Test public void onlyFreshRenderedDayCanClaimAfterRollover() {
        assertEquals(-1,DailyMissionClaim.nextMask(1,47,48,47,7,true));
        assertEquals(2,DailyMissionClaim.nextMask(1,48,48,47,7,true));
        assertEquals(-1,DailyMissionClaim.nextMask(1,48,48,49,0,true));
    }
    @Test public void notMetOrUnknownNeverChangeSavedState() {
        assertEquals(-1,DailyMissionClaim.nextMask(0,47,47,47,0,false));
        assertEquals(-1,DailyMissionClaim.nextMask(-1,47,47,47,0,true));
        assertEquals(-1,DailyMissionClaim.nextMask(3,47,47,47,0,true));
    }
}

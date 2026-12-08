package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.HashMap;
import java.util.Map;
import java.io.IOException;

public final class DailyLoginClaimTest {
    @Test public void streakOnlyAdvancesOnTheNextDayAndRollsSevenToOne(){
        assertEquals(1,DailyLoginClaim.streakFor(11,-1,0));
        assertEquals(3,DailyLoginClaim.streakFor(11,11,3));
        assertEquals(4,DailyLoginClaim.streakFor(11,10,3));
        assertEquals(1,DailyLoginClaim.streakFor(11,9,3));
        assertEquals(1,DailyLoginClaim.streakFor(11,10,7));
    }
    @Test public void ignoresUncommittedOrBadLegacyPreferences(){
        assertEquals(3,DailyLoginClaim.legacyStreak(10,10,3));
        assertEquals(0,DailyLoginClaim.legacyStreak(10,11,4));
        assertEquals(0,DailyLoginClaim.legacyStreak(-1,-1,6));
        assertEquals(0,DailyLoginClaim.legacyStreak(10,10,8));
    }
    @Test public void persistsAnOptionalStreakWithoutRewritingTheClaimDate() throws IOException{
        Map<String,Object> save=new HashMap<>();
        long now=17280000000L;
        save.put("dailyClaimDay",199);
        assertEquals("0",SaveCodec.decode(SaveCodec.encode(save,now),now).get("dailyStreak"));
        save.put("dailyStreak",4);
        Map<String,String> decoded=SaveCodec.decode(SaveCodec.encode(save,now),now);
        assertEquals("4",decoded.get("dailyStreak"));
        assertEquals("199",decoded.get("dailyClaimDay"));
    }
}

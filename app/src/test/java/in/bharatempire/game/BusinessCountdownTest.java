package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class BusinessCountdownTest {
    @Test public void roundsUpAndShowsSecondsThroughTheFirstHour(){
        long[] time={-1,0,1,999,1000,1001,58001,59000,59001,60000,60001,118999,119001,120000,3599999,3600000,Long.MAX_VALUE};
        String[] expected={"0s","0s","1s","1s","1s","2s","59s","59s","1m 00s","1m 00s","1m 01s","1m 59s","2m 00s","2m 00s","1h 0m","1h 0m","2562047788015h 12m"};
        for(int i=0;i<time.length;i++)
            assertEquals("milliseconds "+time[i],expected[i],BusinessStatus.remainingTime(time[i]));
    }
    @Test public void preservesConstructionCompletionCopy(){
        assertEquals("Finishing construction",BusinessStatus.countdown(0));
        assertEquals("1m 47s left",BusinessStatus.countdown(106100));
        assertEquals("19s left",BusinessStatus.countdown(18999));
    }
}

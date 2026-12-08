package in.bharatempire.game;

import org.junit.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.Assert.*;

public class HustleDraftTest {
    private Hustle board(){
        Hustle h=new Hustle();
        h.slots=4;h.beginner=true;h.biz[0]=1;h.job[0]=1;h.minutes[0]=5;h.payout[0]=80;
        h.cost[0]=20;h.offeredAt[0]=100;h.seed=39;h.reputation=17;
        return h;
    }
    @Test public void aRejectedDraftCannotStartOrCollectAnOrder(){
        Hustle live=board();Hustle draft=live.draft();
        assertEquals(20,draft.start(0,500,300),0);
        assertTrue(live.hasOffer(0));assertFalse(live.active(0));
        assertTrue(draft.active(0));
        assertNotNull(draft.collect(0,300500,3,.99));
        assertEquals(0,live.done);assertTrue(live.hasOffer(0));assertEquals(17,live.reputation);
        assertEquals(1,draft.done);assertEquals(18,draft.reputation);
    }
    @Test public void committedCopiesKeepSavedSlotsAndOfferStateIndependent(){
        Hustle live=board();Hustle draft=live.draft();
        draft.skip(0);Map<String,Object> edited=new HashMap<>();draft.write(edited);
        assertEquals(Double.doubleToRawLongBits(0),edited.get("hup0"));
        assertTrue(live.hasOffer(0));live.apply(draft);
        assertFalse(live.hasOffer(0));assertEquals(4,live.slots);assertTrue(live.beginner);
        draft.payout[0]=20;assertFalse(live.hasOffer(0));
    }
}

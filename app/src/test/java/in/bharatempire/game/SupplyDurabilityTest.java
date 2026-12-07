package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class SupplyDurabilityTest {
    @Test public void rejectedWriteNeverMutatesCashSnapshotOrLiveStock() {
        BusinessSupplies s=new BusinessSupplies();s.consume(0,1,600);
        Map<String,Object> before=new HashMap<>();
        before.put("cash",Double.doubleToRawLongBits(1000));
        s.save(before);
        assertFalse(s.persistRefill(before,0,s.refillCredits(0,1),820,state->false));
        assertEquals(1000,Double.longBitsToDouble((Long)before.get("cash")),0);
        assertEquals(0,s.available(0,1),0);
        assertEquals(0L,before.get("su0"));
    }

    @Test public void committedRecordReopensWithBothCashAndStock() throws Exception {
        BusinessSupplies s=new BusinessSupplies();s.consume(0,1,600);s.consume(1,1,180);
        Map<String,Object> before=new HashMap<>();s.save(before);
        assertTrue(s.persistRefill(before,0,1800,820,state->{
            long now=1700000000000L;
            try{
                Map<String,String> reopened=SaveCodec.decode(SaveCodec.encode(state,now),now);
                assertEquals(820,Double.longBitsToDouble(Long.parseLong(reopened.get("cash"))),0);
                BusinessSupplies stock=new BusinessSupplies();stock.load(reopened);
                assertEquals(1800,stock.available(0,1),0);
                assertEquals(420,stock.available(1,1),0);
                return true;
            }catch(Exception e){throw new AssertionError(e);}
        }));
        assertEquals(0,s.available(0,1),0);
    }

    @Test public void invalidChangesCannotReachSaveWriter() {
        BusinessSupplies s=new BusinessSupplies();
        BusinessSupplies.Writer bad=state->{throw new AssertionError("Unexpected write");};
        assertFalse(s.persistRefill(Map.of(),4,600,100,bad));
        s.activate(0,1);
        assertFalse(s.persistRefill(Map.of(),0,Double.NaN,100,bad));
        assertFalse(s.persistRefill(Map.of(),0,600,-100,bad));
    }
}

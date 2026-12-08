package in.bharatempire.game;

import static org.junit.Assert.*;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.Test;

public class HustleStarterBonusTest {
    @Test public void firstCollectionStagesMarkerWithoutChangingLiveState() {
        Hustle live=new Hustle();
        assertFalse(live.claimStarterBonus(false,false));
        Hustle next=live.draft();
        next.done=1;
        assertTrue(next.claimStarterBonus(false,false));
        assertFalse(live.starterBonusPaid);
        assertFalse(next.claimStarterBonus(false,false));
        live.apply(next);
        assertTrue(live.starterBonusPaid);
    }

    @Test public void loadedMarkerAndLegacyPreferencePreventDuplicate() {
        Map<String,Object> saved=new LinkedHashMap<>();
        Hustle fresh=new Hustle();fresh.done=1;
        assertTrue(fresh.claimStarterBonus(false,false));
        fresh.write(saved);
        Map<String,String> read=new LinkedHashMap<>();
        saved.forEach((k,v)->read.put(k,String.valueOf(v)));
        Hustle loaded=new Hustle();loaded.read(read);
        assertTrue(loaded.starterBonusPaid);
        assertFalse(loaded.claimStarterBonus(false,false));
        read.remove("huStarterPaid");loaded.read(read);
        assertFalse(loaded.starterBonusPaid);
        assertFalse(loaded.claimStarterBonus(false,true));
    }

    @Test public void saveCodecRoundTripsWithCashAndCompletedOrder() throws Exception {
        Hustle first=new Hustle();first.done=1;
        assertTrue(first.claimStarterBonus(false,false));
        Map<String,Object> state=new LinkedHashMap<>();first.write(state);
        state.put("cash",Double.doubleToRawLongBits(4800));
        state.put("runEarned",Double.doubleToRawLongBits(3150));
        Map<String,String> disk=SaveCodec.decode(SaveCodec.encode(state,1000),1000);
        Hustle restored=new Hustle();restored.read(disk);
        assertTrue(restored.starterBonusPaid);
        assertEquals(1,restored.done);
        assertEquals(4800,Simulation.bits(disk,"cash"),0);
        assertEquals(3150,Simulation.bits(disk,"runEarned"),0);
        state.remove("huStarterPaid");
        assertEquals("0",SaveCodec.normalize(state,1000).get("huStarterPaid"));
    }

    @Test public void noBonusForKiranaOrLaterOrders() {
        Hustle order=new Hustle();
        order.done=1;
        assertFalse(order.claimStarterBonus(true,false));
        order.done=2;
        assertFalse(order.claimStarterBonus(false,false));
        assertFalse(order.starterBonusPaid);
    }
}

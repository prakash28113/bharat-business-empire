package in.bharatempire.game;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class ChaiRecoveryTest {
    private static final long NOW=1_000_000L;
    private ChaiRecovery.State check(boolean enabled,double cash,double stock,boolean taxes,boolean job,long due,long now){
        return ChaiRecovery.state(enabled,cash,stock,taxes,job,due,now);
    }
    @Test public void onlyUnstockedPreKiranaStallWithoutAffordableOrRunningJobGetsHelp(){
        assertEquals(ChaiRecovery.State.AVAILABLE,check(true,0,0,false,false,0,NOW));
        assertEquals(ChaiRecovery.State.AVAILABLE,check(true,9.99,0,false,false,0,NOW));
        for(double cash:new double[]{10,180,3500,Double.NaN,-1})
            assertEquals(ChaiRecovery.State.HIDDEN,check(true,cash,0,false,false,0,NOW));
        assertEquals(ChaiRecovery.State.HIDDEN,check(false,0,0,false,false,0,NOW));
        assertEquals(ChaiRecovery.State.HIDDEN,check(true,0,1,false,false,0,NOW));
        assertEquals(ChaiRecovery.State.HIDDEN,check(true,0,0,true,false,0,NOW));
        assertEquals(ChaiRecovery.State.HIDDEN,check(true,0,0,false,true,0,NOW));
    }
    @Test public void actionOrderingDoesNotChangeNormalBuildRestockOrTax(){
        ChaiRecovery.State offer=ChaiRecovery.State.AVAILABLE;
        assertEquals(StarterSales.Action.OPEN_KIRANA,StarterSales.next(3500,3500,0,180,true,offer));
        assertEquals(StarterSales.Action.TAXES,StarterSales.next(0,3500,0,180,true,offer));
        assertEquals(StarterSales.Action.RESTOCK,StarterSales.next(180,3500,0,180,false,offer));
        assertEquals(StarterSales.Action.STOCK_ORDER,StarterSales.next(0,3500,0,180,false,offer));
        assertEquals(StarterSales.Action.HUSTLES,StarterSales.next(0,3500,0,180,false));
    }
    @Test public void orderSurvivesReloadAndGrantsOnlyOneSmallDelivery() throws Exception{
        Map<String,Object> before=new HashMap<>();
        before.put("cash",Double.doubleToRawLongBits(2.25));
        before.put("b0",1);before.put("b1",0);before.put("huDone",0);
        before.put("skips",9);before.put("packTokens","|sample-token|");before.put("founderShares",2);
        before.put("suInit0",1);before.put("su0",0L);
        Map<String,String> expected=SaveCodec.normalize(before,NOW);
        assertFalse(expected.containsKey(ChaiRecovery.DUE_KEY));
        Map<String,String> disk=new HashMap<>();
        assertTrue(ChaiRecovery.persist(before,ChaiRecovery.State.AVAILABLE,NOW,s->{disk.putAll(SaveCodec.normalize(s,NOW));return true;}));
        long due=Simulation.longOf(disk,ChaiRecovery.DUE_KEY);
        assertEquals(NOW+30_000,due);
        assertFalse(before.containsKey(ChaiRecovery.DUE_KEY));
        Map<String,String> reloaded=SaveCodec.decode(SaveCodec.encode(disk,NOW+500),NOW+1_000);
        assertEquals(due,Simulation.longOf(reloaded,ChaiRecovery.DUE_KEY));
        assertEquals(ChaiRecovery.State.IN_PROGRESS,check(true,2.25,0,false,false,due,due-1));
        assertEquals(ChaiRecovery.State.READY,check(true,2.25,0,false,false,due,due));
        Map<String,Object> originalOrder=new HashMap<>(reloaded);
        assertTrue(ChaiRecovery.persist(originalOrder,ChaiRecovery.State.READY,due,s->{disk.clear();disk.putAll(SaveCodec.normalize(s,due));return true;}));
        assertFalse(disk.containsKey(ChaiRecovery.DUE_KEY));
        Map<String,String> collected=SaveCodec.decode(SaveCodec.encode(disk,due),due+1);
        BusinessSupplies supplies=new BusinessSupplies();supplies.load(collected);
        assertEquals(120,supplies.available(0,1),0);
        assertEquals(60,supplies.available(0,2),0);
        assertEquals(0,supplies.available(1,1),0);
        assertEquals(ChaiRecovery.State.HIDDEN,check(true,2.25,supplies.available(0,1),false,false,0,due));
        expected.put("su0",collected.get("su0"));
        assertEquals("Every other save field must be unchanged",expected,collected);
        assertEquals(120,supplies.consume(0,1,200),0);
        assertEquals(0,supplies.available(0,1),0);
    }
    @Test public void failedWriteCannotConsumeOrderOrChangeBalanceAndInvalidActionsDontWrite(){
        Map<String,Object> original=new HashMap<>();
        original.put("cash",0);original.put("su0",0);original.put(ChaiRecovery.DUE_KEY,NOW);
        Map<String,Object> before=new HashMap<>(original);
        assertFalse(ChaiRecovery.persist(original,ChaiRecovery.State.READY,NOW,s->false));
        assertEquals(before,original);
        assertFalse(ChaiRecovery.persist(original,ChaiRecovery.State.IN_PROGRESS,NOW,s->{fail("wrote before deadline");return true;}));
        assertFalse(ChaiRecovery.persist(original,ChaiRecovery.State.HIDDEN,NOW,s->{fail("wrote ineligible order");return true;}));
        assertEquals(0,ChaiRecovery.normalizedDeadline(-1,NOW));
        assertEquals(NOW+30_000,ChaiRecovery.normalizedDeadline(Long.MAX_VALUE,NOW));
    }
}

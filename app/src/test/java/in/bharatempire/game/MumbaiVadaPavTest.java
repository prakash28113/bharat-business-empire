package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiVadaPavTest {
    private static final long START=10_000_000;
    @Test public void allTenLevelsAndPrestigeRoundTripWithoutReset(){
        MumbaiVadaPav m=new MumbaiVadaPav();
        long t=START;
        for(int next=1;next<=10;next++){
            int old=m.level,price=m.nextPrice();
            double cash=m.wallet;
            assertTrue(m.buyNext(t));
            assertEquals(cash-price,m.wallet,.00001);
            boolean timed=next==1||next==5||next==10;
            if(timed){
                assertEquals(old,m.level);
                assertFalse(m.buyNext(t));
                assertEquals(next,m.target);
                MumbaiVadaPav restored=MumbaiVadaPav.read(m.serialize());
                assertNotNull(restored);
                restored.advance(t+MumbaiVadaPav.BUILD_MS-1,1);
                assertEquals(old,restored.level);
                assertEquals(next,restored.target);
                t+=MumbaiVadaPav.BUILD_MS;
                restored.advance(t,1);
                m=restored;
            }
            assertEquals(next,m.level);
            assertEquals(next<5?1:next<10?5:10,m.artLevel());
        }
        assertTrue(m.prestige());
        assertFalse(m.buyNext(t));
        MumbaiVadaPav saved=MumbaiVadaPav.read(m.serialize());
        assertNotNull(saved);
        assertEquals(m.wallet,saved.wallet,0);
        assertEquals(m.stock,saved.stock,0);
        assertTrue(saved.prestige());
        assertEquals("mumbai:vada-pav-stall",MumbaiVadaPav.ID);
        assertEquals(12,Simulation.BUSINESSES);
    }

    @Test public void earnsOnlyDuringStockedOpenPeriodsAndNeverPaysTwice(){
        MumbaiVadaPav m=new MumbaiVadaPav();
        assertTrue(m.buyNext(START));
        m.advance(START+119_000,1);
        assertEquals(18500,m.wallet,.001);
        m.advance(START+180_000,1);
        assertEquals(18510,m.wallet,.001);
        assertEquals(540,m.stock,.001);
        m.advance(START+180_000,1);
        assertEquals(18510,m.wallet,.001);
        assertTrue(m.toggleClosure());
        m.advance(START+800_000,1);
        assertEquals(18510,m.wallet,.001);
        assertEquals(540,m.stock,.001);
        assertTrue(m.toggleClosure());
        m.advance(START+800_000+10_000_000,.6);
        assertEquals(18564,m.wallet,.001);
        assertEquals(0,m.stock,0);
        m.advance(START+801_000+10_000_000,1);
        assertEquals(18564,m.wallet,.001);
        assertTrue(m.restock());
        assertEquals(600,m.stock,0);
        assertEquals(18554,m.wallet,.001);
        assertFalse(m.restock());
    }

    @Test public void rejectsCorruptAndImpossiblePaidUpgradeStates(){
        assertNull(MumbaiVadaPav.read("garbage"));
        assertNull(MumbaiVadaPav.read("1|4|6|2000|1000|100|200|0"));
        assertNull(MumbaiVadaPav.read("1|1|0|0|20|NaN|42|0"));
        assertNull(MumbaiVadaPav.read("1|0|0|0|0|0|Infinity|1"));
        MumbaiVadaPav empty=MumbaiVadaPav.read("");
        assertFalse(empty.active());
        assertFalse(empty.toggleClosure());
        assertFalse(empty.restock());
        empty.wallet=1499;
        assertFalse(empty.buyNext(START));
        assertEquals(1499,empty.wallet,0);
    }
}

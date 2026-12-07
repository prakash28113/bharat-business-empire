package in.bharatempire.game;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiDistrictTest {
    static final long START=5_000_000L;
    @Test public void everyPlotAndAll170LevelsUseStableIdsAndCandidateGates(){
        MumbaiDistrict d=new MumbaiDistrict();assertTrue(d.topUp());
        MumbaiCatalogue.Entry[] e=MumbaiCatalogue.entries();
        Set<String> plots=new HashSet<>();
        int timed=0;
        for(int i=0;i<17;i++){
            MumbaiDistrictData.Spec spec=MumbaiDistrictData.ROWS[i];
            assertEquals(e[i].id,spec.id);assertTrue(plots.add(spec.plot));
            assertEquals("mumbai-expansion:"+String.format(Locale.ROOT,"%02d",i+1),spec.plot);
            assertTrue(d.eligible(i));assertTrue(d.license(i));assertFalse(d.license(i));
            for(int next=1;next<=10;next++){
                long cash=d.wallet(),cost=d.quote(i);assertTrue(d.buy(i,START));
                assertEquals(cash-cost,d.wallet());
                MumbaiDistrict.Shop s=d.shops[i];
                if(next==1||next==5||next==10){
                    timed++;
                    assertTrue(s.due>START);assertEquals(next,s.target);assertEquals(next-1,s.level);
                    assertFalse(d.buy(i,START));
                    MumbaiDistrict resumed=MumbaiDistrict.read(d.serialize());
                    assertNotNull(resumed);
                    assertEquals(s.due,resumed.shops[i].due);
                    assertTrue(d.completeQaTimer(i,START));
                }
                assertEquals(next,s.level);
                assertEquals(next<5?1:next<10?5:10,s.art());
            }
            assertFalse(d.buy(i,START));assertTrue(MumbaiCatalogue.prestigeBadge(d.shops[i].level));
        }
        assertEquals(51,timed);assertEquals(17,plots.size());assertEquals(12,Simulation.BUSINESSES);
        assertEquals(d.serialize(),MumbaiDistrict.read(d.serialize()).serialize());
    }
    @Test public void realTimeStockClosureAndWorkerCostsReconcileExactly(){
        MumbaiDistrict d=new MumbaiDistrict();assertFalse(d.eligible(1));assertFalse(d.license(1));assertTrue(d.license(0));assertTrue(d.buy(0,START));
        long due=d.shops[0].due;
        d.advance(due-1,false);assertEquals(0,d.earned);d.advance(due,false);assertEquals(MumbaiDistrict.STOCK,d.shops[0].stock);
        d.advance(due+60_000,false);assertEquals(1000,d.earned);assertEquals(540000,d.shops[0].stock);
        assertFalse(d.staff(0,1));assertTrue(d.staff(0,0));assertEquals(1020,d.rate(0));assertTrue(d.close(0));
        d.advance(due+120_000,false);assertEquals(1000,d.earned);assertEquals(540000,d.shops[0].stock);
        assertTrue(d.close(0));d.advance(due+1_000_000,true);assertEquals(0,d.shops[0].stock);assertEquals(6508,d.earned);
        long q=d.wallet();assertTrue(d.supplies(0));assertEquals(q-1000,d.wallet());
        assertFalse(d.supplies(0));assertEquals(d.funds+d.earned-d.spent,d.wallet());
    }
    @Test public void earlierPaintedPilotRestoresAndRowsAreNotIndexKeyed(){
        MumbaiVadaPav old=new MumbaiVadaPav();assertTrue(old.buyNext(START));
        MumbaiDistrict d=MumbaiDistrict.fromPilot(old);
        assertEquals(1,d.shops[0].target);assertEquals(1850000,d.wallet());
        assertEquals(old.due,d.shops[0].due);assertTrue(d.shops[0].licence);
        String[] rows=d.serialize().split("\\n");Collections.reverse(Arrays.asList(rows).subList(1,rows.length));
        assertEquals(d.serialize(),MumbaiDistrict.read(String.join("\n",rows)).serialize());
        rows[1]=rows[2];assertNull(MumbaiDistrict.read(String.join("\n",rows)));
        assertNull(MumbaiDistrict.read("garbage"));
    }
}

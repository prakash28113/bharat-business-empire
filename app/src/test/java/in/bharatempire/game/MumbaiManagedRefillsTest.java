package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiManagedRefillsTest {
    @Test public void managerNeedsOnlyRefillPriceNotASeparateSalary(){
        long stock=MumbaiDistrict.STOCK;
        MumbaiManagedRefills.Plan noCash=MumbaiManagedRefills.plan(60_000,0,stock,99,100,true);
        assertEquals(0,noCash.sellingMs);assertEquals(0,noCash.refills);
        MumbaiManagedRefills.Plan paid=MumbaiManagedRefills.plan(60_000,0,stock,100,100,true);
        assertEquals(60_000,paid.sellingMs);assertEquals(100,paid.refills);assertEquals(stock-60_000,paid.remainingStock);
    }
    @Test public void pausedAndUnfundedManagersDoNotSpendButExistingStockSells(){
        for(boolean hired:new boolean[]{true,false}){
            MumbaiManagedRefills.Plan p=MumbaiManagedRefills.plan(20_000,10_000,MumbaiDistrict.STOCK,hired?0:200,100,hired);
            assertEquals(10_000,p.sellingMs);assertEquals(0,p.refills);
        }
    }
}

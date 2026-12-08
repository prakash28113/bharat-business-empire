package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class ManagerShiftAffordabilityTest {
    @Test public void fundingAndStockBasis(){SupplyManagerCheck.main(new String[0]);}
    @Test public void cumulativeHalfIsStableAcrossChunksAndDayBoundary(){
        double first=37.76, second=-20.20, third=39.35;
        long a=ManagerProfit.cutPaise(first);
        long b=ManagerProfit.cutPaise(first+second);
        long c=ManagerProfit.cutPaise(first+second+third);
        assertEquals(28,a+(b-a)+(c-b));
        assertEquals(0,ManagerProfit.cutPaise(-50));
        assertEquals(0,ManagerProfit.cutPaise(1));
        assertEquals(1,ManagerProfit.cutPaise(2));
        assertEquals(1,ManagerProfit.untilTomorrow(ManagerProfit.DAY_MS-1));
        assertEquals(ManagerProfit.DAY_MS,ManagerProfit.untilTomorrow(ManagerProfit.DAY_MS));
        assertEquals(1,ManagerProfit.day(ManagerProfit.DAY_MS)-ManagerProfit.day(ManagerProfit.DAY_MS-1));
    }
    @Test public void codecPreservesSignedPerShopAccrualAndPaidStockBasis(){
        long now=ManagerProfit.DAY_MS*10+1234;
        Map<String,Object> src=new HashMap<>();
        src.put("saved",now);
        src.put("smOn0",1);
        src.put("smDay0",ManagerProfit.day(now));
        src.put("smProfit0",Double.doubleToRawLongBits(-2.95));
        src.put("suInit0",1);src.put("su0",Double.doubleToRawLongBits(50));src.put("suCost0",Double.doubleToRawLongBits(12.3));
        Map<String,String> normalized=SaveCodec.normalize(src,now);
        assertEquals("1",normalized.get("smOn0"));
        assertEquals(Long.toString(ManagerProfit.day(now)),normalized.get("smDay0"));
        assertEquals(-2.95,Double.longBitsToDouble(Long.parseLong(normalized.get("smProfit0"))),0);
        BusinessSupplies supplies=new BusinessSupplies();supplies.load(normalized);
        assertEquals(12.3,supplies.costBasis(0),0);
        assertEquals(0,supplies.costBasis(1),0);
        assertEquals(normalized,SaveCodec.normalize(normalized,now));
    }
    @Test public void offlineBonusNeverPaysUnclaimedSalaryAndIsPartitionInvariant(){
        for(boolean paise:new boolean[]{false,true}){
            ManagerProfit.Offer one=new ManagerProfit.Offer();
            double exact=one.withhold(3,9.25,33.75,paise);
            ManagerProfit.Offer slices=new ManagerProfit.Offer();
            double split=slices.withhold(3,-6.50,13.30,paise)
                    +slices.withhold(3,16.40,10.15,paise)
                    +slices.withhold(3,9.25,10.30,paise);
            assertEquals(exact,split,.00001);
            assertEquals(0,slices.withhold(4,-99,10,paise),0);
        }
    }
}

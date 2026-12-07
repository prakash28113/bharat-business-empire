package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class StockedOfflineEarningsTest {
    @Test public void optionalBonusReachesFullStockedNetButNeverExceedsIt(){
        double stockedNet=792;
        assertEquals(237.60,stockedNet*BusinessSupplies.OFFLINE_AUTOMATIC,.00001);
        assertEquals(554.40,BusinessSupplies.offlineBonus(stockedNet),.00001);
        assertEquals(stockedNet,stockedNet*BusinessSupplies.OFFLINE_AUTOMATIC
            + BusinessSupplies.offlineBonus(stockedNet),.00001);
        for(double invalid:new double[]{0,-10,Double.NaN,Double.POSITIVE_INFINITY})
            assertEquals(0,BusinessSupplies.offlineBonus(invalid),0);
    }

    @Test public void allTwelveCanCoverRefillWithoutAdWhenFullStockIsConsumed(){
        BusinessSupplies model=new BusinessSupplies();
        for(int j=0;j<GameContent.BUSINESS_RATE.length;j++){
            double base=GameContent.BUSINESS_RATE[j],gross=base*BusinessSupplies.MAX_SECONDS;
            double refill=model.refillPrice(j,BusinessSupplies.MAX_SECONDS);
            double net=gross-Simulation.Business.expense(gross);
            double credited=net*BusinessSupplies.OFFLINE_AUTOMATIC;
            assertTrue(GameContent.BUSINESS_NAMES[j],credited*(1-.12)>refill);
            assertEquals(net,credited+BusinessSupplies.offlineBonus(net),net*1e-9);
        }
    }

    @Test public void localizedCapAndActualButtonAmountAreCorrect(){
        for(ShellLanguage.Language l:ShellLanguage.Language.values()){
            String terms=ShellLanguage.Key.AWAY_STOCK_TERMS.format(l,12);
            assertTrue(terms.contains("12")&&terms.contains("30%")&&terms.contains("70%"));
            assertFalse(terms.contains("%%"));
            String claim=ShellLanguage.Key.AWAY_CLAIM.format(l,"₹554.40");
            assertTrue(claim.contains("₹554.40"));
            assertNotEquals(claim,ShellLanguage.Key.AWAY_WATCH.format(l,"₹554.40"));
        }
    }

    @Test public void munimDistinguishesStockedAndExistingRules(){
        MunimBrain.Facts f=new MunimBrain.Facts();
        assertTrue(MunimBrain.ask("offline earnings",f,String::valueOf).text.contains("60%"));
        f.stockedSales=true;f.offlineHours=12;
        String stocked=MunimBrain.ask("offline earnings",f,String::valueOf).text;
        assertTrue(stocked,stocked.contains("30%")&&stocked.contains("70%")&&stocked.contains("12 hours"));
        assertFalse(stocked.contains("80%"));
        f.adFree=true;
        assertTrue(MunimBrain.ask("offline earnings",f,String::valueOf).text.contains("with no ad"));
    }
}

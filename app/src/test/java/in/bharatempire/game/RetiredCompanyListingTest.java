package in.bharatempire.game;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class RetiredCompanyListingTest {
    @Test public void legacyBonusesSurviveSaveNormalization() {
        Map<String,Object> previous=new HashMap<>();
        previous.put("prestige",3);
        previous.put("founderShares",7);
        Map<String,String> migrated=SaveCodec.normalize(previous,1_765_000_000_000L);
        assertEquals("3",migrated.get("prestige"));
        assertEquals("7",migrated.get("founderShares"));
        assertEquals(1.14,Prestige.multiplier(7),1e-9);
        assertEquals(2,Prestige.migrateShares(3));
    }

    @Test public void formerLuxuryGatesDoNotRequireAnImpossibleListing() {
        int[] owned=new int[Luxury.COUNT];
        for(int item=0;item<Luxury.COUNT;item++){
            double price=Luxury.PRICE[item];
            assertNull(Luxury.blocker(item,owned,price,price));
            assertTrue(Luxury.blocker(item,owned,price,price-1000).startsWith("Need "));
        }
        assertFalse(Luxury.categoryUnlocked(Luxury.MANSIONS,1e6));
        assertFalse(Luxury.categoryUnlocked(Luxury.YACHTS,1e7));
    }

    @Test public void assistantDoesNotOfferAnyListingShortcutOrPromoteReset() {
        for(int stage : new int[]{0,3,4,9}){
            MunimBrain.Facts facts=new MunimBrain.Facts();
            facts.stage=stage;
            for(String query : new String[]{"Bharat Exchange","list company","IPO","founder shares"}){
                MunimBrain.Answer answer=MunimBrain.ask(query,facts,FinanceDisplay::money);
                assertNull(answer.action);
                assertTrue(answer.text.contains("no longer available"));
            }
            MunimBrain.Answer stocks=MunimBrain.ask("stocks",facts,FinanceDisplay::money);
            if(stage>=1)assertEquals("tab:2",stocks.action);
        }
    }

    @Test public void activityNoLongerHasListingUiOrMutationMethods() {
        for(java.lang.reflect.Method method:MainActivity.class.getDeclaredMethods()){
            String name=method.getName();
            assertFalse(name, name.equals("listCompany") || name.equals("listingSheet")
                    || name.equals("listingCard") || name.equals("listedBanner") || name.equals("listedSheet"));
        }
    }
}

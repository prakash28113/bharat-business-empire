package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;
import static in.bharatempire.game.ShellLanguage.Key.*;

public class SupplyLanguageTest {
    @Test public void everyBusinessHasSuppliesInAllFourLanguages(){
        for(int i=0;i<BusinessSupplies.INPUTS.length;i++){
            ShellLanguage.Key input=ShellLanguage.Key.valueOf("SUPPLY_INPUT_"+i);
            assertEquals(BusinessSupplies.INPUTS[i],input.in(ShellLanguage.Language.EN));
            for(ShellLanguage.Language l:ShellLanguage.Language.values())
                assertTrue(input.in(l).contains("·"));
        }
    }

    @Test public void copyCarriesPriceTimeAndTheNoSalesWarning(){
        for(ShellLanguage.Language l:ShellLanguage.Language.values()){
            assertTrue(SUPPLY_REFILL_COST.format(l,"₹180").contains("₹180"));
            assertTrue(SUPPLY_NEED.format(l,"₹19").contains("₹19"));
            assertTrue(SUPPLY_AFTER.format(l,30).contains("30"));
            assertTrue(SUPPLY_UNITS.format(l,9,14).contains("14"));
            assertTrue(SUPPLY_ZERO.in(l).contains("0"));
            assertNotEquals(SUPPLY_EMPTY.in(l),SUPPLY_SELLING.in(l));
        }
    }
}

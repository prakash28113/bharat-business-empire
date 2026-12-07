package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;
import static in.bharatempire.game.ShellLanguage.Key.*;

public class FinanceLanguageTest {
    @Test public void bankAmountsAndRatesAreNeverReplacedByTranslations(){
        for(var language:ShellLanguage.Language.values()){
            String borrow=BORROW_TERMS.format(language,"₹5,500");
            assertTrue(borrow.contains("₹5,500"));assertTrue(borrow.contains("3%"));assertFalse(borrow.contains("%%"));assertTrue(borrow.contains("24"));
            String repay=REPAY_TERMS.format(language,"₹1,000","₹2,000");
            assertTrue(repay.contains("₹1,000"));assertTrue(repay.contains("₹2,000"));
            assertTrue(REPAY_PREVIEW.format(language,"₹5,665").contains("₹5,665"));
            String late=LOAN_NORMAL_FEE.format(language);
            assertTrue(late.contains("3%"));assertTrue(late.contains("5%"));assertTrue(late.contains("6%"));
            assertTrue(LOAN_USED.format(language,1,3).contains("3"));
        }
    }
    @Test public void storeRetainsOfferQuantityAndPurchaseLabels(){
        for(var language:ShellLanguage.Language.values()){
            assertTrue(SKIP_PACK.in(language).contains("5"));
            assertTrue(YOU_HAVE.format(language,17).contains("17"));
            assertTrue(PASS_MONTH.in(language).contains("₹99"));
            assertTrue(BUY_A11Y.format(language,"Pack","₹18").contains("₹18"));
            assertTrue(BUY_A11Y.format(language,"Pack","₹18").contains("Pack"));
        }
        assertEquals(5,Shop.SKIPS_PER_PACK);
        assertEquals("Yeh aapke paas pehle se hai",ALREADY_OWNED.in(ShellLanguage.Language.HINGLISH));
    }
}

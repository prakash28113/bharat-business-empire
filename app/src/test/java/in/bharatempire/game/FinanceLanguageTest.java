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
    @Test public void taxTranslationsPreserveKnownChargesAndAdAlternatives(){
        for(var language:ShellLanguage.Language.values()){
            String model=TAX_RULES.in(language);
            assertTrue(model.contains("2%")&&model.contains("0.5%")&&model.contains("24")&&model.contains("72"));
            assertTrue(TAX_PAY_ALL.format(language,"₹1,250").contains("₹1,250"));
            assertTrue(TAX_PAY_AD.format(language,"₹1,250").contains("₹1,250"));
            assertNotEquals(TAX_PAY_ALL.format(language,"₹1,250"),TAX_PAY_AD.format(language,"₹1,250"));
            assertTrue(TAX_DUE_TIME.format(language,"₹201","2h").contains("₹201"));
        }
        assertArrayEquals(new double[]{.05,.08,.10,.12},Tax.RATE,0);
    }
    @Test public void tradeWordingPreservesQuoteQuantityAndFictionalDisclosure(){
        for(var language:ShellLanguage.Language.values()){
            String label=TRADE_ORDER.format(language,BUY_ACTION.in(language),SHARES_COUNT.format(language,19),"₹7,600");
            assertTrue(label.contains("19")&&label.contains("₹7,600")&&label.contains(BUY_ACTION.in(language)));
            assertTrue(SHARE_ONE.format(language,1).contains("1"));
            assertTrue(QUOTE_MOVED.format(language,"₹400").contains("₹400"));
            assertTrue(NO_SYMBOL_OWNED.format(language,"CHAI").contains("CHAI"));
            assertFalse(MARKET_SIMULATED.in(language).isBlank());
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

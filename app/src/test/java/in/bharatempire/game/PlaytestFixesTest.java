package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class PlaytestFixesTest {
    @Test public void quotedBundleDoesNotGetMoreExpensiveWhileShopIsSelling() {
        BusinessSupplies stock=new BusinessSupplies();
        stock.activate(0,1);
        double quote=stock.refillCredits(0,1),price=stock.refillPrice(0,quote);
        stock.consume(0,1,300);
        assertTrue(stock.refillPrice(0,stock.refillCredits(0,1))>price);
        double bought=stock.quotedRefillCredits(0,1,quote);
        assertEquals(quote,bought,0);
        assertEquals(price,stock.refillPrice(0,bought),0);
        stock.refill(0,bought);
        assertEquals(1500,stock.available(0,1),0);
    }
    @Test public void smallerGapCannotOverfillAndDoesNotOvercharge() {
        BusinessSupplies stock=new BusinessSupplies();
        stock.consume(0,1,300);
        double quote=stock.refillCredits(0,1),price=stock.refillPrice(0,quote);
        stock.refill(0,1000);
        double bought=stock.quotedRefillCredits(0,1,quote);
        assertEquals(500,bought,0);
        assertTrue(stock.refillPrice(0,bought)<price);
        stock.refill(0,bought);
        assertEquals(BusinessSupplies.MAX_SECONDS,stock.available(0,1),0);
        assertEquals(0,stock.quotedRefillCredits(0,1,quote),0);
    }
    @Test public void cashLabelDoesNotUseNetWorthOrRoundUp() {
        assertEquals("₹123,456.78",FinanceDisplay.wallet(123456.789));
        assertEquals("₹0.00",FinanceDisplay.wallet(-15));
    }
}

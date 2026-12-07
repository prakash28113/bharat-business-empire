package in.bharatempire.game;
import org.junit.Test;
import static org.junit.Assert.*;
import static in.bharatempire.game.BusinessStatus.State.*;
public class BusinessStatusTest {
 @Test public void buildAndTaxTakePrecedenceOverStock() {
    assertEquals(BUILDING,BusinessStatus.of(false,true,true,400,false));
    assertEquals(TAX_CLOSED,BusinessStatus.of(true,false,true,0,true));
    assertEquals(TAX_CLOSED,BusinessStatus.of(true,false,true,400,true));
 }
 @Test public void onlyOwnedStockedAndOpenShopsSell() {
    assertEquals(SELLING,BusinessStatus.of(true,false,false,1,true));
    assertEquals(EMPTY,BusinessStatus.of(true,false,false,0,true));
    assertEquals(LOCKED,BusinessStatus.of(false,false,false,1,false));
    assertEquals(AVAILABLE,BusinessStatus.of(false,false,false,1,true));
 }
 @Test public void countdownIsNotRoundedToAMinuteForShortBuilds() {
    assertEquals("10s left",BusinessStatus.countdown(10000));
    assertEquals("1s left",BusinessStatus.countdown(1));
    assertEquals("2m 00s left",BusinessStatus.countdown(120000));
    assertEquals("Finishing construction",BusinessStatus.countdown(0));
    assertEquals("Under 1 min stock",BusinessStatus.stockTime(1));
 }
}

package in.bharatempire.game;
import org.junit.Test;
import static org.junit.Assert.*;
import static in.bharatempire.game.StarterSales.Action.*;
public class StarterSalesTest {
 @Test public void affordableKiranaIsNotBlockedOnRefill() {
    assertEquals(OPEN_KIRANA,StarterSales.next(3500,3500,0,180,false));
    assertEquals(OPEN_KIRANA,StarterSales.next(4100,3500,0,180,true));
 }
 @Test public void outOfStockUsesAffordableRefillOrFreeRecovery() {
    assertEquals(RESTOCK,StarterSales.next(180,3500,0,180,false));
    assertEquals(HUSTLES,StarterSales.next(179,3500,0,180,false));
    assertEquals(HUSTLES,StarterSales.next(0,3500,0,180,false));
 }
 @Test public void stockedAndSuspendedHaveDifferentActions() {
    assertEquals(HUSTLES,StarterSales.next(500,3500,600,180,false));
    assertEquals(TAXES,StarterSales.next(500,3500,600,180,true));
 }
}

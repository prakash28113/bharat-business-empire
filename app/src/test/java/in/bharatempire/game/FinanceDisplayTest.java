package in.bharatempire.game;
import org.junit.Test;
import static org.junit.Assert.*;
public class FinanceDisplayTest {
 @Test public void indianMagnitudeBoundaries(){
  assertEquals("₹1 lakh",FinanceDisplay.money(99999.99));assertEquals("₹4,000",FinanceDisplay.money(4000.01));assertEquals("₹999.99",FinanceDisplay.money(999.99));
  assertEquals("₹1 lakh",FinanceDisplay.money(100000));
  assertEquals("₹1 crore",FinanceDisplay.money(9999999.99));
  assertEquals("₹4,520 cr",FinanceDisplay.money(45200000000.0));assertEquals("₹1×10^100",FinanceDisplay.money(1e100));
 }
 @Test public void ratesConvertWithoutRebalancing(){
  Simulation game=new Simulation();
  double net=game.businessGross(0,.5,1)-game.businessCosts(0,.5,1);
  assertEquals(.44,net,.0000001);
  assertEquals("₹26.4/min",FinanceDisplay.perMinute(net));
  assertEquals(950.4,Economy.offline(net,0,3600000),.00001);
 }
 @Test public void invalidAndExtremeValuesStayReadableNumbers(){
  assertEquals("—",FinanceDisplay.money(Double.NaN));
  assertEquals("—/min",FinanceDisplay.perMinute(Double.POSITIVE_INFINITY));
  assertFalse(FinanceDisplay.perMinute(Double.MAX_VALUE).contains("Infinity"));
  assertEquals("₹0",FinanceDisplay.money(-0.001));
 }
}

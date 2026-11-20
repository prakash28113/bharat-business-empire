package in.bharatempire.game;
import org.junit.Test;
import static org.junit.Assert.*;
public class EconomyTest {
 @Test public void corruptedSaves(){assertEquals(1000,Economy.balance(Double.NaN,1000),0);assertEquals(0,Economy.count(-4,200));assertEquals(200,Economy.count(Integer.MAX_VALUE,200));}
 @Test public void purchasesRejectOverflow(){assertFalse(Economy.canSpend(1000,Economy.price(500,1.16,1000000)));assertFalse(Economy.canSpend(499.99999999,500));assertTrue(Economy.canSpend(500,500));}
 @Test public void offlineCapAndClockRollback(){assertEquals(172800,Economy.offline(10,0,86400000),1e-6);assertEquals(230400,Economy.offline(10,0,86400000,Simulation.MANAGER_OFFLINE_EFFICIENCY),1e-6);assertEquals(0,Economy.offline(10,10000,5000),0);assertEquals(6,Economy.offline(10,0,1000),1e-9);}
 @Test public void marketBounds(){assertEquals(120,Economy.stock(Double.NaN,120),0);assertEquals(30,Economy.stock(-1,120),0);assertEquals(480,Economy.stock(Double.POSITIVE_INFINITY,120),0);}
}

package in.bharatempire.game;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;
public class SimulationTest {
 @Test public void savingsTransferConservesWealth(){Simulation s=new Simulation();assertTrue(s.deposit(500,1000));assertEquals(500,s.savings,0);assertFalse(s.withdraw(501));assertTrue(s.withdraw(500));assertEquals(0,s.savings,0);}
 @Test public void loanCannotBeStacked(){Simulation s=new Simulation();assertFalse(s.borrow(5000,0,1));assertTrue(s.borrow(5000,20000,3));assertFalse(s.borrow(1,20000,3));s.accrue(100);assertTrue(s.debt>5000);assertEquals(200,s.repay(1000,200),0);}
 @Test public void managerAndUpgradeImproveProfit(){double base=Simulation.Business.revenue(10,5,0,0,0,0,0)*.88;Simulation s=new Simulation();s.upgrades[0]=2;s.managers[0]=1;assertTrue(s.businessGross(0,10,5)-s.businessCosts(0,10,5)>base);}
 @Test public void advancedSaveRoundTrip()throws Exception{Simulation s=new Simulation();s.upgrades[0]=4;s.savings=10000;s.debt=1000;s.propertyUpgrades[0]=3;Map<String,Object> map=new HashMap<>();s.save(map);Simulation r=new Simulation();r.load(SaveCodec.decode(SaveCodec.encode(map,0),0));assertEquals(4,r.upgrades[0]);assertEquals(0,r.staff[0]);assertEquals(10000,r.savings,0);assertEquals(1000,r.debt,0);assertEquals(3,r.propertyUpgrades[0]);}
}

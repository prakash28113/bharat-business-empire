package in.bharatempire.game;

import android.content.Intent;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Uses a disposable QA save; exercises the actual Activity earnings paths. */
@RunWith(AndroidJUnit4.class)
public class SupplyTrialDeviceTest extends FirstSessionBase {
    @Test public void allTwelveStopOfflineAndOnlineSalesUntilRefill() throws Exception {
        freshSave(1);
        Intent intent = new Intent(context, MainActivity.class).putExtra("supplyTrial", true);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(a -> {
                assertTrue(a.supplyTrial());
                Arrays.fill(a.owned, 0);
                Arrays.fill(a.properties, 0);
                Arrays.fill(a.shares, 0);
                Arrays.fill(a.simulation.building, 0);
                a.running = false;
                for(int j=0;j<a.owned.length;j++){
                    Arrays.fill(a.owned, 0);
                    a.owned[j]=1;
                    a.supplies.load(Collections.emptyMap());
                    double before=a.cash;
                    double rate=a.simulation.businessGross(j,GameContent.BUSINESS_RATE[j],1)
                        -a.simulation.businessCosts(j,GameContent.BUSINESS_RATE[j],1);
                    double gain=a.advance(3600,true);
                    assertEquals(GameContent.BUSINESS_NAMES[j],rate*600*.30,gain,.01);
                    assertEquals(before+gain,a.cash,.01);
                    assertEquals(0,a.advance(60,false),.0001);
                    assertEquals(0,a.advance(3600,true),.0001);
                    assertEquals(0,a.bubbleValue(j),.0001);
                    a.supplies.refill(j,a.supplies.refillCredits(j,1));
                    assertEquals(rate*15,a.advance(15,false),.01);
                }
            });
        }
    }

    private static java.util.Map<String,String> stockOf(int j,double seconds){
        java.util.Map<String,String> m=new java.util.HashMap<>();
        m.put("suInit"+j,"1");m.put("su"+j,Long.toString(Double.doubleToLongBits(seconds)));return m;
    }
    private Intent trial(){return new Intent(context,MainActivity.class).putExtra("supplyTrial",true);}
    private static void only(MainActivity a,int j){
        Arrays.fill(a.owned,0);Arrays.fill(a.properties,0);Arrays.fill(a.shares,0);Arrays.fill(a.simulation.building,0);
        a.owned[j]=1;a.running=false;
    }
    private static double rate(MainActivity a,int j){
        return a.simulation.businessGross(j,GameContent.BUSINESS_RATE[j],1)-a.simulation.businessCosts(j,GameContent.BUSINESS_RATE[j],1);
    }

    @Test public void partialOfflinePayoutUsesOnlyTheStockedTime() throws Exception {
        freshSave(1);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(trial())) {
            scenario.onActivity(a -> {
                for(int j=0;j<a.owned.length;j++){
                    only(a,j);
                    a.supplies.load(stockOf(j,300));
                    double gain=a.advance(3600,true);
                    assertEquals(GameContent.BUSINESS_NAMES[j]+" pays 300 stocked seconds",rate(a,j)*300*.30,gain,.01);
                    assertEquals(0,a.supplies.available(j,1),.0001);
                    assertEquals("second absence pays nothing",0,a.advance(3600,true),.0001);
                    assertEquals(0,a.advance(60,false),.0001);
                }
            });
        }
    }

    @Test public void oneBusinessRunsDryWhileAnotherKeepsSelling() throws Exception {
        freshSave(1);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(trial())) {
            scenario.onActivity(a -> {
                only(a,0);a.owned[1]=1;
                a.supplies.load(stockOf(0,0));
                assertEquals(rate(a,1)*60,a.advance(60,false),.01);
                assertEquals(0,a.supplies.available(0,1),.0001);
                assertEquals(600-60,a.supplies.available(1,1),.01);
            });
        }
    }

    @Test public void refillDebitsOnceAtTheQuotedPriceAndNeverOnAStaleOrShortQuote() throws Exception {
        freshSave(1);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(trial())) {
            scenario.onActivity(a -> {
                for(int j=0;j<a.owned.length;j++){
                    only(a,j);a.supplies.load(stockOf(j,0));
                    double credits=a.supplies.refillCredits(j,1),cost=a.supplies.refillPrice(j,credits);
                    assertTrue(cost>0);
                    a.cash=cost-1;
                    assertFalse("short wallet",a.buySupplies(j,cost));
                    assertEquals(cost-1,a.cash,0);assertEquals(0,a.supplies.available(j,1),0);
                    a.cash=10*cost+5;
                    assertFalse("stale lower quote",a.buySupplies(j,cost-1));
                    assertEquals(10*cost+5,a.cash,0);
                    assertTrue(a.buySupplies(j,cost));
                    assertEquals(9*cost+5,a.cash,.0001);
                    assertEquals(BusinessSupplies.MAX_SECONDS,a.supplies.available(j,1),.0001);
                    assertFalse("rapid second tap",a.buySupplies(j,cost));
                    assertEquals(9*cost+5,a.cash,.0001);
                    assertEquals(BusinessSupplies.MAX_SECONDS,a.supplies.available(j,1),.0001);
                }
            });
        }
    }

    @Test public void unpaidTaxClosureStopsSalesAndKeepsStock() throws Exception {
        freshSave(1);
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(trial())) {
            scenario.onActivity(a -> {
                only(a,0);a.supplies.load(stockOf(0,600));
                a.simulation.tax.addBill(0,100,1000L);
                assertTrue(a.taxSuspended(0));
                assertEquals(0,a.advance(60,false),.0001);
                assertEquals(0,a.advance(3600,true),.0001);
                assertEquals("closed time does not use stock",600,a.supplies.available(0,1),.0001);
            });
        }
    }

    @Test public void zeroStockSurvivesSaveAndRelaunchWithoutFreeRefills() throws Exception {
        freshSave(1);
        double[] cashBefore={0};
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(trial())) {
            scenario.onActivity(a -> {
                only(a,2);a.supplies.load(stockOf(2,0));a.cash=777;
                a.save();cashBefore[0]=a.cash;
            });
            for(int i=0;i<2;i++){
                scenario.recreate();
                scenario.onActivity(a -> {
                    assertEquals(0,a.supplies.available(2,1),.0001);
                    assertEquals("no sales without stock after relaunch",cashBefore[0],a.cash,.01);
                });
            }
        }
    }

    @Test public void popupOnTheCityShowsStatusRefillsInPlaceAndFits() throws Exception {
        freshSave(1);
        try {
            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(trial())) {
                scenario.onActivity(a -> {
                    only(a,0);a.supplies.load(stockOf(0,0));a.cash=40;
                    a.cityHost.lotTapped(0);
                });
                assertTrue("dry status",text("Out of supplies",4000)!=null);
                assertTrue(has("0 min"));assertTrue(has("Tea leaves"));assertTrue(has("Need"));assertTrue(has("Earn cash with a Hustle"));
                shot("supply-popup-dry-short-cash");
                scenario.onActivity(a -> a.cash=5000);
                Thread.sleep(1600);
                assertTrue(tap("Refill supplies",4000));
                assertTrue("popup stays open and now sells",text("Selling",4000)!=null);
                assertTrue(has("Supplies full"));
                shot("supply-popup-after-refill");
                assertTrue(tap("Close",3000));
            }
            device.executeShellCommand("wm size 540x960");
            device.executeShellCommand("settings put system font_scale 1.6");
            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(trial())) {
                scenario.onActivity(a -> {only(a,0);a.supplies.load(stockOf(0,0));a.cash=40;a.cityHost.lotTapped(0);});
                assertTrue(text("Out of supplies",5000)!=null);
                shot("supply-popup-small-screen-large-text");
                assertTrue("Close is reachable on a short phone with large text",tap("Close",4000));
                assertFalse(has("Out of supplies"));
            }
        } finally {
            device.executeShellCommand("wm size reset");
            device.executeShellCommand("settings put system font_scale 1.0");
        }
    }
}

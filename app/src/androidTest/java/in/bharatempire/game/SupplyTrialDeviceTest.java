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
                    assertEquals(GameContent.BUSINESS_NAMES[j],rate*600*.6,gain,.01);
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
}

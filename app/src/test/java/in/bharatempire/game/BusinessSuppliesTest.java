package in.bharatempire.game;

import org.junit.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.Assert.*;

public class BusinessSuppliesTest {
    @Test public void allTwelveNeedTheirOwnStock() {
        BusinessSupplies trial = new BusinessSupplies();
        assertEquals(12, BusinessSupplies.INPUTS.length);
        for (int j = 0; j < BusinessSupplies.INPUTS.length; j++) {
            int owned = j + 1;
            assertEquals(600d, trial.consume(j, owned, 8 * 3600), 0.0001);
            assertEquals(0d, trial.consume(j, owned, 60), 0.0001);
            double refill = trial.refillCredits(j, owned);
            assertEquals(1800d * owned, refill, 0.0001);
            assertTrue(trial.refillPrice(j, refill) > 0);
            trial.refill(j, refill);
            assertEquals(0d, trial.refillCredits(j, owned), 0.0001);
            assertEquals(25.5, trial.consume(j, owned, 25.5), 0.0001);
            assertEquals(1774.5, trial.available(j, owned), 0.0001);
        }
    }

    @Test public void saveRoundTripNeverRefillsEmptyOrCrossesBusinesses() throws Exception {
        BusinessSupplies before = new BusinessSupplies();
        before.consume(0, 1, 600);
        before.consume(1, 2, 10.25);
        Map<String, Object> state = new HashMap<>();
        before.save(state);
        Map<String, String> normalized = SaveCodec.normalize(state, 20000);
        BusinessSupplies after = new BusinessSupplies();
        after.load(SaveCodec.decode(SaveCodec.encode(normalized,20000),20000));
        assertEquals(0d, after.consume(0, 1, 500), 0.0001);
        assertEquals(589.75, after.available(1, 2), 0.0001);
        assertEquals(600d, after.consume(2, 1, 650), 0.0001);
        assertEquals(0d, after.consume(11, 0, 250), 0.0001);
    }

    @Test public void segmentConsumptionMatchesUninterruptedAndInvalidValuesDoNothing() {
        BusinessSupplies a = new BusinessSupplies(), b = new BusinessSupplies();
        double whole = a.consume(9, 10, 201.125);
        double split = b.consume(9, 10, 100)+b.consume(9, 10, 101.125);
        assertEquals(whole, split, 0.0001);
        assertEquals(a.available(9,10), b.available(9,10), 0.0001);
        assertEquals(0d, b.consume(9,10,Double.NaN),0.0001);
        assertEquals(0d, b.consume(9,10,-9d),0.0001);
        assertEquals(a.available(9,10), b.available(9,10), 0.0001);
    }
}

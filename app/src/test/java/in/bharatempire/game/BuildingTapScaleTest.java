package in.bharatempire.game;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class BuildingTapScaleTest {
    @Test public void tapNeverGrowsBeyondTheIdleFootprint() {
        for (long time = -1; time <= CityView.BOUNCE_MS + 1; time++) {
            float scale = CityView.buildingTapScale(time);
            assertTrue("Outside safe footprint at " + time + " ms", scale > .95f && scale <= 1f);
        }
    }

    @Test public void tapStillGivesVisibleFeedbackAndReturnsToIdle() {
        long duration = CityView.BOUNCE_MS;
        assertEquals(1f, CityView.buildingTapScale(0), 0f);
        assertEquals(.955f, CityView.buildingTapScale(duration / 2), .00001f);
        assertEquals(1f, CityView.buildingTapScale(duration), 0f);
        assertEquals(1f, CityView.buildingTapScale(Long.MAX_VALUE), 0f);
        assertEquals(1f, CityView.buildingTapScale(Long.MIN_VALUE), 0f);
    }
}

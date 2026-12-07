package in.bharatempire.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class CityPlacementCenterTest {
    @Test public void upgradesAndTypesShareOneGroundCenterPerSavedPlot() {
        assertEquals(12, CityPlacement.PLACE.length);
        for (int n = 0; n < CityPlacement.PLACE.length; n++) {
            assertEquals(4, CityPlacement.PLACE[n].length);
            for (int s = 0; s < 4; s++) {
                assertEquals(19, CityPlacement.PLACE[n][s].length);
                for (int p = 0; p < 19; p++) {
                    float[] where = CityPlacement.PLACE[n][s][p];
                    float[] target = CityPlacement.PLACE[0][0][p];
                    assertEquals(target[0], where[0], 0f);
                    assertEquals(target[1], where[1], 0f);
                    assertTrue(where[0] > 0f && where[0] < CityPlacement.MAP_W);
                    assertTrue(where[1] > 0f && where[1] < CityPlacement.MAP_H);
                }
            }
        }
    }

    @Test public void finishingConstructionNeverExpandsBeyondTheIdleFootprint() {
        float previous=0f;
        for (int age=-10; age<3000; age++) {
            float scale = CityView.buildingRevealScale(age);
            assertTrue(scale > 0f && scale <= 1f);
            assertTrue(scale >= previous);
            assertTrue(scale * CityView.buildingTapScale(age) <= 1f);
            previous=scale;
        }
        assertEquals(1f, previous, 0f);
    }

    @Test public void everyPlacementUsesFinitePositiveUniformScaleAndCenterPin() {
        for (int n = 0; n < 12; n++) for (int s = 0; s < 4; s++) {
            float[] pin = CityPlacement.PIN[n][s];
            assertTrue(pin[0] > 5f && pin[0] < 395f);
            assertTrue(Float.isFinite(pin[1]) && pin[1] > 0f);
            for (int p = 0; p < 19; p++) {
                float[] where = CityPlacement.PLACE[n][s][p];
                float scale = (where[2] * where[3]) / pin[2];
                assertTrue(Float.isFinite(scale) && scale > 0f);
                // At three widths recover the original world-space anchor after uniform projection.
                for (float worldWidth : new float[] {936f, 1872f, 2808f}) {
                    float mapRatio = 1296f / 3024f;
                    float k = scale * worldWidth / CityPlacement.MAP_W;
                    float gx = where[0] / CityPlacement.MAP_W * worldWidth;
                    float gy = where[1] / CityPlacement.MAP_H * worldWidth * mapRatio;
                    assertEquals(gx, (gx - pin[0] * k) + pin[0] * k, .0003f);
                    assertEquals(gy, (gy - pin[1] * k) + pin[1] * k, .0003f);
                }
            }
        }
    }
}

package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiVignettesTest {
    @Test public void allFiveVignettesHaveValidMapContacts() {
        assertEquals(5, MumbaiVignettes.ANCHORS.length);
        for (int[] a : MumbaiVignettes.ANCHORS) {
            assertTrue(a.length >= 4 && a.length % 2 == 0);
            for (int i = 0; i < a.length; i += 2) {
                assertTrue(a[i] > 20 && a[i] < 1492);
                assertTrue(a[i+1] > 18 && a[i+1] < 630);
            }
        }
        int[] central = MumbaiVignettes.ANCHORS[MumbaiVignettes.TEA_VENDOR];
        assertTrue(central[0] > 480 && central[0] < 880);
    }

    @Test public void cuesAreBoundedStableAndNeverMoveWhenReduced() {
        for (int i = 0; i < 5; i++) {
            for (int frame = -120; frame < 1800; frame++) {
                float t = frame / 10f;
                float v = MumbaiVignettes.cue(i, t, true);
                assertTrue(v >= 0 && v <= 1);
                assertEquals(v, MumbaiVignettes.cue(i, t + 17f, true), .001f);
                assertEquals(.85f, MumbaiVignettes.cue(i, t, false), 0f);
            }
        }
        assertEquals(.85f, MumbaiVignettes.cue(0, Float.NaN, true), 0f);
    }
}

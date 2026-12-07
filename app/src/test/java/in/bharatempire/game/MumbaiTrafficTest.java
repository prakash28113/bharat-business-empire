package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiTrafficTest {
    @Test public void fountainCarsWaitForTheOfficerAndOtherDistrictsKeepMoving() {
        MumbaiTraffic.Pose stop = new MumbaiTraffic.Pose(), later = new MumbaiTraffic.Pose();
        assertFalse(MumbaiTraffic.policeHolding(6.99f));
        assertTrue(MumbaiTraffic.policeHolding(7f));
        assertTrue(MumbaiTraffic.policeHolding(9.5f));
        assertFalse(MumbaiTraffic.policeHolding(9.6f));
        assertTrue(MumbaiTraffic.policeHolding(23f));
        for (int i = 0; i < MumbaiTraffic.COUNT; i++) {
            MumbaiTraffic.sample(i,7.1f,stop);
            MumbaiTraffic.sample(i,9.45f,later);
            if (i < 3) {
                assertEquals(stop.x,later.x,0.00001);
                assertEquals(stop.y,later.y,0.00001);
            } else assertTrue(Math.hypot(stop.x-later.x,stop.y-later.y) > .005);
            MumbaiTraffic.sample(i,10.2f,later);
            assertTrue(Math.hypot(stop.x-later.x,stop.y-later.y) > .003);
        }
    }

    @Test public void circuitsStayInBoundsAndSeparatedOverFiveMinutes() {
        MumbaiTraffic.Pose[] poses = new MumbaiTraffic.Pose[MumbaiTraffic.COUNT];
        int[] kinds = new int[3];
        for(int i=0;i<poses.length;i++){
            poses[i]=new MumbaiTraffic.Pose();
            MumbaiTraffic.sample(i,0,poses[i]); kinds[poses[i].kind]++;
        }
        assertArrayEquals(new int[]{6,3,2},kinds);
        for(int frame=0;frame<3000;frame++) {
            for(int i=0;i<poses.length;i++) {
                MumbaiTraffic.Pose a = poses[i];
                MumbaiTraffic.sample(i, frame * .1f, a);
                assertTrue(a.x>0&&a.x<1&&a.y>0&&a.y<1&&a.alpha>=0&&a.alpha<=1);
                for (int j=0;j<i;j++) {
                    MumbaiTraffic.Pose b=poses[j];
                    double distance=Math.hypot((a.x-b.x)*MumbaiTraffic.SURVEY_W,
                        (a.y-b.y)*MumbaiTraffic.SURVEY_H);
                    assertTrue("gap "+distance+" at frame "+frame+" for "+i+'/'+j,distance>30);
                }
            }
        }
    }

    @Test public void occlusionFadesDoNotMoveOrPopCarsAndGroundSupportsStayInsideSprite() {
        final float dt = .015625f;
        MumbaiTraffic.Pose a = new MumbaiTraffic.Pose(), b = new MumbaiTraffic.Pose();
        int[] visible = new int[3], hidden = new int[3];
        for (int vehicle = 0; vehicle < MumbaiTraffic.COUNT; ++vehicle) {
            MumbaiTraffic.sample(vehicle, 0, a);
            for (int tick = 1; tick <= 6144; ++tick) {
                MumbaiTraffic.sample(vehicle, tick * dt, b);
                if (b.alpha == 0) hidden[b.kind]++;
                if (b.alpha == 1) visible[b.kind]++;
                double step = Math.hypot((a.x - b.x) * MumbaiTraffic.SURVEY_W,
                        (a.y - b.y) * MumbaiTraffic.SURVEY_H);
                assertTrue("Route cannot jump at an occluder or its loop seam", step <= 22 * dt + .003);
                assertTrue("An occluder needs a visible transition, even across a loop seam",
                        Math.abs(a.alpha - b.alpha) <= 1.5f * 22 * dt / 7 + .001f);
                MumbaiTraffic.Pose temp = a; a = b; b = temp;
            }
        }
        for (int kind = 0; kind < 3; ++kind) {
            assertTrue("All vehicle types remain visible and travel under an occluder", visible[kind] > hidden[kind] && hidden[kind] > 0);
            for (boolean rear : new boolean[]{false, true}) {
                float minX = 1, maxX = 0, minY = 1, maxY = 0;
                for (int wheel = 0; wheel < 4; wheel++) {
                    float x = MumbaiTraffic.supportX(kind, rear, wheel), y = MumbaiTraffic.supportY(kind, rear, wheel);
                    minX = Math.min(minX, x); maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y); maxY = Math.max(maxY, y);
                }
                assertTrue(0 < minX && maxX < 1 && .5 < minY && maxY < 1);
                assertTrue(minX < MumbaiTraffic.anchorX(kind, rear) && MumbaiTraffic.anchorX(kind, rear) < maxX);
                assertTrue(minY < MumbaiTraffic.anchorY(kind, rear) && MumbaiTraffic.anchorY(kind, rear) < maxY);
            }
        }
    }
}

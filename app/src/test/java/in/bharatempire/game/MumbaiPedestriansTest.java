package in.bharatempire.game;

import org.junit.Test;

import static org.junit.Assert.*;

public class MumbaiPedestriansTest {
    @Test public void movementIsContinuousAndMirrorMatchesTravel() {
        float[] a = new float[3], b = new float[3];
        assertEquals(20, MumbaiPedestrians.routeCount());
        for (int route = 0; route < MumbaiPedestrians.routeCount(); route++) {
            int checks = 0, turns = 0;
            MumbaiPedestrians.sample(route, 0f, true, a);
            for (int i = 1; i <= 2400; i++) {
                MumbaiPedestrians.sample(route, i * .05f, true, b);
                float dx = b[0] - a[0];
                assertTrue(b[0] > 0 && b[0] < 1 && b[1] > 0 && b[1] < 1);
                assertTrue(Math.abs(dx) < .001 && Math.abs(b[1] - a[1]) < .001);
                if (a[2] == b[2] && Math.abs(dx) > .000001) {
                    assertEquals(dx > 0, b[2] == 1f);
                    checks++;
                }
                if (a[2] != b[2]) {
                    assertTrue("turn near rest", Math.abs(dx) < .00002);
                    turns++;
                }
                System.arraycopy(b, 0, a, 0, 3);
            }
            assertTrue(checks > 2100);
            assertTrue(turns > 10);
        }
    }

    @Test public void starterStreetsHaveReadablePeopleWithoutOwningBusinesses() {
        assertEquals(12, MumbaiPedestrians.visiblePopulation(0, false));
        assertEquals(7, MumbaiPedestrians.visiblePopulation(0, true));
        assertEquals(20, MumbaiPedestrians.visiblePopulation(12, false));
        for (float density : new float[]{1, 2, 3})
            for (float zoom : new float[]{1, 1.25f, 2, 2.4f}) {
                float natural = .105f * .355f * 328 * density;
                float rendered = MumbaiPedestrians.figureHeight(natural, density, zoom) * zoom;
                assertTrue(rendered >= 18 * density - .001f);
                assertTrue(rendered >= natural * zoom - .001f);
            }
    }

    @Test public void extraWalkersKeepTheExistingTipRoutePopulation() {
        for(boolean lowPower:new boolean[]{false,true})for(int owned=0;owned<=12;owned++) {
            int regular=0;
            boolean[] seen=new boolean[MumbaiPedestrians.routeCount()];
            for(int i=0;i<MumbaiPedestrians.visiblePopulation(owned,lowPower);i++) {
                int route=MumbaiPedestrians.routeForWalker(i,owned,lowPower);
                assertFalse(seen[route]);seen[route]=true;
                if(!MumbaiPedestrians.decorativeRoute(route))regular++;
            }
            assertEquals(lowPower?6:Math.min(14,8+owned),regular);
        }
    }

    @Test public void walkersCameosAndOfficerShareTheSameVisibleHeight() {
        for (float target : new float[]{18f, 36f, 54f}) {
            for (int role = 0; role < 7; role++) {
                assertStandingHeight(target, MumbaiPedestrians.crownY(role), MumbaiPedestrians.footY(role));
                assertStandingHeight(target, MumbaiVignettes.crownY(role), MumbaiVignettes.contactY(role));
            }
            assertStandingHeight(target, MumbaiVignettes.OFFICER_CROWN, MumbaiVignettes.OFFICER_Y);
        }
    }

    private static void assertStandingHeight(float wanted, float crown, float sole) {
        assertTrue(crown >= 0 && sole < 1 && crown < sole);
        float height = MumbaiPedestrians.canvasHeight(wanted, crown, sole);
        float soleOnCanvas = 237f;
        float top = soleOnCanvas - height * sole;
        assertEquals(soleOnCanvas, top + height * sole, .0001f);
        assertEquals(wanted, soleOnCanvas - (top + height * crown), .0001f);
    }

    @Test public void reducedMotionMaintainsSameGroundContactAndFacing() {
        float[] a = new float[3], b = new float[3];
        for (int route = 0; route < MumbaiPedestrians.routeCount(); route++) {
            MumbaiPedestrians.sample(route, 0f, false, a);
            MumbaiPedestrians.sample(route, 7200.123f, false, b);
            assertArrayEquals(a, b, 0f);
        }
        for (int i = 0; i < 7; i++) {
            assertTrue(MumbaiPedestrians.footX(i) >= .3f && MumbaiPedestrians.footX(i) < .6f);
            assertTrue(MumbaiPedestrians.footY(i) > .98f && MumbaiPedestrians.footY(i) < 1f);
        }
    }
}

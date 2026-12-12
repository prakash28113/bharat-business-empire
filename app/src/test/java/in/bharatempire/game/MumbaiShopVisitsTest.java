package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiShopVisitsTest {
    @Test public void everyLegalShopPlotAndStageGetsAllThreeVisitBeats() {
        MumbaiShopVisits.Pose p=new MumbaiShopVisits.Pose();
        for(int shop=0;shop<12;shop++)for(int stage=1;stage<=4;stage++) {
            assertNull(MumbaiShopVisits.path(shop,stage,0));
            for(int plot=1;plot<19;plot++) {
                short[] route=MumbaiShopVisits.path(shop,stage,plot);
                assertNotNull(route);
                for(int i=0;i<6;i+=2) {
                    assertTrue(route[i]>0&&route[i]<CityPlacement.MAP_W);
                    assertTrue(route[i+1]>0&&route[i+1]<CityPlacement.MAP_H);
                }
                int phases=0;
                float x=0,y=0,lastAlpha=0;
                for(int tick=0;tick<1200;tick++) {
                    MumbaiShopVisits.sample(route,shop,plot,tick*.025,true,p);
                    phases|=1<<p.state;
                    assertTrue(p.alpha>=0&&p.alpha<=1);
                    if(p.state==MumbaiShopVisits.AT_COUNTER) {
                        assertEquals(route[4],p.x,0f);
                        assertEquals(route[5],p.y,0f);
                    }
                    if(lastAlpha>.01f&&p.alpha>.01f)
                        assertTrue("no teleport while visible",Math.hypot(p.x-x,p.y-y)<.5);
                    x=p.x;y=p.y;lastAlpha=p.alpha;
                }
                assertEquals(15,phases);
            }
        }
    }
    @Test public void staticModeAndBusinessStateAreSafe() {
        assertTrue(MumbaiShopVisits.open(1,false,false,true));
        assertFalse(MumbaiShopVisits.open(0,false,false,true));
        assertFalse(MumbaiShopVisits.open(1,true,false,true));
        assertFalse(MumbaiShopVisits.open(1,false,true,true));
        assertFalse(MumbaiShopVisits.open(1,false,false,false));
        MumbaiShopVisits.Pose a=new MumbaiShopVisits.Pose(),b=new MumbaiShopVisits.Pose();
        short[] route=MumbaiShopVisits.path(0,1,1);
        MumbaiShopVisits.sample(route,0,1,2,false,a);
        MumbaiShopVisits.sample(route,0,1,8371123,false,b);
        assertEquals(MumbaiShopVisits.AT_COUNTER,a.state);
        assertEquals(a.x,b.x,0f);
        assertEquals(a.y,b.y,0f);
        assertEquals(a.mirror,b.mirror);
        assertFalse(a.walking());
        MumbaiShopVisits.sample(null,0,1,2,true,a);
        assertEquals(0,a.alpha,0f);
        assertEquals(MumbaiShopVisits.HIDDEN,a.state);
    }
}

package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class HyderabadArtGeometryTest {
    @Test public void everyPlotHasThreeStagesAndVacantPlotsHaveNoArt(){
        String[] kinds={"chai","vegetable","kirana","restaurant","clothing","salon"};
        for(int plot=0;plot<17;plot++)for(int level=0;level<=10;level++){
            String name=HyderabadArtGeometry.asset(plot,level);
            int slot=HyderabadArtGeometry.atlasSlot(plot,level);
            if(plot>=kinds.length||level==0)assertNull(name);
            else assertEquals(kinds[plot]+"_stage_"+(level<5?1:level<10?5:10)+".png",name);
            assertEquals(plot<kinds.length||level==0?-1:plot*3+(level<5?0:level<10?1:2),slot);
            if(slot>=0)assertTrue(slot<51);
        }
    }
    @Test public void spritesShareTheFrontContactAndLeaveTheTouchCentersAlone(){
        for(int plot=0;plot<17;plot++){
            float left=HyderabadArtGeometry.left(plot),top=HyderabadArtGeometry.top(plot);
            float x=left+HyderabadArtGeometry.FRONT_X,y=top+HyderabadArtGeometry.FRONT_Y;
            assertEquals(RegionalPlotGeometry.centerX(plot),x,.001f);
            assertEquals(RegionalPlotGeometry.centerY(plot)+18,y,.001f);
            assertTrue(left>=0&&top>=0&&left+HyderabadArtGeometry.W<=RegionalPlotGeometry.WIDTH);
            assertEquals(plot,RegionalPlotGeometry.hit(x,y,450,265));
            assertEquals(plot,RegionalPlotGeometry.hit(x*2,y*2,900,530));
        }
    }
}

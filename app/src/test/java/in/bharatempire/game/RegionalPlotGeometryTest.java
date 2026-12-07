package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class RegionalPlotGeometryTest {
    @Test public void plotsAreTrueTwoToOneAndKeepStableIds(){
        assertEquals(2f,RegionalPlotGeometry.HALF_WIDTH/RegionalPlotGeometry.HALF_HEIGHT,0f);
        float[][] screens={{320,188},{390,230},{1080,636},{320,568},{750,130},{450,265}};
        for(float[] screen:screens){
            float w=screen[0],h=screen[1],s=RegionalPlotGeometry.scale(w,h);
            float x0=RegionalPlotGeometry.left(w,s),y0=RegionalPlotGeometry.top(h,s);
            for(int i=0;i<17;i++){
                float x=x0+s*RegionalPlotGeometry.centerX(i),y=y0+s*RegionalPlotGeometry.centerY(i);
                assertEquals(i,RegionalPlotGeometry.hit(x,y,w,h));
                assertEquals(i,RegionalPlotGeometry.hit(x+s*32,y,w,h));
                assertEquals(i,RegionalPlotGeometry.hit(x-s*32,y,w,h));
                assertEquals(i,RegionalPlotGeometry.hit(x,y+s*17,w,h));
                assertEquals(i,RegionalPlotGeometry.hit(x,y-s*17,w,h));
            }
        }
    }
    @Test public void sceneryCannotActivateAnyPlot(){
        int w=RegionalPlotGeometry.WIDTH,h=RegionalPlotGeometry.HEIGHT;
        for(float y=RegionalPlotGeometry.SCENERY_TOP;y<=RegionalPlotGeometry.SCENERY_BOTTOM;y++){
            for(float x=RegionalPlotGeometry.SCENERY_LEFT;x<=RegionalPlotGeometry.SCENERY_RIGHT;x++){
                assertEquals(-1,RegionalPlotGeometry.hit(x,y,w,h));
            }
        }
    }
    @Test public void invalidCoordinatesAndLetterboxingDoNotSelectPlot(){
        assertEquals(-1,RegionalPlotGeometry.hit(Float.NaN,30,320,568));
        assertEquals(-1,RegionalPlotGeometry.hit(160,30,320,568));
        assertEquals(-1,RegionalPlotGeometry.hit(0,0,0,0));
    }
}

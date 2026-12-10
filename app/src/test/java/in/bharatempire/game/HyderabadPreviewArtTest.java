package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class HyderabadPreviewArtTest {
    @Test public void previewChaiBindingIsRestrictedAndSizeGuarded(){
        for(int plot=0; plot<17; plot++) for(int level=0; level<=10; level++){
            int stage=HyderabadArtGeometry.stage(level);
            assertEquals(plot==0&&level>=1&&level<=4,HyderabadPreviewArt.usesChaiCandidate(plot,stage));
        }
        assertTrue(HyderabadPreviewArt.stageOneSize(340,323));
        assertFalse(HyderabadPreviewArt.stageOneSize(323,340));
        assertFalse(HyderabadPreviewArt.stageOneSize(340,322));
    }
    @Test public void exactPlotHitsAndScenicMissesAcrossViewportWidths(){
        for(float w : new float[]{270,320,390,648,900}) {
            float h=w*265/450+18, scale=RegionalPlotGeometry.scale(w,h);
            float dx=RegionalPlotGeometry.left(w,scale),dy=RegionalPlotGeometry.top(h,scale);
            for(int plot=0; plot<17; plot++){
                float cx=RegionalPlotGeometry.centerX(plot),cy=RegionalPlotGeometry.centerY(plot);
                for(float[] sample:new float[][]{{0,0},{-36,0},{36,0},{0,-18},{0,18}})
                    assertEquals(plot,RegionalPlotGeometry.hit(dx+(cx+sample[0])*scale,dy+(cy+sample[1])*scale,w,h));
            }
            for(HyderabadPreviewArt.Prop prop:HyderabadPreviewArt.PROPS)
                for(float[] sample:new float[][]{{prop.x,prop.y},{prop.left(),prop.top()},
                        {prop.right(),prop.top()},{prop.left(),prop.bottom()},{prop.right(),prop.bottom()}})
                    assertEquals(-1,RegionalPlotGeometry.hit(dx+sample[0]*scale,dy+sample[1]*scale,w,h));
        }
    }
    @Test public void wholePropAndShadowBoundsStayOutsidePlotDiamonds(){
        for(int i=0;i<HyderabadPreviewArt.PROPS.length;i++){
            HyderabadPreviewArt.Prop p=HyderabadPreviewArt.PROPS[i];
            assertTrue(p.accepts(p.bitmapW,p.bitmapH));
            assertFalse(p.accepts(p.bitmapW+1,p.bitmapH));
            assertFalse(p.accepts(p.bitmapW,p.bitmapH+1));
            assertTrue(p.left()>=116&&p.right()<=438&&p.top()>=196&&p.bottom()<=257);
            assertTrue(p.x>=p.left()&&p.x<=p.right()&&p.y>=p.top()&&p.y<=p.bottom());
            for(int plot=0;plot<17;plot++){
                float cx=RegionalPlotGeometry.centerX(plot),cy=RegionalPlotGeometry.centerY(plot);
                for(float[] b:new float[][]{{p.left(),p.top(),p.right(),p.bottom()},
                        {p.x-p.shadowW,p.y-p.shadowH,p.x+p.shadowW,p.y+p.shadowH}}){
                    float x=Math.max(0f,Math.max(b[0]-cx,cx-b[2]));
                    float y=Math.max(0f,Math.max(b[1]-cy,cy-b[3]));
                    assertTrue(x/40+y/20>1.00001f);
                }
            }
            for(int j=0;j<i;j++){
                HyderabadPreviewArt.Prop other=HyderabadPreviewArt.PROPS[j];
                assertTrue(p.left()>=other.right()||other.left()>=p.right()||p.top()>=other.bottom()||other.top()>=p.bottom());
            }
        }
    }
}

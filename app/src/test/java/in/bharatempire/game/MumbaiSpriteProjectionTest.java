package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiSpriteProjectionTest {
    @Test public void allNineFacesKeepTheGroundAnchorAndUprights(){
        for(int shop=0;shop<3;shop++)for(int i=0;i<3;i++){
            float[] p=MumbaiSpriteAngles.TABLE[shop][i];MumbaiSpriteProjection g=new MumbaiSpriteProjection(p[0],p[1],p[2]);
            assertEquals(486f,g.projectY(240,486),0f);
            assertEquals(g.slope(false)*g.seam+g.offset(false),g.slope(true)*g.seam+g.offset(true),.0001f);
            for(float x:new float[]{15,240,460})assertEquals(180f,g.projectY(x,380)-g.projectY(x,200),.0001f);
            assertEquals(MumbaiSpriteProjection.LEFT,p[1]+g.slope(false),.00001);
            assertEquals(MumbaiSpriteProjection.RIGHT,p[2]+g.slope(true),.00001);
        }
    }
}

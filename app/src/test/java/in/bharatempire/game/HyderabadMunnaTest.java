package in.bharatempire.game;

import org.junit.Test;
import java.util.HashSet;
import static org.junit.Assert.*;

public class HyderabadMunnaTest {
    @Test public void tipsAreReadOnlyAndMatchActualProgress(){
        RegionalDistrict d=new RegionalDistrict(CityTravelState.City.HYDERABAD,0);
        String save=d.encode();
        assertEquals(HyderabadMunna.Tip.BUILD,HyderabadMunna.choose(d,0));
        assertEquals(HyderabadMunna.Tip.GATE,HyderabadMunna.choose(d,1));
        assertEquals(save,d.encode());
        d.addQaFunds(); assertTrue(d.buy(0));
        assertEquals(HyderabadMunna.Tip.CONSTRUCTION,HyderabadMunna.choose(d,0));
        d.advance(d.shops[0].due);
        assertEquals(HyderabadMunna.Tip.MILESTONE,HyderabadMunna.choose(d,0));
        assertTrue(d.missions.claim(d,0));
        d.shops[0].stock=0;
        assertEquals(HyderabadMunna.Tip.SUPPLIES,HyderabadMunna.choose(d,0));
    }
    @Test public void everyContextHasFourDistinctLanguagesWithFallback(){
        for(HyderabadMunna.Tip tip:HyderabadMunna.Tip.values()){
            HashSet<String> unique=new HashSet<>();
            for(int i=0;i<4;i++)assertTrue(unique.add(HyderabadMunna.text(tip,i)));
            assertEquals(HyderabadMunna.text(tip,0),HyderabadMunna.text(tip,5));
            assertTrue(HyderabadMunna.text(tip,1).matches("(?s).*[\\u0C00-\\u0C7F].*"));
            assertTrue(HyderabadMunna.text(tip,2).matches("(?s).*[\\u0900-\\u097F].*"));
        }
    }
}

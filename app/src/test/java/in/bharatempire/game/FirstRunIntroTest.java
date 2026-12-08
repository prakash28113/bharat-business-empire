package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class FirstRunIntroTest {
    @Test public void onlyEligibleNewPlayersSeeVideo(){
        assertTrue(FirstRunIntro.shouldShow(true,false,false,false,false));
        assertFalse(FirstRunIntro.shouldShow(true,true,false,false,false));
        assertFalse(FirstRunIntro.shouldShow(true,false,true,false,false));
        assertFalse(FirstRunIntro.shouldShow(false,false,false,false,false));
        assertFalse(FirstRunIntro.shouldShow(true,false,false,true,false));
        assertFalse(FirstRunIntro.shouldShow(true,false,false,false,true));
    }
    @Test public void skipUsesTheCurrentLanguage(){
        assertEquals("Skip",FirstRunIntro.skipLabel("en"));
        assertEquals("Skip",FirstRunIntro.skipLabel("hinglish"));
        assertEquals("దాటవేయి",FirstRunIntro.skipLabel("te"));
        assertEquals("छोड़ें",FirstRunIntro.skipLabel("hi"));
    }
}

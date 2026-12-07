package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class HyderabadMusicDataTest {
    @Test public void twoQuietDistinctLoopsHaveValidSeams(){
        short[] music=HyderabadMusicData.music(), city=HyderabadMusicData.ambience();
        assertEquals(HyderabadMusicData.RATE*16,music.length);
        assertEquals(music.length,city.length);
        assertFalse(java.util.Arrays.equals(music,city));
        for(short[] audio:new short[][]{music,city}){
            assertEquals(0,audio[0]);assertEquals(0,audio[audio.length-1]);
            int peak=0;for(short sample:audio)peak=Math.max(peak,Math.abs((int)sample));
            assertTrue(peak>1000&&peak<16000);
        }
        assertArrayEquals(city,HyderabadMusicData.ambience());
    }
}

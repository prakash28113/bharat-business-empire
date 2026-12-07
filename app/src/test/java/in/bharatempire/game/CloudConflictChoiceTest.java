package in.bharatempire.game;

import org.junit.Test;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class CloudConflictChoiceTest {
    @Test public void validChoiceIsExplicitAndOneShot() {
        AtomicInteger chosen=new AtomicInteger(-1), cancelled=new AtomicInteger();
        byte[] first={4},second={7};
        CloudConflictChoice choice=new CloudConflictChoice(first,second,chosen::set,cancelled::incrementAndGet);
        first[0]=8;choice.bytes(1)[0]=9;
        assertArrayEquals(new byte[]{4},choice.bytes(0));assertArrayEquals(new byte[]{7},choice.bytes(1));
        assertFalse(choice.select(-1));assertFalse(choice.select(2));assertEquals(-1,chosen.get());
        assertTrue(choice.select(1));assertFalse(choice.select(0));assertFalse(choice.cancel());
        assertEquals(1,chosen.get());assertEquals(0,cancelled.get());
    }
    @Test public void dismissedChoiceNeverCallsProviderSelection() {
        AtomicInteger chosen=new AtomicInteger(-1), cancelled=new AtomicInteger();
        CloudConflictChoice choice=new CloudConflictChoice(new byte[]{4},new byte[]{7},chosen::set,cancelled::incrementAndGet);
        assertTrue(choice.cancel());assertFalse(choice.select(0));assertFalse(choice.cancel());
        assertEquals(-1,chosen.get());assertEquals(1,cancelled.get());
    }
}

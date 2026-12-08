package in.bharatempire.game;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class ManagedSupplySaveTest {
    private static final long NOW=1_796_696_000_000L;
    private static final long DAY=86_400_000L;

    @Test public void roundTripMaintainsIndependentManagerStateForAllBusinesses() throws Exception {
        Map<String,Object> source=new HashMap<>();
        source.put("saved",NOW);
        for(int j=0;j<12;j++){
            source.put("smOn"+j,j%2);
            source.put("smUntil"+j,NOW+DAY-j*1000);
        }
        // A stale clock on a different device must not alter the normalized manager window.
        Map<String,String> saved=SaveCodec.decode(SaveCodec.encode(source,NOW),NOW-2*DAY);
        for(int j=0;j<12;j++){
            assertEquals("smOn"+j,Integer.toString(j%2),saved.get("smOn"+j));
            assertEquals("smUntil"+j,Long.toString(NOW+DAY-j*1000),saved.get("smUntil"+j));
        }
        assertFalse(saved.containsKey("smOn12"));
        assertFalse(saved.containsKey("smUntil12"));
    }

    @Test public void invalidFieldsCannotEnableOrExtendAutomation(){
        Map<String,Object> source=new HashMap<>();
        source.put("saved",NOW);
        source.put("smOn0",2);
        source.put("smUntil0",NOW+DAY);
        source.put("smOn1",1);
        source.put("smUntil1",Long.MAX_VALUE);
        source.put("smOn2",1);
        source.put("smUntil2","not-a-timestamp");
        source.put("smOn3",1);
        source.put("smUntil3",-1);
        source.put("smOn4",Boolean.TRUE);
        source.put("smUntil4",0);
        source.put("smOn5","1");
        source.put("smUntil5",null);
        source.put("smOn12",1);
        source.put("smUntil12",NOW+DAY);
        Map<String,String> saved=SaveCodec.normalize(source,NOW);
        for(int j=0;j<6;j++)assertEquals("smOn"+j,"0",saved.get("smOn"+j));
        for(int j=1;j<6;j++)assertEquals("smUntil"+j,"0",saved.get("smUntil"+j));
        assertEquals(Long.toString(NOW+DAY),saved.get("smUntil0"));
        assertFalse(saved.containsKey("smOn12"));
        assertFalse(saved.containsKey("smUntil12"));
    }

    @Test public void legacyManagersRetainBonusWithoutOptingIn(){
        Map<String,Object> legacy=new HashMap<>();
        legacy.put("b0",1);
        legacy.put("m0",1);
        Map<String,String> saved=SaveCodec.normalize(legacy,NOW);
        assertEquals("1",saved.get("m0"));
        for(int j=0;j<12;j++){
            assertEquals("smOn"+j,"0",saved.get("smOn"+j));
            assertEquals("smUntil"+j,"0",saved.get("smUntil"+j));
        }
    }

    @Test public void missingDeadlineCanRepresentAnExplicitFirstShift(){
        Map<String,Object> newHire=new HashMap<>();
        newHire.put("smOn0",1);
        Map<String,String> state=SaveCodec.normalize(newHire,NOW);
        assertEquals("1",state.get("smOn0"));
        assertEquals("0",state.get("smUntil0"));
    }
}

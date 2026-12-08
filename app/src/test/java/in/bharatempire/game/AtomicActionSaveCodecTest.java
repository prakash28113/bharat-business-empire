package in.bharatempire.game;

import static org.junit.Assert.*;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class AtomicActionSaveCodecTest {
    @Test public void absentLegacyKeysStayAbsentButNewZerosRoundtrip() throws Exception {
        long now=1_800_000_000_000L;
        Map<String,Object> data=new HashMap<>();
        Map<String,String> legacy=SaveCodec.decode(SaveCodec.encode(data,now),now);
        assertFalse(legacy.containsKey("licences"));
        assertFalse(legacy.containsKey("videoDay"));
        data.put("licences",0);data.put("videoDay",-1);data.put("videoCount",0);data.put("videoNextAt",0);
        Map<String,String> result=SaveCodec.decode(SaveCodec.encode(data,now),now);
        assertEquals("0",result.get("licences"));
        assertEquals("-1",result.get("videoDay"));
        assertEquals("0",result.get("videoCount"));
        assertEquals("0",result.get("videoNextAt"));
    }

    @Test public void roundtripRestrictsQuotaAndMaskWithoutDroppingCash() throws Exception {
        long now=1_800_000_000_000L;
        Map<String,Object> data=new HashMap<>();
        data.put("cash",Double.doubleToRawLongBits(325.25));
        data.put("licences",Integer.MAX_VALUE);
        data.put("videoDay",20_000);data.put("videoCount",2_000);data.put("videoNextAt",now+1000);
        Map<String,String> result=SaveCodec.decode(SaveCodec.encode(data,now),now);
        assertEquals(325.25,Simulation.bits(result,"cash"),0);
        assertEquals(SaveCodec.LICENCE_MASK,Simulation.longOf(result,"licences"));
        assertEquals(20_000,Simulation.longOf(result,"videoDay"));
        assertEquals(SaveCodec.VIDEO_DAILY_LIMIT,Simulation.longOf(result,"videoCount"));
        assertEquals(now+1000,Simulation.longOf(result,"videoNextAt"));
    }
}

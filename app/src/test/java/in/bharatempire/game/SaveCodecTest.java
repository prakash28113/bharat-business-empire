package in.bharatempire.game;
import org.junit.Test;
import java.util.*;
import java.io.*;
import static org.junit.Assert.*;
public class SaveCodecTest {
 @Test public void legacyMigrationPreservesHoldings()throws Exception {Map<String,Object> old=new HashMap<>();old.put("cash",Double.doubleToRawLongBits(12345));old.put("b0",4);old.put("s0",7);old.put("r0",2);Map<String,String> state=SaveCodec.decode(SaveCodec.encode(old,1000),2000);assertEquals("4",state.get("b0"));assertEquals("7",state.get("s0"));assertEquals("2",state.get("r0"));assertEquals(12345,Double.longBitsToDouble(Long.parseLong(state.get("cash"))),0);}
 @Test public void wrongPreferenceTypesAreRepaired(){Map<String,Object> old=new HashMap<>();old.put("cash","not a long");old.put("b0",true);old.put("r0",-4);Map<String,String> state=SaveCodec.normalize(old,1000);assertEquals("0",state.get("b0"));assertEquals("0",state.get("r0"));assertEquals(1000,Double.longBitsToDouble(Long.parseLong(state.get("cash"))),0);}
 @Test public void interruptedOrCorruptedSnapshotIsRejected()throws Exception {byte[] bytes=SaveCodec.encode(Collections.emptyMap(),1000);for(int n=0;n<bytes.length;n++){try{SaveCodec.decode(Arrays.copyOf(bytes,n),1000);fail("Accepted truncation "+n);}catch(IOException expected){}}bytes[bytes.length-1]^=1;try{SaveCodec.decode(bytes,1000);fail("Accepted corruption");}catch(IOException expected){}}
}

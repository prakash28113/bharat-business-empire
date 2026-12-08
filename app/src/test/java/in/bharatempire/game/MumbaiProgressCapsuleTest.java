package in.bharatempire.game;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.CRC32;
import org.junit.Test;
import static org.junit.Assert.*;

public class MumbaiProgressCapsuleTest {
    private static final long NOW=50_000_000;
    private static final String KEY=MumbaiProgressCapsule.KEY;
    private static Map<String,String> existing(){Map<String,String> m=new HashMap<>();m.put("cash",Long.toString(Double.doubleToLongBits(98765.43)));m.put("b0","3");m.put("b1","2");m.put("skips","5");m.put("packTokens","paidReceipt111|");m.put("rev","28");return m;}
    private static String district(){
        MumbaiDistrict d=new MumbaiDistrict();
        assertTrue(d.license(0));assertTrue(d.buy(0,NOW));assertTrue(d.completeQaTimer(0,NOW));
        assertTrue(d.setSalariedManager(0,true));
        d.advance(NOW+60000,true);
        assertEquals(700,d.availableAwayBonus());
        return d.serialize();
    }
    @Test public void legacySavesStayV3AndRetainExactCashHoldingsAndPurchases() throws Exception {
        Map<String,String> m=existing();
        byte[] bytes=SaveCodec.encode(m,NOW);
        assertTrue(new String(bytes,StandardCharsets.UTF_8).contains("version=3"));
        Map<String,String> read=SaveCodec.decode(bytes,NOW);
        for(String k:m.keySet())assertEquals(m.get(k),read.get(k));
        assertFalse(read.containsKey(KEY));
    }
    @Test public void capsuleRetainsBothIndependentLedgersAndManagerShift() throws Exception {
        String exact=district();
        Map<String,String> m=existing();m.put(KEY,MumbaiProgressCapsule.pack(exact));
        byte[] bytes=SaveCodec.encode(m,NOW);
        assertTrue(new String(bytes,StandardCharsets.UTF_8).contains("version=4"));
        Map<String,String> read=SaveCodec.decode(bytes,NOW);
        for(String k:m.keySet())assertEquals(m.get(k),read.get(k));
        MumbaiDistrict fromBackup=MumbaiDistrict.read(MumbaiProgressCapsule.unpack(read.get(KEY)));
        assertEquals(exact,fromBackup.serialize());
        assertTrue(fromBackup.shops[0].salariedManager);
        assertEquals(700,fromBackup.availableAwayBonus());
    }
    @Test public void cloudDecisionCannotSilentlyEraseDistrictWithLegacyOnlyClient(){
        Map<String,String> m=existing(),cloud=existing();
        cloud.put(KEY,MumbaiProgressCapsule.pack(district()));
        assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(m,cloud,28));
    }
    @Test public void explicitLegacyRestoreKeepsSeparateLocalDistrictAndOriginalReceipts(){
        Map<String,String> local=existing(),cloud=existing();
        local.put(KEY,MumbaiProgressCapsule.pack(district()));
        cloud.put("b0","5");cloud.put("cash",Long.toString(Double.doubleToLongBits(20)));
        Map<String,String> restored=CloudMerge.restored(local,cloud);
        assertEquals("5",restored.get("b0"));
        assertEquals(cloud.get("cash"),restored.get("cash"));
        assertEquals(local.get("packTokens"),restored.get("packTokens"));
        assertEquals(local.get(KEY),restored.get(KEY));
    }
    @Test public void divergentDistrictHistoriesCannotBeSilentlyRestored(){
        Map<String,String> a=existing(),b=existing();
        MumbaiDistrict first=MumbaiDistrict.read(district()),second=MumbaiDistrict.read(district());
        assertTrue(second.setSalariedManager(0,false));
        a.put(KEY,MumbaiProgressCapsule.pack(first.serialize()));
        b.put(KEY,MumbaiProgressCapsule.pack(second.serialize()));b.put("rev","37");
        assertFalse(MumbaiProgressCapsule.compatibleDistrictCopies(a,b));
        assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(a,b,28));
        assertThrows(IllegalArgumentException.class,()->CloudMerge.restored(a,b));
        assertTrue(MumbaiProgressCapsule.compatibleDistrictCopies(a,existing()));
    }
    @Test public void malformedCapsuleAndUnsupportedPairsFailClosed() throws Exception {
        assertThrows(SaveCodec.CheckpointException.class,()->SaveCodec.decode(wrap("version=4\n"),NOW));
        assertThrows(SaveCodec.CheckpointException.class,()->SaveCodec.decode(wrap("version=4\n"+KEY+"=not-base64\n"),NOW));
        assertThrows(IOException.class,()->SaveCodec.decode(wrap("version=3\n"+KEY+"="+MumbaiProgressCapsule.pack(district())+"\n"),NOW));
        assertThrows(IllegalArgumentException.class,()->MumbaiProgressCapsule.pack("malformed"));
    }
    private static byte[] wrap(String payload){
        CRC32 crc=new CRC32();crc.update(payload.getBytes(StandardCharsets.UTF_8));
        return ("BBE2 "+Long.toHexString(crc.getValue())+"\n"+payload).getBytes(StandardCharsets.UTF_8);
    }
}

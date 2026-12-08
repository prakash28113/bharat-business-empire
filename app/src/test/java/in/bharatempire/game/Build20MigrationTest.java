package in.bharatempire.game;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import static org.junit.Assert.*;

public class Build20MigrationTest {
    static final long NOW=1790000005000L;
    static final String A="fixture-old-receipt.A", B="fixture-old-receipt.B";
    private static Map<String,String> fixture() throws Exception {
        try(InputStream stream=Build20MigrationTest.class.getResourceAsStream("/noncity/build20-profile-v3.save")){
            assertNotNull(stream);
            return SaveCodec.decode(stream.readAllBytes(),NOW);
        }
    }
    private static double bits(Map<String,String> save,String key){return Double.longBitsToDouble(Long.parseLong(save.get(key)));}
    @Test public void readsActualBuild20BytesWithoutChangingPortfolioOrEarnedProgress() throws Exception {
        Map<String,String> save=fixture();
        assertEquals(84250.75,bits(save,"cash"),0);
        assertEquals(3780.5,bits(save,"xp"),0);
        assertEquals(12345.25,bits(save,"savings"),0);
        assertEquals(14500.5,bits(save,"ln0"),0);
        assertEquals(3600,bits(save,"lt0"),0);
        assertEquals("2",save.get("prestige"));assertEquals("7",save.get("founderShares"));
        assertEquals("8",save.get("skips"));assertEquals("5",save.get("rewardMask"));
        for(int i=0;i<Simulation.BUSINESSES;i++){
            assertEquals(String.valueOf(i+1),save.get("b"+i));
            assertEquals(String.valueOf(i%5),save.get("bu"+i));
            assertEquals(String.valueOf(i%4),save.get("w"+i));
            assertEquals(String.valueOf(i%2),save.get("m"+i));
        }
        for(int i=0;i<Simulation.PROPERTIES;i++){
            assertEquals(String.valueOf(2+i),save.get("r"+i));
            assertEquals(String.valueOf(i%6),save.get("pu"+i));
        }
        for(int i=0;i<Simulation.STOCKS;i++)assertEquals(String.valueOf(20+i),save.get("s"+i));
        assertEquals("|fixture-old-receipt.A|fixture-old-receipt.B|",save.get("packTokens"));
        assertEquals(save,SaveCodec.decode(SaveCodec.encode(save,NOW),NOW));
    }
    @Test public void oldAndNewReceiptTokensAreComparedAsTheSamePurchases() throws Exception {
        var old=fixture();var hashed=new HashMap<>(old);
        hashed.put("packTokens",PurchaseTokens.append(PurchaseTokens.append("",A),B));
        assertTrue(CloudMerge.preservesReceipts(hashed,old));
        assertTrue(CloudMerge.preservesReceipts(old,hashed));
        assertEquals(CloudMerge.Decision.SAME,CloudMerge.decide(old,hashed,0));
        assertEquals("8",CloudMerge.restored(old,hashed).get("skips"));
    }
    @Test public void blockLostReceiptsWithoutRegrantingOrCopyingSpentValue() throws Exception {
        var full=fixture();var less=new HashMap<>(full);
        less.put("packTokens",PurchaseTokens.append("",A));
        less.put("xp",Long.toString(Double.doubleToRawLongBits(999999)));
        assertFalse(CloudMerge.preservesReceipts(less,full));
        assertTrue(CloudMerge.preservesReceipts(full,less));
        assertEquals(CloudMerge.Decision.ASK_RESTORE,CloudMerge.decide(less,full,CloudMerge.rev(full)));
        assertThrows(IllegalArgumentException.class,()->CloudMerge.restored(full,less));
        var completeButSpent=new HashMap<>(full);
        completeButSpent.put("skips","0");
        assertEquals("0",CloudMerge.restored(full,completeButSpent).get("skips"));
        assertEquals(full.get("packTokens"),CloudMerge.restored(full,completeButSpent).get("packTokens"));
    }
    @Test public void incomparableReceiptHistoriesKeepBothCopies() throws Exception {
        var first=fixture();var second=new HashMap<>(first);
        second.put("packTokens",PurchaseTokens.append("", "other-device.test-receipt"));
        assertFalse(CloudMerge.preservesReceipts(first,second));
        assertFalse(CloudMerge.preservesReceipts(second,first));
    }
}

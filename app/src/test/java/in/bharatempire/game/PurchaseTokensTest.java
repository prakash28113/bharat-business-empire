package in.bharatempire.game;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Map;

public class PurchaseTokensTest {
    @Test public void legacyTokensAreStillRecognizedButNewTokensAreHashed(){
        String ledger=PurchaseTokens.append("|old-token|","opaque:receipt/+");
        assertTrue(PurchaseTokens.seen(ledger,"old-token"));
        assertTrue(PurchaseTokens.seen(ledger,"opaque:receipt/+"));
        assertFalse(ledger.contains("opaque:receipt/+"));
        assertFalse(PurchaseTokens.seen(ledger,"old"));
        assertEquals(ledger,PurchaseTokens.append(ledger,"opaque:receipt/+"));
    }
    @Test public void newestReceiptSurvivesTheRealSaveCodecTogetherWithReward() throws Exception{
        long now=1700000000000L;
        String ledger="";
        for(int i=0;i<180;i++)ledger=PurchaseTokens.append(ledger,"receipt:"+i);
        String last="last-purchase-for-five-skips";
        ledger=PurchaseTokens.append(ledger,last);
        assertTrue(ledger.length()<=8000);
        var restored=SaveCodec.decode(SaveCodec.encode(Map.of("packTokens",ledger,"skips",Shop.SKIPS_PER_PACK),now),now);
        assertTrue(PurchaseTokens.seen(restored.get("packTokens"),last));
        assertEquals("5",restored.get("skips"));
        assertEquals(restored.get("packTokens"),PurchaseTokens.append(restored.get("packTokens"),last));
    }
    @Test public void badReceiptDoesNotBecomeALedgerEntry(){
        assertFalse(PurchaseTokens.valid(null));assertFalse(PurchaseTokens.valid(""));
        assertThrows(IllegalArgumentException.class,()->PurchaseTokens.append("|old|",""));
    }
}

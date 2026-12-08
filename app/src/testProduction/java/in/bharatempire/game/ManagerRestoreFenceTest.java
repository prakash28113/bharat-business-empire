package in.bharatempire.game;

import static org.junit.Assert.*;
import org.junit.Test;

public class ManagerRestoreFenceTest {
    @Test public void newestInFlightRestoreIsTheOnlyOneAllowedToSetOwnership() {
        ManagerRestoreFence fence = new ManagerRestoreFence();
        long older = fence.beginRestore();
        long latest = fence.beginRestore();
        assertFalse(fence.isCurrent(older));
        assertTrue(fence.isCurrent(latest));
    }

    @Test public void purchaseInvalidatesAnyAlreadyQueuedSnapshot() {
        ManagerRestoreFence fence = new ManagerRestoreFence();
        long beforePurchase = fence.beginRestore();
        fence.notePurchase();
        assertFalse(fence.isCurrent(beforePurchase));
        long afterPurchase = fence.beginRestore();
        assertTrue(fence.isCurrent(afterPurchase));
    }

    @Test public void aLateRestoreCannotRegrantAnOlderReceiptAfterTheCurrentResult() {
        ManagerRestoreFence fence = new ManagerRestoreFence();
        long olderReceipt = fence.beginRestore();
        fence.notePurchase();
        long currentRead = fence.beginRestore();
        assertTrue(fence.isCurrent(currentRead));
        assertFalse(fence.isCurrent(olderReceipt));
        fence.notePurchase();
        assertFalse(fence.isCurrent(currentRead));
    }
}

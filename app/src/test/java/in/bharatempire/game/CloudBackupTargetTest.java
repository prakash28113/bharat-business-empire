package in.bharatempire.game;
import org.junit.Test;
import static org.junit.Assert.*;

public class CloudBackupTargetTest {
    @Test public void onlyTheSingleGameSlotCanBeReviewed(){
        assertNull(CloudBackupTarget.reviewed("player","other-slot","id",8));
        assertNull(CloudBackupTarget.reviewed("","gully_tycoon_save","id",8));
        assertNull(CloudBackupTarget.reviewed("player","gully_tycoon_save","",8));
        assertNull(CloudBackupTarget.reviewed("player","gully_tycoon_save","id",0));
        assertNotNull(CloudBackupTarget.reviewed("player","gully_tycoon_save","id",8));
    }
    @Test public void refusesChangedAccountSlotAndTimestampAndChecksReceipt(){
        CloudBackupTarget review=CloudBackupTarget.reviewed("player","gully_tycoon_save","id",8);
        assertTrue(review.sameVersion(CloudBackupTarget.reviewed("player","gully_tycoon_save","id",8)));
        assertFalse(review.sameVersion(CloudBackupTarget.reviewed("other","gully_tycoon_save","id",8)));
        assertFalse(review.sameVersion(CloudBackupTarget.reviewed("player","gully_tycoon_save","other",8)));
        assertFalse(review.sameVersion(CloudBackupTarget.reviewed("player","gully_tycoon_save","id",9)));
        assertFalse(review.sameVersion(null));
        assertTrue(review.receiptMatches("id"));
        assertFalse(review.receiptMatches("other"));
        assertFalse(review.receiptMatches(null));
    }
}

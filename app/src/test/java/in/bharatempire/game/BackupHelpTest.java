package in.bharatempire.game;

import org.junit.Test;
import static org.junit.Assert.*;

public class BackupHelpTest {
    private MunimBrain.Answer help(MunimBrain.Facts f) {
        return MunimBrain.ask("save", f, String::valueOf);
    }

    @Test public void noBackupAndNotSignedInAreDistinguished() {
        MunimBrain.Facts f=new MunimBrain.Facts();
        MunimBrain.Answer unavailable=help(f);
        assertTrue(unavailable.text.contains("isn't available"));
        assertEquals("empire:5", unavailable.action);
        f.cloudAvailable=true;
        assertTrue(help(f).text.contains("sign-in in Settings"));
    }

    @Test public void pausedAndSignedInNeverClaimBackupSucceeded() {
        MunimBrain.Facts f=new MunimBrain.Facts();
        f.cloudAvailable=f.cloudSignedIn=true;
        assertTrue(help(f).text.contains("doesn't confirm a backup"));
        f.cloudPaused=true;
        assertTrue(help(f).text.contains("paused"));
        assertTrue(help(f).text.contains("verified your backup"));
    }
}
